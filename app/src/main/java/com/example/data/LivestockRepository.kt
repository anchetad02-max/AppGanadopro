package com.example.data

import android.content.Context
import com.example.R
import com.example.model.Animal
import com.example.model.AnimalCategory
import com.example.model.AnimalSex
import com.example.model.CalvingRecord
import com.example.model.CalvingStatus
import com.example.model.CalvingType
import com.example.model.CalfSex
import com.example.model.EngordeClassification
import com.example.model.HealthStatus
import com.example.model.InseminationRecord
import com.example.model.InseminationResult
import com.example.model.LotRecord
import com.example.model.PregnancyRecord
import com.example.model.PregnancyStatus
import com.example.model.ReproductiveStatus
import com.example.model.ServiceType
import com.example.model.SprayBathRecord
import com.example.model.VaccinationRecord
import com.example.model.WeightRecord
import com.example.model.calculateGestationFromDates
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class LivestockRepository(
    private val db: FirebaseFirestore,
    private val userId: String,
    private val isOnlineProvider: () -> Boolean = { true },
    private val auth: FirebaseAuth = Firebase.auth
) : LivestockDataSource {

    init {
        runCatching {
            val cacheSettings = PersistentCacheSettings.newBuilder()
                .setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                .build()
            db.firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(cacheSettings)
                .build()
        }
    }

    constructor(
        context: Context,
        userId: String,
        networkMonitor: NetworkMonitor = NetworkMonitor(context)
    ) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        userId = userId,
        isOnlineProvider = { networkMonitor.isCurrentlyOnline() }
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para continuar.")
        check(uid == userId) { "La sesión cambió; no se puede operar sobre otro usuario." }
        return uid
    }

    private suspend fun awaitWriteOrQueueOffline(
        task: Task<Void>,
        operationType: OperationType,
        path: String
    ) {
        if (!isOnlineProvider()) {
            // Firestore persists the mutation immediately on disk and triggers local snapshots().
            // Do not block the UI waiting for server acknowledgment while offline.
            task.addOnFailureListener { err ->
                handleFirestoreError(err, operationType, path)
            }
            return
        }
        val completed = withTimeoutOrNull(ONLINE_ACK_TIMEOUT_MS) {
            task.await()
            true
        }
        if (completed == null) {
            // Weak/intermittent signal: mutation is queued locally and will sync when signal stabilizes.
            task.addOnFailureListener { err ->
                handleFirestoreError(err, operationType, path)
            }
        }
    }

    private fun <T> observeUserCollection(
        collectionName: String,
        clazz: Class<T>,
        orderByField: String = "createdAt"
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$collectionName"
        emitAll(
            db.collection("users").document(uid).collection(collectionName)
                .orderBy(orderByField, Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeAnimals(): Flow<List<Animal>> =
        observeUserCollection("animals", Animal::class.java, "updatedAt")

    override fun observeVaccinations(): Flow<List<VaccinationRecord>> =
        observeUserCollection("vaccinations", VaccinationRecord::class.java, "fechaAplicacion")

    override fun observeSprayBaths(): Flow<List<SprayBathRecord>> =
        observeUserCollection("spray_baths", SprayBathRecord::class.java, "fechaAplicacion")

    override fun observeWeights(): Flow<List<WeightRecord>> =
        observeUserCollection("weights", WeightRecord::class.java, "fechaPesaje")

    override fun observeInseminations(): Flow<List<InseminationRecord>> =
        observeUserCollection("inseminations", InseminationRecord::class.java, "fechaInseminacion")

    override fun observePregnancies(): Flow<List<PregnancyRecord>> =
        observeUserCollection("pregnancies", PregnancyRecord::class.java, "fechaProbableParto")

    override fun observeCalvings(): Flow<List<CalvingRecord>> =
        observeUserCollection("calvings", CalvingRecord::class.java, "fechaParto")

    override fun observeLots(): Flow<List<LotRecord>> =
        observeUserCollection("lots", LotRecord::class.java, "fecha")

    // --- ANIMALS ---

    override suspend fun saveAnimal(animal: Animal): Result<String> {
        val isNew = animal.id.isBlank()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/animals"
        return try {
            val uid = requireUserId()
            val nombre = animal.nombre.trim().ifBlank { animal.arete.trim() }.take(60)
            val arete = animal.arete.trim().ifBlank { nombre }.take(30)
            val raza = animal.raza.trim()
            require(arete.isNotEmpty() && nombre.isNotEmpty()) { "Ingresa el nombre, código o arete del animal." }
            require(raza.length in 1..50) { "La raza debe tener entre 1 y 50 caracteres." }
            require(animal.pesoActualKg in 0.0..2500.0) { "El peso debe estar entre 0 y 2500 kg." }
            require(animal.promedioLecheKgDia in 0.0..150.0) { "El promedio de leche debe estar entre 0 y 150 kg/día." }

            val collectionRef = db.collection("users").document(uid).collection("animals")
            val docRef = if (isNew) collectionRef.document() else collectionRef.document(animal.id)
            docPath = docRef.path

            val category = AnimalCategory.fromRaw(animal.categoria).name
            val clasificacionEngorde = if (category == AnimalCategory.ENGORDE.name) {
                EngordeClassification.fromRaw(animal.clasificacionEngorde).name
            } else ""
            val sex = AnimalSex.fromRaw(animal.sexo).name
            val health = HealthStatus.SANO.name
            val repro = if (category == AnimalCategory.ENGORDE.name || sex == AnimalSex.MACHO.name) {
                ReproductiveStatus.NO_APLICA.name
            } else {
                ReproductiveStatus.fromRaw(animal.estadoReproductivo).name
            }
            val fechaRegistro = animal.fechaRegistro.trim().take(20)
            if (category == AnimalCategory.ENGORDE.name) {
                require(fechaRegistro.isNotEmpty()) { "Ingresa la fecha de registro." }
            }
            val isCow = category == AnimalCategory.VACA.name && sex == AnimalSex.HEMBRA.name
            val numeroPartos = if (isCow) {
                animal.numeroPartos.coerceIn(0L, 50L)
            } else {
                0L
            }
            val promedioLecheKgDia = if (isCow) {
                animal.promedioLecheKgDia.coerceIn(0.0, 150.0)
            } else {
                0.0
            }
            val safeMadreId = animal.madreId.trim().take(128).takeIf { it != docRef.id }.orEmpty()
            val safeMadreNombre = animal.madreNombre.trim().take(80)
            val safeMadreRaza = animal.madreRaza.trim().take(50)
            val safeMadrePureza = animal.madrePureza.trim().take(50)
            val safePadreId = animal.padreId.trim().take(128).takeIf { it != docRef.id }.orEmpty()
            val safePadreNombre = animal.padreNombre.trim().take(80)
            val safePadreRaza = animal.padreRaza.trim().take(50)
            val safeNivelPureza = animal.nivelPureza.trim().take(50)
            val safePadrePureza = animal.padrePureza.trim().take(50)

            if (isNew) {
                val payload = mapOf(
                    "userId" to uid,
                    "arete" to arete,
                    "nombre" to nombre,
                    "categoria" to category,
                    "clasificacionEngorde" to clasificacionEngorde.takeIf { it.isNotEmpty() },
                    "raza" to raza,
                    "sexo" to sex,
                    "fechaRegistro" to fechaRegistro.takeIf { it.isNotEmpty() },
                    "fechaNacimiento" to animal.fechaNacimiento.trim().take(20).takeIf { it.isNotEmpty() },
                    "estadoSalud" to health,
                    "estadoReproductivo" to repro,
                    "pesoActualKg" to animal.pesoActualKg,
                    "fechaUltimoPeso" to animal.fechaUltimoPeso.trim().take(20).takeIf { it.isNotEmpty() },
                    "fechaProbableParto" to animal.fechaProbableParto.trim().take(20).takeIf { it.isNotEmpty() },
                    "numeroPartos" to numeroPartos,
                    "promedioLecheKgDia" to promedioLecheKgDia,
                    "madreId" to safeMadreId.takeIf { it.isNotEmpty() },
                    "madreNombre" to safeMadreNombre.takeIf { it.isNotEmpty() },
                    "madreRaza" to safeMadreRaza.takeIf { it.isNotEmpty() },
                    "madrePureza" to safeMadrePureza.takeIf { it.isNotEmpty() },
                    "padreId" to safePadreId.takeIf { it.isNotEmpty() },
                    "padreNombre" to safePadreNombre.takeIf { it.isNotEmpty() },
                    "padreRaza" to safePadreRaza.takeIf { it.isNotEmpty() },
                    "nivelPureza" to safeNivelPureza.takeIf { it.isNotEmpty() },
                    "padrePureza" to safePadrePureza.takeIf { it.isNotEmpty() },
                    "notas" to animal.notas.trim().take(500).takeIf { it.isNotEmpty() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                awaitWriteOrQueueOffline(docRef.set(payload), OperationType.CREATE, docPath)
            } else {
                val updatePayload = mapOf(
                    "arete" to arete,
                    "nombre" to nombre,
                    "categoria" to category,
                    "clasificacionEngorde" to clasificacionEngorde,
                    "raza" to raza,
                    "sexo" to sex,
                    "fechaRegistro" to fechaRegistro,
                    "fechaNacimiento" to animal.fechaNacimiento.trim().take(20),
                    "lote" to "",
                    "estadoSalud" to health,
                    "estadoReproductivo" to repro,
                    "pesoActualKg" to animal.pesoActualKg,
                    "fechaUltimoPeso" to animal.fechaUltimoPeso.trim().take(20),
                    "fechaProbableParto" to animal.fechaProbableParto.trim().take(20),
                    "numeroPartos" to numeroPartos,
                    "promedioLecheKgDia" to promedioLecheKgDia,
                    "madreId" to safeMadreId,
                    "madreNombre" to safeMadreNombre,
                    "madreRaza" to safeMadreRaza,
                    "madrePureza" to safeMadrePureza,
                    "padreId" to safePadreId,
                    "padreNombre" to safePadreNombre,
                    "padreRaza" to safePadreRaza,
                    "nivelPureza" to safeNivelPureza,
                    "padrePureza" to safePadrePureza,
                    "notas" to animal.notas.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                awaitWriteOrQueueOffline(docRef.update(updatePayload), OperationType.UPDATE, docPath)
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteAnimal(animalId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/animals/$animalId"
        return try {
            val uid = requireUserId()
            require(animalId.isNotBlank()) { "ID inválido." }
            val docRef = db.collection("users").document(uid).collection("animals").document(animalId)
            docPath = docRef.path
            awaitWriteOrQueueOffline(docRef.delete(), OperationType.DELETE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- VACCINATIONS ---

    override suspend fun addVaccination(record: VaccinationRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/vaccinations"
        return try {
            val uid = requireUserId()
            val vacuna = record.vacuna.trim()
            val dosis = record.dosis.trim()
            val fecha = record.fechaAplicacion.trim()
            require(record.animalId.isNotBlank()) { "Selecciona un animal." }
            require(vacuna.length in 1..80) { "Nombre de vacuna requerido (máx. 80 caracteres)." }
            require(dosis.length in 1..40) { "Dosis requerida (máx. 40 caracteres)." }
            require(fecha.length in 1..20) { "Fecha de aplicación requerida." }

            val docRef = db.collection("users").document(uid).collection("vaccinations").document()
            docPath = docRef.path
            val payload = buildVaccinationPayload(uid, record)
            awaitWriteOrQueueOffline(docRef.set(payload), OperationType.CREATE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun addVaccinations(records: List<VaccinationRecord>): Result<Int> {
        if (records.isEmpty()) return Result.success(0)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/vaccinations"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("vaccinations")
            records.forEach { record ->
                require(record.animalId.isNotBlank()) { "Selecciona un animal." }
                require(record.vacuna.trim().length in 1..80) { "Nombre de vacuna requerido (máx. 80 caracteres)." }
                require(record.dosis.trim().length in 1..40) { "Dosis requerida (máx. 40 caracteres)." }
                require(record.fechaAplicacion.trim().length in 1..20) { "Fecha de aplicación requerida." }
            }
            for (chunk in records.chunked(400)) {
                val batch = db.batch()
                for (record in chunk) {
                    val docRef = colRef.document()
                    docPath = docRef.path
                    batch.set(docRef, buildVaccinationPayload(uid, record))
                }
                awaitWriteOrQueueOffline(batch.commit(), OperationType.CREATE, docPath)
            }
            Result.success(records.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateVaccination(record: VaccinationRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/vaccinations/${record.id}"
        return try {
            val uid = requireUserId()
            require(record.id.isNotBlank()) { "Registro de vacunación inválido." }
            val vacuna = record.vacuna.trim()
            val dosis = record.dosis.trim()
            val fecha = record.fechaAplicacion.trim()
            require(vacuna.length in 1..80) { "Nombre de vacuna requerido (máx. 80 caracteres)." }
            require(dosis.length in 1..40) { "Dosis requerida (máx. 40 caracteres)." }
            require(fecha.length in 1..20) { "Fecha de aplicación requerida." }

            val docRef = db.collection("users").document(uid).collection("vaccinations").document(record.id)
            docPath = docRef.path
            val updateMap = mapOf<String, Any>(
                "vacuna" to vacuna,
                "dosis" to dosis,
                "loteVacuna" to record.loteVacuna.trim().take(40),
                "fechaAplicacion" to fecha,
                "proximaDosis" to record.proximaDosis.trim().take(20),
                "veterinario" to record.veterinario.trim().take(60),
                "observaciones" to record.observaciones.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            awaitWriteOrQueueOffline(docRef.update(updateMap), OperationType.UPDATE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteVaccination(vaccinationId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/vaccinations/$vaccinationId"
        return try {
            val uid = requireUserId()
            require(vaccinationId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("vaccinations").document(vaccinationId)
            docPath = docRef.path
            awaitWriteOrQueueOffline(docRef.delete(), OperationType.DELETE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- SPRAY BATHS (Baños de aspersión) ---

    override suspend fun addSprayBath(record: SprayBathRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/spray_baths"
        return try {
            val uid = requireUserId()
            val componente = record.componente.trim()
            val dosis = record.dosis.trim()
            val fecha = record.fechaAplicacion.trim()
            require(record.animalId.isNotBlank()) { "Selecciona un animal." }
            require(componente.length in 1..80) { "Componente requerido (máx. 80 caracteres)." }
            require(dosis.length in 1..40) { "Dosis requerida (máx. 40 caracteres)." }
            require(fecha.length in 1..20) { "Fecha requerida." }

            val docRef = db.collection("users").document(uid).collection("spray_baths").document()
            docPath = docRef.path
            val payload = buildSprayBathPayload(uid, record)
            awaitWriteOrQueueOffline(docRef.set(payload), OperationType.CREATE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun addSprayBaths(records: List<SprayBathRecord>): Result<Int> {
        if (records.isEmpty()) return Result.success(0)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/spray_baths"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("spray_baths")
            records.forEach { record ->
                require(record.animalId.isNotBlank()) { "Selecciona un animal." }
                require(record.componente.trim().length in 1..80) { "Componente requerido (máx. 80 caracteres)." }
                require(record.dosis.trim().length in 1..40) { "Dosis requerida (máx. 40 caracteres)." }
                require(record.fechaAplicacion.trim().length in 1..20) { "Fecha requerida." }
            }
            for (chunk in records.chunked(400)) {
                val batch = db.batch()
                for (record in chunk) {
                    val docRef = colRef.document()
                    docPath = docRef.path
                    batch.set(docRef, buildSprayBathPayload(uid, record))
                }
                awaitWriteOrQueueOffline(batch.commit(), OperationType.CREATE, docPath)
            }
            Result.success(records.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateSprayBath(record: SprayBathRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/spray_baths/${record.id}"
        return try {
            val uid = requireUserId()
            require(record.id.isNotBlank()) { "Registro de baño inválido." }
            val componente = record.componente.trim()
            val dosis = record.dosis.trim()
            val fecha = record.fechaAplicacion.trim()
            require(componente.length in 1..80) { "Componente requerido (máx. 80 caracteres)." }
            require(dosis.length in 1..40) { "Dosis requerida (máx. 40 caracteres)." }
            require(fecha.length in 1..20) { "Fecha requerida." }

            val docRef = db.collection("users").document(uid).collection("spray_baths").document(record.id)
            docPath = docRef.path
            val updateMap = mapOf<String, Any>(
                "componente" to componente,
                "dosis" to dosis,
                "fechaAplicacion" to fecha,
                "observaciones" to record.observaciones.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            awaitWriteOrQueueOffline(docRef.update(updateMap), OperationType.UPDATE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteSprayBath(sprayBathId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/spray_baths/$sprayBathId"
        return try {
            val uid = requireUserId()
            require(sprayBathId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("spray_baths").document(sprayBathId)
            docPath = docRef.path
            awaitWriteOrQueueOffline(docRef.delete(), OperationType.DELETE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- WEIGHT CONTROL ---

    override suspend fun addWeightRecord(record: WeightRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/weights"
        return try {
            val uid = requireUserId()
            val fecha = record.fechaPesaje.trim()
            require(record.animalId.isNotBlank()) { "Selecciona un animal." }
            require(record.pesoKg in 1.0..2500.0) { "El peso debe estar entre 1 y 2500 kg." }
            require(fecha.length in 1..20) { "Fecha de pesaje requerida." }

            val weightRef = db.collection("users").document(uid).collection("weights").document()
            val animalRef = db.collection("users").document(uid).collection("animals").document(record.animalId)
            docPath = weightRef.path

            val weightPayload = buildWeightPayload(uid, record)
            val batch = db.batch()
            batch.set(weightRef, weightPayload)
            batch.update(
                animalRef,
                mapOf(
                    "pesoActualKg" to record.pesoKg,
                    "fechaUltimoPeso" to fecha.take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            awaitWriteOrQueueOffline(batch.commit(), OperationType.WRITE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun addWeightRecords(records: List<WeightRecord>): Result<Int> {
        if (records.isEmpty()) return Result.success(0)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/weights"
        return try {
            val uid = requireUserId()
            val weightsCol = db.collection("users").document(uid).collection("weights")
            val animalsCol = db.collection("users").document(uid).collection("animals")
            records.forEach { record ->
                require(record.animalId.isNotBlank()) { "Selecciona un animal." }
                require(record.pesoKg in 1.0..2500.0) { "El peso debe estar entre 1 y 2500 kg." }
                require(record.fechaPesaje.trim().length in 1..20) { "Fecha de pesaje requerida." }
            }
            for (chunk in records.chunked(200)) {
                val batch = db.batch()
                for (record in chunk) {
                    val weightRef = weightsCol.document()
                    val animalRef = animalsCol.document(record.animalId)
                    docPath = weightRef.path
                    batch.set(weightRef, buildWeightPayload(uid, record))
                    batch.update(
                        animalRef,
                        mapOf(
                            "pesoActualKg" to record.pesoKg,
                            "fechaUltimoPeso" to record.fechaPesaje.trim().take(20),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                awaitWriteOrQueueOffline(batch.commit(), OperationType.WRITE, docPath)
            }
            Result.success(records.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateWeightRecord(record: WeightRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/weights/${record.id}"
        return try {
            val uid = requireUserId()
            require(record.id.isNotBlank()) { "Registro de pesaje inválido." }
            val fecha = record.fechaPesaje.trim()
            require(record.pesoKg in 1.0..2500.0) { "El peso debe estar entre 1 y 2500 kg." }
            require(fecha.length in 1..20) { "Fecha de pesaje requerida." }

            val weightsCol = db.collection("users").document(uid).collection("weights")
            val weightRef = weightsCol.document(record.id)
            val animalRef = db.collection("users").document(uid).collection("animals").document(record.animalId)
            docPath = weightRef.path

            val updateMap = mapOf<String, Any>(
                "pesoKg" to record.pesoKg,
                "fechaPesaje" to fecha.take(20),
                "condicionCorporal" to record.condicionCorporal.coerceIn(1L, 5L),
                "notas" to record.notas.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val otherWeights = runCatching {
                weightsCol.whereEqualTo("animalId", record.animalId)
                    .get(Source.CACHE).await()
                    .documents
                    .filter { it.id != record.id }
                    .mapNotNull { doc ->
                        val f = doc.getString("fechaPesaje").orEmpty()
                        val w = doc.getDouble("pesoKg") ?: return@mapNotNull null
                        f to w
                    }
            }.getOrNull().orEmpty()

            val best = (otherWeights + (fecha.take(20) to record.pesoKg))
                .maxByOrNull { it.first }

            val batch = db.batch()
            batch.update(weightRef, updateMap)
            if (best != null && record.animalId.isNotBlank()) {
                batch.update(
                    animalRef,
                    mapOf(
                        "pesoActualKg" to best.second,
                        "fechaUltimoPeso" to best.first,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            awaitWriteOrQueueOffline(batch.commit(), OperationType.UPDATE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteWeightRecord(weightId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/weights/$weightId"
        return try {
            val uid = requireUserId()
            require(weightId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("weights").document(weightId)
            docPath = docRef.path
            awaitWriteOrQueueOffline(docRef.delete(), OperationType.DELETE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- INSEMINATIONS ---

    override suspend fun addInsemination(record: InseminationRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inseminations"
        return try {
            val uid = requireUserId()
            val toro = record.toroRaza.trim()
            val fecha = record.fechaInseminacion.trim()
            require(record.vacaId.isNotBlank()) { "Selecciona una vaca o novilla." }
            require(toro.length in 1..80) { "Indica el toro o raza del semen." }
            require(fecha.length in 1..20) { "Fecha de inseminación requerida." }

            val insemRef = db.collection("users").document(uid).collection("inseminations").document()
            val animalRef = db.collection("users").document(uid).collection("animals").document(record.vacaId)
            docPath = insemRef.path

            val resultStatus = InseminationResult.fromRaw(record.resultado).name
            val payload = buildInseminationPayload(uid, record)

            val batch = db.batch()
            batch.set(insemRef, payload)
            val newReproStatus = when (resultStatus) {
                InseminationResult.POSITIVA.name -> ReproductiveStatus.PRENADA.name
                InseminationResult.NEGATIVA.name -> ReproductiveStatus.VACIA.name
                else -> ReproductiveStatus.INSEMINADA.name
            }
            batch.update(
                animalRef,
                mapOf(
                    "estadoReproductivo" to newReproStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            awaitWriteOrQueueOffline(batch.commit(), OperationType.WRITE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun addInseminations(records: List<InseminationRecord>): Result<Int> {
        if (records.isEmpty()) return Result.success(0)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inseminations"
        return try {
            val uid = requireUserId()
            val insemCol = db.collection("users").document(uid).collection("inseminations")
            val animalsCol = db.collection("users").document(uid).collection("animals")
            records.forEach { record ->
                require(record.vacaId.isNotBlank()) { "Selecciona una vaca o novilla." }
                require(record.toroRaza.trim().length in 1..80) { "Indica el toro o raza del semen." }
                require(record.fechaInseminacion.trim().length in 1..20) { "Fecha de inseminación requerida." }
            }
            for (chunk in records.chunked(200)) {
                val batch = db.batch()
                for (record in chunk) {
                    val insemRef = insemCol.document()
                    val animalRef = animalsCol.document(record.vacaId)
                    docPath = insemRef.path
                    val resultStatus = InseminationResult.fromRaw(record.resultado).name
                    batch.set(insemRef, buildInseminationPayload(uid, record))
                    val newReproStatus = when (resultStatus) {
                        InseminationResult.POSITIVA.name -> ReproductiveStatus.PRENADA.name
                        InseminationResult.NEGATIVA.name -> ReproductiveStatus.VACIA.name
                        else -> ReproductiveStatus.INSEMINADA.name
                    }
                    batch.update(
                        animalRef,
                        mapOf(
                            "estadoReproductivo" to newReproStatus,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                awaitWriteOrQueueOffline(batch.commit(), OperationType.WRITE, docPath)
            }
            Result.success(records.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateInsemination(record: InseminationRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inseminations/${record.id}"
        return try {
            val uid = requireUserId()
            require(record.id.isNotBlank()) { "Registro de servicio inválido." }
            val toro = record.toroRaza.trim()
            val fecha = record.fechaInseminacion.trim()
            require(toro.length in 1..80) { "Indica el toro o raza del semen." }
            require(fecha.length in 1..20) { "Fecha de inseminación requerida." }

            val insemRef = db.collection("users").document(uid).collection("inseminations").document(record.id)
            val animalRef = db.collection("users").document(uid).collection("animals").document(record.vacaId)
            docPath = insemRef.path

            val resultStatus = InseminationResult.fromRaw(record.resultado).name
            val updateMap = mapOf<String, Any>(
                "fechaInseminacion" to fecha.take(20),
                "tipoServicio" to ServiceType.fromRaw(record.tipoServicio).name,
                "toroRaza" to toro.take(80),
                "toroPureza" to record.toroPureza.trim().take(50),
                "codigoPajilla" to record.codigoPajilla.trim().take(40),
                "inseminador" to record.inseminador.trim().take(60),
                "fechaChequeoPrenez" to record.fechaChequeoPrenez.trim().take(20),
                "resultado" to resultStatus,
                "notas" to record.notas.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val newReproStatus = when (resultStatus) {
                InseminationResult.POSITIVA.name -> ReproductiveStatus.PRENADA.name
                InseminationResult.NEGATIVA.name -> ReproductiveStatus.VACIA.name
                else -> ReproductiveStatus.INSEMINADA.name
            }
            val batch = db.batch()
            batch.update(insemRef, updateMap)
            if (record.vacaId.isNotBlank()) {
                batch.update(
                    animalRef,
                    mapOf(
                        "estadoReproductivo" to newReproStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            awaitWriteOrQueueOffline(batch.commit(), OperationType.UPDATE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun confirmInseminationOutcome(
        record: InseminationRecord,
        newResult: InseminationResult,
        fechaConfirmacion: String,
        fechaProbableParto: String,
        mesesGestacion: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inseminations/${record.id}"
        return try {
            val uid = requireUserId()
            require(record.id.isNotBlank())
            val insemRef = db.collection("users").document(uid).collection("inseminations").document(record.id)
            val animalRef = db.collection("users").document(uid).collection("animals").document(record.vacaId)
            docPath = insemRef.path

            val batch = db.batch()
            batch.update(
                insemRef,
                mapOf(
                    "resultado" to newResult.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (newResult == InseminationResult.POSITIVA) {
                val autoCalc = calculateGestationFromDates(record.fechaInseminacion)
                val resolvedMonths = (autoCalc?.months ?: mesesGestacion).coerceIn(1L, 10L)
                val resolvedExpected = fechaProbableParto.trim().ifBlank { autoCalc?.probableCalvingDateIso.orEmpty() }.take(20)
                val pregRef = db.collection("users").document(uid).collection("pregnancies").document()
                val pregStatus = if (resolvedMonths >= 8L) {
                    PregnancyStatus.PROXIMA_PARTO.name
                } else {
                    PregnancyStatus.ACTIVA.name
                }
                val pregPayload = mapOf(
                    "userId" to uid,
                    "vacaId" to record.vacaId,
                    "vacaArete" to record.vacaArete,
                    "vacaNombre" to record.vacaNombre,
                    "inseminationId" to record.id,
                    "tipoServicio" to ServiceType.fromRaw(record.tipoServicio).name,
                    "fechaInseminacion" to record.fechaInseminacion.trim().take(20).takeIf { it.isNotEmpty() },
                    "fechaConfirmacion" to fechaConfirmacion.trim().take(20),
                    "fechaProbableParto" to resolvedExpected,
                    "toroPadre" to record.toroRaza.trim().take(80).takeIf { it.isNotEmpty() },
                    "toroPureza" to record.toroPureza.trim().take(50).takeIf { it.isNotEmpty() },
                    "mesesGestacion" to resolvedMonths,
                    "estado" to pregStatus,
                    "notas" to "Confirmada desde servicio (${record.fechaInseminacion})",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(pregRef, pregPayload)
                batch.update(
                    animalRef,
                    mapOf(
                        "estadoReproductivo" to ReproductiveStatus.PRENADA.name,
                        "fechaProbableParto" to resolvedExpected,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else if (newResult == InseminationResult.NEGATIVA) {
                batch.update(
                    animalRef,
                    mapOf(
                        "estadoReproductivo" to ReproductiveStatus.VACIA.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            awaitWriteOrQueueOffline(batch.commit(), OperationType.WRITE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteInsemination(inseminationId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inseminations/$inseminationId"
        return try {
            val uid = requireUserId()
            require(inseminationId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("inseminations").document(inseminationId)
            docPath = docRef.path
            awaitWriteOrQueueOffline(docRef.delete(), OperationType.DELETE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- PREGNANCIES (Vacas en Preñez) ---

    override suspend fun addPregnancy(record: PregnancyRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/pregnancies"
        return try {
            val uid = requireUserId()
            val fechaConf = record.fechaConfirmacion.trim()
            val fechaParto = record.fechaProbableParto.trim()
            require(record.vacaId.isNotBlank()) { "Selecciona una vaca." }
            require(fechaConf.length in 1..20) { "Fecha de confirmación requerida." }
            require(fechaParto.length in 1..20) { "Fecha probable de parto requerida." }

            val pregRef = db.collection("users").document(uid).collection("pregnancies").document()
            val animalRef = db.collection("users").document(uid).collection("animals").document(record.vacaId)
            docPath = pregRef.path

            val payload = buildPregnancyPayload(uid, record)
            val batch = db.batch()
            batch.set(pregRef, payload)
            batch.update(
                animalRef,
                mapOf(
                    "estadoReproductivo" to ReproductiveStatus.PRENADA.name,
                    "fechaProbableParto" to fechaParto.take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            awaitWriteOrQueueOffline(batch.commit(), OperationType.WRITE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updatePregnancy(
        pregnancy: PregnancyRecord,
        newMonths: Long,
        newStatus: PregnancyStatus,
        newExpectedDate: String,
        newNotes: String,
        newServiceDate: String,
        newConfirmationDate: String,
        newBull: String,
        newBullPurity: String,
        newServiceType: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/pregnancies/${pregnancy.id}"
        return try {
            val uid = requireUserId()
            require(pregnancy.id.isNotBlank())
            val pregRef = db.collection("users").document(uid).collection("pregnancies").document(pregnancy.id)
            val animalRef = db.collection("users").document(uid).collection("animals").document(pregnancy.vacaId)
            docPath = pregRef.path

            val safeServiceDate = newServiceDate.trim().take(20)
            val safeConfDate = newConfirmationDate.trim().take(20)
            val safeServiceType = newServiceType.trim().takeIf {
                it == ServiceType.ARTIFICIAL.name || it == ServiceType.MONTA_NATURAL.name
            }.orEmpty()
            val autoCalc = calculateGestationFromDates(safeServiceDate)
            val resolvedMonths = (autoCalc?.months ?: newMonths).coerceIn(1L, 10L)

            val updateMap = mutableMapOf<String, Any>(
                "mesesGestacion" to resolvedMonths,
                "estado" to newStatus.name,
                "tipoServicio" to safeServiceType,
                "toroPadre" to newBull.trim().take(80),
                "toroPureza" to newBullPurity.trim().take(50),
                "fechaInseminacion" to safeServiceDate,
                "fechaProbableParto" to newExpectedDate.trim().take(20),
                "notas" to newNotes.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (safeConfDate.isNotEmpty()) {
                updateMap["fechaConfirmacion"] = safeConfDate
            }
            val batch = db.batch()
            batch.update(pregRef, updateMap)
            val cowRepro = when (newStatus) {
                PregnancyStatus.ACTIVA, PregnancyStatus.PROXIMA_PARTO -> ReproductiveStatus.PRENADA.name
                PregnancyStatus.FINALIZADA, PregnancyStatus.PERDIDA -> ReproductiveStatus.VACIA.name
            }
            val cowPartoDate = if (newStatus == PregnancyStatus.FINALIZADA || newStatus == PregnancyStatus.PERDIDA) {
                ""
            } else {
                newExpectedDate.trim().take(20)
            }
            batch.update(
                animalRef,
                mapOf(
                    "estadoReproductivo" to cowRepro,
                    "fechaProbableParto" to cowPartoDate,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            awaitWriteOrQueueOffline(batch.commit(), OperationType.WRITE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deletePregnancy(pregnancyId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/pregnancies/$pregnancyId"
        return try {
            val uid = requireUserId()
            require(pregnancyId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("pregnancies").document(pregnancyId)
            docPath = docRef.path
            awaitWriteOrQueueOffline(docRef.delete(), OperationType.DELETE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- CALVINGS (Vacas en Parto) ---

    override suspend fun addCalving(record: CalvingRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/calvings"
        return try {
            val uid = requireUserId()
            val fecha = record.fechaParto.trim()
            require(record.vacaId.isNotBlank()) { "Selecciona una vaca." }
            require(fecha.length in 1..20) { "Fecha de parto requerida." }

            val status = CalvingStatus.fromRaw(record.estadoParto)
            val calvingRef = db.collection("users").document(uid).collection("calvings").document()
            val animalRef = db.collection("users").document(uid).collection("animals").document(record.vacaId)
            docPath = calvingRef.path

            val payload = buildCalvingPayload(uid, record)

            var finalizePregnancyRefPath: String? = null
            if (record.pregnancyId.isNotBlank() && status != CalvingStatus.EN_PROCESO) {
                val pregSnap = runCatching {
                    db.collection("users").document(uid)
                        .collection("pregnancies").document(record.pregnancyId)
                        .get(Source.CACHE).await()
                }.getOrNull()
                val pregEstado = pregSnap?.getString("estado")
                if (pregSnap != null && pregSnap.exists() &&
                    (pregEstado == PregnancyStatus.ACTIVA.name || pregEstado == PregnancyStatus.PROXIMA_PARTO.name)
                ) {
                    finalizePregnancyRefPath = record.pregnancyId
                }
            }

            val batch = db.batch()
            batch.set(calvingRef, payload)
            val newRepro = if (status == CalvingStatus.EN_PROCESO) {
                ReproductiveStatus.EN_PARTO.name
            } else {
                ReproductiveStatus.VACIA.name
            }
            batch.update(
                animalRef,
                mapOf(
                    "estadoReproductivo" to newRepro,
                    "fechaProbableParto" to if (status == CalvingStatus.EN_PROCESO) fecha.take(20) else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (finalizePregnancyRefPath != null) {
                val pregRef = db.collection("users").document(uid).collection("pregnancies").document(finalizePregnancyRefPath)
                batch.update(
                    pregRef,
                    mapOf(
                        "estado" to PregnancyStatus.FINALIZADA.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            awaitWriteOrQueueOffline(batch.commit(), OperationType.WRITE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun completeCalving(
        calving: CalvingRecord,
        newStatus: CalvingStatus,
        tipoParto: CalvingType,
        criasVivas: Long,
        sexoCria: CalfSex,
        pesoCriaKg: Double,
        observaciones: String,
        newDate: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/calvings/${calving.id}"
        return try {
            val uid = requireUserId()
            require(calving.id.isNotBlank())
            val safeDate = newDate.trim().ifBlank { calving.fechaParto.trim() }.take(20)
            require(safeDate.isNotEmpty()) { "Fecha de parto requerida." }
            val calvingRef = db.collection("users").document(uid).collection("calvings").document(calving.id)
            val animalRef = db.collection("users").document(uid).collection("animals").document(calving.vacaId)
            docPath = calvingRef.path

            val wasInProcess = calving.estadoParto == CalvingStatus.EN_PROCESO.name
            var finalizePregId: String? = null
            if (calving.pregnancyId.isNotBlank() && newStatus != CalvingStatus.EN_PROCESO) {
                val pregSnap = runCatching {
                    db.collection("users").document(uid)
                        .collection("pregnancies").document(calving.pregnancyId)
                        .get(Source.CACHE).await()
                }.getOrNull()
                val pregEstado = pregSnap?.getString("estado")
                if (pregSnap != null && pregSnap.exists() &&
                    (pregEstado == PregnancyStatus.ACTIVA.name || pregEstado == PregnancyStatus.PROXIMA_PARTO.name)
                ) {
                    finalizePregId = calving.pregnancyId
                }
            }

            val batch = db.batch()
            val updateMap = mutableMapOf<String, Any>(
                "fechaParto" to safeDate,
                "estadoParto" to newStatus.name,
                "tipoParto" to tipoParto.name,
                "criasVivas" to criasVivas.coerceIn(0L, 4L),
                "sexoCria" to sexoCria.name,
                "pesoCriaKg" to pesoCriaKg.coerceIn(0.0, 120.0),
                "observaciones" to observaciones.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.update(calvingRef, updateMap)
            if (newStatus == CalvingStatus.EN_PROCESO) {
                batch.update(
                    animalRef,
                    mapOf(
                        "estadoReproductivo" to ReproductiveStatus.EN_PARTO.name,
                        "fechaProbableParto" to safeDate,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else if (wasInProcess) {
                batch.update(
                    animalRef,
                    mapOf(
                        "estadoReproductivo" to ReproductiveStatus.VACIA.name,
                        "fechaProbableParto" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (finalizePregId != null) {
                val pregRef = db.collection("users").document(uid).collection("pregnancies").document(finalizePregId)
                batch.update(
                    pregRef,
                    mapOf(
                        "estado" to PregnancyStatus.FINALIZADA.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            awaitWriteOrQueueOffline(batch.commit(), OperationType.WRITE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteCalving(calvingId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/calvings/$calvingId"
        return try {
            val uid = requireUserId()
            require(calvingId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("calvings").document(calvingId)
            docPath = docRef.path
            awaitWriteOrQueueOffline(docRef.delete(), OperationType.DELETE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- LOTS (Distribución por Lotes) ---

    override suspend fun saveLot(lot: LotRecord): Result<String> {
        val isNew = lot.id.isBlank()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/lots"
        return try {
            val uid = requireUserId()
            val nombre = lot.nombre.trim().take(60)
            val ubicacion = lot.ubicacion.trim().take(80)
            val fecha = lot.fecha.trim().take(20)
            val animalIds = lot.animalIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(500)
            val notas = lot.notas.trim().take(400)
            require(nombre.isNotEmpty()) { "Ingresa el nombre del lote." }
            require(ubicacion.isNotEmpty()) { "Ingresa la ubicación del lote." }
            require(fecha.isNotEmpty()) { "Selecciona la fecha del lote." }

            val colRef = db.collection("users").document(uid).collection("lots")
            val docRef = if (isNew) colRef.document() else colRef.document(lot.id)
            docPath = docRef.path

            if (isNew) {
                val payload = buildLotPayload(uid, lot.copy(nombre = nombre, ubicacion = ubicacion, fecha = fecha, animalIds = animalIds, notas = notas))
                awaitWriteOrQueueOffline(docRef.set(payload), OperationType.CREATE, docPath)
            } else {
                val updatePayload = mapOf(
                    "nombre" to nombre,
                    "ubicacion" to ubicacion,
                    "fecha" to fecha,
                    "animalIds" to animalIds,
                    "notas" to notas,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                awaitWriteOrQueueOffline(docRef.update(updatePayload), OperationType.UPDATE, docPath)
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteLot(lotId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/lots/$lotId"
        return try {
            val uid = requireUserId()
            require(lotId.isNotBlank()) { "ID inválido." }
            val docRef = db.collection("users").document(uid).collection("lots").document(lotId)
            docPath = docRef.path
            awaitWriteOrQueueOffline(docRef.delete(), OperationType.DELETE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- LOCAL-TO-CLOUD MIGRATION & DRIVE RESTORE ---

    override suspend fun importBackupRecords(
        animals: List<Animal>,
        vaccinations: List<VaccinationRecord>,
        weights: List<WeightRecord>,
        inseminations: List<InseminationRecord>,
        pregnancies: List<PregnancyRecord>,
        calvings: List<CalvingRecord>,
        sprayBaths: List<SprayBathRecord>,
        lots: List<LotRecord>
    ): Result<Int> {
        val total = animals.size + vaccinations.size + sprayBaths.size + weights.size +
            inseminations.size + pregnancies.size + calvings.size + lots.size
        if (total == 0) return Result.success(0)
        return importLocalRecords(
            animals = animals,
            vaccinations = vaccinations,
            weights = weights,
            inseminations = inseminations,
            pregnancies = pregnancies,
            calvings = calvings,
            sprayBaths = sprayBaths,
            lots = lots
        ).map { total }
    }

    suspend fun importLocalRecords(
        animals: List<Animal>,
        vaccinations: List<VaccinationRecord>,
        weights: List<WeightRecord>,
        inseminations: List<InseminationRecord>,
        pregnancies: List<PregnancyRecord>,
        calvings: List<CalvingRecord>,
        sprayBaths: List<SprayBathRecord> = emptyList(),
        lots: List<LotRecord> = emptyList()
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/animals"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)

            // Step 1: Upload animals first so exists() in firestore.rules passes for dependent records
            for (animal in animals) {
                val docRef = userDoc.collection("animals").document(animal.id)
                docPath = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "arete" to animal.arete.trim().take(30),
                    "nombre" to animal.nombre.trim().take(60),
                    "categoria" to AnimalCategory.fromRaw(animal.categoria).name,
                    "clasificacionEngorde" to if (AnimalCategory.fromRaw(animal.categoria) == AnimalCategory.ENGORDE) {
                        EngordeClassification.fromRaw(animal.clasificacionEngorde).name
                    } else null,
                    "raza" to animal.raza.trim().take(50),
                    "sexo" to AnimalSex.fromRaw(animal.sexo).name,
                    "fechaRegistro" to animal.fechaRegistro.trim().take(20).takeIf { it.isNotEmpty() },
                    "fechaNacimiento" to animal.fechaNacimiento.trim().take(20).takeIf { it.isNotEmpty() },
                    "estadoSalud" to HealthStatus.SANO.name,
                    "estadoReproductivo" to ReproductiveStatus.fromRaw(animal.estadoReproductivo).name,
                    "pesoActualKg" to animal.pesoActualKg.coerceIn(0.0, 2500.0),
                    "fechaUltimoPeso" to animal.fechaUltimoPeso.trim().take(20).takeIf { it.isNotEmpty() },
                    "fechaProbableParto" to animal.fechaProbableParto.trim().take(20).takeIf { it.isNotEmpty() },
                    "numeroPartos" to if (AnimalCategory.fromRaw(animal.categoria) == AnimalCategory.VACA &&
                        AnimalSex.fromRaw(animal.sexo) == AnimalSex.HEMBRA
                    ) animal.numeroPartos.coerceIn(0L, 50L) else 0L,
                    "promedioLecheKgDia" to if (AnimalCategory.fromRaw(animal.categoria) == AnimalCategory.VACA &&
                        AnimalSex.fromRaw(animal.sexo) == AnimalSex.HEMBRA
                    ) animal.promedioLecheKgDia.coerceIn(0.0, 150.0) else 0.0,
                    "madreId" to animal.madreId.trim().take(128).takeIf { it.isNotEmpty() && it != animal.id },
                    "madreNombre" to animal.madreNombre.trim().take(80).takeIf { it.isNotEmpty() },
                    "madreRaza" to animal.madreRaza.trim().take(50).takeIf { it.isNotEmpty() },
                    "madrePureza" to animal.madrePureza.trim().take(50).takeIf { it.isNotEmpty() },
                    "padreId" to animal.padreId.trim().take(128).takeIf { it.isNotEmpty() && it != animal.id },
                    "padreNombre" to animal.padreNombre.trim().take(80).takeIf { it.isNotEmpty() },
                    "padreRaza" to animal.padreRaza.trim().take(50).takeIf { it.isNotEmpty() },
                    "nivelPureza" to animal.nivelPureza.trim().take(50).takeIf { it.isNotEmpty() },
                    "padrePureza" to animal.padrePureza.trim().take(50).takeIf { it.isNotEmpty() },
                    "notas" to animal.notas.trim().take(500).takeIf { it.isNotEmpty() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }

            // Step 2: Dependent records
            for (v in vaccinations) {
                val docRef = userDoc.collection("vaccinations").document(v.id)
                docPath = docRef.path
                docRef.set(buildVaccinationPayload(uid, v)).await()
            }
            for (s in sprayBaths) {
                val docRef = userDoc.collection("spray_baths").document(s.id)
                docPath = docRef.path
                docRef.set(buildSprayBathPayload(uid, s)).await()
            }
            for (w in weights) {
                val docRef = userDoc.collection("weights").document(w.id)
                docPath = docRef.path
                docRef.set(buildWeightPayload(uid, w)).await()
            }
            for (ins in inseminations) {
                val docRef = userDoc.collection("inseminations").document(ins.id)
                docPath = docRef.path
                docRef.set(buildInseminationPayload(uid, ins)).await()
            }
            for (preg in pregnancies) {
                val docRef = userDoc.collection("pregnancies").document(preg.id)
                docPath = docRef.path
                docRef.set(buildPregnancyPayload(uid, preg)).await()
            }
            for (calv in calvings) {
                val docRef = userDoc.collection("calvings").document(calv.id)
                docPath = docRef.path
                docRef.set(buildCalvingPayload(uid, calv)).await()
            }
            for (lot in lots) {
                val docRef = userDoc.collection("lots").document(lot.id)
                docPath = docRef.path
                docRef.set(buildLotPayload(uid, lot)).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun buildVaccinationPayload(uid: String, record: VaccinationRecord): Map<String, Any?> = mapOf(
        "userId" to uid,
        "animalId" to record.animalId,
        "animalArete" to record.animalArete.trim().take(30),
        "animalNombre" to record.animalNombre.trim().take(60),
        "vacuna" to record.vacuna.trim().take(80),
        "dosis" to record.dosis.trim().take(40),
        "loteVacuna" to record.loteVacuna.trim().take(40).takeIf { it.isNotEmpty() },
        "fechaAplicacion" to record.fechaAplicacion.trim().take(20),
        "proximaDosis" to record.proximaDosis.trim().take(20).takeIf { it.isNotEmpty() },
        "veterinario" to record.veterinario.trim().take(60).takeIf { it.isNotEmpty() },
        "observaciones" to record.observaciones.trim().take(300).takeIf { it.isNotEmpty() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }

    private fun buildSprayBathPayload(uid: String, record: SprayBathRecord): Map<String, Any?> = mapOf(
        "userId" to uid,
        "animalId" to record.animalId,
        "animalArete" to record.animalArete.trim().take(30),
        "animalNombre" to record.animalNombre.trim().take(60),
        "componente" to record.componente.trim().take(80),
        "dosis" to record.dosis.trim().take(40),
        "fechaAplicacion" to record.fechaAplicacion.trim().take(20),
        "observaciones" to record.observaciones.trim().take(300).takeIf { it.isNotEmpty() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }

    private fun buildWeightPayload(uid: String, record: WeightRecord): Map<String, Any?> = mapOf(
        "userId" to uid,
        "animalId" to record.animalId,
        "animalArete" to record.animalArete.trim().take(30),
        "animalNombre" to record.animalNombre.trim().take(60),
        "pesoKg" to record.pesoKg.coerceIn(1.0, 2500.0),
        "fechaPesaje" to record.fechaPesaje.trim().take(20),
        "condicionCorporal" to record.condicionCorporal.coerceIn(1L, 5L),
        "notas" to record.notas.trim().take(300).takeIf { it.isNotEmpty() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }

    private fun buildInseminationPayload(uid: String, record: InseminationRecord): Map<String, Any?> = mapOf(
        "userId" to uid,
        "vacaId" to record.vacaId,
        "vacaArete" to record.vacaArete.trim().take(30),
        "vacaNombre" to record.vacaNombre.trim().take(60),
        "fechaInseminacion" to record.fechaInseminacion.trim().take(20),
        "tipoServicio" to ServiceType.fromRaw(record.tipoServicio).name,
        "toroRaza" to record.toroRaza.trim().take(80),
        "toroPureza" to record.toroPureza.trim().take(50).takeIf { it.isNotEmpty() },
        "codigoPajilla" to record.codigoPajilla.trim().take(40).takeIf { it.isNotEmpty() },
        "inseminador" to record.inseminador.trim().take(60).takeIf { it.isNotEmpty() },
        "fechaChequeoPrenez" to record.fechaChequeoPrenez.trim().take(20).takeIf { it.isNotEmpty() },
        "resultado" to InseminationResult.fromRaw(record.resultado).name,
        "notas" to record.notas.trim().take(300).takeIf { it.isNotEmpty() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }

    private fun buildPregnancyPayload(uid: String, record: PregnancyRecord): Map<String, Any?> {
        val autoCalc = calculateGestationFromDates(record.fechaInseminacion)
        val resolvedMonths = (autoCalc?.months ?: record.mesesGestacion).coerceIn(1L, 10L)
        return mapOf(
            "userId" to uid,
            "vacaId" to record.vacaId,
            "vacaArete" to record.vacaArete.trim().take(30),
            "vacaNombre" to record.vacaNombre.trim().take(60),
            "inseminationId" to record.inseminationId.trim().take(128).takeIf { it.isNotEmpty() },
            "tipoServicio" to record.tipoServicio.trim().take(40).ifBlank { ServiceType.ARTIFICIAL.name },
            "fechaInseminacion" to record.fechaInseminacion.trim().take(20).takeIf { it.isNotEmpty() },
            "fechaConfirmacion" to record.fechaConfirmacion.trim().take(20),
            "fechaProbableParto" to record.fechaProbableParto.trim().take(20),
            "toroPadre" to record.toroPadre.trim().take(80).takeIf { it.isNotEmpty() },
            "toroPureza" to record.toroPureza.trim().take(50).takeIf { it.isNotEmpty() },
            "mesesGestacion" to resolvedMonths,
            "estado" to PregnancyStatus.fromRaw(record.estado).name,
            "notas" to record.notas.trim().take(300).takeIf { it.isNotEmpty() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
    }

    private fun buildCalvingPayload(uid: String, record: CalvingRecord): Map<String, Any?> = mapOf(
        "userId" to uid,
        "vacaId" to record.vacaId,
        "vacaArete" to record.vacaArete.trim().take(30),
        "vacaNombre" to record.vacaNombre.trim().take(60),
        "pregnancyId" to record.pregnancyId.trim().take(128).takeIf { it.isNotEmpty() },
        "fechaParto" to record.fechaParto.trim().take(20),
        "estadoParto" to CalvingStatus.fromRaw(record.estadoParto).name,
        "tipoParto" to CalvingType.fromRaw(record.tipoParto).name,
        "criasVivas" to record.criasVivas.coerceIn(0L, 4L),
        "sexoCria" to CalfSex.fromRaw(record.sexoCria).name,
        "pesoCriaKg" to record.pesoCriaKg.takeIf { it in 0.1..120.0 },
        "observaciones" to record.observaciones.trim().take(400).takeIf { it.isNotEmpty() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }

    private fun buildLotPayload(uid: String, lot: LotRecord): Map<String, Any?> = mapOf(
        "userId" to uid,
        "nombre" to lot.nombre.trim().take(60),
        "ubicacion" to lot.ubicacion.trim().take(80),
        "fecha" to lot.fecha.trim().take(20),
        "animalIds" to lot.animalIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(500),
        "notas" to lot.notas.trim().take(400).takeIf { it.isNotEmpty() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }

    suspend fun deleteAllUserData(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            val subcollections = listOf(
                "vaccinations",
                "spray_baths",
                "weights",
                "inseminations",
                "pregnancies",
                "calvings",
                "lots",
                "animals"
            )
            for (name in subcollections) {
                docPath = "users/$uid/$name"
                val snapshot = userDoc.collection(name).get(Source.SERVER).await()
                val docs = snapshot.documents
                for (chunk in docs.chunked(400)) {
                    val batch = db.batch()
                    for (doc in chunk) {
                        batch.delete(doc.reference)
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private companion object {
        const val ONLINE_ACK_TIMEOUT_MS = 2500L
    }
}

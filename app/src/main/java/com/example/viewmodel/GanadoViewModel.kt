package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LivestockDataSource
import com.example.drive.GanadoDriveBackupPayload
import com.example.drive.toDomainLists
import com.example.model.Animal
import com.example.model.AnimalCategory
import com.example.model.CalvingRecord
import com.example.model.EngordeClassification
import com.example.model.INITIAL_ENGORDE_WEIGHT_NOTE
import com.example.model.todayIsoDateUtc
import com.example.model.CalvingStatus
import com.example.model.CalvingType
import com.example.model.CalfSex
import com.example.model.InseminationRecord
import com.example.model.InseminationResult
import com.example.model.LotRecord
import com.example.model.PregnancyRecord
import com.example.model.PregnancyStatus
import com.example.model.ReproductiveStatus
import com.example.model.SprayBathRecord
import com.example.model.VaccinationRecord
import com.example.model.WeightRecord
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class RecordDisplayMode(val label: String) {
    TARJETAS("Tarjetas"),
    LISTA("Lista");

    companion object {
        fun fromRaw(raw: String?): RecordDisplayMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TARJETAS
    }
}

data class HerdKpis(
    val totalAnimals: Int = 0,
    val cowsAndHeifers: Int = 0,
    val avgWeightKg: Double = 0.0,
    val pregnantCount: Int = 0,
    val calvingActiveCount: Int = 0,
    val pendingInseminations: Int = 0,
    val totalVaccinations: Int = 0
)

data class InseminationStats(
    val totalAttempts: Int = 0,
    val positiveCount: Int = 0,
    val failedCount: Int = 0,
    val pendingCount: Int = 0,
    val successRatePercent: Double = 0.0,
    val failureRatePercent: Double = 0.0
)

fun calculateInseminationStats(records: List<InseminationRecord>): InseminationStats {
    val positives = records.count { it.resultado == InseminationResult.POSITIVA.name }
    val failures = records.count { it.resultado == InseminationResult.NEGATIVA.name }
    val pending = records.count { it.resultado == InseminationResult.PENDIENTE.name }
    val resolved = positives + failures
    val successPct = if (resolved > 0) (positives * 100.0) / resolved else 0.0
    val failurePct = if (resolved > 0) (failures * 100.0) / resolved else 0.0
    return InseminationStats(
        totalAttempts = records.size,
        positiveCount = positives,
        failedCount = failures,
        pendingCount = pending,
        successRatePercent = successPct,
        failureRatePercent = failurePct
    )
}

class GanadoViewModel(
    private val dataSource: LivestockDataSource
) : ViewModel() {

    private fun <T> Flow<List<T>>.toUiStateFlow(tagLabel: String): StateFlow<UiState<List<T>>> =
        this.map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $tagLabel", rootError)
                emit(UiState.Error(rootError.message ?: "Error al cargar $tagLabel"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val animalsState: StateFlow<UiState<List<Animal>>> =
        dataSource.observeAnimals().toUiStateFlow("inventario")

    val vaccinationsState: StateFlow<UiState<List<VaccinationRecord>>> =
        dataSource.observeVaccinations().toUiStateFlow("vacunaciones")

    val sprayBathsState: StateFlow<UiState<List<SprayBathRecord>>> =
        dataSource.observeSprayBaths().toUiStateFlow("baños de aspersión")

    val weightsState: StateFlow<UiState<List<WeightRecord>>> =
        dataSource.observeWeights().toUiStateFlow("pesos")

    val inseminationsState: StateFlow<UiState<List<InseminationRecord>>> =
        dataSource.observeInseminations().toUiStateFlow("inseminaciones")

    val pregnanciesState: StateFlow<UiState<List<PregnancyRecord>>> =
        dataSource.observePregnancies().toUiStateFlow("preñez")

    val calvingsState: StateFlow<UiState<List<CalvingRecord>>> =
        dataSource.observeCalvings().toUiStateFlow("partos")

    val lotsState: StateFlow<UiState<List<LotRecord>>> =
        dataSource.observeLots().toUiStateFlow("lotes")

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<AnimalCategory?>(null)
    val selectedCategory: StateFlow<AnimalCategory?> = _selectedCategory.asStateFlow()

    private val _displayMode = MutableStateFlow(RecordDisplayMode.TARJETAS)
    val displayMode: StateFlow<RecordDisplayMode> = _displayMode.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    val kpis: StateFlow<HerdKpis> = combine(
        animalsState,
        vaccinationsState,
        inseminationsState,
        pregnanciesState,
        calvingsState
    ) { animalsUi, vaccUi, insemUi, pregUi, calvUi ->
        val animals = (animalsUi as? UiState.Success)?.data.orEmpty()
        val vaccs = (vaccUi as? UiState.Success)?.data.orEmpty()
        val insems = (insemUi as? UiState.Success)?.data.orEmpty()
        val pregs = (pregUi as? UiState.Success)?.data.orEmpty()
        val calvs = (calvUi as? UiState.Success)?.data.orEmpty()

        val weighted = animals.filter { it.pesoActualKg > 0.0 }
        val avgWeight = if (weighted.isNotEmpty()) weighted.map { it.pesoActualKg }.average() else 0.0

        val activePregnant = pregs.count {
            it.estado == PregnancyStatus.ACTIVA.name || it.estado == PregnancyStatus.PROXIMA_PARTO.name
        }
        val cowsInLabor = calvs.count { it.estadoParto == CalvingStatus.EN_PROCESO.name }
        val pendingInsem = insems.count { it.resultado == InseminationResult.PENDIENTE.name }

        HerdKpis(
            totalAnimals = animals.size,
            cowsAndHeifers = animals.count {
                it.categoria == AnimalCategory.VACA.name || it.categoria == AnimalCategory.NOVILLA.name
            },
            avgWeightKg = avgWeight,
            pregnantCount = maxOf(
                activePregnant,
                animals.count { it.estadoReproductivo == ReproductiveStatus.PRENADA.name }
            ),
            calvingActiveCount = maxOf(
                cowsInLabor,
                animals.count { it.estadoReproductivo == ReproductiveStatus.EN_PARTO.name }
            ),
            pendingInseminations = pendingInsem,
            totalVaccinations = vaccs.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = HerdKpis()
    )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setCategoryFilter(category: AnimalCategory?) {
        _selectedCategory.value = category
    }

    fun setDisplayMode(mode: RecordDisplayMode) {
        _displayMode.value = mode
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun showFeedback(message: String) {
        _feedbackMessage.value = message
    }

    fun saveAnimal(animal: Animal, onDone: () -> Unit = {}) {
        val isNew = animal.id.isBlank()
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.saveAnimal(animal)
            res.onSuccess { newId ->
                if (isNew &&
                    animal.categoria == AnimalCategory.ENGORDE.name &&
                    animal.pesoActualKg in 1.0..2500.0
                ) {
                    val fechaInicial = animal.fechaRegistro.trim().ifBlank { todayIsoDateUtc() }
                    dataSource.addWeightRecord(
                        WeightRecord(
                            animalId = newId,
                            animalArete = animal.arete,
                            animalNombre = animal.nombre,
                            pesoKg = animal.pesoActualKg,
                            fechaPesaje = fechaInicial,
                            condicionCorporal = 3L,
                            notas = INITIAL_ENGORDE_WEIGHT_NOTE
                        )
                    )
                }
                _isSaving.value = false
                _feedbackMessage.value = if (isNew) {
                    "Animal registrado en el inventario"
                } else {
                    "Datos del animal actualizados"
                }
                onDone()
            }.onFailure { err ->
                _isSaving.value = false
                _feedbackMessage.value = err.localizedMessage ?: "Error al guardar el animal"
            }
        }
    }

    fun updateEngordeClassification(
        animal: Animal,
        classification: EngordeClassification
    ) {
        if (EngordeClassification.fromRaw(animal.clasificacionEngorde) == classification &&
            animal.clasificacionEngorde == classification.name
        ) {
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.saveAnimal(animal.copy(clasificacionEngorde = classification.name))
            _isSaving.value = false
            res.onSuccess {
                _feedbackMessage.value = "Clasificación actualizada a ${classification.label}"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al actualizar clasificación"
            }
        }
    }

    fun deleteAnimal(animalId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.deleteAnimal(animalId)
            _isSaving.value = false
            res.onSuccess {
                _feedbackMessage.value = "Animal eliminado del inventario"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "No se pudo eliminar"
            }
        }
    }

    fun addVaccination(record: VaccinationRecord, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.addVaccination(record)
            _isSaving.value = false
            res.onSuccess {
                _feedbackMessage.value = "Vacunación registrada correctamente"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al registrar vacunación"
            }
        }
    }

    fun addVaccinations(records: List<VaccinationRecord>, onDone: () -> Unit = {}) {
        if (records.isEmpty()) return
        if (records.size == 1) {
            addVaccination(records.first(), onDone)
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.addVaccinations(records)
            _isSaving.value = false
            res.onSuccess { count ->
                _feedbackMessage.value = "Vacunación registrada para $count animales"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al registrar vacunaciones"
            }
        }
    }

    fun updateVaccination(record: VaccinationRecord, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.updateVaccination(record)
            _isSaving.value = false
            res.onSuccess {
                _feedbackMessage.value = "Vacunación actualizada"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al actualizar vacunación"
            }
        }
    }

    fun deleteVaccination(id: String) {
        viewModelScope.launch {
            dataSource.deleteVaccination(id)
                .onSuccess { _feedbackMessage.value = "Registro de vacunación eliminado" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Error al eliminar" }
        }
    }

    fun addSprayBath(record: SprayBathRecord, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.addSprayBath(record)
            _isSaving.value = false
            res.onSuccess {
                _feedbackMessage.value = "Baño de aspersión registrado"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al registrar baño de aspersión"
            }
        }
    }

    fun addSprayBaths(records: List<SprayBathRecord>, onDone: () -> Unit = {}) {
        if (records.isEmpty()) return
        if (records.size == 1) {
            addSprayBath(records.first(), onDone)
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.addSprayBaths(records)
            _isSaving.value = false
            res.onSuccess { count ->
                _feedbackMessage.value = "Baño de aspersión registrado para $count animales"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al registrar baños de aspersión"
            }
        }
    }

    fun updateSprayBath(record: SprayBathRecord, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.updateSprayBath(record)
            _isSaving.value = false
            res.onSuccess {
                _feedbackMessage.value = "Baño de aspersión actualizado"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al actualizar baño de aspersión"
            }
        }
    }

    fun deleteSprayBath(id: String) {
        viewModelScope.launch {
            dataSource.deleteSprayBath(id)
                .onSuccess { _feedbackMessage.value = "Baño de aspersión eliminado" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Error al eliminar" }
        }
    }

    fun addWeightRecord(record: WeightRecord, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.addWeightRecord(record)
            _isSaving.value = false
            res.onSuccess {
                _feedbackMessage.value = "Peso actualizado (${record.pesoKg} kg)"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al registrar peso"
            }
        }
    }

    fun addWeightRecords(records: List<WeightRecord>, onDone: () -> Unit = {}) {
        if (records.isEmpty()) return
        if (records.size == 1) {
            addWeightRecord(records.first(), onDone)
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.addWeightRecords(records)
            _isSaving.value = false
            res.onSuccess { count ->
                _feedbackMessage.value = "Pesajes registrados para $count animales"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al registrar pesajes"
            }
        }
    }

    fun addEngordeCheckup(
        animal: Animal,
        existingWeightsCount: Int,
        weightRecord: WeightRecord?,
        vaccinationRecord: VaccinationRecord?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            if (weightRecord != null && existingWeightsCount == 0 && animal.pesoActualKg in 1.0..2500.0) {
                val baseDate = animal.fechaRegistro.trim()
                    .ifBlank { animal.fechaUltimoPeso.trim() }
                    .ifBlank { weightRecord.fechaPesaje }
                dataSource.addWeightRecord(
                    WeightRecord(
                        animalId = animal.id,
                        animalArete = animal.arete,
                        animalNombre = animal.nombre,
                        pesoKg = animal.pesoActualKg,
                        fechaPesaje = baseDate,
                        condicionCorporal = 3L,
                        notas = INITIAL_ENGORDE_WEIGHT_NOTE
                    )
                )
            }

            if (weightRecord != null) {
                val weightRes = dataSource.addWeightRecord(weightRecord)
                if (weightRes.isFailure) {
                    _isSaving.value = false
                    _feedbackMessage.value = weightRes.exceptionOrNull()?.localizedMessage ?: "Error al registrar peso"
                    return@launch
                }
            }

            if (vaccinationRecord != null) {
                val vacRes = dataSource.addVaccination(vaccinationRecord)
                if (vacRes.isFailure) {
                    _isSaving.value = false
                    _feedbackMessage.value = vacRes.exceptionOrNull()?.localizedMessage ?: "Error al registrar vacuna"
                    return@launch
                }
            }

            _isSaving.value = false
            _feedbackMessage.value = when {
                weightRecord != null && vaccinationRecord != null -> "Pesaje y vacuna registrados"
                weightRecord != null -> "Peso actualizado (${weightRecord.pesoKg} kg)"
                vaccinationRecord != null -> "Vacunación registrada correctamente"
                else -> "Registro guardado"
            }
            onDone()
        }
    }

    fun updateWeightRecord(record: WeightRecord, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.updateWeightRecord(record)
            _isSaving.value = false
            res.onSuccess {
                _feedbackMessage.value = "Pesaje actualizado (${record.pesoKg} kg)"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al actualizar pesaje"
            }
        }
    }

    fun deleteWeightRecord(id: String) {
        viewModelScope.launch {
            dataSource.deleteWeightRecord(id)
                .onSuccess { _feedbackMessage.value = "Pesaje eliminado" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Error al eliminar" }
        }
    }

    fun addInsemination(record: InseminationRecord, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.addInsemination(record)
            _isSaving.value = false
            res.onSuccess {
                _feedbackMessage.value = "Servicio registrado"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al registrar servicio"
            }
        }
    }

    fun addInseminations(records: List<InseminationRecord>, onDone: () -> Unit = {}) {
        if (records.isEmpty()) return
        if (records.size == 1) {
            addInsemination(records.first(), onDone)
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.addInseminations(records)
            _isSaving.value = false
            res.onSuccess { count ->
                _feedbackMessage.value = "Servicio registrado para $count hembras"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al registrar servicios"
            }
        }
    }

    fun updateInsemination(record: InseminationRecord, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.updateInsemination(record)
            _isSaving.value = false
            res.onSuccess {
                _feedbackMessage.value = "Servicio actualizado"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al actualizar servicio"
            }
        }
    }

    fun confirmInseminationOutcome(
        record: InseminationRecord,
        newResult: InseminationResult,
        fechaConfirmacion: String,
        fechaProbableParto: String,
        mesesGestacion: Long,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.confirmInseminationOutcome(
                record = record,
                newResult = newResult,
                fechaConfirmacion = fechaConfirmacion,
                fechaProbableParto = fechaProbableParto,
                mesesGestacion = mesesGestacion
            )
            _isSaving.value = false
            res.onSuccess {
                _feedbackMessage.value = if (newResult == InseminationResult.POSITIVA) {
                    "Preñez confirmada y agregada al seguimiento"
                } else {
                    "Inseminación marcada como fallida"
                }
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al actualizar resultado"
            }
        }
    }

    fun deleteInsemination(id: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            dataSource.deleteInsemination(id)
                .onSuccess {
                    _feedbackMessage.value = "Servicio eliminado"
                    onDone()
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Error al eliminar" }
        }
    }

    fun addPregnancy(record: PregnancyRecord, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.addPregnancy(record)
            _isSaving.value = false
            res.onSuccess {
                _feedbackMessage.value = "Vaca registrada en seguimiento de preñez"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al registrar preñez"
            }
        }
    }

    fun updatePregnancy(
        pregnancy: PregnancyRecord,
        newMonths: Long,
        newStatus: PregnancyStatus,
        newExpectedDate: String,
        newNotes: String,
        newServiceDate: String = pregnancy.fechaInseminacion,
        newConfirmationDate: String = pregnancy.fechaConfirmacion,
        newBull: String = pregnancy.toroPadre,
        newBullPurity: String = pregnancy.toroPureza,
        newServiceType: String = pregnancy.tipoServicio,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.updatePregnancy(
                pregnancy = pregnancy,
                newMonths = newMonths,
                newStatus = newStatus,
                newExpectedDate = newExpectedDate,
                newNotes = newNotes,
                newServiceDate = newServiceDate,
                newConfirmationDate = newConfirmationDate,
                newBull = newBull,
                newBullPurity = newBullPurity,
                newServiceType = newServiceType
            )
            _isSaving.value = false
            res.onSuccess {
                _feedbackMessage.value = "Seguimiento de preñez actualizado"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al actualizar preñez"
            }
        }
    }

    fun deletePregnancy(id: String) {
        viewModelScope.launch {
            dataSource.deletePregnancy(id)
                .onSuccess { _feedbackMessage.value = "Registro de preñez eliminado" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Error al eliminar" }
        }
    }

    fun addCalving(record: CalvingRecord, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.addCalving(record)
            _isSaving.value = false
            res.onSuccess {
                _feedbackMessage.value = if (record.estadoParto == CalvingStatus.EN_PROCESO.name) {
                    "Vaca registrada en labor de parto"
                } else {
                    "Parto registrado correctamente"
                }
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al registrar parto"
            }
        }
    }

    fun completeCalving(
        calving: CalvingRecord,
        newStatus: CalvingStatus,
        tipoParto: CalvingType,
        criasVivas: Long,
        sexoCria: CalfSex,
        pesoCriaKg: Double,
        observaciones: String,
        newDate: String = calving.fechaParto,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.completeCalving(
                calving = calving,
                newStatus = newStatus,
                tipoParto = tipoParto,
                criasVivas = criasVivas,
                sexoCria = sexoCria,
                pesoCriaKg = pesoCriaKg,
                observaciones = observaciones,
                newDate = newDate
            )
            _isSaving.value = false
            res.onSuccess {
                _feedbackMessage.value = "Parto actualizado correctamente"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al actualizar parto"
            }
        }
    }

    fun deleteCalving(id: String) {
        viewModelScope.launch {
            dataSource.deleteCalving(id)
                .onSuccess { _feedbackMessage.value = "Registro de parto eliminado" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Error al eliminar" }
        }
    }

    fun saveLot(lot: LotRecord, onDone: () -> Unit = {}) {
        val isNew = lot.id.isBlank()
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.saveLot(lot)
            _isSaving.value = false
            res.onSuccess {
                _feedbackMessage.value = if (isNew) {
                    "Lote \"${lot.nombre.trim()}\" creado"
                } else {
                    "Lote \"${lot.nombre.trim()}\" actualizado"
                }
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al guardar el lote"
            }
        }
    }

    fun deleteLot(id: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = dataSource.deleteLot(id)
            _isSaving.value = false
            res.onSuccess {
                _feedbackMessage.value = "Lote eliminado"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Error al eliminar el lote"
            }
        }
    }

    suspend fun restoreBackupRecords(payload: GanadoDriveBackupPayload): Result<Int> {
        val domain = payload.toDomainLists()
        _isSaving.value = true
        val res = dataSource.importBackupRecords(
            animals = domain.animals,
            vaccinations = domain.vaccinations,
            weights = domain.weights,
            inseminations = domain.inseminations,
            pregnancies = domain.pregnancies,
            calvings = domain.calvings,
            sprayBaths = domain.sprayBaths,
            lots = domain.lots
        )
        _isSaving.value = false
        res.onSuccess { count ->
            _feedbackMessage.value = "Respaldo restaurado ($count registros)"
        }.onFailure { err ->
            _feedbackMessage.value = err.localizedMessage ?: "No se pudo restaurar el respaldo"
        }
        return res
    }

    private companion object {
        const val TAG = "GanadoVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

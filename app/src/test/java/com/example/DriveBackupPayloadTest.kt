package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.FarmProfilePrefs
import com.example.data.LocalLivestockDatabase
import com.example.data.LocalLivestockRepository
import com.example.calendar.isCalendarPlayServicesUnregisteredError
import com.example.drive.DriveBackupFileInfo
import com.example.drive.DriveBackupStore
import com.example.drive.DriveFullBackupResult
import com.example.drive.buildDriveBackupPayload
import com.example.drive.computeBackupHash
import com.example.drive.isPlayServicesUnregisteredError
import com.example.drive.parseBackupPayload
import com.example.drive.serializeBackupPayload
import com.example.drive.toDomainLists
import com.example.model.Animal
import com.example.model.AnimalCategory
import com.example.model.AnimalSex
import com.example.model.CalvingRecord
import com.example.model.CalvingStatus
import com.example.model.InseminationRecord
import com.example.model.InseminationResult
import com.example.model.PregnancyRecord
import com.example.model.PregnancyStatus
import com.example.model.ReproductiveStatus
import com.example.model.ServiceType
import com.example.model.SprayBathRecord
import com.example.model.VaccinationRecord
import com.example.model.WeightRecord
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Status
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DriveBackupPayloadTest {

    private lateinit var db: LocalLivestockDatabase
    private lateinit var repo: LocalLivestockRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LocalLivestockDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = LocalLivestockRepository(db.dao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun payloadSerializationRoundTripAndHashStability() {
        val animals = listOf(
            Animal(id = "a1", arete = "AR-01", nombre = "Luna", categoria = AnimalCategory.VACA.name, sexo = AnimalSex.HEMBRA.name, pesoActualKg = 450.0)
        )
        val vaccinations = listOf(
            VaccinationRecord(id = "v1", animalId = "a1", animalArete = "AR-01", animalNombre = "Luna", vacuna = "Aftosa", dosis = "5ml", fechaAplicacion = "2026-12-01")
        )
        val weights = listOf(
            WeightRecord(id = "w1", animalId = "a1", animalArete = "AR-01", animalNombre = "Luna", pesoKg = 450.0, fechaPesaje = "2026-12-01")
        )
        val inseminations = listOf(
            InseminationRecord(id = "i1", vacaId = "a1", vacaArete = "AR-01", vacaNombre = "Luna", fechaInseminacion = "2026-12-02", toroRaza = "Holstein", resultado = InseminationResult.NEGATIVA.name)
        )
        val pregnancies = listOf(
            PregnancyRecord(id = "p1", vacaId = "a1", vacaArete = "AR-01", vacaNombre = "Luna", fechaConfirmacion = "2026-10-01", fechaProbableParto = "2027-07-01", tipoServicio = ServiceType.MONTA_NATURAL.name, estado = PregnancyStatus.ACTIVA.name)
        )
        val calvings = listOf(
            CalvingRecord(id = "c1", vacaId = "a1", vacaArete = "AR-01", vacaNombre = "Luna", fechaParto = "2025-11-15", estadoParto = CalvingStatus.COMPLETADO.name)
        )

        val payload1 = buildDriveBackupPayload(
            animals = animals,
            vaccinations = vaccinations,
            weights = weights,
            inseminations = inseminations,
            pregnancies = pregnancies,
            calvings = calvings,
            sourceMode = "local",
            exportedAtIso = "2026-12-03T10:00:00Z"
        )
        val payload2 = payload1.copy(exportedAtIso = "2026-12-03T12:30:00Z")

        assertEquals(6, payload1.totalRecordCount())
        assertEquals(computeBackupHash(payload1), computeBackupHash(payload2))

        val modified = buildDriveBackupPayload(
            animals = animals + Animal(id = "a2", arete = "AR-02", nombre = "Sol"),
            vaccinations = vaccinations,
            weights = weights,
            inseminations = inseminations,
            pregnancies = pregnancies,
            calvings = calvings,
            sourceMode = "local"
        )
        assertNotEquals(computeBackupHash(payload1), computeBackupHash(modified))

        val json = serializeBackupPayload(payload1)
        val parsed = parseBackupPayload(json)
        assertNotNull(parsed)
        assertEquals(payload1.animals.size, parsed!!.animals.size)
        assertEquals("Luna", parsed.animals.first().nombre)
        assertEquals("Holstein", parsed.inseminations.first().toroRaza)
        assertEquals(InseminationResult.NEGATIVA.name, parsed.inseminations.first().resultado)
        assertEquals(ServiceType.MONTA_NATURAL.name, parsed.pregnancies.first().tipoServicio)
    }

    @Test
    fun importBackupRecordsRestoresAllEntitiesIntoLocalDatabase() = runTest {
        val payload = buildDriveBackupPayload(
            animals = listOf(Animal(id = "a1", arete = "AR-99", nombre = "Estrella", categoria = AnimalCategory.VACA.name, sexo = AnimalSex.HEMBRA.name, pesoActualKg = 420.0)),
            vaccinations = listOf(VaccinationRecord(id = "v1", animalId = "a1", animalArete = "AR-99", animalNombre = "Estrella", vacuna = "Brucelosis", dosis = "2ml", fechaAplicacion = "2026-11-01")),
            weights = listOf(WeightRecord(id = "w1", animalId = "a1", animalArete = "AR-99", animalNombre = "Estrella", pesoKg = 420.0, fechaPesaje = "2026-11-01")),
            inseminations = listOf(InseminationRecord(id = "i1", vacaId = "a1", vacaArete = "AR-99", vacaNombre = "Estrella", fechaInseminacion = "2026-11-10", toroRaza = "Angus", resultado = InseminationResult.PENDIENTE.name)),
            pregnancies = emptyList(),
            calvings = emptyList(),
            sourceMode = "cloud"
        )
        val lists = payload.toDomainLists()
        val restoredCount = repo.importBackupRecords(
            animals = lists.animals,
            vaccinations = lists.vaccinations,
            weights = lists.weights,
            inseminations = lists.inseminations,
            pregnancies = lists.pregnancies,
            calvings = lists.calvings
        ).getOrThrow()

        assertEquals(4, restoredCount)
        assertEquals(1, repo.observeAnimals().first().size)
        assertEquals("Estrella", repo.observeAnimals().first().first().nombre)
        assertEquals("Angus", repo.observeInseminations().first().first().toroRaza)
        assertEquals(4, repo.observeLocalRecordCount().first())
    }

    @Test
    fun engordeAnimalFechaRegistroSurvivesDriveBackupRoundTrip() = runTest {
        val payload = buildDriveBackupPayload(
            animals = listOf(
                Animal(
                    id = "eng_1",
                    arete = "Novillo 05",
                    nombre = "Novillo 05",
                    categoria = AnimalCategory.ENGORDE.name,
                    raza = "Brahman",
                    sexo = AnimalSex.MACHO.name,
                    fechaRegistro = "2026-12-05",
                    fechaNacimiento = "2025-04-01",
                    pesoActualKg = 390.0
                )
            ),
            vaccinations = emptyList(),
            weights = emptyList(),
            inseminations = emptyList(),
            pregnancies = emptyList(),
            calvings = emptyList(),
            sourceMode = "local"
        )
        val parsed = parseBackupPayload(serializeBackupPayload(payload))!!
        val restored = parsed.toDomainLists().animals.first()
        assertEquals(AnimalCategory.ENGORDE.name, restored.categoria)
        assertEquals("2026-12-05", restored.fechaRegistro)
        assertEquals("2025-04-01", restored.fechaNacimiento)
        assertEquals(390.0, restored.pesoActualKg, 0.01)
    }

    @Test
    fun numeroPartosLineageAndPuritySurviveDriveBackupRoundTripAndRestore() = runTest {
        val payload = buildDriveBackupPayload(
            animals = listOf(
                Animal(
                    id = "cow_parent",
                    arete = "V-01",
                    nombre = "Madre Sol",
                    categoria = AnimalCategory.VACA.name,
                    raza = "Holstein",
                    sexo = AnimalSex.HEMBRA.name,
                    nivelPureza = "MEDIA_SANGRE",
                    numeroPartos = 5L
                ),
                Animal(
                    id = "cow_child",
                    arete = "V-02",
                    nombre = "Hija Luna",
                    categoria = AnimalCategory.VACA.name,
                    raza = "Holstein",
                    sexo = AnimalSex.HEMBRA.name,
                    nivelPureza = "TRES_CUARTOS",
                    numeroPartos = 1L,
                    madreId = "cow_parent",
                    madreNombre = "V-01 • Madre Sol",
                    madrePureza = "MEDIA_SANGRE",
                    padreNombre = "Toro Semental",
                    padrePureza = "PURO_REGISTRO"
                )
            ),
            vaccinations = emptyList(),
            weights = emptyList(),
            inseminations = listOf(
                InseminationRecord(
                    id = "ins_1",
                    vacaId = "cow_child",
                    fechaInseminacion = "2026-08-01",
                    toroRaza = "Toro Semental",
                    toroPureza = "PURO_REGISTRO"
                )
            ),
            pregnancies = listOf(
                PregnancyRecord(
                    id = "preg_1",
                    vacaId = "cow_child",
                    fechaInseminacion = "2026-08-01",
                    fechaConfirmacion = "2026-11-01",
                    toroPadre = "Toro Semental",
                    toroPureza = "PURO_REGISTRO",
                    mesesGestacion = 3L
                )
            ),
            calvings = emptyList(),
            sourceMode = "local"
        )
        val parsed = parseBackupPayload(serializeBackupPayload(payload))!!
        val lists = parsed.toDomainLists()
        repo.importBackupRecords(
            animals = lists.animals,
            vaccinations = emptyList(),
            weights = emptyList(),
            inseminations = lists.inseminations,
            pregnancies = lists.pregnancies,
            calvings = emptyList()
        ).getOrThrow()

        val restoredAnimals = repo.observeAnimals().first()
        val restoredParent = restoredAnimals.first { it.id == "cow_parent" }
        val restoredChild = restoredAnimals.first { it.id == "cow_child" }
        assertEquals("MEDIA_SANGRE", restoredParent.nivelPureza)
        assertEquals("TRES_CUARTOS", restoredChild.nivelPureza)
        assertEquals(1L, restoredChild.numeroPartos)
        assertEquals("cow_parent", restoredChild.madreId)
        assertEquals("V-01 • Madre Sol", restoredChild.madreNombre)
        assertEquals("MEDIA_SANGRE", restoredChild.madrePureza)
        assertEquals("Toro Semental", restoredChild.padreNombre)
        assertEquals("PURO_REGISTRO", restoredChild.padrePureza)

        val restoredPreg = repo.observePregnancies().first().first()
        assertEquals("2026-08-01", restoredPreg.fechaInseminacion)
        assertEquals("PURO_REGISTRO", restoredPreg.toroPureza)
    }

    @Test
    fun playServicesUnregisteredDetectionHandlesConsoleAndDeveloperErrors() {
        val consoleErr = ApiException(Status(8, "[8] Unknown error [status=UNREGISTERED_ON_API_CONSOLE]."))
        val devErr = ApiException(Status(10, "DEVELOPER_ERROR"))
        val networkErr = IllegalStateException("Timeout connecting to server")

        assertTrue(isPlayServicesUnregisteredError(consoleErr))
        assertTrue(isPlayServicesUnregisteredError(devErr))
        assertFalse(isPlayServicesUnregisteredError(networkErr))

        assertTrue(isCalendarPlayServicesUnregisteredError(consoleErr))
        assertTrue(isCalendarPlayServicesUnregisteredError(devErr))
        assertFalse(isCalendarPlayServicesUnregisteredError(networkErr))
    }

    @Test
    fun driveStorePersistsCloudOAuthBlockedAndResetsOnCloudSuccess() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        DriveBackupStore.setCloudOAuthBlocked(context, true)
        assertTrue(DriveBackupStore.readState(context).cloudOAuthBlocked)

        val payload = buildDriveBackupPayload(
            animals = emptyList(),
            vaccinations = emptyList(),
            weights = emptyList(),
            inseminations = emptyList(),
            pregnancies = emptyList(),
            calvings = emptyList(),
            sourceMode = "cloud"
        )
        val result = DriveFullBackupResult(
            folderId = "folder_ok",
            jsonFile = DriveBackupFileInfo(id = "j1", name = "ganadopro_respaldo.json", modifiedTime = "", sizeBytes = 10L),
            excelFile = DriveBackupFileInfo(id = "e1", name = "GanadoPro_Libro_Completo.xlsx", modifiedTime = "", sizeBytes = 20L)
        )
        DriveBackupStore.recordBackupSuccess(context, payload, result)
        assertFalse(DriveBackupStore.readState(context).cloudOAuthBlocked)
    }

    @Test
    fun switchingPreferredGoogleAccountResetsSelectedDeviceCalendar() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        FarmProfilePrefs.savePreferredGoogleEmail(context, "rancho1@gmail.com")
        FarmProfilePrefs.saveSelectedDeviceCalendarId(context, 42L)
        assertEquals(42L, FarmProfilePrefs.read(context).selectedDeviceCalendarId)

        // Same email preserves calendar selection
        FarmProfilePrefs.savePreferredGoogleEmail(context, "rancho1@gmail.com")
        assertEquals(42L, FarmProfilePrefs.read(context).selectedDeviceCalendarId)

        // Switching to another Google account clears saved calendar so new account's calendar is resolved
        FarmProfilePrefs.savePreferredGoogleEmail(context, "rancho2@gmail.com")
        assertEquals("rancho2@gmail.com", FarmProfilePrefs.read(context).preferredGoogleEmail)
        assertEquals(-1L, FarmProfilePrefs.read(context).selectedDeviceCalendarId)
    }

    @Test
    fun sprayBathsSurviveDriveBackupRoundTripLegacyJsonAndLocalPersistence() = runTest {
        val spray = SprayBathRecord(
            id = "sb_10",
            animalId = "a1",
            animalArete = "AR-01",
            animalNombre = "Luna",
            componente = "Amitraz 12.5%",
            dosis = "1 ml/L agua",
            fechaAplicacion = "2026-12-10",
            observaciones = "Control de garrapatas"
        )
        val payload = buildDriveBackupPayload(
            animals = listOf(Animal(id = "a1", arete = "AR-01", nombre = "Luna")),
            vaccinations = emptyList(),
            weights = emptyList(),
            inseminations = emptyList(),
            pregnancies = emptyList(),
            calvings = emptyList(),
            sourceMode = "local",
            sprayBaths = listOf(spray)
        )
        assertEquals(2, payload.totalRecordCount())

        val parsed = parseBackupPayload(serializeBackupPayload(payload))!!
        val lists = parsed.toDomainLists()
        assertEquals(1, lists.sprayBaths.size)
        assertEquals("Amitraz 12.5%", lists.sprayBaths.first().componente)
        assertEquals("1 ml/L agua", lists.sprayBaths.first().dosis)
        assertEquals("2026-12-10", lists.sprayBaths.first().fechaAplicacion)

        // Legacy backup JSON without sprayBaths field still parses cleanly
        val legacyJson = """{"schemaVersion":1,"animals":[],"vaccinations":[],"weights":[],"inseminations":[],"pregnancies":[],"calvings":[]}"""
        val legacyParsed = parseBackupPayload(legacyJson)!!
        assertTrue(legacyParsed.toDomainLists().sprayBaths.isEmpty())

        // Local Room DB CRUD and restore for spray baths
        repo.importBackupRecords(
            animals = lists.animals,
            vaccinations = emptyList(),
            weights = emptyList(),
            inseminations = emptyList(),
            pregnancies = emptyList(),
            calvings = emptyList(),
            sprayBaths = lists.sprayBaths
        ).getOrThrow()
        assertEquals(1, repo.observeSprayBaths().first().size)
        assertEquals(2, repo.observeLocalRecordCount().first())

        repo.addSprayBath(
            SprayBathRecord(
                animalId = "a1",
                animalArete = "AR-01",
                animalNombre = "Luna",
                componente = "Cipermetrina",
                dosis = "20 ml / 20 L",
                fechaAplicacion = "2026-12-12"
            )
        ).getOrThrow()
        val afterAdd = repo.observeSprayBaths().first()
        assertEquals(2, afterAdd.size)
        assertEquals("2026-12-12", afterAdd.first().fechaAplicacion)

        repo.deleteSprayBath("sb_10").getOrThrow()
        assertEquals(1, repo.observeSprayBaths().first().size)
    }

    @Test
    fun batchActivitiesPersistAtomicallyAndUpdateAnimalStatuses() = runTest {
        val cows = listOf(
            Animal(
                id = "a1",
                arete = "AR-01",
                nombre = "Luna",
                categoria = AnimalCategory.VACA.name,
                sexo = AnimalSex.HEMBRA.name,
                pesoActualKg = 400.0,
                estadoReproductivo = ReproductiveStatus.VACIA.name
            ),
            Animal(
                id = "a2",
                arete = "AR-02",
                nombre = "Sol",
                categoria = AnimalCategory.NOVILLA.name,
                sexo = AnimalSex.HEMBRA.name,
                pesoActualKg = 310.0,
                estadoReproductivo = ReproductiveStatus.VACIA.name
            )
        )
        cows.forEach { repo.saveAnimal(it).getOrThrow() }

        val vacCount = repo.addVaccinations(
            cows.map {
                VaccinationRecord(
                    animalId = it.id,
                    animalArete = it.arete,
                    animalNombre = it.nombre,
                    vacuna = "Aftosa",
                    dosis = "5 ml SC",
                    fechaAplicacion = "2026-12-10"
                )
            }
        ).getOrThrow()
        assertEquals(2, vacCount)
        assertEquals(2, repo.observeVaccinations().first().size)

        val bathCount = repo.addSprayBaths(
            cows.map {
                SprayBathRecord(
                    animalId = it.id,
                    animalArete = it.arete,
                    animalNombre = it.nombre,
                    componente = "Amitraz 12.5%",
                    dosis = "1 ml/L",
                    fechaAplicacion = "2026-12-11"
                )
            }
        ).getOrThrow()
        assertEquals(2, bathCount)
        assertEquals(2, repo.observeSprayBaths().first().size)

        val weightCount = repo.addWeightRecords(
            listOf(
                WeightRecord(animalId = "a1", animalArete = "AR-01", animalNombre = "Luna", pesoKg = 435.0, fechaPesaje = "2026-12-12"),
                WeightRecord(animalId = "a2", animalArete = "AR-02", animalNombre = "Sol", pesoKg = 330.0, fechaPesaje = "2026-12-12")
            )
        ).getOrThrow()
        assertEquals(2, weightCount)
        assertEquals(2, repo.observeWeights().first().size)

        val insemCount = repo.addInseminations(
            cows.map {
                InseminationRecord(
                    vacaId = it.id,
                    vacaArete = it.arete,
                    vacaNombre = it.nombre,
                    fechaInseminacion = "2026-12-13",
                    tipoServicio = ServiceType.ARTIFICIAL.name,
                    toroRaza = "Holstein #99",
                    resultado = InseminationResult.PENDIENTE.name
                )
            }
        ).getOrThrow()
        assertEquals(2, insemCount)
        assertEquals(2, repo.observeInseminations().first().size)

        val updatedAnimals = repo.observeAnimals().first().associateBy { it.id }
        assertEquals(435.0, updatedAnimals.getValue("a1").pesoActualKg, 0.01)
        assertEquals("2026-12-12", updatedAnimals.getValue("a1").fechaUltimoPeso)
        assertEquals(330.0, updatedAnimals.getValue("a2").pesoActualKg, 0.01)
        assertEquals(ReproductiveStatus.INSEMINADA.name, updatedAnimals.getValue("a1").estadoReproductivo)
        assertEquals(ReproductiveStatus.INSEMINADA.name, updatedAnimals.getValue("a2").estadoReproductivo)
    }
}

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
import com.example.model.ServiceType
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
}

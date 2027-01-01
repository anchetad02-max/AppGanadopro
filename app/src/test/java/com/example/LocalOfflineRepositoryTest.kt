package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.LocalLivestockDatabase
import com.example.data.LocalLivestockRepository
import com.example.model.Animal
import com.example.model.AnimalCategory
import com.example.model.AnimalSex
import com.example.model.CalfSex
import com.example.model.CalvingRecord
import com.example.model.CalvingStatus
import com.example.model.CalvingType
import com.example.model.InseminationRecord
import com.example.model.InseminationResult
import com.example.model.PregnancyRecord
import com.example.model.PregnancyStatus
import com.example.model.ReproductiveStatus
import com.example.model.ServiceType
import com.example.model.SprayBathRecord
import com.example.model.VaccinationRecord
import com.example.model.WeightRecord
import com.example.model.addDaysIsoUtc
import com.example.model.calculateGestationFromDates
import com.example.model.currentIsoDateUtc
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalOfflineRepositoryTest {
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
    fun offlineLifecycleUpdatesAnimalWeightInseminationPregnancyAndCalving() = runTest {
        val animalId = repo.saveAnimal(
            Animal(
                arete = "ARE-77",
                nombre = "Canela",
                categoria = AnimalCategory.VACA.name,
                raza = "Brahman",
                sexo = AnimalSex.HEMBRA.name,
                pesoActualKg = 410.0
            )
        ).getOrThrow()

        repo.addVaccination(
            VaccinationRecord(
                animalId = animalId,
                animalArete = "ARE-77",
                animalNombre = "Canela",
                vacuna = "Fiebre Aftosa",
                dosis = "5 ml",
                fechaAplicacion = "2026-12-03"
            )
        ).getOrThrow()

        repo.addWeightRecord(
            WeightRecord(
                animalId = animalId,
                animalArete = "ARE-77",
                animalNombre = "Canela",
                pesoKg = 438.5,
                fechaPesaje = "2026-12-03",
                condicionCorporal = 4L
            )
        ).getOrThrow()

        var savedCow = repo.observeAnimals().first().first()
        assertEquals(438.5, savedCow.pesoActualKg, 0.01)

        repo.addInsemination(
            InseminationRecord(
                vacaId = animalId,
                vacaArete = "ARE-77",
                vacaNombre = "Canela",
                fechaInseminacion = "2026-12-03",
                toroRaza = "Gyr Lechero"
            )
        ).getOrThrow()

        val insem = repo.observeInseminations().first().first()
        repo.confirmInseminationOutcome(
            record = insem,
            newResult = InseminationResult.POSITIVA,
            fechaConfirmacion = "2027-01-18",
            fechaProbableParto = "2027-09-12",
            mesesGestacion = 2L
        ).getOrThrow()

        savedCow = repo.observeAnimals().first().first()
        assertEquals(ReproductiveStatus.PRENADA.name, savedCow.estadoReproductivo)
        val preg = repo.observePregnancies().first().first()
        assertEquals("2027-09-12", preg.fechaProbableParto)
        assertEquals(ServiceType.ARTIFICIAL.name, preg.tipoServicio)

        repo.addCalving(
            CalvingRecord(
                vacaId = animalId,
                vacaArete = "ARE-77",
                vacaNombre = "Canela",
                pregnancyId = preg.id,
                fechaParto = "2027-09-10",
                estadoParto = CalvingStatus.COMPLETADO.name,
                criasVivas = 1L
            )
        ).getOrThrow()

        savedCow = repo.observeAnimals().first().first()
        assertEquals(ReproductiveStatus.VACIA.name, savedCow.estadoReproductivo)
        assertEquals(1, repo.observeVaccinations().first().size)
        assertEquals(com.example.model.PregnancyStatus.FINALIZADA.name, repo.observePregnancies().first().first().estado)
        assertEquals(6, repo.observeLocalRecordCount().first())
    }

    @Test
    fun engordeAnimalPersistsRegistrationDateBirthDateAndWeight() = runTest {
        repo.saveAnimal(
            Animal(
                arete = "Novillo 12",
                nombre = "Novillo 12",
                categoria = AnimalCategory.ENGORDE.name,
                raza = "Brahman",
                sexo = AnimalSex.MACHO.name,
                fechaRegistro = "2026-12-05",
                fechaNacimiento = "2025-05-01",
                pesoActualKg = 375.0
            )
        ).getOrThrow()

        val saved = repo.observeAnimals().first().first()
        assertEquals(AnimalCategory.ENGORDE.name, saved.categoria)
        assertEquals("2026-12-05", saved.fechaRegistro)
        assertEquals("2025-05-01", saved.fechaNacimiento)
        assertEquals(375.0, saved.pesoActualKg, 0.01)
    }

    @Test
    fun cowPersistsNumeroPartosPurityAndParentLineageLocally() = runTest {
        val motherId = repo.saveAnimal(
            Animal(
                arete = "ARE-01",
                nombre = "Reina",
                categoria = AnimalCategory.VACA.name,
                raza = "Gyr",
                sexo = AnimalSex.HEMBRA.name,
                nivelPureza = "PURO_REGISTRO",
                numeroPartos = 3L
            )
        ).getOrThrow()

        val daughterId = repo.saveAnimal(
            Animal(
                arete = "ARE-02",
                nombre = "Princesa",
                categoria = AnimalCategory.VACA.name,
                raza = "Girolando",
                sexo = AnimalSex.HEMBRA.name,
                nivelPureza = "MEDIA_SANGRE",
                numeroPartos = 2L,
                madreId = motherId,
                madreNombre = "ARE-01 • Reina",
                madrePureza = "PURO_REGISTRO",
                padreNombre = "Toro Externo 900",
                padrePureza = "PURO_REGISTRO"
            )
        ).getOrThrow()

        val all = repo.observeAnimals().first()
        val mother = all.first { it.id == motherId }
        val daughter = all.first { it.id == daughterId }
        assertEquals(3L, mother.numeroPartos)
        assertEquals("PURO_REGISTRO", mother.nivelPureza)
        assertEquals(2L, daughter.numeroPartos)
        assertEquals("MEDIA_SANGRE", daughter.nivelPureza)
        assertEquals(motherId, daughter.madreId)
        assertEquals("ARE-01 • Reina", daughter.madreNombre)
        assertEquals("PURO_REGISTRO", daughter.madrePureza)
        assertEquals("Toro Externo 900", daughter.padreNombre)
        assertEquals("PURO_REGISTRO", daughter.padrePureza)

        val serviceDate = addDaysIsoUtc(currentIsoDateUtc(), -92)
        val confirmDate = addDaysIsoUtc(currentIsoDateUtc(), -30)
        val expectedCalving = addDaysIsoUtc(serviceDate, 283)
        val expectedMonths = calculateGestationFromDates(serviceDate)?.months ?: 3L

        repo.addPregnancy(
            PregnancyRecord(
                vacaId = daughterId,
                vacaArete = "ARE-02",
                vacaNombre = "Princesa",
                fechaInseminacion = serviceDate,
                fechaConfirmacion = confirmDate,
                fechaProbableParto = expectedCalving,
                toroPadre = "Toro Externo 900",
                toroPureza = "PURO_REGISTRO",
                mesesGestacion = 1L
            )
        ).getOrThrow()

        val savedPreg = repo.observePregnancies().first().first()
        assertEquals(serviceDate, savedPreg.fechaInseminacion)
        assertEquals("PURO_REGISTRO", savedPreg.toroPureza)
        assertEquals(expectedMonths, savedPreg.mesesGestacion)
    }

    @Test
    fun cowOnlyMilkAverageAndCalvingCountArePersistedAndResetForNovillas() = runTest {
        val cowId = repo.saveAnimal(
            Animal(
                arete = "V-10",
                nombre = "Lola",
                categoria = AnimalCategory.VACA.name,
                raza = "Holstein",
                sexo = AnimalSex.HEMBRA.name,
                numeroPartos = 4L,
                promedioLecheKgDia = 24.5
            )
        ).getOrThrow()

        val novillaId = repo.saveAnimal(
            Animal(
                arete = "N-11",
                nombre = "Nina",
                categoria = AnimalCategory.NOVILLA.name,
                raza = "Holstein",
                sexo = AnimalSex.HEMBRA.name,
                numeroPartos = 3L,
                promedioLecheKgDia = 18.0
            )
        ).getOrThrow()

        val animals = repo.observeAnimals().first()
        val cow = animals.first { it.id == cowId }
        val novilla = animals.first { it.id == novillaId }

        assertEquals(4L, cow.numeroPartos)
        assertEquals(24.5, cow.promedioLecheKgDia, 0.001)
        assertEquals(0L, novilla.numeroPartos)
        assertEquals(0.0, novilla.promedioLecheKgDia, 0.001)
    }

    @Test
    fun editHealthAndWeightRecordsUpdateFieldsAndSyncLatestWeight() = runTest {
        val animalId = repo.saveAnimal(
            Animal(
                arete = "E-55",
                nombre = "Estrella",
                categoria = AnimalCategory.VACA.name,
                raza = "Brahman",
                sexo = AnimalSex.HEMBRA.name,
                pesoActualKg = 400.0
            )
        ).getOrThrow()

        repo.addVaccination(
            VaccinationRecord(
                animalId = animalId,
                animalArete = "E-55",
                animalNombre = "Estrella",
                vacuna = "Aftosa",
                dosis = "5 ml",
                fechaAplicacion = "2026-11-01"
            )
        ).getOrThrow()
        val vac = repo.observeVaccinations().first().first()
        repo.updateVaccination(
            vac.copy(
                vacuna = "Rabia",
                dosis = "2 ml",
                fechaAplicacion = "2026-11-10",
                proximaDosis = "2027-11-10",
                loteVacuna = "L-99",
                observaciones = "Refuerzo anual"
            )
        ).getOrThrow()
        val updatedVac = repo.observeVaccinations().first().first()
        assertEquals("Rabia", updatedVac.vacuna)
        assertEquals("2 ml", updatedVac.dosis)
        assertEquals("2026-11-10", updatedVac.fechaAplicacion)
        assertEquals("L-99", updatedVac.loteVacuna)

        repo.addSprayBath(
            SprayBathRecord(
                animalId = animalId,
                animalArete = "E-55",
                animalNombre = "Estrella",
                componente = "Cipermetrina",
                dosis = "1 ml/L",
                fechaAplicacion = "2026-11-02"
            )
        ).getOrThrow()
        val bath = repo.observeSprayBaths().first().first()
        repo.updateSprayBath(
            bath.copy(
                componente = "Amitraz",
                dosis = "2 ml/L",
                fechaAplicacion = "2026-11-12",
                observaciones = "Corral norte"
            )
        ).getOrThrow()
        val updatedBath = repo.observeSprayBaths().first().first()
        assertEquals("Amitraz", updatedBath.componente)
        assertEquals("2 ml/L", updatedBath.dosis)
        assertEquals("Corral norte", updatedBath.observaciones)

        repo.addWeightRecord(
            WeightRecord(
                animalId = animalId,
                animalArete = "E-55",
                animalNombre = "Estrella",
                pesoKg = 420.0,
                fechaPesaje = "2026-11-01"
            )
        ).getOrThrow()
        val w = repo.observeWeights().first().first()
        repo.updateWeightRecord(
            w.copy(pesoKg = 455.5, fechaPesaje = "2026-11-15", notas = "Corregido")
        ).getOrThrow()
        val updatedWeight = repo.observeWeights().first().first()
        assertEquals(455.5, updatedWeight.pesoKg, 0.01)
        assertEquals("Corregido", updatedWeight.notas)
        assertEquals(455.5, repo.observeAnimals().first().first().pesoActualKg, 0.01)
    }

    @Test
    fun editReproductiveRecordsAlwaysAllowedIncludingFinishedStates() = runTest {
        val cowId = repo.saveAnimal(
            Animal(
                arete = "R-88",
                nombre = "Luna",
                categoria = AnimalCategory.VACA.name,
                raza = "Girolando",
                sexo = AnimalSex.HEMBRA.name
            )
        ).getOrThrow()

        repo.addInsemination(
            InseminationRecord(
                vacaId = cowId,
                vacaArete = "R-88",
                vacaNombre = "Luna",
                fechaInseminacion = "2026-10-01",
                toroRaza = "Toro A",
                codigoPajilla = "P-10",
                resultado = InseminationResult.PENDIENTE.name
            )
        ).getOrThrow()
        val insem = repo.observeInseminations().first().first()
        repo.updateInsemination(
            insem.copy(
                toroRaza = "Toro B",
                codigoPajilla = "P-20",
                resultado = InseminationResult.NEGATIVA.name,
                notas = "Repetición de celo"
            )
        ).getOrThrow()
        val updatedInsem = repo.observeInseminations().first().first()
        assertEquals("Toro B", updatedInsem.toroRaza)
        assertEquals("P-20", updatedInsem.codigoPajilla)
        assertEquals(InseminationResult.NEGATIVA.name, updatedInsem.resultado)
        assertEquals(ReproductiveStatus.VACIA.name, repo.observeAnimals().first().first().estadoReproductivo)

        repo.addPregnancy(
            PregnancyRecord(
                vacaId = cowId,
                vacaArete = "R-88",
                vacaNombre = "Luna",
                fechaInseminacion = "2026-10-01",
                fechaConfirmacion = "2026-11-15",
                fechaProbableParto = "2027-07-11",
                toroPadre = "Toro A",
                toroPureza = "PURO_REGISTRO",
                tipoServicio = ServiceType.ARTIFICIAL.name,
                mesesGestacion = 3L,
                estado = PregnancyStatus.FINALIZADA.name
            )
        ).getOrThrow()
        val preg = repo.observePregnancies().first().first()
        repo.updatePregnancy(
            pregnancy = preg,
            newMonths = 9L,
            newStatus = PregnancyStatus.FINALIZADA,
            newExpectedDate = "2027-07-15",
            newNotes = "Actualizada tras parto",
            newServiceDate = "2026-10-05",
            newConfirmationDate = "2026-11-20",
            newBull = "Toro C",
            newBullPurity = "MEDIA_SANGRE",
            newServiceType = ServiceType.MONTA_NATURAL.name
        ).getOrThrow()
        val updatedPreg = repo.observePregnancies().first().first()
        assertEquals("Toro C", updatedPreg.toroPadre)
        assertEquals("MEDIA_SANGRE", updatedPreg.toroPureza)
        assertEquals(ServiceType.MONTA_NATURAL.name, updatedPreg.tipoServicio)
        assertEquals("Actualizada tras parto", updatedPreg.notas)

        repo.addCalving(
            CalvingRecord(
                vacaId = cowId,
                vacaArete = "R-88",
                vacaNombre = "Luna",
                pregnancyId = preg.id,
                fechaParto = "2027-07-12",
                estadoParto = CalvingStatus.COMPLETADO.name,
                tipoParto = CalvingType.NORMAL.name,
                criasVivas = 1L,
                sexoCria = CalfSex.HEMBRA.name,
                pesoCriaKg = 34.0
            )
        ).getOrThrow()
        val calving = repo.observeCalvings().first().first()
        repo.completeCalving(
            calving = calving,
            newStatus = CalvingStatus.ASISTIDO,
            tipoParto = CalvingType.DISTOCICO,
            criasVivas = 1L,
            sexoCria = CalfSex.MACHO,
            pesoCriaKg = 38.5,
            observaciones = "Asistencia veterinaria",
            newDate = "2027-07-14"
        ).getOrThrow()
        val updatedCalving = repo.observeCalvings().first().first()
        assertEquals("2027-07-14", updatedCalving.fechaParto)
        assertEquals(CalvingStatus.ASISTIDO.name, updatedCalving.estadoParto)
        assertEquals(CalvingType.DISTOCICO.name, updatedCalving.tipoParto)
        assertEquals(CalfSex.MACHO.name, updatedCalving.sexoCria)
        assertEquals(38.5, updatedCalving.pesoCriaKg, 0.01)
        assertEquals("Asistencia veterinaria", updatedCalving.observaciones)
    }
}

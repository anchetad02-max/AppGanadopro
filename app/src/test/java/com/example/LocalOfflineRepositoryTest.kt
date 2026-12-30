package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.LocalLivestockDatabase
import com.example.data.LocalLivestockRepository
import com.example.model.Animal
import com.example.model.AnimalCategory
import com.example.model.AnimalSex
import com.example.model.CalvingRecord
import com.example.model.CalvingStatus
import com.example.model.InseminationRecord
import com.example.model.InseminationResult
import com.example.model.PregnancyRecord
import com.example.model.ReproductiveStatus
import com.example.model.ServiceType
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
}

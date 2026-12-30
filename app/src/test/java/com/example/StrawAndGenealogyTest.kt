package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.StrawCatalogStore
import com.example.drive.buildDriveBackupPayload
import com.example.drive.parseBackupPayload
import com.example.drive.serializeBackupPayload
import com.example.drive.toDomainLists
import com.example.model.Animal
import com.example.model.AnimalCategory
import com.example.model.AnimalSex
import com.example.model.BullPurityLevel
import com.example.model.InseminationRecord
import com.example.model.StrawCatalogItem
import com.example.model.buildAnimalGenealogyReport
import com.example.model.buildStrawRegistry
import com.example.model.filterStrawRegistry
import com.example.model.resolveDamBreed
import com.example.model.resolveSireBreed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StrawAndGenealogyTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("ganadopro_straw_catalog", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun buildStrawRegistryGroupsUsedAndTransitionsCatalogItemsWithoutDuplicates() {
        val inseminations = listOf(
            InseminationRecord(
                id = "i1",
                vacaId = "v1",
                vacaArete = "101",
                vacaNombre = "Luna",
                fechaInseminacion = "2026-10-01",
                toroRaza = "Brahman Gris",
                toroPureza = BullPurityLevel.PURO_REGISTRO.name,
                codigoPajilla = "pj-100"
            ),
            InseminationRecord(
                id = "i2",
                vacaId = "v2",
                vacaArete = "102",
                vacaNombre = "Estrella",
                fechaInseminacion = "2026-10-15",
                toroRaza = "Brahman Gris #44",
                toroPureza = BullPurityLevel.PURO_REGISTRO.name,
                codigoPajilla = "PJ-100"
            )
        )
        val catalog = listOf(
            StrawCatalogItem(codigo = "pj-100", toroRaza = "Viejo", toroPureza = ""),
            StrawCatalogItem(codigo = "PJ-205", toroRaza = "Angus Negro", toroPureza = BullPurityLevel.MEDIA_SANGRE.name)
        )

        val entries = buildStrawRegistry(inseminations, catalog)
        assertEquals(2, entries.size)

        val used = entries.first()
        assertEquals("PJ-100", used.codigo)
        assertTrue(used.isUsed)
        assertEquals(2, used.usageCount)
        assertEquals("2026-10-15", used.lastUsedDate)
        assertEquals("Brahman Gris #44", used.toroRaza)
        assertEquals(2, used.servedCowLabels.size)

        val unused = entries.last()
        assertEquals("PJ-205", unused.codigo)
        assertFalse(unused.isUsed)
        assertEquals(0, unused.usageCount)
        assertEquals("Angus Negro", unused.toroRaza)

        val filteredByBull = filterStrawRegistry(entries, "angus")
        assertEquals(1, filteredByBull.size)
        assertEquals("PJ-205", filteredByBull.first().codigo)

        val filteredByCode = filterStrawRegistry(entries, "pj-100")
        assertEquals(1, filteredByCode.size)
        assertEquals("PJ-100", filteredByCode.first().codigo)
    }

    @Test
    fun strawCatalogStorePersistsUpdatesAndRemovesItems() {
        StrawCatalogStore.addOrUpdate(
            context,
            StrawCatalogItem(codigo = "  BR-09 ", toroRaza = "Gyr Lechero", toroPureza = BullPurityLevel.PURO_REGISTRO.name)
        )
        StrawCatalogStore.addOrUpdate(
            context,
            StrawCatalogItem(codigo = "br-09", toroRaza = "", toroPureza = BullPurityLevel.TRES_CUARTOS.name)
        )
        val afterUpdate = StrawCatalogStore.readAll(context)
        assertEquals(1, afterUpdate.size)
        assertEquals("Gyr Lechero", afterUpdate.first().toroRaza)
        assertEquals(BullPurityLevel.TRES_CUARTOS.name, afterUpdate.first().toroPureza)

        StrawCatalogStore.remove(context, "BR-09")
        assertTrue(StrawCatalogStore.readAll(context).isEmpty())
    }

    @Test
    fun genealogyReportIncludesParentBreedsForExternalAndHerdParents() {
        val grandma = Animal(
            id = "gm1",
            arete = "A-01",
            nombre = "Abuela",
            categoria = AnimalCategory.VACA.name,
            sexo = AnimalSex.HEMBRA.name,
            raza = "Holstein"
        )
        val mother = Animal(
            id = "m1",
            arete = "M-10",
            nombre = "Lucero",
            categoria = AnimalCategory.VACA.name,
            sexo = AnimalSex.HEMBRA.name,
            raza = "Girolando",
            madreId = "gm1",
            madreNombre = "A-01 • Abuela",
            madreRaza = "Holstein"
        )
        val calf = Animal(
            id = "c1",
            arete = "C-99",
            nombre = "Brisa",
            categoria = AnimalCategory.NOVILLA.name,
            sexo = AnimalSex.HEMBRA.name,
            raza = "F1 Gyr-Holstein",
            madreId = "m1",
            madreNombre = "M-10 • Lucero",
            madreRaza = "",
            padreId = "",
            padreNombre = "Toro Externo PJ-77",
            padreRaza = "Gyr Lechero",
            padrePureza = BullPurityLevel.PURO_REGISTRO.name
        )

        val herd = listOf(grandma, mother, calf)
        assertEquals("Girolando", resolveDamBreed(calf, herd))
        assertEquals("Gyr Lechero", resolveSireBreed(calf, herd))

        val report = buildAnimalGenealogyReport(calf, herd)
        assertEquals("F1 Gyr-Holstein", report.pedigreeTree.subject.breed)
        assertEquals("Girolando", report.pedigreeTree.mother?.breed)
        assertEquals("Gyr Lechero", report.pedigreeTree.father?.breed)
        assertEquals("Holstein", report.pedigreeTree.maternalGrandmother?.breed)
        assertTrue(report.pedigreeTree.father?.subtitle?.contains("Gyr Lechero") == true)
    }

    @Test
    fun backupJsonRoundTripsParentBreedsAndAcceptsLegacyPayloads() {
        val animal = Animal(
            id = "a1",
            arete = "01",
            nombre = "Perla",
            categoria = AnimalCategory.VACA.name,
            raza = "Brahman",
            sexo = AnimalSex.HEMBRA.name,
            madreNombre = "Reina",
            madreRaza = "Gyr",
            padreNombre = "Titán",
            padreRaza = "Nelore"
        )
        val payload = buildDriveBackupPayload(
            animals = listOf(animal),
            vaccinations = emptyList(),
            weights = emptyList(),
            inseminations = emptyList(),
            pregnancies = emptyList(),
            calvings = emptyList(),
            sourceMode = "local"
        )
        val json = serializeBackupPayload(payload)
        val parsed = parseBackupPayload(json)
        assertNotNull(parsed)
        val restored = parsed!!.toDomainLists().animals.single()
        assertEquals("Gyr", restored.madreRaza)
        assertEquals("Nelore", restored.padreRaza)

        val legacyJson = """
            {
              "schemaVersion": 1,
              "animals": [
                {
                  "id": "old1",
                  "arete": "10",
                  "nombre": "Antigua",
                  "categoria": "VACA",
                  "raza": "Holstein",
                  "sexo": "HEMBRA",
                  "madreNombre": "Vieja",
                  "padreNombre": "Toro"
                }
              ]
            }
        """.trimIndent()
        val legacyParsed = parseBackupPayload(legacyJson)
        assertNotNull(legacyParsed)
        val legacyAnimal = legacyParsed!!.toDomainLists().animals.single()
        assertEquals("", legacyAnimal.madreRaza)
        assertEquals("", legacyAnimal.padreRaza)
    }
}

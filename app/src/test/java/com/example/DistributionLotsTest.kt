package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.LocalLivestockDatabase
import com.example.data.LocalLivestockRepository
import com.example.data.decodeStringListJson
import com.example.data.encodeStringListJson
import com.example.drive.buildDriveBackupPayload
import com.example.drive.parseBackupPayload
import com.example.drive.serializeBackupPayload
import com.example.drive.toDomainLists
import com.example.model.Animal
import com.example.model.LotRecord
import com.example.model.filterLots
import com.example.model.resolveLotAnimals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DistributionLotsTest {

    private lateinit var db: LocalLivestockDatabase
    private lateinit var repo: LocalLivestockRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LocalLivestockDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = LocalLivestockRepository(db.dao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun resolveAndFilterLots_matchesNameLocationDateAndAnimal() {
        val animals = listOf(
            Animal(id = "a1", arete = "101", nombre = "Luna", raza = "Brahman"),
            Animal(id = "a2", arete = "202", nombre = "Toro Rey", raza = "Gyr"),
            Animal(id = "a3", arete = "303", nombre = "Estrella", raza = "Angus")
        )
        val lotNorte = LotRecord(
            id = "l1",
            nombre = "Lote Norte",
            ubicacion = "Potrero El Ceibo",
            fecha = "2026-12-20",
            animalIds = listOf("a1", "a2", "missing"),
            notas = "Pastoreo rotativo"
        )
        val lotSur = LotRecord(
            id = "l2",
            nombre = "Destete Sur",
            ubicacion = "Corral Central",
            fecha = "2026-12-28",
            animalIds = listOf("a3")
        )
        val lots = listOf(lotNorte, lotSur)

        assertEquals(listOf("a1", "a2"), resolveLotAnimals(lotNorte, animals).map { it.id })
        assertEquals(listOf("l1"), filterLots(lots, animals, "ceibo").map { it.id })
        assertEquals(listOf("l1"), filterLots(lots, animals, "101").map { it.id })
        assertEquals(listOf("l2"), filterLots(lots, animals, "estrella").map { it.id })
        assertEquals(listOf("l2"), filterLots(lots, animals, "2026-12-28").map { it.id })
        assertEquals(2, filterLots(lots, animals, "").size)
    }

    @Test
    fun stringListJson_roundTripsAndDeduplicates() {
        val encoded = encodeStringListJson(listOf(" a1 ", "a2", "a1", "", "a3"))
        assertEquals(listOf("a1", "a2", "a3"), decodeStringListJson(encoded))
        assertEquals(emptyList<String>(), decodeStringListJson(""))
    }

    @Test
    fun driveBackupPayload_roundTripsLotsAndHandlesLegacyJson() {
        val lot = LotRecord(
            id = "lot-1",
            nombre = "Lote Engorde A",
            ubicacion = "Potrero San Miguel",
            fecha = "2026-12-29",
            animalIds = listOf("a1", "a2", "a1"),
            notas = "Con acceso a sombra"
        )
        val payload = buildDriveBackupPayload(
            animals = emptyList(),
            vaccinations = emptyList(),
            weights = emptyList(),
            inseminations = emptyList(),
            pregnancies = emptyList(),
            calvings = emptyList(),
            sourceMode = "local",
            lots = listOf(lot)
        )
        assertEquals(1, payload.totalRecordCount())

        val json = serializeBackupPayload(payload)
        val parsed = parseBackupPayload(json)
        assertNotNull(parsed)
        val restoredLots = parsed!!.toDomainLists().lots
        assertEquals(1, restoredLots.size)
        assertEquals("Lote Engorde A", restoredLots.first().nombre)
        assertEquals("Potrero San Miguel", restoredLots.first().ubicacion)
        assertEquals("2026-12-29", restoredLots.first().fecha)
        assertEquals(listOf("a1", "a2"), restoredLots.first().animalIds)
        assertEquals("Con acceso a sombra", restoredLots.first().notas)

        val legacyJson = """{"version":1,"exportedAtIso":"2026-10-01T00:00:00Z","sourceMode":"local"}"""
        val legacyParsed = parseBackupPayload(legacyJson)
        assertNotNull(legacyParsed)
        assertTrue(legacyParsed!!.lots.isEmpty())
    }

    @Test
    fun localRepository_persistsUpdatesAndDeletesLots() = runBlocking {
        val savedId = repo.saveLot(
            LotRecord(
                nombre = "Lote Cría",
                ubicacion = "Manga 2",
                fecha = "2026-12-29",
                animalIds = listOf("a1", "a2", "a1"),
                notas = "Control inicial"
            )
        ).getOrThrow()

        val afterInsert = repo.observeLots().first()
        assertEquals(1, afterInsert.size)
        assertEquals(savedId, afterInsert.first().id)
        assertEquals("Lote Cría", afterInsert.first().nombre)
        assertEquals("Manga 2", afterInsert.first().ubicacion)
        assertEquals("2026-12-29", afterInsert.first().fecha)
        assertEquals(listOf("a1", "a2"), afterInsert.first().animalIds)

        repo.saveLot(
            afterInsert.first().copy(
                nombre = "Lote Cría Actualizado",
                animalIds = listOf("a1", "a3")
            )
        ).getOrThrow()
        val afterUpdate = repo.observeLots().first()
        assertEquals("Lote Cría Actualizado", afterUpdate.first().nombre)
        assertEquals(listOf("a1", "a3"), afterUpdate.first().animalIds)

        repo.deleteLot(savedId).getOrThrow()
        assertTrue(repo.observeLots().first().isEmpty())
    }
}

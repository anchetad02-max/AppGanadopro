package com.example

import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import com.example.data.BullImageMatchLevel
import com.example.data.BullImageSearchClient
import com.example.data.RawImageCandidate
import com.example.data.StrawCatalogStore
import com.example.model.InseminationRecord
import com.example.model.StrawCatalogItem
import com.example.model.buildStrawRegistry
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BullImageSearchClientTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        StrawCatalogStore.clearAll(context)
    }

    @Test
    fun buildSearchQueries_targetsOfficialStudAndExactCodeWithoutGenericFallbacks() {
        val queries = BullImageSearchClient.buildSearchQueries(
            codigo = "7HO15085",
            nombre = "Parfect",
            raza = "Holstein"
        )
        assertEquals("site:selectsires.com \"7HO15085\"", queries[0])
        assertTrue(queries.contains("\"7HO15085\" Parfect Holstein bull"))
        assertTrue(queries.contains("\"Parfect\" Holstein bull"))
        assertFalse(queries.any { it.equals("Bos taurus bull", ignoreCase = true) })
        assertFalse(queries.any { it.equals("dairy bull", ignoreCase = true) })
    }

    @Test
    fun scoreCandidate_acceptsExactNaabCodeAndRejectsConflictingCode() {
        val exact = BullImageSearchClient.scoreCandidate(
            candidate = RawImageCandidate(
                imageUrl = "https://www.selectsires.com/images/bulls/007HO15085.jpg",
                title = "007HO15085 Parfect - Holstein Bull",
                sourcePageUrl = "https://www.selectsires.com/sire/7HO15085",
                width = 640,
                height = 480
            ),
            codigo = "7HO15085",
            nombre = "Parfect",
            raza = "Holstein"
        )
        assertNotNull(exact)
        assertEquals(BullImageMatchLevel.EXACT_CODE, exact?.matchLevel)
        assertEquals("selectsires.com", exact?.sourceDomain)

        val wrongBull = BullImageSearchClient.scoreCandidate(
            candidate = RawImageCandidate(
                imageUrl = "https://www.selectsires.com/images/bulls/007HO99999.jpg",
                title = "007HO99999 Parfect Son - Holstein Bull",
                sourcePageUrl = "https://www.selectsires.com/sire/7HO99999",
                width = 640,
                height = 480
            ),
            codigo = "7HO15085",
            nombre = "Parfect",
            raza = "Holstein"
        )
        assertNull(wrongBull)
    }

    @Test
    fun scoreCandidate_rejectsGenericUnrelatedBullPhoto() {
        val unrelated = BullImageSearchClient.scoreCandidate(
            candidate = RawImageCandidate(
                imageUrl = "https://upload.wikimedia.org/wikipedia/commons/a/ab/Brahman_bull.jpg",
                title = "File:Brahman bull pasture.jpg",
                sourcePageUrl = "https://commons.wikimedia.org/wiki/File:Brahman_bull.jpg",
                width = 800,
                height = 600
            ),
            codigo = "PJ-205",
            nombre = "Rey del Valle",
            raza = "Brahman Gris"
        )
        assertNull(unrelated)
    }

    @Test
    fun scoreCandidate_acceptsStrongNameAndBreedMatchWhenNoCodeConflict() {
        val match = BullImageSearchClient.scoreCandidate(
            candidate = RawImageCandidate(
                imageUrl = "https://example-ranch.com/bulls/rey-del-valle.jpg",
                title = "Toro Rey del Valle Brahman Gris",
                sourcePageUrl = "https://example-ranch.com/ganado/rey-del-valle",
                width = 700,
                height = 500
            ),
            codigo = "PJ-205",
            nombre = "Rey del Valle",
            raza = "Brahman Gris"
        )
        assertNotNull(match)
        assertEquals(BullImageMatchLevel.NAME_AND_BREED, match?.matchLevel)
    }

    @Test
    fun isSafeHttpsImageUrl_allowsOnlyHttpsRasterImages() {
        assertTrue(BullImageSearchClient.isSafeHttpsImageUrl("https://www.absglobal.com/bulls/29HO19849.jpg"))
        assertFalse(BullImageSearchClient.isSafeHttpsImageUrl("http://www.absglobal.com/bulls/29HO19849.jpg"))
        assertFalse(BullImageSearchClient.isSafeHttpsImageUrl("https://example.com/logo.svg"))
        assertFalse(BullImageSearchClient.isSafeHttpsImageUrl("javascript:alert(1)"))
        assertFalse(BullImageSearchClient.isSafeHttpsImageUrl(""))
    }

    @Test
    fun extractDuckDuckGoVqdAndParseResults_worksCorrectly() {
        val html = """<script>var vqd='4-12345678901234567890';</script>"""
        assertEquals("4-12345678901234567890", BullImageSearchClient.extractDuckDuckGoVqd(html))

        val json = """
            {
              "results": [
                {
                  "image": "https://bullsearch.altagenetics.com/photos/11HO15981.jpg",
                  "thumbnail": "https://tse1.mm.bing.net/th?id=OIP.123",
                  "title": "11HO15981 Holstein Sire",
                  "url": "https://bullsearch.altagenetics.com/bull/11HO15981",
                  "width": 640,
                  "height": 480
                },
                {
                  "image": "http://insecure.example.com/bull.jpg",
                  "thumbnail": "https://tse1.mm.bing.net/th?id=OIP.456",
                  "title": "Fallback Thumb",
                  "url": "https://example.com/bull",
                  "width": 300,
                  "height": 200
                }
              ]
            }
        """.trimIndent()
        val parsed = BullImageSearchClient.parseDuckDuckGoImageResults(json)
        assertEquals(2, parsed.size)
        assertEquals("https://bullsearch.altagenetics.com/photos/11HO15981.jpg", parsed[0].imageUrl)
        assertEquals("https://tse1.mm.bing.net/th?id=OIP.456", parsed[1].imageUrl)
    }

    @Test
    fun strawCatalogStore_clearsLegacyV1ImagesAndPersistsV2Urls() {
        val prefs = context.getSharedPreferences("ganadopro_straw_catalog", Context.MODE_PRIVATE)
        val legacyItem = JSONArray().put(
            JSONObject().apply {
                put("codigo", "PJ-101")
                put("nombre", "Titan")
                put("raza", "Brahman")
                put("cantidad", 5)
                put("fechaRegistro", "2026-03-01")
                put("imageUrl", "https://upload.wikimedia.org/old-random-bull.jpg")
            }
        )
        prefs.edit {
            putString("items_json", legacyItem.toString())
            putString("image_urls_json", JSONObject().put("PJ-101", "https://upload.wikimedia.org/old-random-bull.jpg").toString())
            putInt("image_cache_version", 1)
        }

        // First read migrates v1 -> v2 and clears old unverified URLs
        assertEquals("", StrawCatalogStore.readAll(context).first().imageUrl)
        assertTrue(StrawCatalogStore.readImageCache(context).isEmpty())

        // Saving verified v2 URL persists cleanly
        val titanUrl = "https://www.absglobal.com/photos/titan.jpg"
        StrawCatalogStore.saveImageUrl(context, "pj-101", titanUrl)
        StrawCatalogStore.addOrUpdate(
            context = context,
            item = StrawCatalogItem(
                codigo = "PJ-999",
                nombre = "Lider",
                raza = "Holstein",
                cantidad = 2,
                fechaRegistro = "2026-04-01"
            )
        )
        val catalog = StrawCatalogStore.readAll(context)
        val cache = StrawCatalogStore.readImageCache(context)
        val registry = buildStrawRegistry(
            inseminations = listOf(
                InseminationRecord(
                    id = "ins-1",
                    vacaId = "v1",
                    vacaArete = "01",
                    vacaNombre = "Lola",
                    fechaInseminacion = "2026-04-01",
                    codigoPajilla = "PJ-101",
                    toroRaza = "Brahman"
                )
            ),
            catalogItems = catalog,
            cachedImageUrls = cache
        )
        assertEquals(titanUrl, registry.first { it.codigo == "PJ-101" }.imageUrl)
    }
}

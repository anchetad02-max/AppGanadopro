package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.BullImageSearchClient
import com.example.data.StrawCatalogStore
import com.example.model.InseminationRecord
import com.example.model.StrawCatalogItem
import com.example.model.buildStrawRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun buildSearchQueries_prioritizesCodeNameAndSimplifiedBreed() {
        val queries = BullImageSearchClient.buildSearchQueries(
            codigo = "PJ-205",
            nombre = "Rey del Valle",
            raza = "Brahman Gris"
        )
        assertEquals("PJ-205 Rey del Valle bull", queries[0])
        assertEquals("Rey del Valle Brahman Gris bull", queries[1])
        assertTrue(queries.contains("Brahman Gris bull"))
        assertTrue(queries.contains("Brahman bull"))
        assertTrue(queries.contains("Bos taurus bull"))
    }

    @Test
    fun isSafeHttpsImageUrl_allowsOnlyHttpsUrls() {
        assertTrue(BullImageSearchClient.isSafeHttpsImageUrl("https://upload.wikimedia.org/wikipedia/commons/a/ab/Bull.jpg"))
        assertFalse(BullImageSearchClient.isSafeHttpsImageUrl("http://upload.wikimedia.org/wikipedia/commons/a/ab/Bull.jpg"))
        assertFalse(BullImageSearchClient.isSafeHttpsImageUrl("javascript:alert(1)"))
        assertFalse(BullImageSearchClient.isSafeHttpsImageUrl("file:///sdcard/bull.jpg"))
        assertFalse(BullImageSearchClient.isSafeHttpsImageUrl(""))
    }

    @Test
    fun parseWikimediaImageUrls_filtersInvalidItemsAndOrdersByIndex() {
        val sampleJson = """
            {
              "query": {
                "pages": {
                  "10": {
                    "index": 3,
                    "title": "File:Brahman bull pasture.jpg",
                    "imageinfo": [
                      {
                        "url": "https://upload.wikimedia.org/orig/brahman.jpg",
                        "thumburl": "https://upload.wikimedia.org/thumb/brahman-640.jpg",
                        "mime": "image/jpeg"
                      }
                    ]
                  },
                  "20": {
                    "index": 1,
                    "title": "File:Ranch logo bull.png",
                    "imageinfo": [
                      {
                        "url": "https://upload.wikimedia.org/orig/logo.png",
                        "mime": "image/png"
                      }
                    ]
                  },
                  "30": {
                    "index": 2,
                    "title": "File:Red bull diagram.svg",
                    "imageinfo": [
                      {
                        "url": "https://upload.wikimedia.org/orig/diagram.svg",
                        "mime": "image/svg+xml"
                      }
                    ]
                  },
                  "40": {
                    "index": 4,
                    "title": "File:Insecure bull.jpg",
                    "imageinfo": [
                      {
                        "url": "http://example.com/bull.jpg",
                        "mime": "image/jpeg"
                      }
                    ]
                  },
                  "50": {
                    "index": 1,
                    "title": "File:Holstein dairy bull.png",
                    "imageinfo": [
                      {
                        "url": "https://upload.wikimedia.org/orig/holstein.png",
                        "mime": "image/png"
                      }
                    ]
                  }
                }
              }
            }
        """.trimIndent()

        val urls = BullImageSearchClient.parseWikimediaImageUrls(sampleJson)
        assertEquals(
            listOf(
                "https://upload.wikimedia.org/orig/holstein.png",
                "https://upload.wikimedia.org/thumb/brahman-640.jpg"
            ),
            urls
        )
    }

    @Test
    fun strawCatalogStore_persistsCachedImageUrlsAndMergesIntoRegistry() {
        StrawCatalogStore.addOrUpdate(
            context = context,
            item = StrawCatalogItem(
                codigo = "PJ-101",
                nombre = "Titan",
                raza = "Brahman",
                cantidad = 5,
                fechaRegistro = "2026-03-01"
            )
        )
        val titanUrl = "https://upload.wikimedia.org/thumb/titan.jpg"
        val historyUrl = "https://upload.wikimedia.org/thumb/hist.jpg"

        StrawCatalogStore.saveImageUrl(context, "pj-101", titanUrl)
        StrawCatalogStore.saveImageUrl(context, "PJ-999", historyUrl)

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
                    codigoPajilla = "PJ-999",
                    toroRaza = "Holstein"
                )
            ),
            catalogItems = catalog,
            cachedImageUrls = cache
        )

        val catalogEntry = registry.first { it.codigo == "PJ-101" }
        val historyEntry = registry.first { it.codigo == "PJ-999" }
        assertEquals(titanUrl, catalogEntry.imageUrl)
        assertEquals(historyUrl, historyEntry.imageUrl)
        assertFalse(historyEntry.inCatalog)
    }
}

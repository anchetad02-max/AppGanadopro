package com.example

import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import com.example.data.BullPhotoStorage
import com.example.data.StrawCatalogStore
import com.example.model.StrawCatalogItem
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BullPhotoStorageTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        StrawCatalogStore.clearAll(context)
    }

    @Test
    fun computeScaledDimensions_preservesAspectRatioAndNeverUpscales() {
        assertEquals(960 to 720, BullPhotoStorage.computeScaledDimensions(4000, 3000, 960))
        assertEquals(720 to 960, BullPhotoStorage.computeScaledDimensions(3000, 4000, 960))
        assertEquals(640 to 480, BullPhotoStorage.computeScaledDimensions(640, 480, 960))
        assertEquals(960 to 960, BullPhotoStorage.computeScaledDimensions(1920, 1920, 960))
    }

    @Test
    fun calculateInSampleSize_returnsPowerOfTwoSubsampling() {
        assertEquals(1, BullPhotoStorage.calculateInSampleSize(800, 600, 960))
        assertEquals(4, BullPhotoStorage.calculateInSampleSize(4000, 3000, 960))
        assertEquals(8, BullPhotoStorage.calculateInSampleSize(8000, 6000, 960))
    }

    @Test
    fun formatFileSize_formatsKilobytesAndMegabytes() {
        assertEquals("0 KB", BullPhotoStorage.formatFileSize(0L))
        assertEquals("1 KB", BullPhotoStorage.formatFileSize(512L))
        assertEquals("84 KB", BullPhotoStorage.formatFileSize(84L * 1024L))
        assertEquals("2.5 MB", BullPhotoStorage.formatFileSize((2.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun isValidLocalPhotoPath_acceptsOnlyNonEmptyFilesInsidePhotosDir() {
        val validFile = createSamplePhoto("bull_photo_valid.webp")
        val outsideFile = File(context.filesDir, "outside.webp").apply {
            writeBytes(byteArrayOf(1, 2, 3, 4))
        }
        val emptyFile = File(BullPhotoStorage.photosDir(context), "empty.webp").apply {
            writeBytes(byteArrayOf())
        }
        val traversalPath = BullPhotoStorage.photosDir(context).absolutePath + "/../outside.webp"

        assertTrue(BullPhotoStorage.isValidLocalPhotoPath(context, validFile.absolutePath))
        assertFalse(BullPhotoStorage.isValidLocalPhotoPath(context, outsideFile.absolutePath))
        assertFalse(BullPhotoStorage.isValidLocalPhotoPath(context, emptyFile.absolutePath))
        assertFalse(BullPhotoStorage.isValidLocalPhotoPath(context, traversalPath))
        assertFalse(BullPhotoStorage.isValidLocalPhotoPath(context, "https://example.com/bull.jpg"))
        assertFalse(BullPhotoStorage.isValidLocalPhotoPath(context, "http://example.com/bull.jpg"))
        assertFalse(BullPhotoStorage.isValidLocalPhotoPath(context, "content://media/external/images/1"))
        assertFalse(BullPhotoStorage.isValidLocalPhotoPath(context, "file://${validFile.absolutePath}"))
        assertFalse(BullPhotoStorage.isValidLocalPhotoPath(context, ""))

        outsideFile.delete()
    }

    @Test
    fun strawCatalogStore_migratesV2ToV3ClearingRemoteUrls() {
        val prefs = context.getSharedPreferences("ganadopro_straw_catalog", Context.MODE_PRIVATE)
        val v2Items = JSONArray().put(
            JSONObject().apply {
                put("codigo", "PJ-101")
                put("nombre", "Titan")
                put("raza", "Brahman")
                put("cantidad", 5)
                put("fechaRegistro", "2026-03-01")
                put("imageUrl", "https://www.selectsires.com/photos/titan.jpg")
            }
        )
        prefs.edit {
            putString("items_json", v2Items.toString())
            putString(
                "image_urls_json",
                JSONObject().put("PJ-101", "https://www.selectsires.com/photos/titan.jpg").toString()
            )
            putInt("image_cache_version", 2)
        }

        val migrated = StrawCatalogStore.readAll(context)
        assertEquals(1, migrated.size)
        assertEquals("", migrated.first().imageUrl)
        assertFalse(prefs.contains("image_urls_json"))
        assertEquals(3, prefs.getInt("image_cache_version", 0))
    }

    @Test
    fun strawCatalogStore_replacesClearsAndDeletesLocalPhotoFiles() {
        val photo1 = createSamplePhoto("bull_photo_1.webp")
        val photo2 = createSamplePhoto("bull_photo_2.webp")

        StrawCatalogStore.addOrUpdate(
            context = context,
            item = StrawCatalogItem(
                codigo = "PJ-201",
                nombre = "Monarca",
                raza = "Brahman Gris",
                cantidad = 4,
                fechaRegistro = "2026-04-01",
                imageUrl = photo1.absolutePath
            )
        )
        assertEquals(photo1.absolutePath, StrawCatalogStore.readAll(context).single().imageUrl)

        // Updating stock without providing a new image preserves existing photo
        StrawCatalogStore.addOrUpdate(
            context = context,
            item = StrawCatalogItem(
                codigo = "PJ-201",
                nombre = "Monarca",
                raza = "Brahman Gris",
                cantidad = 2,
                fechaRegistro = "2026-04-01",
                imageUrl = ""
            ),
            addToExistingQuantity = true,
            clearImageIfBlank = false
        )
        assertTrue(photo1.exists())
        assertEquals(photo1.absolutePath, StrawCatalogStore.readAll(context).single().imageUrl)

        // Replacing photo deletes old file
        StrawCatalogStore.addOrUpdate(
            context = context,
            item = StrawCatalogItem(
                codigo = "PJ-201",
                nombre = "Monarca",
                raza = "Brahman Gris",
                cantidad = 6,
                fechaRegistro = "2026-04-01",
                imageUrl = photo2.absolutePath
            )
        )
        assertFalse(photo1.exists())
        assertTrue(photo2.exists())
        assertEquals(photo2.absolutePath, StrawCatalogStore.readAll(context).single().imageUrl)

        // Removing image explicitly clears path and deletes file
        StrawCatalogStore.addOrUpdate(
            context = context,
            item = StrawCatalogItem(
                codigo = "PJ-201",
                nombre = "Monarca",
                raza = "Brahman Gris",
                cantidad = 6,
                fechaRegistro = "2026-04-01",
                imageUrl = ""
            ),
            clearImageIfBlank = true
        )
        assertFalse(photo2.exists())
        assertEquals("", StrawCatalogStore.readAll(context).single().imageUrl)

        // Removing straw deletes its photo file
        val photo3 = createSamplePhoto("bull_photo_3.webp")
        StrawCatalogStore.addOrUpdate(
            context = context,
            item = StrawCatalogItem(
                codigo = "PJ-202",
                nombre = "Sultan",
                raza = "Holstein",
                cantidad = 1,
                fechaRegistro = "2026-04-02",
                imageUrl = photo3.absolutePath
            )
        )
        StrawCatalogStore.remove(context, "PJ-202")
        assertFalse(photo3.exists())

        // clearAll removes remaining files inside bull_photos/
        val photo4 = createSamplePhoto("bull_photo_4.webp")
        assertTrue(photo4.exists())
        StrawCatalogStore.clearAll(context)
        assertFalse(photo4.exists())
    }

    private fun createSamplePhoto(name: String): File =
        File(BullPhotoStorage.photosDir(context), name).apply {
            writeBytes(byteArrayOf(0x52, 0x49, 0x46, 0x46, 1, 2, 3, 4))
        }
}

package com.example.data

import android.content.Context
import androidx.core.content.edit
import com.example.model.StrawCatalogItem
import com.example.model.normalizeStrawCode
import org.json.JSONArray
import org.json.JSONObject

object StrawCatalogStore {
    private const val PREFS_NAME = "ganadopro_straw_catalog"
    private const val KEY_ITEMS = "items_json"
    private const val KEY_IMAGE_URLS = "image_urls_json"
    private const val KEY_IMAGE_CACHE_VERSION = "image_cache_version"
    private const val CURRENT_IMAGE_CACHE_VERSION = 2

    private fun ensureCurrentImageCacheVersion(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedVersion = prefs.getInt(KEY_IMAGE_CACHE_VERSION, 1)
        if (savedVersion < CURRENT_IMAGE_CACHE_VERSION) {
            val rawItems = prefs.getString(KEY_ITEMS, null).orEmpty()
            val cleanedItemsJson = if (rawItems.isNotBlank()) {
                runCatching {
                    val arr = JSONArray(rawItems)
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        obj.put("imageUrl", "")
                    }
                    arr.toString()
                }.getOrDefault(rawItems)
            } else null

            prefs.edit {
                remove(KEY_IMAGE_URLS)
                if (cleanedItemsJson != null) {
                    putString(KEY_ITEMS, cleanedItemsJson)
                }
                putInt(KEY_IMAGE_CACHE_VERSION, CURRENT_IMAGE_CACHE_VERSION)
            }
        }
    }

    fun readAll(context: Context): List<StrawCatalogItem> {
        ensureCurrentImageCacheVersion(context)
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ITEMS, null)
            .orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val code = obj.optString("codigo", "").trim().take(40)
                    if (code.isNotEmpty()) {
                        val nombre = obj.optString("nombre", "").trim().take(80)
                        val raza = obj.optString("raza", "").trim().take(60)
                        val legacyBull = obj.optString("toroRaza", "").trim().take(80)
                        val cantidad = obj.optInt("cantidad", 0).coerceAtLeast(0)
                        val fechaRegistro = obj.optString("fechaRegistro", "").trim().take(20)
                        val imageUrl = obj.optString("imageUrl", "").trim().take(500)
                        add(
                            StrawCatalogItem(
                                codigo = code,
                                nombre = nombre,
                                raza = raza,
                                toroRaza = legacyBull,
                                toroPureza = obj.optString("toroPureza", "").trim().take(50),
                                cantidad = cantidad,
                                fechaRegistro = fechaRegistro,
                                imageUrl = imageUrl
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun readImageCache(context: Context): Map<String, String> {
        ensureCurrentImageCacheVersion(context)
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_IMAGE_URLS, null)
            .orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val rawKey = keys.next()
                    val normalizedKey = normalizeStrawCode(rawKey)
                    val url = obj.optString(rawKey, "").trim().take(500)
                    if (normalizedKey.isNotEmpty() && url.startsWith("https://", ignoreCase = true)) {
                        put(normalizedKey, url)
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun saveImageUrl(context: Context, codigo: String, imageUrl: String): Pair<List<StrawCatalogItem>, Map<String, String>> {
        val normalized = normalizeStrawCode(codigo)
        val cleanUrl = imageUrl.trim().take(500)
        if (normalized.isEmpty() || !cleanUrl.startsWith("https://", ignoreCase = true)) {
            return readAll(context) to readImageCache(context)
        }
        val cache = readImageCache(context).toMutableMap()
        cache[normalized] = cleanUrl
        persistImageCache(context, cache)

        val existing = readAll(context).toMutableList()
        val index = existing.indexOfFirst { normalizeStrawCode(it.codigo) == normalized }
        if (index >= 0) {
            existing[index] = existing[index].copy(imageUrl = cleanUrl)
            persist(context, existing)
        }
        return existing to cache
    }

    fun addOrUpdate(
        context: Context,
        item: StrawCatalogItem,
        addToExistingQuantity: Boolean = false
    ): List<StrawCatalogItem> {
        val cleanCode = item.codigo.trim().take(40)
        if (cleanCode.isEmpty()) return readAll(context)
        val normalized = normalizeStrawCode(cleanCode)
        val existing = readAll(context).toMutableList()
        val index = existing.indexOfFirst { normalizeStrawCode(it.codigo) == normalized }
        val cleanName = item.nombre.trim().take(80)
        val cleanBreed = item.raza.trim().take(60)
        val cleanLegacy = item.toroRaza.trim().take(80).ifBlank {
            listOf(cleanName, cleanBreed).filter { it.isNotEmpty() }.joinToString(" - ").take(80)
        }
        val cleanPurity = item.toroPureza.trim().take(50)
        val cleanQty = item.cantidad.coerceAtLeast(0)
        val cleanDate = item.fechaRegistro.trim().take(20)
        val cleanImage = item.imageUrl.trim().take(500)
            .takeIf { it.startsWith("https://", ignoreCase = true) }
            .orEmpty()

        if (index >= 0) {
            val prev = existing[index]
            val mergedName = cleanName.ifBlank { prev.nombre }
            val mergedBreed = cleanBreed.ifBlank { prev.raza }
            val mergedLegacy = cleanLegacy.ifBlank {
                listOf(mergedName, mergedBreed).filter { it.isNotEmpty() }.joinToString(" - ").take(80)
            }.ifBlank { prev.toroRaza }
            val mergedQty = if (addToExistingQuantity) {
                (prev.cantidad.coerceAtLeast(0) + cleanQty).coerceAtLeast(0)
            } else {
                cleanQty
            }
            val mergedDate = cleanDate.ifBlank { prev.fechaRegistro }
            val mergedImage = cleanImage.ifBlank { prev.imageUrl }
            existing[index] = StrawCatalogItem(
                codigo = cleanCode,
                nombre = mergedName,
                raza = mergedBreed,
                toroRaza = mergedLegacy,
                toroPureza = cleanPurity.ifBlank { prev.toroPureza },
                cantidad = mergedQty,
                fechaRegistro = mergedDate,
                imageUrl = mergedImage
            )
        } else {
            existing.add(
                StrawCatalogItem(
                    codigo = cleanCode,
                    nombre = cleanName,
                    raza = cleanBreed,
                    toroRaza = cleanLegacy,
                    toroPureza = cleanPurity,
                    cantidad = cleanQty,
                    fechaRegistro = cleanDate,
                    imageUrl = cleanImage
                )
            )
        }
        if (cleanImage.isNotEmpty()) {
            val cache = readImageCache(context).toMutableMap()
            cache[normalized] = cleanImage
            persistImageCache(context, cache)
        }
        persist(context, existing)
        return existing
    }

    fun consumeBatch(
        context: Context,
        countsByNormalizedCode: Map<String, Int>
    ): List<StrawCatalogItem> {
        if (countsByNormalizedCode.isEmpty()) return readAll(context)
        val existing = readAll(context).toMutableList()
        var changed = false
        for (i in existing.indices) {
            val item = existing[i]
            val delta = countsByNormalizedCode[normalizeStrawCode(item.codigo)] ?: 0
            if (delta > 0) {
                val updatedQty = (item.cantidad - delta).coerceAtLeast(0)
                if (updatedQty != item.cantidad) {
                    existing[i] = item.copy(cantidad = updatedQty)
                    changed = true
                }
            }
        }
        if (changed) {
            persist(context, existing)
        }
        return existing
    }

    fun restore(
        context: Context,
        codigo: String,
        amount: Int = 1
    ): List<StrawCatalogItem> {
        val cleanAmount = amount.coerceAtLeast(0)
        val normalized = normalizeStrawCode(codigo)
        if (normalized.isEmpty() || cleanAmount == 0) return readAll(context)
        val existing = readAll(context).toMutableList()
        val index = existing.indexOfFirst { normalizeStrawCode(it.codigo) == normalized }
        if (index >= 0) {
            val prev = existing[index]
            existing[index] = prev.copy(cantidad = (prev.cantidad.coerceAtLeast(0) + cleanAmount))
            persist(context, existing)
        }
        return existing
    }

    fun remove(context: Context, codigo: String): List<StrawCatalogItem> {
        val normalized = normalizeStrawCode(codigo)
        val updated = readAll(context).filterNot { normalizeStrawCode(it.codigo) == normalized }
        persist(context, updated)
        return updated
    }

    fun clearAll(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit { clear() }
    }

    private fun persist(context: Context, items: List<StrawCatalogItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("codigo", item.codigo)
                    put("nombre", item.nombre)
                    put("raza", item.raza)
                    put("toroRaza", item.toroRaza)
                    put("toroPureza", item.toroPureza)
                    put("cantidad", item.cantidad.coerceAtLeast(0))
                    put("fechaRegistro", item.fechaRegistro)
                    put("imageUrl", item.imageUrl)
                }
            )
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit { putString(KEY_ITEMS, arr.toString()) }
    }

    private fun persistImageCache(context: Context, cache: Map<String, String>) {
        val obj = JSONObject()
        cache.forEach { (key, url) ->
            if (key.isNotBlank() && url.startsWith("https://", ignoreCase = true)) {
                obj.put(key, url)
            }
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit { putString(KEY_IMAGE_URLS, obj.toString()) }
    }
}

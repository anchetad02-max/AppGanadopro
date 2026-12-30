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

    fun readAll(context: Context): List<StrawCatalogItem> {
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
                        add(
                            StrawCatalogItem(
                                codigo = code,
                                toroRaza = obj.optString("toroRaza", "").trim().take(80),
                                toroPureza = obj.optString("toroPureza", "").trim().take(50)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun addOrUpdate(context: Context, item: StrawCatalogItem): List<StrawCatalogItem> {
        val cleanCode = item.codigo.trim().take(40)
        if (cleanCode.isEmpty()) return readAll(context)
        val normalized = normalizeStrawCode(cleanCode)
        val existing = readAll(context).toMutableList()
        val index = existing.indexOfFirst { normalizeStrawCode(it.codigo) == normalized }
        val sanitized = StrawCatalogItem(
            codigo = cleanCode,
            toroRaza = item.toroRaza.trim().take(80),
            toroPureza = item.toroPureza.trim().take(50)
        )
        if (index >= 0) {
            val prev = existing[index]
            existing[index] = StrawCatalogItem(
                codigo = sanitized.codigo,
                toroRaza = sanitized.toroRaza.ifBlank { prev.toroRaza },
                toroPureza = sanitized.toroPureza.ifBlank { prev.toroPureza }
            )
        } else {
            existing.add(sanitized)
        }
        persist(context, existing)
        return existing
    }

    fun remove(context: Context, codigo: String): List<StrawCatalogItem> {
        val normalized = normalizeStrawCode(codigo)
        val updated = readAll(context).filterNot { normalizeStrawCode(it.codigo) == normalized }
        persist(context, updated)
        return updated
    }

    private fun persist(context: Context, items: List<StrawCatalogItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("codigo", item.codigo)
                    put("toroRaza", item.toroRaza)
                    put("toroPureza", item.toroPureza)
                }
            )
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit { putString(KEY_ITEMS, arr.toString()) }
    }
}

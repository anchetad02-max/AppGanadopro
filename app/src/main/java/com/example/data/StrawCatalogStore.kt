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
                        val nombre = obj.optString("nombre", "").trim().take(80)
                        val raza = obj.optString("raza", "").trim().take(60)
                        val legacyBull = obj.optString("toroRaza", "").trim().take(80)
                        val cantidad = obj.optInt("cantidad", 0).coerceAtLeast(0)
                        val fechaRegistro = obj.optString("fechaRegistro", "").trim().take(20)
                        add(
                            StrawCatalogItem(
                                codigo = code,
                                nombre = nombre,
                                raza = raza,
                                toroRaza = legacyBull,
                                toroPureza = obj.optString("toroPureza", "").trim().take(50),
                                cantidad = cantidad,
                                fechaRegistro = fechaRegistro
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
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
            existing[index] = StrawCatalogItem(
                codigo = cleanCode,
                nombre = mergedName,
                raza = mergedBreed,
                toroRaza = mergedLegacy,
                toroPureza = cleanPurity.ifBlank { prev.toroPureza },
                cantidad = mergedQty,
                fechaRegistro = mergedDate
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
                    fechaRegistro = cleanDate
                )
            )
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
                }
            )
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit { putString(KEY_ITEMS, arr.toString()) }
    }
}

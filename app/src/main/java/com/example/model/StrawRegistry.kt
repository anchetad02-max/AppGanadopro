package com.example.model

import java.util.Locale

data class StrawCatalogItem(
    val codigo: String,
    val nombre: String = "",
    val raza: String = "",
    val toroRaza: String = "",
    val toroPureza: String = "",
    val cantidad: Int = 0,
    val fechaRegistro: String = "",
    val imageUrl: String = ""
)

data class StrawRegistryEntry(
    val codigo: String,
    val nombre: String = "",
    val raza: String = "",
    val toroRaza: String = "",
    val toroPureza: String = "",
    val cantidadDisponible: Int = 0,
    val fechaRegistro: String = "",
    val imageUrl: String = "",
    val usageCount: Int = 0,
    val lastUsedDate: String = "",
    val servedCowLabels: List<String> = emptyList(),
    val inCatalog: Boolean = false
) {
    val isUsed: Boolean
        get() = usageCount > 0

    val isAvailable: Boolean
        get() = cantidadDisponible > 0

    val displayName: String
        get() = nombre.trim().ifBlank { toroRaza.trim() }

    val displayBreed: String
        get() = raza.trim()

    fun displayBullLabel(): String = buildList {
        val cleanName = nombre.trim()
        val cleanBreed = raza.trim()
        if (cleanName.isNotEmpty()) add(cleanName)
        if (cleanBreed.isNotEmpty() && !cleanName.equals(cleanBreed, ignoreCase = true)) {
            add(cleanBreed)
        }
    }.joinToString(" - ").ifBlank { toroRaza.trim() }
}

data class StrawBreedSummary(
    val raza: String,
    val totalAvailable: Int,
    val totalUsed: Int,
    val codeCount: Int
)

fun normalizeStrawCode(raw: String): String =
    raw.trim().uppercase(Locale.getDefault())

fun buildStrawRegistry(
    inseminations: List<InseminationRecord>,
    catalogItems: List<StrawCatalogItem> = emptyList(),
    cachedImageUrls: Map<String, String> = emptyMap()
): List<StrawRegistryEntry> {
    val normalizedImageCache = cachedImageUrls.entries.associate { (k, v) ->
        normalizeStrawCode(k) to v.trim()
    }
    val catalogByKey = LinkedHashMap<String, StrawCatalogItem>()
    catalogItems.forEach { item ->
        val cleanCode = item.codigo.trim().take(40)
        if (cleanCode.isNotEmpty()) {
            val key = normalizeStrawCode(cleanCode)
            val cleanName = item.nombre.trim().take(80)
            val cleanBreed = item.raza.trim().take(60)
            val cleanLegacy = item.toroRaza.trim().take(80).ifBlank {
                listOf(cleanName, cleanBreed).filter { it.isNotEmpty() }.joinToString(" - ").take(80)
            }
            val cleanImage = item.imageUrl.trim().take(500)
                .ifBlank { normalizedImageCache[key].orEmpty().take(500) }
            catalogByKey[key] = StrawCatalogItem(
                codigo = cleanCode,
                nombre = cleanName,
                raza = cleanBreed,
                toroRaza = cleanLegacy,
                toroPureza = item.toroPureza.trim().take(50),
                cantidad = item.cantidad.coerceAtLeast(0),
                fechaRegistro = item.fechaRegistro.trim().take(20),
                imageUrl = cleanImage
            )
        }
    }

    val groupedUsed = inseminations
        .filter { it.codigoPajilla.isNotBlank() }
        .groupBy { normalizeStrawCode(it.codigoPajilla) }

    val usedEntries = groupedUsed.map { (key, records) ->
        val sortedByDate = records.sortedByDescending { it.fechaInseminacion }
        val latest = sortedByDate.first()
        val catalogItem = catalogByKey[key]
        val resolvedName = catalogItem?.nombre.orEmpty().trim()
        val resolvedBreed = catalogItem?.raza.orEmpty().trim()
        val resolvedBull = sortedByDate.firstNotNullOfOrNull { it.toroRaza.trim().takeIf(String::isNotEmpty) }
            ?: catalogItem?.toroRaza.orEmpty()
        val resolvedPurity = sortedByDate.firstNotNullOfOrNull { it.toroPureza.trim().takeIf(String::isNotEmpty) }
            ?: catalogItem?.toroPureza.orEmpty()
        val resolvedImage = catalogItem?.imageUrl.orEmpty().trim()
            .ifBlank { normalizedImageCache[key].orEmpty().trim() }
        val cows = sortedByDate
            .map { formatAnimalLabel(it.vacaArete, it.vacaNombre) }
            .filter { it.isNotBlank() }
            .distinct()
        StrawRegistryEntry(
            codigo = latest.codigoPajilla.trim().take(40),
            nombre = resolvedName,
            raza = resolvedBreed,
            toroRaza = resolvedBull,
            toroPureza = resolvedPurity,
            cantidadDisponible = catalogItem?.cantidad?.coerceAtLeast(0) ?: 0,
            fechaRegistro = catalogItem?.fechaRegistro.orEmpty().trim().ifBlank { sortedByDate.last().fechaInseminacion.trim() },
            imageUrl = resolvedImage,
            usageCount = records.size,
            lastUsedDate = latest.fechaInseminacion.trim(),
            servedCowLabels = cows,
            inCatalog = catalogItem != null
        )
    }

    val usedKeys = groupedUsed.keys
    val unusedEntries = catalogByKey
        .filterKeys { it !in usedKeys }
        .values
        .map { item ->
            val key = normalizeStrawCode(item.codigo)
            StrawRegistryEntry(
                codigo = item.codigo,
                nombre = item.nombre,
                raza = item.raza,
                toroRaza = item.toroRaza,
                toroPureza = item.toroPureza,
                cantidadDisponible = item.cantidad.coerceAtLeast(0),
                fechaRegistro = item.fechaRegistro.trim(),
                imageUrl = item.imageUrl.trim().ifBlank { normalizedImageCache[key].orEmpty().trim() },
                usageCount = 0,
                lastUsedDate = "",
                servedCowLabels = emptyList(),
                inCatalog = true
            )
        }

    return (usedEntries + unusedEntries).sortedWith(
        compareByDescending<StrawRegistryEntry> { it.cantidadDisponible > 0 }
            .thenByDescending { it.cantidadDisponible }
            .thenByDescending { it.lastUsedDate }
            .thenByDescending { it.usageCount }
            .thenBy { normalizeStrawCode(it.codigo) }
    )
}

fun buildStrawBreedSummaries(entries: List<StrawRegistryEntry>): List<StrawBreedSummary> {
    if (entries.isEmpty()) return emptyList()
    return entries
        .groupBy { entry ->
            val raw = entry.raza.trim().ifBlank { entry.toroRaza.trim() }
            raw.lowercase(Locale.getDefault()).ifBlank { "sin_raza" }
        }
        .map { (_, group) ->
            val rawBreeds = group.mapNotNull { it.raza.trim().takeIf(String::isNotEmpty) }
                .ifEmpty { group.mapNotNull { it.toroRaza.trim().takeIf(String::isNotEmpty) } }
            val displayBreed = rawBreeds.firstOrNull { it.firstOrNull()?.isUpperCase() == true }
                ?: rawBreeds.firstOrNull()
                ?: "Sin raza"
            StrawBreedSummary(
                raza = displayBreed,
                totalAvailable = group.sumOf { it.cantidadDisponible.coerceAtLeast(0) },
                totalUsed = group.sumOf { it.usageCount.coerceAtLeast(0) },
                codeCount = group.size
            )
        }
        .sortedWith(
            compareByDescending<StrawBreedSummary> { it.totalAvailable }
                .thenByDescending { it.totalUsed }
                .thenBy { it.raza.lowercase(Locale.getDefault()) }
        )
}

fun filterStrawRegistry(
    entries: List<StrawRegistryEntry>,
    query: String
): List<StrawRegistryEntry> {
    val clean = query.trim().lowercase(Locale.getDefault())
    if (clean.isEmpty()) return entries
    return entries.filter { entry ->
        entry.codigo.lowercase(Locale.getDefault()).contains(clean) ||
            entry.nombre.lowercase(Locale.getDefault()).contains(clean) ||
            entry.raza.lowercase(Locale.getDefault()).contains(clean) ||
            entry.toroRaza.lowercase(Locale.getDefault()).contains(clean) ||
            entry.fechaRegistro.lowercase(Locale.getDefault()).contains(clean) ||
            resolveBullPurityDisplay(entry.toroPureza).lowercase(Locale.getDefault()).contains(clean)
    }
}

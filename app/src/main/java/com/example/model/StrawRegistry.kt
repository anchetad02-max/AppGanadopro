package com.example.model

import java.util.Locale

data class StrawCatalogItem(
    val codigo: String,
    val toroRaza: String = "",
    val toroPureza: String = ""
)

data class StrawRegistryEntry(
    val codigo: String,
    val toroRaza: String = "",
    val toroPureza: String = "",
    val usageCount: Int = 0,
    val lastUsedDate: String = "",
    val servedCowLabels: List<String> = emptyList()
) {
    val isUsed: Boolean
        get() = usageCount > 0
}

fun normalizeStrawCode(raw: String): String =
    raw.trim().uppercase(Locale.getDefault())

fun buildStrawRegistry(
    inseminations: List<InseminationRecord>,
    catalogItems: List<StrawCatalogItem> = emptyList()
): List<StrawRegistryEntry> {
    val catalogByKey = LinkedHashMap<String, StrawCatalogItem>()
    catalogItems.forEach { item ->
        val cleanCode = item.codigo.trim().take(40)
        if (cleanCode.isNotEmpty()) {
            val key = normalizeStrawCode(cleanCode)
            catalogByKey[key] = StrawCatalogItem(
                codigo = cleanCode,
                toroRaza = item.toroRaza.trim().take(80),
                toroPureza = item.toroPureza.trim().take(50)
            )
        }
    }

    val groupedUsed = inseminations
        .filter { it.codigoPajilla.isNotBlank() }
        .groupBy { normalizeStrawCode(it.codigoPajilla) }

    val usedEntries = groupedUsed.map { (key, records) ->
        val sortedByDate = records.sortedByDescending { it.fechaInseminacion }
        val latest = sortedByDate.first()
        val catalogFallback = catalogByKey[key]
        val resolvedBull = sortedByDate.firstNotNullOfOrNull { it.toroRaza.trim().takeIf(String::isNotEmpty) }
            ?: catalogFallback?.toroRaza.orEmpty()
        val resolvedPurity = sortedByDate.firstNotNullOfOrNull { it.toroPureza.trim().takeIf(String::isNotEmpty) }
            ?: catalogFallback?.toroPureza.orEmpty()
        val cows = sortedByDate
            .map { formatAnimalLabel(it.vacaArete, it.vacaNombre) }
            .filter { it.isNotBlank() }
            .distinct()
        StrawRegistryEntry(
            codigo = latest.codigoPajilla.trim().take(40),
            toroRaza = resolvedBull,
            toroPureza = resolvedPurity,
            usageCount = records.size,
            lastUsedDate = latest.fechaInseminacion.trim(),
            servedCowLabels = cows
        )
    }.sortedWith(
        compareByDescending<StrawRegistryEntry> { it.lastUsedDate }
            .thenByDescending { it.usageCount }
            .thenBy { normalizeStrawCode(it.codigo) }
    )

    val usedKeys = groupedUsed.keys
    val unusedEntries = catalogByKey
        .filterKeys { it !in usedKeys }
        .values
        .map { item ->
            StrawRegistryEntry(
                codigo = item.codigo,
                toroRaza = item.toroRaza,
                toroPureza = item.toroPureza,
                usageCount = 0,
                lastUsedDate = "",
                servedCowLabels = emptyList()
            )
        }
        .sortedBy { normalizeStrawCode(it.codigo) }

    return usedEntries + unusedEntries
}

fun filterStrawRegistry(
    entries: List<StrawRegistryEntry>,
    query: String
): List<StrawRegistryEntry> {
    val clean = query.trim().lowercase(Locale.getDefault())
    if (clean.isEmpty()) return entries
    return entries.filter { entry ->
        entry.codigo.lowercase(Locale.getDefault()).contains(clean) ||
            entry.toroRaza.lowercase(Locale.getDefault()).contains(clean) ||
            resolveBullPurityDisplay(entry.toroPureza).lowercase(Locale.getDefault()).contains(clean)
    }
}

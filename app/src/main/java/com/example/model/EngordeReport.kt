package com.example.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class EngordeWeightStep(
    val record: WeightRecord,
    val stepNumber: Int,
    val daysSinceFirstRecord: Long?,
    val gainFromPreviousKg: Double?,
    val gainPercentFromPrevious: Double?,
    val daysFromPrevious: Long?,
    val dailyGainKg: Double?,
    val totalGainFromStartKg: Double,
    val totalGainFromStartPercent: Double?
)

data class EngordeVaccineStep(
    val record: VaccinationRecord,
    val daysSinceFirstRecord: Long?
)

data class EngordeAnimalReport(
    val animal: Animal,
    val firstRecordDateIso: String,
    val daysSinceFirstRecord: Long?,
    val initialWeightKg: Double?,
    val currentWeightKg: Double,
    val totalGainKg: Double?,
    val totalGainPercent: Double?,
    val averageDailyGainKg: Double?,
    val weightSteps: List<EngordeWeightStep>,
    val vaccineSteps: List<EngordeVaccineStep>
)

fun daysBetweenIsoUtc(startIso: String, endIso: String): Long? {
    if (startIso.isBlank() || endIso.isBlank()) return null
    return runCatching {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val start = sdf.parse(startIso.trim()) ?: return null
        val end = sdf.parse(endIso.trim()) ?: return null
        TimeUnit.MILLISECONDS.toDays(end.time - start.time)
    }.getOrNull()
}

fun todayIsoDateUtc(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(Date())
}

fun buildEngordeAnimalReport(
    animal: Animal,
    allWeights: List<WeightRecord>,
    allVaccinations: List<VaccinationRecord>,
    referenceDateIso: String = todayIsoDateUtc()
): EngordeAnimalReport {
    val animalWeightsWithIdx = allWeights
        .mapIndexedNotNull { idx, w -> if (w.animalId == animal.id) idx to w else null }

    // Sort chronologically; on same date, initial registration weight comes first, then oldest createdAt / original list tail
    val chronologicalWeights = animalWeightsWithIdx
        .sortedWith(
            compareBy<Pair<Int, WeightRecord>> { it.second.fechaPesaje }
                .thenBy { it.second.notas != INITIAL_ENGORDE_WEIGHT_NOTE }
                .thenBy { it.second.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                .thenByDescending { it.first }
        )
        .map { it.second }

    val chronologicalVaccines = allVaccinations
        .mapIndexedNotNull { idx, v -> if (v.animalId == animal.id) idx to v else null }
        .sortedWith(
            compareByDescending<Pair<Int, VaccinationRecord>> { it.second.fechaAplicacion }
                .thenByDescending { it.second.createdAt?.toDate()?.time ?: 0L }
                .thenBy { it.first }
        )
        .map { it.second }

    val firstRecordDateIso = animal.fechaRegistro.trim()
        .ifBlank { chronologicalWeights.firstOrNull()?.fechaPesaje.orEmpty() }
        .ifBlank { animal.fechaUltimoPeso.trim() }

    val daysSinceFirst = daysBetweenIsoUtc(firstRecordDateIso, referenceDateIso)?.coerceAtLeast(0L)

    val baselineWeight = chronologicalWeights.firstOrNull()?.pesoKg
        ?: animal.pesoActualKg.takeIf { it > 0.0 }

    val currentWeight = chronologicalWeights.lastOrNull()?.pesoKg
        ?: animal.pesoActualKg

    val steps = chronologicalWeights.mapIndexed { idx, w ->
        val daysSinceStart = daysBetweenIsoUtc(firstRecordDateIso, w.fechaPesaje)
        val prev = if (idx > 0) chronologicalWeights[idx - 1] else null
        val gainPrev = prev?.let { w.pesoKg - it.pesoKg }
        val gainPercentPrev = if (gainPrev != null && prev.pesoKg > 0.0) {
            (gainPrev / prev.pesoKg) * 100.0
        } else null
        val daysPrev = prev?.let { daysBetweenIsoUtc(it.fechaPesaje, w.fechaPesaje) }
        val adg = if (gainPrev != null && daysPrev != null && daysPrev > 0L) {
            gainPrev / daysPrev.toDouble()
        } else null
        val cumulative = w.pesoKg - (baselineWeight ?: w.pesoKg)
        val cumulativePercent = if (idx > 0 && baselineWeight != null && baselineWeight > 0.0) {
            (cumulative / baselineWeight) * 100.0
        } else null
        EngordeWeightStep(
            record = w,
            stepNumber = idx + 1,
            daysSinceFirstRecord = daysSinceStart,
            gainFromPreviousKg = gainPrev,
            gainPercentFromPrevious = gainPercentPrev,
            daysFromPrevious = daysPrev,
            dailyGainKg = adg,
            totalGainFromStartKg = cumulative,
            totalGainFromStartPercent = cumulativePercent
        )
    }

    val totalGain = if (chronologicalWeights.size >= 2) {
        chronologicalWeights.last().pesoKg - chronologicalWeights.first().pesoKg
    } else null

    val totalGainPercent = if (totalGain != null && baselineWeight != null && baselineWeight > 0.0) {
        (totalGain / baselineWeight) * 100.0
    } else null

    val avgDailyGain = if (totalGain != null && chronologicalWeights.size >= 2) {
        val spanDays = daysBetweenIsoUtc(
            chronologicalWeights.first().fechaPesaje,
            chronologicalWeights.last().fechaPesaje
        )
        if (spanDays != null && spanDays > 0L) totalGain / spanDays.toDouble() else null
    } else null

    val vaccineSteps = chronologicalVaccines.map { v ->
        EngordeVaccineStep(
            record = v,
            daysSinceFirstRecord = daysBetweenIsoUtc(firstRecordDateIso, v.fechaAplicacion)
        )
    }

    return EngordeAnimalReport(
        animal = animal,
        firstRecordDateIso = firstRecordDateIso,
        daysSinceFirstRecord = daysSinceFirst,
        initialWeightKg = baselineWeight,
        currentWeightKg = currentWeight,
        totalGainKg = totalGain,
        totalGainPercent = totalGainPercent,
        averageDailyGainKg = avgDailyGain,
        weightSteps = steps,
        vaccineSteps = vaccineSteps
    )
}

const val INITIAL_ENGORDE_WEIGHT_NOTE = "Peso inicial de registro"

fun filterEngordeAnimals(
    animals: List<Animal>,
    classification: EngordeClassification?,
    query: String
): List<Animal> = filterPesajeAnimals(
    animals = animals,
    category = AnimalCategory.ENGORDE,
    classification = classification,
    query = query
)

fun filterPesajeAnimals(
    animals: List<Animal>,
    category: AnimalCategory?,
    classification: EngordeClassification?,
    query: String
): List<Animal> {
    val byCategory = if (category == null) {
        animals
    } else {
        animals.filter { AnimalCategory.fromRaw(it.categoria) == category }
    }
    val byClass = if (category == AnimalCategory.ENGORDE && classification != null) {
        byCategory.filter { EngordeClassification.fromRaw(it.clasificacionEngorde) == classification }
    } else {
        byCategory
    }
    val tokens = query.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (tokens.isEmpty()) return byClass
    return byClass.filter { animal ->
        val cat = AnimalCategory.fromRaw(animal.categoria)
        val clsText = if (cat == AnimalCategory.ENGORDE) {
            val cls = EngordeClassification.fromRaw(animal.clasificacionEngorde)
            "${cls.label} ${cls.name}"
        } else ""
        val haystack = "${animal.arete} ${animal.nombre} ${animal.raza} ${cat.label} $clsText"
        tokens.all { token -> haystack.contains(token, ignoreCase = true) }
    }
}


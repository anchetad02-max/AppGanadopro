package com.example.model

data class ReportPercentSlice(
    val label: String,
    val count: Int,
    val percent: Double
)

data class AnimalVaccinationReport(
    val totalDoses: Int,
    val uniqueVaccinesCount: Int,
    val upToDateCount: Int,
    val dueOrOverdueCount: Int,
    val noBoosterCount: Int,
    val upToDatePercent: Double,
    val dueOrOverduePercent: Double,
    val noBoosterPercent: Double,
    val cleanCompliancePercent: Double,
    val vaccineTypeBreakdown: List<ReportPercentSlice>,
    val records: List<VaccinationRecord>
)

data class AnimalSprayBathReport(
    val totalBaths: Int,
    val uniqueComponentsCount: Int,
    val lastBathDate: String,
    val componentBreakdown: List<ReportPercentSlice>,
    val records: List<SprayBathRecord>
)

data class AnimalInseminationReport(
    val totalAttempts: Int,
    val positiveCount: Int,
    val failedCount: Int,
    val pendingCount: Int,
    val positivePercentOfTotal: Double,
    val failedPercentOfTotal: Double,
    val pendingPercentOfTotal: Double,
    val effectivenessPercent: Double,
    val artificialCount: Int,
    val naturalCount: Int,
    val artificialPercent: Double,
    val naturalPercent: Double,
    val records: List<InseminationRecord>
)

data class AnimalPregnancyReport(
    val totalPregnancies: Int,
    val activeCount: Int,
    val completedCount: Int,
    val lostCount: Int,
    val activePercent: Double,
    val completedPercent: Double,
    val lostPercent: Double,
    val currentActivePregnancy: PregnancyRecord?,
    val currentActiveGestationMonths: Long = 0L,
    val currentGestationPercent: Double,
    val resolvedMonthsById: Map<String, Long> = emptyMap(),
    val sirePurityById: Map<String, String> = emptyMap(),
    val records: List<PregnancyRecord>
)

data class AnimalCalvingReport(
    val isCow: Boolean = false,
    val declaredPreviousCalvings: Long = 0L,
    val totalCalvings: Int,
    val completedCount: Int,
    val assistedCount: Int,
    val inProgressCount: Int,
    val completedPercent: Double,
    val assistedPercent: Double,
    val inProgressPercent: Double,
    val normalTypeCount: Int,
    val dystocicCount: Int,
    val cesareanCount: Int,
    val normalTypePercent: Double,
    val dystocicPercent: Double,
    val cesareanPercent: Double,
    val totalLiveCalves: Long,
    val femaleCalvesCount: Int,
    val maleCalvesCount: Int,
    val twinCalvingsCount: Int,
    val femaleCalvesPercent: Double,
    val maleCalvesPercent: Double,
    val twinCalvingsPercent: Double,
    val avgBirthWeightKg: Double?,
    val records: List<CalvingRecord>
)

data class AnimalDetailedReport(
    val animal: Animal,
    val isFemale: Boolean,
    val weightReport: EngordeAnimalReport,
    val vaccinationReport: AnimalVaccinationReport,
    val sprayBathReport: AnimalSprayBathReport = AnimalSprayBathReport(
        totalBaths = 0,
        uniqueComponentsCount = 0,
        lastBathDate = "",
        componentBreakdown = emptyList(),
        records = emptyList()
    ),
    val inseminationReport: AnimalInseminationReport?,
    val pregnancyReport: AnimalPregnancyReport?,
    val calvingReport: AnimalCalvingReport?,
    val genealogyReport: AnimalGenealogyReport
)

private fun pct(part: Int, total: Int): Double =
    if (total > 0) (part * 100.0) / total.toDouble() else 0.0

fun buildAnimalDetailedReport(
    animal: Animal,
    vaccinations: List<VaccinationRecord>,
    inseminations: List<InseminationRecord>,
    pregnancies: List<PregnancyRecord>,
    calvings: List<CalvingRecord>,
    weights: List<WeightRecord> = emptyList(),
    allAnimals: List<Animal> = emptyList(),
    referenceDateIso: String = todayIsoDateUtc(),
    sprayBaths: List<SprayBathRecord> = emptyList()
): AnimalDetailedReport {
    val isFemale = animal.sexo == AnimalSex.HEMBRA.name &&
        animal.categoria != AnimalCategory.ENGORDE.name

    val genealogyReport = buildAnimalGenealogyReport(
        animal = animal,
        allAnimals = allAnimals
    )

    val weightReport = buildEngordeAnimalReport(
        animal = animal,
        allWeights = weights,
        allVaccinations = vaccinations,
        referenceDateIso = referenceDateIso
    )

    // 1. Vaccinations
    val animalVaccines = vaccinations
        .filter { it.animalId == animal.id }
        .sortedByDescending { it.fechaAplicacion }

    var upToDateCount = 0
    var dueOrOverdueCount = 0
    var noBoosterCount = 0

    for (v in animalVaccines) {
        val nextIso = v.proximaDosis.trim()
        if (nextIso.isBlank()) {
            noBoosterCount++
        } else {
            val daysLeft = daysBetweenIsoUtc(referenceDateIso, nextIso)
            if (daysLeft != null && daysLeft <= 15L) {
                dueOrOverdueCount++
            } else {
                upToDateCount++
            }
        }
    }

    val totalVacc = animalVaccines.size
    val vaccineBreakdown = animalVaccines
        .groupBy { it.vacuna.trim().ifBlank { "Sin nombre" } }
        .entries
        .sortedByDescending { it.value.size }
        .map { (name, items) ->
            ReportPercentSlice(
                label = name,
                count = items.size,
                percent = pct(items.size, totalVacc)
            )
        }

    val vaccinationReport = AnimalVaccinationReport(
        totalDoses = totalVacc,
        uniqueVaccinesCount = vaccineBreakdown.size,
        upToDateCount = upToDateCount,
        dueOrOverdueCount = dueOrOverdueCount,
        noBoosterCount = noBoosterCount,
        upToDatePercent = pct(upToDateCount, totalVacc),
        dueOrOverduePercent = pct(dueOrOverdueCount, totalVacc),
        noBoosterPercent = pct(noBoosterCount, totalVacc),
        cleanCompliancePercent = pct(upToDateCount + noBoosterCount, totalVacc),
        vaccineTypeBreakdown = vaccineBreakdown,
        records = animalVaccines
    )

    // 1b. Spray Baths (Baños de aspersión)
    val animalSprayBaths = sprayBaths
        .filter { it.animalId == animal.id }
        .sortedByDescending { it.fechaAplicacion }
    val totalSpray = animalSprayBaths.size
    val sprayBreakdown = animalSprayBaths
        .groupBy { it.componente.trim().ifBlank { "Sin componente" } }
        .entries
        .sortedByDescending { it.value.size }
        .map { (comp, items) ->
            ReportPercentSlice(
                label = comp,
                count = items.size,
                percent = pct(items.size, totalSpray)
            )
        }
    val sprayBathReport = AnimalSprayBathReport(
        totalBaths = totalSpray,
        uniqueComponentsCount = sprayBreakdown.size,
        lastBathDate = animalSprayBaths.firstOrNull()?.fechaAplicacion.orEmpty(),
        componentBreakdown = sprayBreakdown,
        records = animalSprayBaths
    )

    if (!isFemale) {
        return AnimalDetailedReport(
            animal = animal,
            isFemale = false,
            weightReport = weightReport,
            vaccinationReport = vaccinationReport,
            sprayBathReport = sprayBathReport,
            inseminationReport = null,
            pregnancyReport = null,
            calvingReport = null,
            genealogyReport = genealogyReport
        )
    }

    // 2. Female Inseminations
    val animalInsems = inseminations
        .filter { it.vacaId == animal.id }
        .sortedByDescending { it.fechaInseminacion }
    val totalInsem = animalInsems.size
    val posInsem = animalInsems.count { InseminationResult.fromRaw(it.resultado) == InseminationResult.POSITIVA }
    val failInsem = animalInsems.count { InseminationResult.fromRaw(it.resultado) == InseminationResult.NEGATIVA }
    val pendInsem = animalInsems.count { InseminationResult.fromRaw(it.resultado) == InseminationResult.PENDIENTE }
    val resolvedInsem = posInsem + failInsem
    val artificialCount = animalInsems.count { ServiceType.fromRaw(it.tipoServicio) == ServiceType.ARTIFICIAL }
    val naturalCount = animalInsems.count { ServiceType.fromRaw(it.tipoServicio) == ServiceType.MONTA_NATURAL }

    val inseminationReport = AnimalInseminationReport(
        totalAttempts = totalInsem,
        positiveCount = posInsem,
        failedCount = failInsem,
        pendingCount = pendInsem,
        positivePercentOfTotal = pct(posInsem, totalInsem),
        failedPercentOfTotal = pct(failInsem, totalInsem),
        pendingPercentOfTotal = pct(pendInsem, totalInsem),
        effectivenessPercent = pct(posInsem, resolvedInsem),
        artificialCount = artificialCount,
        naturalCount = naturalCount,
        artificialPercent = pct(artificialCount, totalInsem),
        naturalPercent = pct(naturalCount, totalInsem),
        records = animalInsems
    )

    // 3. Female Pregnancies
    val animalPregs = pregnancies
        .filter { it.vacaId == animal.id }
        .sortedByDescending { it.fechaConfirmacion }
    val totalPreg = animalPregs.size
    val activePregs = animalPregs.filter {
        val st = PregnancyStatus.fromRaw(it.estado)
        st == PregnancyStatus.ACTIVA || st == PregnancyStatus.PROXIMA_PARTO
    }
    val completedPregs = animalPregs.count { PregnancyStatus.fromRaw(it.estado) == PregnancyStatus.FINALIZADA }
    val lostPregs = animalPregs.count { PregnancyStatus.fromRaw(it.estado) == PregnancyStatus.PERDIDA }
    val currentActive = activePregs.firstOrNull()
    val resolvedMonthsById = animalPregs.associate { p ->
        p.id to resolvePregnancyGestationMonths(p, animalInsems, referenceDateIso)
    }
    val sirePurityById = animalPregs.associate { p ->
        p.id to resolvePregnancySirePurity(p, animalInsems, allAnimals)
    }
    val activeMonths = currentActive?.let { resolvedMonthsById[it.id] ?: resolvePregnancyGestationMonths(it, animalInsems, referenceDateIso) } ?: 0L
    val currentGestPct = if (currentActive != null) {
        ((activeMonths.toDouble() / 9.0) * 100.0).coerceIn(0.0, 100.0)
    } else 0.0

    val pregnancyReport = AnimalPregnancyReport(
        totalPregnancies = totalPreg,
        activeCount = activePregs.size,
        completedCount = completedPregs,
        lostCount = lostPregs,
        activePercent = pct(activePregs.size, totalPreg),
        completedPercent = pct(completedPregs, totalPreg),
        lostPercent = pct(lostPregs, totalPreg),
        currentActivePregnancy = currentActive,
        currentActiveGestationMonths = activeMonths,
        currentGestationPercent = currentGestPct,
        resolvedMonthsById = resolvedMonthsById,
        sirePurityById = sirePurityById,
        records = animalPregs
    )

    // 4. Female Calvings
    val animalCalvings = calvings
        .filter { it.vacaId == animal.id }
        .sortedByDescending { it.fechaParto }
    val totalCalv = animalCalvings.size
    val completedCalv = animalCalvings.count { CalvingStatus.fromRaw(it.estadoParto) == CalvingStatus.COMPLETADO }
    val assistedCalv = animalCalvings.count { CalvingStatus.fromRaw(it.estadoParto) == CalvingStatus.ASISTIDO }
    val inProgCalv = animalCalvings.count { CalvingStatus.fromRaw(it.estadoParto) == CalvingStatus.EN_PROCESO }

    val normalType = animalCalvings.count { CalvingType.fromRaw(it.tipoParto) == CalvingType.NORMAL }
    val dystocicType = animalCalvings.count { CalvingType.fromRaw(it.tipoParto) == CalvingType.DISTOCICO }
    val cesareanType = animalCalvings.count { CalvingType.fromRaw(it.tipoParto) == CalvingType.CESAREA }

    val finishedCalvings = animalCalvings.filter { CalvingStatus.fromRaw(it.estadoParto) != CalvingStatus.EN_PROCESO }
    val totalLiveCalves = finishedCalvings.sumOf { it.criasVivas }
    val femaleCalves = finishedCalvings.count { CalfSex.fromRaw(it.sexoCria) == CalfSex.HEMBRA }
    val maleCalves = finishedCalvings.count { CalfSex.fromRaw(it.sexoCria) == CalfSex.MACHO }
    val twinCalvings = finishedCalvings.count { CalfSex.fromRaw(it.sexoCria) == CalfSex.GEMELAR }
    val sexClassifiedTotal = femaleCalves + maleCalves + twinCalvings
    val birthWeights = finishedCalvings.mapNotNull { w -> w.pesoCriaKg.takeIf { it > 0.0 } }

    val isCow = animal.categoria == AnimalCategory.VACA.name && animal.sexo == AnimalSex.HEMBRA.name
    val calvingReport = AnimalCalvingReport(
        isCow = isCow,
        declaredPreviousCalvings = if (isCow) animal.numeroPartos.coerceAtLeast(0L) else 0L,
        totalCalvings = totalCalv,
        completedCount = completedCalv,
        assistedCount = assistedCalv,
        inProgressCount = inProgCalv,
        completedPercent = pct(completedCalv, totalCalv),
        assistedPercent = pct(assistedCalv, totalCalv),
        inProgressPercent = pct(inProgCalv, totalCalv),
        normalTypeCount = normalType,
        dystocicCount = dystocicType,
        cesareanCount = cesareanType,
        normalTypePercent = pct(normalType, totalCalv),
        dystocicPercent = pct(dystocicType, totalCalv),
        cesareanPercent = pct(cesareanType, totalCalv),
        totalLiveCalves = totalLiveCalves,
        femaleCalvesCount = femaleCalves,
        maleCalvesCount = maleCalves,
        twinCalvingsCount = twinCalvings,
        femaleCalvesPercent = pct(femaleCalves, sexClassifiedTotal),
        maleCalvesPercent = pct(maleCalves, sexClassifiedTotal),
        twinCalvingsPercent = pct(twinCalvings, sexClassifiedTotal),
        avgBirthWeightKg = if (birthWeights.isNotEmpty()) birthWeights.average() else null,
        records = animalCalvings
    )

    return AnimalDetailedReport(
        animal = animal,
        isFemale = true,
        weightReport = weightReport,
        vaccinationReport = vaccinationReport,
        sprayBathReport = sprayBathReport,
        inseminationReport = inseminationReport,
        pregnancyReport = pregnancyReport,
        calvingReport = calvingReport,
        genealogyReport = genealogyReport
    )
}

package com.example.model

import java.util.Locale
import kotlin.math.sqrt

enum class InbreedingRiskLevel(val label: String, val shortLabel: String) {
    NULA("Sin consanguinidad (0%)", "Nula"),
    BAJA("Consanguinidad baja (< 6.25%)", "Baja"),
    MODERADA("Consanguinidad moderada (6.25% - 12.4%)", "Moderada"),
    ALTA("Consanguinidad alta (≥ 12.5%)", "Alta");

    companion object {
        fun fromPercent(percent: Double): InbreedingRiskLevel = when {
            percent <= 0.001 -> NULA
            percent < 6.25 -> BAJA
            percent < 12.5 -> MODERADA
            else -> ALTA
        }
    }
}

data class PedigreeNode(
    val nodeKey: String,
    val animalId: String?,
    val label: String,
    val subtitle: String,
    val sex: AnimalSex?,
    val inbreedingPercent: Double,
    val affinityPercent: Double,
    val isRegisteredInHerd: Boolean,
    val purity: String = "",
    val breed: String = ""
)

data class PedigreeTreeData(
    val subject: PedigreeNode,
    val mother: PedigreeNode?,
    val father: PedigreeNode?,
    val maternalGrandmother: PedigreeNode?,
    val maternalGrandfather: PedigreeNode?,
    val paternalGrandmother: PedigreeNode?,
    val paternalGrandfather: PedigreeNode?,
    val offspring: List<PedigreeNode>
) {
    val hasRecordedParents: Boolean
        get() = mother != null || father != null

    val hasRecordedGrandparents: Boolean
        get() = maternalGrandmother != null || maternalGrandfather != null ||
            paternalGrandmother != null || paternalGrandfather != null
}

data class GenealogyAffinityEntry(
    val animal: Animal,
    val relationshipLabel: String,
    val geneticAffinityPercent: Double,
    val expectedCalfInbreedingPercent: Double,
    val riskLevel: InbreedingRiskLevel
)

data class MatingCompatibilityEntry(
    val candidate: Animal,
    val relationshipLabel: String,
    val geneticAffinityPercent: Double,
    val expectedCalfInbreedingPercent: Double,
    val riskLevel: InbreedingRiskLevel,
    val isRecommended: Boolean,
    val expectedCalfPurityLabel: String = ""
)

data class AnimalGenealogyReport(
    val subject: Animal,
    val inbreedingPercent: Double,
    val inbreedingRisk: InbreedingRiskLevel,
    val parentsAreRelated: Boolean,
    val parentsAffinityPercent: Double,
    val pedigreeTree: PedigreeTreeData,
    val relatives: List<GenealogyAffinityEntry>,
    val matingRecommendations: List<MatingCompatibilityEntry>,
    val totalLinkedHerdCount: Int
)

private fun normalizeLineageName(raw: String): String =
    raw.trim().lowercase(Locale.getDefault()).replace(Regex("\\s+"), " ")

private fun herdNodeKey(animalId: String): String = "id:$animalId"

private fun externalMotherKey(name: String): String = "ext:m:${normalizeLineageName(name)}"

private fun externalFatherKey(name: String): String = "ext:p:${normalizeLineageName(name)}"

private fun resolveDisplayLabel(animal: Animal): String =
    formatAnimalLabel(animal.arete, animal.nombre).ifBlank { animal.nombre.ifBlank { animal.arete } }

fun buildAnimalGenealogyReport(
    animal: Animal,
    allAnimals: List<Animal>
): AnimalGenealogyReport {
    val distinctHerd = buildList {
        val seenIds = HashSet<String>()
        if (animal.id.isNotBlank()) {
            add(animal)
            seenIds.add(animal.id)
        }
        allAnimals.forEach { candidate ->
            if (candidate.id.isNotBlank() && seenIds.add(candidate.id)) {
                add(candidate)
            }
        }
    }
    val animalsById = distinctHerd.associateBy { it.id }

    fun findHerdAnimalByLabelOrName(rawName: String, expectedSex: AnimalSex, excludeId: String): Animal? {
        val clean = normalizeLineageName(rawName)
        if (clean.isBlank()) return null
        return distinctHerd.firstOrNull { cand ->
            cand.id != excludeId &&
                AnimalSex.fromRaw(cand.sexo) == expectedSex &&
                (normalizeLineageName(resolveDisplayLabel(cand)) == clean ||
                    normalizeLineageName(cand.nombre) == clean ||
                    normalizeLineageName(cand.arete) == clean)
        }
    }

    fun rawMotherKey(a: Animal): String? {
        if (a.madreId.isNotBlank() && a.madreId != a.id && animalsById.containsKey(a.madreId)) {
            return herdNodeKey(a.madreId)
        }
        if (a.madreNombre.isNotBlank()) {
            val matched = findHerdAnimalByLabelOrName(a.madreNombre, AnimalSex.HEMBRA, a.id)
            return if (matched != null) herdNodeKey(matched.id) else externalMotherKey(a.madreNombre)
        }
        return null
    }

    fun rawFatherKey(a: Animal): String? {
        if (a.padreId.isNotBlank() && a.padreId != a.id && animalsById.containsKey(a.padreId)) {
            return herdNodeKey(a.padreId)
        }
        if (a.padreNombre.isNotBlank()) {
            val matched = findHerdAnimalByLabelOrName(a.padreNombre, AnimalSex.MACHO, a.id)
            return if (matched != null) herdNodeKey(matched.id) else externalFatherKey(a.padreNombre)
        }
        return null
    }

    // Build acyclic parent map so malformed user edits can never cause infinite recursion
    val rawParents = mutableMapOf<String, Pair<String?, String?>>()
    distinctHerd.forEach { a ->
        val key = herdNodeKey(a.id.ifBlank { "_subject_" })
        rawParents[key] = rawMotherKey(a) to rawFatherKey(a)
    }
    if (animal.id.isBlank()) {
        rawParents["_subject_"] = rawMotherKey(animal) to rawFatherKey(animal)
    }

    val safeParents = mutableMapOf<String, Pair<String?, String?>>()
    fun hasCycleTo(start: String, target: String, visited: MutableSet<String>): Boolean {
        if (start == target) return true
        if (!visited.add(start)) return false
        val pair = rawParents[start] ?: return false
        val (m, p) = pair
        return (m != null && hasCycleTo(m, target, visited)) ||
            (p != null && hasCycleTo(p, target, visited))
    }

    rawParents.forEach { (node, pair) ->
        val safeMother = pair.first?.takeIf { m -> !hasCycleTo(m, node, HashSet()) }
        val safeFather = pair.second?.takeIf { p -> !hasCycleTo(p, node, HashSet()) }
        safeParents[node] = safeMother to safeFather
    }

    val depthMemo = HashMap<String, Int>()
    fun ancestorDepth(key: String?, stack: MutableSet<String> = HashSet()): Int {
        if (key == null) return 0
        depthMemo[key]?.let { return it }
        if (!stack.add(key)) return 0
        val (m, p) = safeParents[key] ?: (null to null)
        val depth = if (m == null && p == null) 1 else 1 + maxOf(ancestorDepth(m, stack), ancestorDepth(p, stack))
        stack.remove(key)
        depthMemo[key] = depth
        return depth
    }

    val coancestryMemo = HashMap<Pair<String, String>, Double>()
    fun coancestry(a: String?, b: String?): Double {
        if (a == null || b == null) return 0.0
        val ordered = if (a <= b) a to b else b to a
        coancestryMemo[ordered]?.let { return it }

        val result = if (a == b) {
            val (m, p) = safeParents[a] ?: (null to null)
            0.5 * (1.0 + coancestry(m, p))
        } else {
            val depthA = ancestorDepth(a)
            val depthB = ancestorDepth(b)
            val (expand, other) = if (depthA >= depthB) a to b else b to a
            val (m, p) = safeParents[expand] ?: (null to null)
            if (m == null && p == null) {
                0.0
            } else {
                0.5 * (coancestry(m, other) + coancestry(p, other))
            }
        }
        coancestryMemo[ordered] = result
        return result
    }

    fun inbreedingCoefficient(nodeKey: String?): Double {
        if (nodeKey == null) return 0.0
        val (m, p) = safeParents[nodeKey] ?: return 0.0
        return coancestry(m, p)
    }

    fun additiveRelationship(nodeA: String?, nodeB: String?): Double {
        if (nodeA == null || nodeB == null) return 0.0
        val fAB = coancestry(nodeA, nodeB)
        if (fAB <= 0.0) return 0.0
        val fA = inbreedingCoefficient(nodeA)
        val fB = inbreedingCoefficient(nodeB)
        val denom = sqrt((1.0 + fA) * (1.0 + fB))
        return if (denom > 0.0) ((2.0 * fAB) / denom).coerceIn(0.0, 1.0) else 0.0
    }

    val subjectKey = if (animal.id.isNotBlank()) herdNodeKey(animal.id) else "_subject_"
    val subjectInbreedingPct = inbreedingCoefficient(subjectKey) * 100.0
    val subjectRisk = InbreedingRiskLevel.fromPercent(subjectInbreedingPct)

    val (motherKey, fatherKey) = safeParents[subjectKey] ?: (null to null)
    val parentsCoancestry = coancestry(motherKey, fatherKey)
    val parentsAffinityPct = additiveRelationship(motherKey, fatherKey) * 100.0

    fun buildPedigreeNode(
        key: String?,
        fallbackName: String,
        fallbackSex: AnimalSex?,
        fallbackPurity: String = "",
        fallbackBreed: String = ""
    ): PedigreeNode? {
        if (key == null && fallbackName.isBlank()) return null
        val herdId = key?.removePrefix("id:")?.takeIf { key.startsWith("id:") }
        val registered = herdId?.let { animalsById[it] }
        return if (registered != null) {
            val fPct = inbreedingCoefficient(key) * 100.0
            val affPct = if (key == subjectKey) 100.0 else additiveRelationship(subjectKey, key) * 100.0
            val catLabel = AnimalCategory.fromRaw(registered.categoria).label
            val breed = registered.raza.trim().ifBlank { fallbackBreed.trim() }.takeIf { it.isNotBlank() }
            val purityRaw = registered.nivelPureza.trim().ifBlank { fallbackPurity.trim() }
            val purityShort = resolveBullPurityDisplay(purityRaw).takeIf { it.isNotBlank() }
            val sub = listOfNotNull(catLabel, breed, purityShort, String.format(Locale.US, "F: %.1f%%", fPct))
                .joinToString(" • ")
            PedigreeNode(
                nodeKey = key,
                animalId = registered.id,
                label = resolveDisplayLabel(registered),
                subtitle = sub,
                sex = AnimalSex.fromRaw(registered.sexo),
                inbreedingPercent = fPct,
                affinityPercent = affPct,
                isRegisteredInHerd = true,
                purity = purityRaw,
                breed = breed.orEmpty()
            )
        } else {
            val resolvedKey = key ?: if (fallbackSex == AnimalSex.MACHO) {
                externalFatherKey(fallbackName)
            } else {
                externalMotherKey(fallbackName)
            }
            val affPct = additiveRelationship(subjectKey, resolvedKey) * 100.0
            val breedClean = fallbackBreed.trim()
            val purityShort = resolveBullPurityDisplay(fallbackPurity)
            val extSubtitle = buildList {
                add(if (fallbackSex == AnimalSex.MACHO) "Toro / Pajilla externa" else "Madre externa")
                if (breedClean.isNotBlank()) add(breedClean)
                if (purityShort.isNotBlank()) add("Pureza: $purityShort")
            }.joinToString(" • ")
            PedigreeNode(
                nodeKey = resolvedKey,
                animalId = null,
                label = fallbackName.ifBlank {
                    when (fallbackSex) {
                        AnimalSex.HEMBRA -> "Madre externa"
                        AnimalSex.MACHO -> "Padre externo"
                        null -> "Externo"
                    }
                },
                subtitle = extSubtitle,
                sex = fallbackSex,
                inbreedingPercent = 0.0,
                affinityPercent = affPct,
                isRegisteredInHerd = false,
                purity = fallbackPurity.trim(),
                breed = breedClean
            )
        }
    }

    val subjectNode = buildPedigreeNode(
        subjectKey,
        resolveDisplayLabel(animal),
        AnimalSex.fromRaw(animal.sexo),
        animal.nivelPureza,
        animal.raza
    )!!
    val motherNode = buildPedigreeNode(motherKey, animal.madreNombre, AnimalSex.HEMBRA, animal.madrePureza, animal.madreRaza)
    val fatherNode = buildPedigreeNode(fatherKey, animal.padreNombre, AnimalSex.MACHO, animal.padrePureza, animal.padreRaza)

    val (maternalGrandmotherKey, maternalGrandfatherKey) = motherKey?.let { safeParents[it] } ?: (null to null)
    val (paternalGrandmotherKey, paternalGrandfatherKey) = fatherKey?.let { safeParents[it] } ?: (null to null)
    val motherAnimal = motherNode?.animalId?.let { animalsById[it] }
    val fatherAnimal = fatherNode?.animalId?.let { animalsById[it] }

    val maternalGrandmother = buildPedigreeNode(
        maternalGrandmotherKey,
        motherAnimal?.madreNombre.orEmpty(),
        AnimalSex.HEMBRA,
        motherAnimal?.madrePureza.orEmpty(),
        motherAnimal?.madreRaza.orEmpty()
    )
    val maternalGrandfather = buildPedigreeNode(
        maternalGrandfatherKey,
        motherAnimal?.padreNombre.orEmpty(),
        AnimalSex.MACHO,
        motherAnimal?.padrePureza.orEmpty(),
        motherAnimal?.padreRaza.orEmpty()
    )
    val paternalGrandmother = buildPedigreeNode(
        paternalGrandmotherKey,
        fatherAnimal?.madreNombre.orEmpty(),
        AnimalSex.HEMBRA,
        fatherAnimal?.madrePureza.orEmpty(),
        fatherAnimal?.madreRaza.orEmpty()
    )
    val paternalGrandfather = buildPedigreeNode(
        paternalGrandfatherKey,
        fatherAnimal?.padreNombre.orEmpty(),
        AnimalSex.MACHO,
        fatherAnimal?.padrePureza.orEmpty(),
        fatherAnimal?.padreRaza.orEmpty()
    )

    val offspringAnimals = distinctHerd.filter { cand ->
        cand.id != animal.id && run {
            val (candM, candP) = safeParents[herdNodeKey(cand.id)] ?: (null to null)
            candM == subjectKey || candP == subjectKey
        }
    }.sortedBy { resolveDisplayLabel(it).lowercase(Locale.getDefault()) }

    val offspringNodes = offspringAnimals.mapNotNull { child ->
        buildPedigreeNode(
            herdNodeKey(child.id),
            resolveDisplayLabel(child),
            AnimalSex.fromRaw(child.sexo),
            child.nivelPureza
        )
    }

    fun classifyRelationship(other: Animal): String {
        val otherKey = herdNodeKey(other.id)
        val otherSex = AnimalSex.fromRaw(other.sexo)
        val (otherM, otherP) = safeParents[otherKey] ?: (null to null)

        if (otherKey == motherKey) return "Madre"
        if (otherKey == fatherKey) return "Padre"
        if (otherM == subjectKey || otherP == subjectKey) {
            return if (otherSex == AnimalSex.HEMBRA) "Hija" else "Hijo"
        }
        if (otherKey == maternalGrandmotherKey) return "Abuela materna"
        if (otherKey == maternalGrandfatherKey) return "Abuelo materno"
        if (otherKey == paternalGrandmotherKey) return "Abuela paterna"
        if (otherKey == paternalGrandfatherKey) return "Abuelo paterno"

        val isGrandchild = offspringAnimals.any { child ->
            val childKey = herdNodeKey(child.id)
            otherM == childKey || otherP == childKey
        }
        if (isGrandchild) return if (otherSex == AnimalSex.HEMBRA) "Nieta" else "Nieto"

        val sameMother = motherKey != null && otherM == motherKey
        val sameFather = fatherKey != null && otherP == fatherKey
        if (sameMother && sameFather) {
            return if (otherSex == AnimalSex.HEMBRA) "Hermana completa" else "Hermano completo"
        }
        if (sameMother) {
            return if (otherSex == AnimalSex.HEMBRA) "Media hermana (madre)" else "Medio hermano (madre)"
        }
        if (sameFather) {
            return if (otherSex == AnimalSex.HEMBRA) "Media hermana (padre)" else "Medio hermano (padre)"
        }
        return "Pariente consanguíneo"
    }

    val relatives = distinctHerd
        .filter { it.id != animal.id }
        .mapNotNull { other ->
            val otherKey = herdNodeKey(other.id)
            val expectedCalfF = coancestry(subjectKey, otherKey)
            if (expectedCalfF <= 0.0) return@mapNotNull null
            val expectedPct = expectedCalfF * 100.0
            val affinityPct = additiveRelationship(subjectKey, otherKey) * 100.0
            GenealogyAffinityEntry(
                animal = other,
                relationshipLabel = classifyRelationship(other),
                geneticAffinityPercent = affinityPct,
                expectedCalfInbreedingPercent = expectedPct,
                riskLevel = InbreedingRiskLevel.fromPercent(expectedPct)
            )
        }
        .sortedWith(
            compareByDescending<GenealogyAffinityEntry> { it.geneticAffinityPercent }
                .thenBy { resolveDisplayLabel(it.animal).lowercase(Locale.getDefault()) }
        )

    val subjectSex = AnimalSex.fromRaw(animal.sexo)
    val matingRecommendations = distinctHerd
        .filter { cand ->
            cand.id != animal.id &&
                AnimalSex.fromRaw(cand.sexo) != subjectSex &&
                AnimalCategory.fromRaw(cand.categoria) != AnimalCategory.ENGORDE
        }
        .map { cand ->
            val candKey = herdNodeKey(cand.id)
            val expectedPct = coancestry(subjectKey, candKey) * 100.0
            val affinityPct = additiveRelationship(subjectKey, candKey) * 100.0
            val risk = InbreedingRiskLevel.fromPercent(expectedPct)
            val relLabel = if (expectedPct <= 0.001) {
                "Sin parentesco detectado"
            } else {
                classifyRelationship(cand)
            }
            val expectedPurity = if (subjectSex == AnimalSex.HEMBRA) {
                estimateOffspringPurityLabel(animal.nivelPureza, cand.nivelPureza)
            } else {
                estimateOffspringPurityLabel(cand.nivelPureza, animal.nivelPureza)
            }
            MatingCompatibilityEntry(
                candidate = cand,
                relationshipLabel = relLabel,
                geneticAffinityPercent = affinityPct,
                expectedCalfInbreedingPercent = expectedPct,
                riskLevel = risk,
                isRecommended = expectedPct < 6.25,
                expectedCalfPurityLabel = expectedPurity
            )
        }
        .sortedWith(
            compareBy<MatingCompatibilityEntry> { it.expectedCalfInbreedingPercent }
                .thenBy { it.geneticAffinityPercent }
                .thenBy { resolveDisplayLabel(it.candidate).lowercase(Locale.getDefault()) }
        )

    return AnimalGenealogyReport(
        subject = animal,
        inbreedingPercent = subjectInbreedingPct,
        inbreedingRisk = subjectRisk,
        parentsAreRelated = parentsCoancestry > 0.0001,
        parentsAffinityPercent = parentsAffinityPct,
        pedigreeTree = PedigreeTreeData(
            subject = subjectNode,
            mother = motherNode,
            father = fatherNode,
            maternalGrandmother = maternalGrandmother,
            maternalGrandfather = maternalGrandfather,
            paternalGrandmother = paternalGrandmother,
            paternalGrandfather = paternalGrandfather,
            offspring = offspringNodes
        ),
        relatives = relatives,
        matingRecommendations = matingRecommendations,
        totalLinkedHerdCount = distinctHerd.size
    )
}

package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AnimalCategory(val label: String) {
    VACA("Vaca"),
    NOVILLA("Novilla"),
    TERNERO("Ternero/a"),
    TORO("Toro"),
    TORETE("Torete"),
    ENGORDE("Engorde");

    companion object {
        fun fromRaw(raw: String): AnimalCategory =
            entries.firstOrNull { it.name == raw } ?: VACA
    }
}

enum class EngordeClassification(val label: String) {
    PROPIOS("Propios"),
    NEGOCIO("Negocio");

    companion object {
        fun fromRaw(raw: String): EngordeClassification =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: PROPIOS
    }
}

enum class AnimalSex(val label: String) {
    HEMBRA("Hembra"),
    MACHO("Macho");

    companion object {
        fun fromRaw(raw: String): AnimalSex =
            entries.firstOrNull { it.name == raw } ?: HEMBRA
    }
}

enum class HealthStatus(val label: String) {
    SANO("Sano"),
    OBSERVACION("En observación"),
    TRATAMIENTO("En tratamiento");

    companion object {
        fun fromRaw(raw: String): HealthStatus =
            entries.firstOrNull { it.name == raw } ?: SANO
    }
}

enum class ReproductiveStatus(val label: String) {
    VACIA("Vacía"),
    INSEMINADA("Inseminada"),
    PRENADA("Preñada"),
    EN_PARTO("En parto"),
    NO_APLICA("No aplica");

    companion object {
        fun fromRaw(raw: String): ReproductiveStatus =
            entries.firstOrNull { it.name == raw } ?: VACIA
    }
}

enum class ServiceType(val label: String) {
    ARTIFICIAL("Inseminación Artificial"),
    MONTA_NATURAL("Monta Natural");

    companion object {
        fun fromRaw(raw: String): ServiceType =
            entries.firstOrNull { it.name == raw } ?: ARTIFICIAL
    }
}

enum class InseminationResult(val label: String) {
    PENDIENTE("Pendiente"),
    POSITIVA("Positiva"),
    NEGATIVA("Fallida");

    companion object {
        fun fromRaw(raw: String): InseminationResult =
            entries.firstOrNull { it.name == raw } ?: PENDIENTE
    }
}

enum class PregnancyStatus(val label: String) {
    ACTIVA("En gestación"),
    PROXIMA_PARTO("Próxima al parto"),
    FINALIZADA("Finalizada"),
    PERDIDA("Pérdida");

    companion object {
        fun fromRaw(raw: String): PregnancyStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVA
    }
}

enum class CalvingStatus(val label: String) {
    EN_PROCESO("En proceso"),
    COMPLETADO("Completado"),
    ASISTIDO("Asistido");

    companion object {
        fun fromRaw(raw: String): CalvingStatus =
            entries.firstOrNull { it.name == raw } ?: EN_PROCESO
    }
}

enum class CalvingType(val label: String) {
    NORMAL("Normal"),
    DISTOCICO("Distócico"),
    CESAREA("Cesárea");

    companion object {
        fun fromRaw(raw: String): CalvingType =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class CalfSex(val label: String) {
    HEMBRA("Hembra"),
    MACHO("Macho"),
    GEMELAR("Gemelar"),
    NO_APLICA("No aplica");

    companion object {
        fun fromRaw(raw: String): CalfSex =
            entries.firstOrNull { it.name == raw } ?: HEMBRA
    }
}

enum class BullPurityLevel(val label: String, val shortLabel: String, val percentage: Double? = null) {
    PURO_REGISTRO("Puro de Registro (100%)", "100% Puro", 100.0),
    ALTA_PUREZA("7/8 • Alta pureza (87.5%)", "87.5% (7/8)", 87.5),
    TRES_CUARTOS("3/4 Sangre (75%)", "75% (3/4)", 75.0),
    CINCO_OCTAVOS("5/8 Sangre (62.5%)", "62.5% (5/8)", 62.5),
    MEDIA_SANGRE("1/2 Sangre • F1 (50%)", "50% (F1)", 50.0),
    COMERCIAL("Comercial / Mestizo", "Comercial", null);

    companion object {
        fun fromRaw(raw: String): BullPurityLevel? {
            val clean = raw.trim()
            if (clean.isEmpty()) return null
            return entries.firstOrNull {
                it.name.equals(clean, ignoreCase = true) ||
                    it.label.equals(clean, ignoreCase = true) ||
                    it.shortLabel.equals(clean, ignoreCase = true)
            }
        }
    }
}

typealias AnimalPurityLevel = BullPurityLevel

@Keep
@IgnoreExtraProperties
data class Animal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val arete: String = "",
    val nombre: String = "",
    val categoria: String = AnimalCategory.VACA.name,
    val clasificacionEngorde: String = "",
    val raza: String = "",
    val sexo: String = AnimalSex.HEMBRA.name,
    val fechaRegistro: String = "",
    val fechaNacimiento: String = "",
    val lote: String = "",
    val estadoSalud: String = HealthStatus.SANO.name,
    val estadoReproductivo: String = ReproductiveStatus.VACIA.name,
    val pesoActualKg: Double = 0.0,
    val fechaUltimoPeso: String = "",
    val fechaProbableParto: String = "",
    val numeroPartos: Long = 0L,
    val promedioLecheKgDia: Double = 0.0,
    val madreId: String = "",
    val madreNombre: String = "",
    val madreRaza: String = "",
    val madrePureza: String = "",
    val padreId: String = "",
    val padreNombre: String = "",
    val padreRaza: String = "",
    val nivelPureza: String = "",
    val padrePureza: String = "",
    val notas: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun formatAnimalLabel(arete: String, nombre: String): String {
    val cleanArete = arete.trim()
    val cleanNombre = nombre.trim()
    return when {
        cleanArete.isBlank() -> cleanNombre
        cleanNombre.isBlank() -> cleanArete
        cleanArete.equals(cleanNombre, ignoreCase = true) -> cleanNombre
        cleanNombre.startsWith(cleanArete, ignoreCase = true) -> cleanNombre
        cleanArete.equals("s/n", ignoreCase = true) -> cleanNombre
        else -> "$cleanArete • $cleanNombre"
    }
}

fun resolveBullPurityDisplay(rawPurity: String): String {
    val clean = rawPurity.trim()
    if (clean.isEmpty()) return ""
    return BullPurityLevel.fromRaw(clean)?.shortLabel ?: clean
}

fun resolveBullDisplayWithPurity(bullName: String, rawPurity: String): String {
    val name = bullName.trim()
    val purity = resolveBullPurityDisplay(rawPurity)
    return when {
        name.isBlank() -> ""
        purity.isBlank() -> name
        else -> "$name ($purity)"
    }
}

fun resolveSirePurity(animal: Animal, allAnimals: List<Animal> = emptyList()): String {
    if (animal.padreId.isNotBlank()) {
        val linkedFather = allAnimals.firstOrNull { it.id == animal.padreId }
        if (linkedFather != null && linkedFather.nivelPureza.isNotBlank()) {
            return linkedFather.nivelPureza.trim()
        }
    }
    return animal.padrePureza.trim()
}

fun resolveDamPurity(animal: Animal, allAnimals: List<Animal> = emptyList()): String {
    if (animal.madreId.isNotBlank()) {
        val linkedMother = allAnimals.firstOrNull { it.id == animal.madreId }
        if (linkedMother != null && linkedMother.nivelPureza.isNotBlank()) {
            return linkedMother.nivelPureza.trim()
        }
    }
    return animal.madrePureza.trim()
}

fun resolveSireBreed(animal: Animal, allAnimals: List<Animal> = emptyList()): String {
    if (animal.padreId.isNotBlank()) {
        val linkedFather = allAnimals.firstOrNull { it.id == animal.padreId }
        if (linkedFather != null && linkedFather.raza.isNotBlank()) {
            return linkedFather.raza.trim()
        }
    }
    return animal.padreRaza.trim()
}

fun resolveDamBreed(animal: Animal, allAnimals: List<Animal> = emptyList()): String {
    if (animal.madreId.isNotBlank()) {
        val linkedMother = allAnimals.firstOrNull { it.id == animal.madreId }
        if (linkedMother != null && linkedMother.raza.isNotBlank()) {
            return linkedMother.raza.trim()
        }
    }
    return animal.madreRaza.trim()
}

fun parsePurityPercentage(rawPurity: String): Double? {
    val clean = rawPurity.trim()
    if (clean.isEmpty()) return null
    BullPurityLevel.fromRaw(clean)?.percentage?.let { return it }
    val match = Regex("""(\d{1,3}(?:[.,]\d+)?)\s*%""").find(clean)
    return match?.groupValues?.getOrNull(1)?.replace(",", ".")?.toDoubleOrNull()?.coerceIn(0.0, 100.0)
}

fun estimateOffspringPurityLabel(motherPurity: String, fatherPurity: String): String {
    val mDisp = resolveBullPurityDisplay(motherPurity)
    val fDisp = resolveBullPurityDisplay(fatherPurity)
    if (mDisp.isBlank() && fDisp.isBlank()) return ""
    val mPct = parsePurityPercentage(motherPurity)
    val fPct = parsePurityPercentage(fatherPurity)
    if (mPct != null && fPct != null) {
        val avg = (mPct + fPct) / 2.0
        val matched = BullPurityLevel.entries.firstOrNull {
            val pct = it.percentage
            pct != null && kotlin.math.abs(pct - avg) < 0.05
        }
        return matched?.shortLabel ?: if (avg % 1.0 == 0.0) {
            String.format(java.util.Locale.US, "%.0f%%", avg)
        } else {
            String.format(java.util.Locale.US, "%.1f%%", avg)
        }
    }
    if (mDisp.isNotBlank() && fDisp.isNotBlank()) {
        return "$mDisp × $fDisp"
    }
    return ""
}

@Keep
@IgnoreExtraProperties
data class VaccinationRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val animalId: String = "",
    val animalArete: String = "",
    val animalNombre: String = "",
    val vacuna: String = "",
    val dosis: String = "",
    val loteVacuna: String = "",
    val fechaAplicacion: String = "",
    val proximaDosis: String = "",
    val veterinario: String = "",
    val observaciones: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SprayBathRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val animalId: String = "",
    val animalArete: String = "",
    val animalNombre: String = "",
    val componente: String = "",
    val dosis: String = "",
    val fechaAplicacion: String = "",
    val observaciones: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WeightRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val animalId: String = "",
    val animalArete: String = "",
    val animalNombre: String = "",
    val pesoKg: Double = 0.0,
    val fechaPesaje: String = "",
    val condicionCorporal: Long = 3L,
    val notas: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InseminationRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val vacaId: String = "",
    val vacaArete: String = "",
    val vacaNombre: String = "",
    val fechaInseminacion: String = "",
    val tipoServicio: String = ServiceType.ARTIFICIAL.name,
    val toroRaza: String = "",
    val toroPureza: String = "",
    val codigoPajilla: String = "",
    val inseminador: String = "",
    val fechaChequeoPrenez: String = "",
    val resultado: String = InseminationResult.PENDIENTE.name,
    val notas: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PregnancyRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val vacaId: String = "",
    val vacaArete: String = "",
    val vacaNombre: String = "",
    val inseminationId: String = "",
    val tipoServicio: String = "",
    val fechaInseminacion: String = "",
    val fechaConfirmacion: String = "",
    val fechaProbableParto: String = "",
    val toroPadre: String = "",
    val toroPureza: String = "",
    val mesesGestacion: Long = 1L,
    val estado: String = PregnancyStatus.ACTIVA.name,
    val notas: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

const val BOVINE_GESTATION_DAYS = 283
const val AVG_DAYS_PER_MONTH = 30.4375

data class GestationCalculation(
    val daysSinceService: Long,
    val months: Long,
    val probableCalvingDateIso: String
)

fun addDaysIsoUtc(baseIso: String, days: Int): String {
    val clean = baseIso.trim()
    if (clean.isBlank()) return ""
    return runCatching {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
            isLenient = false
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        val parsed = sdf.parse(clean) ?: return ""
        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            time = parsed
            add(java.util.Calendar.DAY_OF_YEAR, days)
        }
        sdf.format(cal.time)
    }.getOrDefault("")
}

fun currentIsoDateUtc(): String {
    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("UTC")
    }
    return sdf.format(java.util.Date())
}

fun calculateGestationFromDates(
    serviceDateIso: String,
    referenceDateIso: String = currentIsoDateUtc()
): GestationCalculation? {
    val service = serviceDateIso.trim()
    val reference = referenceDateIso.trim()
    if (service.isBlank() || reference.isBlank()) return null
    val days = daysBetweenIsoUtc(service, reference) ?: return null
    if (days < 0L) return null
    val months = kotlin.math.round(days.toDouble() / AVG_DAYS_PER_MONTH).toLong().coerceIn(1L, 10L)
    val calvingIso = addDaysIsoUtc(service, BOVINE_GESTATION_DAYS)
    if (calvingIso.isBlank()) return null
    return GestationCalculation(
        daysSinceService = days,
        months = months,
        probableCalvingDateIso = calvingIso
    )
}

fun formatGestationSummaryText(
    months: Long,
    daysSinceService: Long? = null,
    serviceType: ServiceType? = null
): String {
    val unit = if (months == 1L) "mes" else "meses"
    val originLabel = when (serviceType) {
        ServiceType.ARTIFICIAL -> "la inseminación"
        ServiceType.MONTA_NATURAL -> "la monta natural"
        null -> "el servicio"
    }
    return if (daysSinceService != null && daysSinceService >= 0L) {
        "$months $unit ($daysSinceService días desde $originLabel)"
    } else {
        "$months $unit"
    }
}

fun resolvePregnancyServiceType(
    pregnancy: PregnancyRecord,
    inseminations: List<InseminationRecord> = emptyList()
): ServiceType? {
    val direct = pregnancy.tipoServicio.trim()
    if (direct.isNotEmpty()) {
        return ServiceType.entries.firstOrNull { it.name.equals(direct, ignoreCase = true) }
    }
    if (pregnancy.inseminationId.isNotBlank()) {
        val linked = inseminations.firstOrNull { it.id == pregnancy.inseminationId }
        if (linked != null) {
            return ServiceType.fromRaw(linked.tipoServicio)
        }
    }
    return null
}

fun resolvePregnancyServiceDate(
    pregnancy: PregnancyRecord,
    inseminations: List<InseminationRecord> = emptyList()
): String {
    val direct = pregnancy.fechaInseminacion.trim()
    if (direct.isNotEmpty()) return direct
    if (pregnancy.inseminationId.isNotBlank()) {
        val linked = inseminations.firstOrNull { it.id == pregnancy.inseminationId }
        if (linked != null && linked.fechaInseminacion.isNotBlank()) {
            return linked.fechaInseminacion.trim()
        }
    }
    return ""
}

fun resolvePregnancyGestationMonths(
    pregnancy: PregnancyRecord,
    inseminations: List<InseminationRecord> = emptyList(),
    referenceDateIso: String = currentIsoDateUtc()
): Long {
    val serviceDate = resolvePregnancyServiceDate(pregnancy, inseminations)
    if (serviceDate.isBlank()) {
        return pregnancy.mesesGestacion.coerceIn(1L, 10L)
    }
    val status = PregnancyStatus.fromRaw(pregnancy.estado)
    val effectiveEndDate = when (status) {
        PregnancyStatus.ACTIVA, PregnancyStatus.PROXIMA_PARTO -> referenceDateIso
        PregnancyStatus.FINALIZADA -> {
            val expected = pregnancy.fechaProbableParto.trim()
            val afterService = expected.isNotBlank() && (daysBetweenIsoUtc(serviceDate, expected) ?: -1L) >= 0L
            val beforeRef = expected.isNotBlank() && (daysBetweenIsoUtc(expected, referenceDateIso) ?: -1L) >= 0L
            if (afterService && beforeRef) expected else referenceDateIso
        }
        PregnancyStatus.PERDIDA -> {
            val conf = pregnancy.fechaConfirmacion.trim()
            val afterService = conf.isNotBlank() && (daysBetweenIsoUtc(serviceDate, conf) ?: -1L) >= 0L
            if (afterService) conf else referenceDateIso
        }
    }
    val calc = calculateGestationFromDates(serviceDate, effectiveEndDate)
    return calc?.months ?: pregnancy.mesesGestacion.coerceIn(1L, 10L)
}

fun resolvePregnancySirePurity(
    pregnancy: PregnancyRecord,
    inseminations: List<InseminationRecord> = emptyList(),
    allAnimals: List<Animal> = emptyList()
): String {
    val direct = pregnancy.toroPureza.trim()
    if (direct.isNotEmpty()) return direct
    if (pregnancy.inseminationId.isNotBlank()) {
        val linked = inseminations.firstOrNull { it.id == pregnancy.inseminationId }
        if (linked != null && linked.toroPureza.isNotBlank()) {
            return linked.toroPureza.trim()
        }
    }
    val bullName = pregnancy.toroPadre.trim()
    if (bullName.isNotEmpty()) {
        val matchedBull = allAnimals.firstOrNull { cand ->
            cand.sexo == AnimalSex.MACHO.name &&
                cand.nivelPureza.isNotBlank() &&
                (formatAnimalLabel(cand.arete, cand.nombre).equals(bullName, ignoreCase = true) ||
                    cand.nombre.equals(bullName, ignoreCase = true) ||
                    cand.arete.equals(bullName, ignoreCase = true))
        }
        if (matchedBull != null) return matchedBull.nivelPureza.trim()
    }
    return ""
}

@Keep
@IgnoreExtraProperties
data class CalvingRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val vacaId: String = "",
    val vacaArete: String = "",
    val vacaNombre: String = "",
    val pregnancyId: String = "",
    val fechaParto: String = "",
    val estadoParto: String = CalvingStatus.EN_PROCESO.name,
    val tipoParto: String = CalvingType.NORMAL.name,
    val criasVivas: Long = 1L,
    val sexoCria: String = CalfSex.HEMBRA.name,
    val pesoCriaKg: Double = 0.0,
    val observaciones: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LotRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nombre: String = "",
    val ubicacion: String = "",
    val fecha: String = "",
    val animalIds: List<String> = emptyList(),
    val notas: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun resolveLotAnimals(lot: LotRecord, allAnimals: List<Animal>): List<Animal> {
    if (lot.animalIds.isEmpty() || allAnimals.isEmpty()) return emptyList()
    val idSet = lot.animalIds.toSet()
    return allAnimals.filter { it.id in idSet }
}

fun filterLots(
    lots: List<LotRecord>,
    allAnimals: List<Animal>,
    query: String
): List<LotRecord> {
    val q = query.trim().lowercase(java.util.Locale.getDefault())
    if (q.isEmpty()) return lots
    val animalsById = allAnimals.associateBy { it.id }
    return lots.filter { lot ->
        lot.nombre.lowercase(java.util.Locale.getDefault()).contains(q) ||
            lot.ubicacion.lowercase(java.util.Locale.getDefault()).contains(q) ||
            lot.fecha.lowercase(java.util.Locale.getDefault()).contains(q) ||
            lot.notas.lowercase(java.util.Locale.getDefault()).contains(q) ||
            lot.animalIds.any { id ->
                val animal = animalsById[id] ?: return@any false
                animal.nombre.lowercase(java.util.Locale.getDefault()).contains(q) ||
                    animal.arete.lowercase(java.util.Locale.getDefault()).contains(q)
            }
    }
}

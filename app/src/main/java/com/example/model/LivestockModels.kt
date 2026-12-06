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
    val madreId: String = "",
    val madreNombre: String = "",
    val padreId: String = "",
    val padreNombre: String = "",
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
    val fechaConfirmacion: String = "",
    val fechaProbableParto: String = "",
    val toroPadre: String = "",
    val mesesGestacion: Long = 1L,
    val estado: String = PregnancyStatus.ACTIVA.name,
    val notas: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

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

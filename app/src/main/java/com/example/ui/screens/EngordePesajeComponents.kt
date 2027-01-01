package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Animal
import com.example.model.AnimalCategory
import com.example.model.AnimalSex
import com.example.model.EngordeAnimalReport
import com.example.model.EngordeClassification
import com.example.model.ReproductiveStatus
import com.example.model.VaccinationRecord
import com.example.model.WeightRecord
import com.example.model.buildAnimalGenealogyReport
import com.example.model.formatAnimalLabel
import com.example.ui.components.DateFieldWithPicker
import com.example.ui.components.GuardedFormSheet
import com.example.ui.components.GenealogyReportCard
import com.example.ui.components.ReproductiveBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatDisplayDate
import com.example.ui.components.todayIsoDate
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusHealthyBg
import com.example.ui.theme.StatusInseminated
import com.example.ui.theme.StatusInseminatedBg
import com.example.ui.theme.StatusUrgent
import com.example.ui.theme.StatusUrgentBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.TelemetryValueStyle
import java.util.Locale

private fun formatKg(value: Double): String = String.format(Locale.US, "%.1f kg", value)

private fun formatSignedKg(value: Double): String {
    val prefix = if (value > 0.0) "+" else ""
    return String.format(Locale.US, "%s%.1f kg", prefix, value)
}

private fun formatSignedPercent(value: Double): String {
    val prefix = if (value > 0.0) "+" else ""
    return String.format(Locale.US, "%s%.1f%%", prefix, value)
}

private fun formatSignedDailyKg(value: Double): String {
    val prefix = if (value > 0.0) "+" else ""
    return String.format(Locale.US, "%s%.2f kg/día", prefix, value)
}

private fun formatGainKgAndPercent(gainKg: Double, percent: Double?): String {
    val pctText = percent?.let { " (${formatSignedPercent(it)})" }.orEmpty()
    return "${formatSignedKg(gainKg)}$pctText"
}

@Composable
fun EngordeAnimalCard(
    report: EngordeAnimalReport,
    onClick: () -> Unit
) {
    val animal = report.animal
    val category = AnimalCategory.fromRaw(animal.categoria)
    val isEngorde = category == AnimalCategory.ENGORDE
    val classification = EngordeClassification.fromRaw(animal.clasificacionEngorde)
    val sex = AnimalSex.fromRaw(animal.sexo)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("engorde_animal_card_${animal.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = formatAnimalLabel(animal.arete, animal.nombre),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val subtitle = if (isEngorde) {
                        "Engorde (${classification.label}) • ${animal.raza} • ${sex.label}"
                    } else {
                        "${category.label} • ${animal.raza} • ${sex.label}"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = if (report.currentWeightKg > 0.0) formatKg(report.currentWeightKg) else "Sin peso",
                        style = TelemetryValueStyle,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isEngorde) {
                    StatusBadge(
                        label = classification.label,
                        textColor = if (classification == EngordeClassification.NEGOCIO) StatusWarning else StatusHealthy,
                        backgroundColor = if (classification == EngordeClassification.NEGOCIO) StatusWarningBg else StatusHealthyBg
                    )
                } else {
                    StatusBadge(
                        label = category.label,
                        textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        backgroundColor = MaterialTheme.colorScheme.primaryContainer
                    )
                    if (sex == AnimalSex.HEMBRA &&
                        ReproductiveStatus.fromRaw(animal.estadoReproductivo) != ReproductiveStatus.NO_APLICA
                    ) {
                        ReproductiveBadge(animal.estadoReproductivo)
                    }
                }
                val daysLabel = report.daysSinceFirstRecord?.let { "$it d desde registro" } ?: "Sin fecha de registro"
                StatusBadge(
                    label = daysLabel,
                    textColor = StatusInseminated,
                    backgroundColor = StatusInseminatedBg
                )
                report.totalGainKg?.let { gain ->
                    val isPositive = gain >= 0.0
                    StatusBadge(
                        label = "Ganancia: ${formatGainKgAndPercent(gain, report.totalGainPercent)}",
                        textColor = if (isPositive) StatusHealthy else StatusUrgent,
                        backgroundColor = if (isPositive) StatusHealthyBg else StatusUrgentBg
                    )
                }
                report.averageDailyGainKg?.let { adg ->
                    val isPositive = adg >= 0.0
                    StatusBadge(
                        label = "Diaria: ${formatSignedDailyKg(adg)}",
                        textColor = if (isPositive) StatusHealthy else StatusUrgent,
                        backgroundColor = if (isPositive) StatusHealthyBg else StatusUrgentBg
                    )
                }
                StatusBadge(
                    label = "${report.weightSteps.size} pesaje(s)",
                    textColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    backgroundColor = MaterialTheme.colorScheme.secondaryContainer
                )
                StatusBadge(
                    label = "${report.vaccineSteps.size} vacuna(s)",
                    textColor = StatusWarning,
                    backgroundColor = StatusWarningBg
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (report.firstRecordDateIso.isNotBlank()) {
                        "1er registro: ${formatDisplayDate(report.firstRecordDateIso)}"
                    } else {
                        "Toca para ver reporte y registrar"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Ver reporte",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Abrir reporte",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EngordeAnimalListRow(
    report: EngordeAnimalReport,
    shape: RoundedCornerShape,
    onClick: () -> Unit
) {
    val animal = report.animal
    val category = AnimalCategory.fromRaw(animal.categoria)
    val isEngorde = category == AnimalCategory.ENGORDE
    val classification = EngordeClassification.fromRaw(animal.clasificacionEngorde)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("engorde_animal_list_row_${animal.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = formatAnimalLabel(animal.arete, animal.nombre),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val summary = buildList {
                    add(if (isEngorde) "Engorde • ${classification.label}" else category.label)
                    report.daysSinceFirstRecord?.let { add("$it d") }
                    report.totalGainKg?.let { add(formatGainKgAndPercent(it, report.totalGainPercent)) }
                    report.averageDailyGainKg?.let { add(formatSignedDailyKg(it)) }
                    add("${report.vaccineSteps.size} vac.")
                }.joinToString(" • ")
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = if (report.currentWeightKg > 0.0) formatKg(report.currentWeightKg) else "—",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Abrir reporte",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun EngordeDetailReportSheet(
    report: EngordeAnimalReport,
    allAnimals: List<Animal> = emptyList(),
    isSaving: Boolean,
    onSelectAnimal: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
    onUpdateClassification: (EngordeClassification) -> Unit,
    onSaveCheckup: (
        animal: Animal,
        existingWeightsCount: Int,
        weightRecord: WeightRecord?,
        vaccinationRecord: VaccinationRecord?,
        onDone: () -> Unit
    ) -> Unit,
    onEditWeight: (WeightRecord) -> Unit,
    onEditVaccination: (VaccinationRecord) -> Unit,
    onDeleteWeight: (String) -> Unit,
    onDeleteVaccination: (String) -> Unit
) {
    val animal = report.animal
    val category = AnimalCategory.fromRaw(animal.categoria)
    val isEngorde = category == AnimalCategory.ENGORDE
    val sex = AnimalSex.fromRaw(animal.sexo)

    var showEntryForm by remember { mutableStateOf(true) }
    var pesoText by remember { mutableStateOf("") }
    var fechaPesaje by remember { mutableStateOf(todayIsoDate()) }
    var notasPesaje by remember { mutableStateOf("") }

    var includeVaccine by remember { mutableStateOf(false) }
    var vacuna by remember { mutableStateOf("") }
    var dosis by remember { mutableStateOf("5 ml SC") }
    var fechaVacuna by remember { mutableStateOf(todayIsoDate()) }
    var proximaDosis by remember { mutableStateOf("") }
    var observacionesVacuna by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val commonVaccines = listOf("Fiebre Aftosa", "Brucelosis", "Rabia Bovina", "Triple Viral", "Carbón Bacteridiano", "Ivermectina")

    val hasUnsavedChanges = pesoText.isNotBlank() ||
        notasPesaje.isNotBlank() ||
        (includeVaccine && (vacuna.isNotBlank() || proximaDosis.isNotBlank() || observacionesVacuna.isNotBlank()))

    val currentClassHeader = EngordeClassification.fromRaw(animal.clasificacionEngorde)
    val headerSubtitle = if (isEngorde) {
        "Engorde (${currentClassHeader.label}) • ${animal.raza} • ${sex.label}"
    } else {
        "${category.label} • ${animal.raza} • ${sex.label}"
    }

    GuardedFormSheet(
        title = formatAnimalLabel(animal.arete, animal.nombre),
        subtitle = headerSubtitle,
        hasUnsavedChanges = hasUnsavedChanges,
        isSaving = isSaving,
        onDismiss = onDismiss,
        footerCloseLabel = "Cerrar reporte"
    ) {

            if (isEngorde) {
                // Classification Selector (Propios / Negocio)
                val activeClass = EngordeClassification.fromRaw(animal.clasificacionEngorde)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Clasificación:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    EngordeClassification.entries.forEach { cls ->
                        FilterChip(
                            selected = activeClass == cls,
                            enabled = !isSaving,
                            onClick = { onUpdateClassification(cls) },
                            label = { Text(cls.label) },
                            modifier = Modifier.testTag("engorde_detail_class_${cls.name.lowercase()}")
                        )
                    }
                }
            }

            // Full Animal Information Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Información del animal",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SummaryStatCell(
                            label = "Categoría",
                            value = if (isEngorde) {
                                "${category.label} (${EngordeClassification.fromRaw(animal.clasificacionEngorde).label})"
                            } else category.label,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatCell(
                            label = "Raza y sexo",
                            value = "${animal.raza.ifBlank { "—" }} • ${sex.label}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (animal.fechaRegistro.isNotBlank() || animal.fechaNacimiento.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SummaryStatCell(
                                label = "Fecha de registro",
                                value = if (animal.fechaRegistro.isNotBlank()) formatDisplayDate(animal.fechaRegistro) else "—",
                                modifier = Modifier.weight(1f)
                            )
                            SummaryStatCell(
                                label = "Fecha de nacimiento",
                                value = if (animal.fechaNacimiento.isNotBlank()) formatDisplayDate(animal.fechaNacimiento) else "—",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (!isEngorde && sex == AnimalSex.HEMBRA) {
                        val isCow = category == AnimalCategory.VACA
                        val reproStatus = ReproductiveStatus.fromRaw(animal.estadoReproductivo)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (isCow) {
                                SummaryStatCell(
                                    label = "Número de partos",
                                    value = "${animal.numeroPartos}",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            SummaryStatCell(
                                label = "Estado reproductivo",
                                value = if (reproStatus != ReproductiveStatus.NO_APLICA) reproStatus.label else "—",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (isCow && animal.promedioLecheKgDia > 0.0) {
                            SummaryStatCell(
                                label = "Promedio de leche / día",
                                value = String.format(Locale.US, "%.1f kg/día", animal.promedioLecheKgDia),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (animal.fechaProbableParto.isNotBlank()) {
                            SummaryStatCell(
                                label = "Fecha probable de parto",
                                value = formatDisplayDate(animal.fechaProbableParto),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    val madreText = animal.madreId.takeIf { it.isNotBlank() }?.let { id ->
                        allAnimals.firstOrNull { it.id == id }?.let { formatAnimalLabel(it.arete, it.nombre) }
                    } ?: animal.madreNombre
                    val padreText = animal.padreId.takeIf { it.isNotBlank() }?.let { id ->
                        allAnimals.firstOrNull { it.id == id }?.let { formatAnimalLabel(it.arete, it.nombre) }
                    } ?: animal.padreNombre
                    if (madreText.isNotBlank() || padreText.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SummaryStatCell(
                                label = "Madre",
                                value = madreText.ifBlank { "—" },
                                modifier = Modifier.weight(1f)
                            )
                            SummaryStatCell(
                                label = "Padre",
                                value = padreText.ifBlank { "—" },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (animal.notas.isNotBlank()) {
                        SummaryStatCell(
                            label = "Notas del animal",
                            value = animal.notas,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Summary KPI Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isEngorde) "Resumen del período de engorde" else "Resumen de pesaje y seguimiento",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SummaryStatCell(
                            label = "Primer registro",
                            value = if (report.firstRecordDateIso.isNotBlank()) {
                                formatDisplayDate(report.firstRecordDateIso)
                            } else "Sin fecha",
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatCell(
                            label = "Días después del 1er registro",
                            value = report.daysSinceFirstRecord?.let { "$it días" } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SummaryStatCell(
                            label = "Peso inicial",
                            value = report.initialWeightKg?.let { formatKg(it) } ?: "Sin peso",
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatCell(
                            label = "Peso actual",
                            value = if (report.currentWeightKg > 0.0) formatKg(report.currentWeightKg) else "Sin peso",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val gainDisplay = report.totalGainKg?.let { g ->
                            formatGainKgAndPercent(g, report.totalGainPercent)
                        } ?: "Requiere ≥ 2 pesajes"
                        SummaryStatCell(
                            label = "Ganancia acumulada",
                            value = gainDisplay,
                            modifier = Modifier.weight(1f)
                        )
                        val dailyGainDisplay = report.averageDailyGainKg?.let { adg ->
                            formatSignedDailyKg(adg)
                        } ?: "Requiere ≥ 2 fechas"
                        SummaryStatCell(
                            label = "Ganancia de peso diaria",
                            value = dailyGainDisplay,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Inline Registration Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showEntryForm = !showEntryForm },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.MonitorWeight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Registrar nuevo peso y vacuna (opcional)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Icon(
                            imageVector = if (showEntryForm) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (showEntryForm) "Ocultar formulario" else "Mostrar formulario"
                        )
                    }

                    AnimatedVisibility(visible = showEntryForm) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = pesoText,
                                onValueChange = { pesoText = it },
                                label = { Text("Nuevo peso (kg)") },
                                placeholder = { Text("Ej. 412.5") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("engorde_new_weight_input")
                            )

                            DateFieldWithPicker(
                                label = "Fecha de pesaje",
                                value = fechaPesaje,
                                onValueChange = { fechaPesaje = it },
                                modifier = Modifier.testTag("engorde_weight_date_input")
                            )

                            OutlinedTextField(
                                value = notasPesaje,
                                onValueChange = { if (it.length <= 300) notasPesaje = it },
                                label = { Text("Notas del pesaje (opcional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            FilterChip(
                                selected = includeVaccine,
                                onClick = {
                                    includeVaccine = !includeVaccine
                                    if (includeVaccine && fechaVacuna.isBlank()) {
                                        fechaVacuna = fechaPesaje.ifBlank { todayIsoDate() }
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Vaccines,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = {
                                    Text(if (includeVaccine) "Vacuna incluida (toca para quitar)" else "+ Agregar vacuna colocada (opcional)")
                                },
                                modifier = Modifier.testTag("engorde_toggle_vaccine")
                            )

                            AnimatedVisibility(visible = includeVaccine) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Vacunas frecuentes", style = MaterialTheme.typography.labelMedium)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        commonVaccines.forEach { preset ->
                                            FilterChip(
                                                selected = vacuna == preset,
                                                onClick = { vacuna = preset },
                                                label = { Text(preset) }
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = vacuna,
                                        onValueChange = { if (it.length <= 80) vacuna = it },
                                        label = { Text("Vacuna aplicada *") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("engorde_vaccine_name_input")
                                    )

                                    OutlinedTextField(
                                        value = dosis,
                                        onValueChange = { if (it.length <= 40) dosis = it },
                                        label = { Text("Dosis *") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    DateFieldWithPicker(
                                        label = "Fecha de aplicación *",
                                        value = fechaVacuna,
                                        onValueChange = { fechaVacuna = it },
                                        modifier = Modifier.testTag("engorde_vaccine_date_input")
                                    )

                                    DateFieldWithPicker(
                                        label = "Próxima dosis (opcional)",
                                        value = proximaDosis,
                                        onValueChange = { proximaDosis = it }
                                    )

                                    OutlinedTextField(
                                        value = observacionesVacuna,
                                        onValueChange = { if (it.length <= 300) observacionesVacuna = it },
                                        label = { Text("Observaciones de vacuna (opcional)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            if (errorMsg != null) {
                                Text(
                                    text = errorMsg!!,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }

                            Button(
                                onClick = {
                                    val hasWeightInput = pesoText.isNotBlank()
                                    val parsedWeight = if (hasWeightInput) pesoText.replace(",", ".").toDoubleOrNull() else null
                                    val wantsVaccine = includeVaccine || vacuna.isNotBlank()

                                    when {
                                        !hasWeightInput && !wantsVaccine ->
                                            errorMsg = "Ingresa el nuevo peso o activa una vacuna para registrar."
                                        hasWeightInput && (parsedWeight == null || parsedWeight < 1.0 || parsedWeight > 2500.0) ->
                                            errorMsg = "Ingresa un peso válido entre 1 y 2500 kg."
                                        hasWeightInput && fechaPesaje.isBlank() ->
                                            errorMsg = "Ingresa la fecha de pesaje."
                                        wantsVaccine && vacuna.isBlank() ->
                                            errorMsg = "Ingresa el nombre de la vacuna."
                                        wantsVaccine && dosis.isBlank() ->
                                            errorMsg = "Ingresa la dosis de la vacuna."
                                        wantsVaccine && fechaVacuna.isBlank() ->
                                            errorMsg = "Ingresa la fecha de aplicación de la vacuna."
                                        else -> {
                                            errorMsg = null
                                            val wRec = if (hasWeightInput && parsedWeight != null) {
                                                WeightRecord(
                                                    animalId = animal.id,
                                                    animalArete = animal.arete,
                                                    animalNombre = animal.nombre,
                                                    pesoKg = parsedWeight,
                                                    fechaPesaje = fechaPesaje.trim(),
                                                    notas = notasPesaje.trim()
                                                )
                                            } else null

                                            val vRec = if (wantsVaccine) {
                                                VaccinationRecord(
                                                    animalId = animal.id,
                                                    animalArete = animal.arete,
                                                    animalNombre = animal.nombre,
                                                    vacuna = vacuna.trim(),
                                                    dosis = dosis.trim(),
                                                    fechaAplicacion = fechaVacuna.trim(),
                                                    proximaDosis = proximaDosis.trim(),
                                                    observaciones = observacionesVacuna.trim()
                                                )
                                            } else null

                                            onSaveCheckup(
                                                animal,
                                                report.weightSteps.size,
                                                wRec,
                                                vRec
                                            ) {
                                                pesoText = ""
                                                notasPesaje = ""
                                                vacuna = ""
                                                proximaDosis = ""
                                                observacionesVacuna = ""
                                                includeVaccine = false
                                            }
                                        }
                                    }
                                },
                                enabled = !isSaving,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("engorde_save_entry_button")
                            ) {
                                if (isSaving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Text("Guardar registro", textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            // Detailed Weight Progression Report
            Text(
                text = "Reporte detallado de pesajes (${report.weightSteps.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (report.weightSteps.isNotEmpty()) {
                report.weightSteps.forEach { step ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Pesada #${step.stepNumber} • ${formatDisplayDate(step.record.fechaPesaje)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val daysText = step.daysSinceFirstRecord?.let { d ->
                                        when {
                                            d == 0L -> "Día 0 (Primer registro)"
                                            d > 0L -> "$d días después del primer registro"
                                            else -> "${-d} días antes del registro"
                                        }
                                    } ?: "Sin fecha de primer registro"
                                    Text(
                                        text = daysText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            text = formatKg(step.record.pesoKg),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onEditWeight(step.record) },
                                        modifier = Modifier.testTag("edit_weight_${step.record.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Editar pesaje",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteWeight(step.record.id) },
                                        modifier = Modifier.testTag("delete_weight_${step.record.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Eliminar pesaje",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (step.gainFromPreviousKg != null) {
                                val isPos = step.gainFromPreviousKg >= 0.0
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Ganancia entre pesajes" +
                                                        (step.daysFromPrevious?.takeIf { it > 0L }?.let { " ($it d)" } ?: ""),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = formatGainKgAndPercent(
                                                        step.gainFromPreviousKg,
                                                        step.gainPercentFromPrevious
                                                    ),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isPos) StatusHealthy else StatusUrgent
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Ganancia diaria",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = step.dailyGainKg?.let { formatSignedDailyKg(it) }
                                                        ?: "Misma fecha (0 d)",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (step.dailyGainKg != null) {
                                                        if (step.dailyGainKg >= 0.0) StatusHealthy else StatusUrgent
                                                    } else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (step.stepNumber > 1) {
                                            Text(
                                                text = "Acumulada desde inicio: ${formatGainKgAndPercent(step.totalGainFromStartKg, step.totalGainFromStartPercent)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            } else {
                                StatusBadge(
                                    label = "Pesada inicial de referencia",
                                    textColor = StatusInseminated,
                                    backgroundColor = StatusInseminatedBg
                                )
                            }

                            if (step.record.notas.isNotBlank()) {
                                Text(
                                    text = step.record.notas,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else if (animal.pesoActualKg > 0.0) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = "Peso inicial registrado: ${formatKg(animal.pesoActualKg)} (${formatDisplayDate(report.firstRecordDateIso)}). Registra un nuevo peso arriba para ver la ganancia entre pesadas.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Text(
                    text = "Aún no hay pesajes registrados para este animal.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            // Vaccines Placed Report
            Text(
                text = "Vacunas colocadas (${report.vaccineSteps.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (report.vaccineSteps.isEmpty()) {
                Text(
                    text = "Sin vacunas colocadas registradas para este animal.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                report.vaccineSteps.forEach { vacStep ->
                    val v = vacStep.record
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = v.vacuna,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val daysLabel = vacStep.daysSinceFirstRecord?.let { d ->
                                        if (d >= 0L) " • $d días después del 1er registro" else ""
                                    }.orEmpty()
                                    Text(
                                        text = "${formatDisplayDate(v.fechaAplicacion)}$daysLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onEditVaccination(v) },
                                        modifier = Modifier.testTag("edit_engorde_vaccination_${v.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Editar vacuna",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteVaccination(v.id) },
                                        modifier = Modifier.testTag("delete_engorde_vaccination_${v.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Eliminar vacuna",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusBadge(
                                    label = "Dosis: ${v.dosis}",
                                    textColor = StatusHealthy,
                                    backgroundColor = StatusHealthyBg
                                )
                                if (v.proximaDosis.isNotBlank()) {
                                    StatusBadge(
                                        label = "Próxima dosis: ${formatDisplayDate(v.proximaDosis)}",
                                        textColor = StatusWarning,
                                        backgroundColor = StatusWarningBg
                                    )
                                }
                            }
                            if (v.observaciones.isNotBlank() || v.veterinario.isNotBlank()) {
                                val extra = listOfNotNull(
                                    v.veterinario.takeIf { it.isNotBlank() }?.let { "Vet: $it" },
                                    v.observaciones.takeIf { it.isNotBlank() }
                                ).joinToString(" • ")
                                Text(
                                    text = extra,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            val genealogyReport = remember(animal, allAnimals) {
                buildAnimalGenealogyReport(animal = animal, allAnimals = allAnimals)
            }
            GenealogyReportCard(
                report = genealogyReport,
                onSelectAnimal = onSelectAnimal
            )
    }
}

@Composable
private fun SummaryStatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

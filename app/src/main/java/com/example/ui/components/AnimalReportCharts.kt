package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChildFriendly
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AnimalCalvingReport
import com.example.model.AnimalDetailedReport
import com.example.model.AnimalInseminationReport
import com.example.model.AnimalPregnancyReport
import com.example.model.AnimalSprayBathReport
import com.example.model.AnimalVaccinationReport
import com.example.model.CalvingStatus
import com.example.model.CalvingType
import com.example.model.CalfSex
import com.example.model.EngordeAnimalReport
import com.example.model.PregnancyStatus
import com.example.model.ServiceType
import com.example.model.resolveBullDisplayWithPurity
import com.example.ui.theme.AzureBlue
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.RanchBlue
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusCalving
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusInseminated
import com.example.ui.theme.StatusPregnancy
import com.example.ui.theme.StatusUrgent
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TelemetryValueStyle
import java.util.Locale

data class DonutChartSlice(
    val label: String,
    val count: Int,
    val percent: Double,
    val color: Color
)

fun formatReportPercent(value: Double): String {
    return if (value % 1.0 == 0.0) {
        String.format(Locale.US, "%.0f%%", value)
    } else {
        String.format(Locale.US, "%.1f%%", value)
    }
}

@Composable
fun PercentageDonutChart(
    slices: List<DonutChartSlice>,
    centerPrimaryText: String,
    centerSecondaryText: String,
    modifier: Modifier = Modifier
) {
    val nonZero = slices.filter { it.count > 0 }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier.size(116.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(116.dp)) {
                val strokeWidth = 17.dp.toPx()
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth)
                )

                val total = nonZero.sumOf { it.count }.toFloat()
                if (total > 0f) {
                    val gapDegrees = if (nonZero.size > 1) 4f else 0f
                    var startAngle = -90f
                    nonZero.forEach { slice ->
                        val rawSweep = (slice.count.toFloat() / total) * 360f
                        val sweep = (rawSweep - gapDegrees).coerceAtLeast(2f)
                        drawArc(
                            color = slice.color,
                            startAngle = startAngle + (gapDegrees / 2f),
                            sweepAngle = sweep,
                            useCenter = false,
                            style = Stroke(
                                width = strokeWidth,
                                cap = if (nonZero.size == 1) StrokeCap.Round else StrokeCap.Butt
                            )
                        )
                        startAngle += rawSweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = centerPrimaryText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = centerSecondaryText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            slices.forEach { slice ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(slice.color)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${slice.label} (${slice.count})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatReportPercent(slice.percent),
                        style = MonoCodeStyle,
                        color = slice.color
                    )
                }
            }
        }
    }
}

@Composable
fun PercentageSegmentedBar(
    slices: List<DonutChartSlice>,
    modifier: Modifier = Modifier
) {
    val active = slices.filter { it.count > 0 }
    if (active.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            val total = active.sumOf { it.count }.toFloat().coerceAtLeast(1f)
            active.forEach { slice ->
                val weight = (slice.count.toFloat() / total).coerceAtLeast(0.02f)
                Box(
                    modifier = Modifier
                        .weight(weight)
                        .height(10.dp)
                        .background(slice.color)
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            active.forEach { slice ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(slice.color)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "${slice.label}: ${formatReportPercent(slice.percent)} (${slice.count})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun PercentageProgressRow(
    label: String,
    countText: String,
    percent: Double,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val progress = (percent / 100.0).toFloat().coerceIn(0f, 1f)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$countText • ${formatReportPercent(percent)}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = barColor
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
fun AnimalDetailedReportSection(
    report: AnimalDetailedReport,
    onSelectRelatedAnimal: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tabs = remember(report.isFemale) {
        if (report.isFemale) {
            listOf("Todo", "Peso", "Vacunas", "Aspersión", "Inseminación", "Preñeces", "Partos", "Genealogía")
        } else {
            listOf("Todo", "Peso", "Vacunas", "Aspersión", "Genealogía")
        }
    }
    var selectedTab by remember(report.animal.id, report.isFemale) { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("animal_detailed_report"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Reporte detallado",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = if (report.isFemale) "Peso • Sanidad • Repro • Linaje" else "Peso • Sanidad • Linaje",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { index, title ->
                FilterChip(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    label = { Text(title, maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("animal_report_tab_$index")
                )
            }
        }

        val showWeight = selectedTab == 0 || selectedTab == 1
        val showVacc = selectedTab == 0 || selectedTab == 2
        val showSpray = selectedTab == 0 || selectedTab == 3
        val showInsem = report.isFemale && (selectedTab == 0 || selectedTab == 4)
        val showPreg = report.isFemale && (selectedTab == 0 || selectedTab == 5)
        val showCalv = report.isFemale && (selectedTab == 0 || selectedTab == 6)
        val showGenealogy = if (report.isFemale) {
            selectedTab == 0 || selectedTab == 7
        } else {
            selectedTab == 0 || selectedTab == 4
        }

        if (showWeight) {
            WeightGainDetailedReportCard(report.weightReport)
        }
        if (showVacc) {
            VaccinationReportCard(report.vaccinationReport)
        }
        if (showSpray) {
            SprayBathReportCard(report.sprayBathReport)
        }
        if (showInsem && report.inseminationReport != null) {
            InseminationReportCard(report.inseminationReport)
        }
        if (showPreg && report.pregnancyReport != null) {
            PregnancyReportCard(report.pregnancyReport)
        }
        if (showCalv && report.calvingReport != null) {
            CalvingReportCard(report.calvingReport)
        }
        if (showGenealogy) {
            GenealogyReportCard(
                report = report.genealogyReport,
                onSelectAnimal = onSelectRelatedAnimal
            )
        }
    }
}

private fun formatWeightKg(value: Double): String = String.format(Locale.US, "%.1f kg", value)

private fun formatWeightGainKgAndPercent(gainKg: Double, percent: Double?): String {
    val kgPrefix = if (gainKg > 0.0) "+" else ""
    val kgText = String.format(Locale.US, "%s%.1f kg", kgPrefix, gainKg)
    val pctText = percent?.let { p ->
        val pPrefix = if (p > 0.0) "+" else ""
        String.format(Locale.US, " (%s%.1f%%)", pPrefix, p)
    }.orEmpty()
    return "$kgText$pctText"
}

private fun formatWeightDailyKg(dailyKg: Double): String {
    val prefix = if (dailyKg > 0.0) "+" else ""
    return String.format(Locale.US, "%s%.2f kg/día", prefix, dailyKg)
}

@Composable
private fun WeightGainDetailedReportCard(report: EngordeAnimalReport) {
    ReportSectionCard(
        title = "Pesajes y ganancia de peso (${report.weightSteps.size})",
        subtitle = when {
            report.averageDailyGainKg != null ->
                "Ganancia diaria promedio: ${formatWeightDailyKg(report.averageDailyGainKg)}"
            report.weightSteps.size >= 2 ->
                "Pesajes registrados en la misma fecha"
            report.currentWeightKg > 0.0 ->
                "Peso actual: ${formatWeightKg(report.currentWeightKg)}"
            else ->
                "Sin pesajes registrados para este animal"
        },
        icon = Icons.Default.MonitorWeight,
        accentColor = RoyalBlue
    ) {
        if (report.weightSteps.isEmpty() && report.currentWeightKg <= 0.0) {
            Text(
                text = "Registra pesajes para calcular la ganancia entre pesajes en kg, porcentaje y ganancia de peso diaria.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@ReportSectionCard
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WeightKpiStat(
                        label = "Peso inicial",
                        value = report.initialWeightKg?.let { formatWeightKg(it) } ?: "Sin registro",
                        modifier = Modifier.weight(1f)
                    )
                    WeightKpiStat(
                        label = "Peso actual",
                        value = if (report.currentWeightKg > 0.0) formatWeightKg(report.currentWeightKg) else "Sin registro",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WeightKpiStat(
                        label = "Ganancia total (kg y %)",
                        value = report.totalGainKg?.let {
                            formatWeightGainKgAndPercent(it, report.totalGainPercent)
                        } ?: "Requiere ≥ 2 pesajes",
                        valueColor = when {
                            report.totalGainKg == null -> MaterialTheme.colorScheme.onSurfaceVariant
                            report.totalGainKg >= 0.0 -> StatusHealthy
                            else -> StatusUrgent
                        },
                        modifier = Modifier.weight(1f)
                    )
                    WeightKpiStat(
                        label = "Ganancia diaria promedio",
                        value = report.averageDailyGainKg?.let { formatWeightDailyKg(it) }
                            ?: "Requiere ≥ 2 fechas",
                        valueColor = when {
                            report.averageDailyGainKg == null -> MaterialTheme.colorScheme.onSurfaceVariant
                            report.averageDailyGainKg >= 0.0 -> StatusHealthy
                            else -> StatusUrgent
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (report.weightSteps.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = "Detalle entre cada pesaje",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            report.weightSteps.forEach { step ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pesada #${step.stepNumber} • ${formatDisplayDate(step.record.fechaPesaje)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                step.daysSinceFirstRecord?.let { d ->
                                    val daysLabel = when {
                                        d == 0L -> "Día 0 (Primer registro)"
                                        d > 0L -> "$d días desde primer registro"
                                        else -> "${-d} días antes del registro"
                                    }
                                    Text(
                                        text = daysLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = formatWeightKg(step.record.pesoKg),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (step.gainFromPreviousKg != null) {
                            val isPos = step.gainFromPreviousKg >= 0.0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                WeightKpiStat(
                                    label = "Entre pesajes" +
                                        (step.daysFromPrevious?.takeIf { it > 0L }?.let { " ($it d)" } ?: ""),
                                    value = formatWeightGainKgAndPercent(
                                        step.gainFromPreviousKg,
                                        step.gainPercentFromPrevious
                                    ),
                                    valueColor = if (isPos) StatusHealthy else StatusUrgent,
                                    modifier = Modifier.weight(1f)
                                )
                                WeightKpiStat(
                                    label = "Ganancia diaria",
                                    value = step.dailyGainKg?.let { formatWeightDailyKg(it) }
                                        ?: "Misma fecha",
                                    valueColor = when {
                                        step.dailyGainKg == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                        step.dailyGainKg >= 0.0 -> StatusHealthy
                                        else -> StatusUrgent
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (step.stepNumber > 1) {
                                Text(
                                    text = "Acumulada: ${formatWeightGainKgAndPercent(step.totalGainFromStartKg, step.totalGainFromStartPercent)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Text(
                                text = "Pesada inicial de referencia",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeightKpiStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
private fun ReportSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector? = null,
    iconPainter: Painter? = null,
    accentColor: Color,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        when {
                            iconPainter != null -> Icon(
                                painter = iconPainter,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            icon != null -> Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun VaccinationReportCard(report: AnimalVaccinationReport) {
    ReportSectionCard(
        title = "Vacunación (${report.totalDoses})",
        subtitle = if (report.totalDoses > 0) {
            "${report.uniqueVaccinesCount} tipo(s) de biológico aplicados"
        } else {
            "Sin dosis registradas para este animal"
        },
        icon = Icons.Default.Vaccines,
        accentColor = RoyalBlue
    ) {
        if (report.totalDoses == 0) {
            Text(
                text = "Registra una vacuna para visualizar porcentajes de cumplimiento y biológicos aplicados.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@ReportSectionCard
        }

        val statusSlices = listOf(
            DonutChartSlice(
                label = "Al día",
                count = report.upToDateCount,
                percent = report.upToDatePercent,
                color = StatusHealthy
            ),
            DonutChartSlice(
                label = "Refuerzo próx./venc.",
                count = report.dueOrOverdueCount,
                percent = report.dueOrOverduePercent,
                color = StatusWarning
            ),
            DonutChartSlice(
                label = "Dosis única",
                count = report.noBoosterCount,
                percent = report.noBoosterPercent,
                color = AzureBlue
            )
        )

        PercentageDonutChart(
            slices = statusSlices,
            centerPrimaryText = formatReportPercent(report.cleanCompliancePercent),
            centerSecondaryText = "al día"
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            text = "Distribución por vacuna (%)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        val chartPalette = listOf(RanchBlue, RoyalBlue, AzureBlue, StatusHealthy, StatusPregnancy)
        report.vaccineTypeBreakdown.forEachIndexed { idx, slice ->
            PercentageProgressRow(
                label = slice.label,
                countText = "${slice.count} dosis",
                percent = slice.percent,
                barColor = chartPalette[idx % chartPalette.size]
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            text = "Historial de dosis",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        report.records.forEach { v ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${v.vacuna} (${v.dosis})",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val extra = buildList {
                        if (v.proximaDosis.isNotBlank()) add("Próx.: ${formatDisplayDate(v.proximaDosis)}")
                        if (v.veterinario.isNotBlank()) add("Vet: ${v.veterinario}")
                    }.joinToString(" • ")
                    if (extra.isNotBlank()) {
                        Text(
                            text = extra,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = formatDisplayDate(v.fechaAplicacion),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun SprayBathReportCard(report: AnimalSprayBathReport) {
    ReportSectionCard(
        title = "Baños de aspersión (${report.totalBaths})",
        subtitle = if (report.totalBaths > 0) {
            val lastText = if (report.lastBathDate.isNotBlank()) "Último: ${formatDisplayDate(report.lastBathDate)}" else ""
            listOfNotNull(
                "${report.uniqueComponentsCount} componente(s)",
                lastText.takeIf { it.isNotBlank() }
            ).joinToString(" • ")
        } else {
            "Sin baños de aspersión registrados para este animal"
        },
        icon = Icons.Default.WaterDrop,
        accentColor = AzureBlue
    ) {
        if (report.totalBaths == 0) {
            Text(
                text = "Registra un baño de aspersión para llevar el historial de componentes y dosis aplicados a este animal.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@ReportSectionCard
        }

        if (report.componentBreakdown.isNotEmpty()) {
            Text(
                text = "Distribución por componente (%)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            val chartPalette = listOf(AzureBlue, RoyalBlue, RanchBlue, StatusHealthy, StatusPregnancy)
            report.componentBreakdown.forEachIndexed { idx, slice ->
                PercentageProgressRow(
                    label = slice.label,
                    countText = "${slice.count} baño(s)",
                    percent = slice.percent,
                    barColor = chartPalette[idx % chartPalette.size]
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        Text(
            text = "Historial de baños de aspersión",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        report.records.forEach { s ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.componente,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val meta = buildList {
                        if (s.dosis.isNotBlank()) add("Dosis: ${s.dosis}")
                        if (s.observaciones.isNotBlank()) add(s.observaciones)
                    }.joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatDisplayDate(s.fechaAplicacion),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun InseminationReportCard(report: AnimalInseminationReport) {
    ReportSectionCard(
        title = "Inseminación (${report.totalAttempts})",
        subtitle = if (report.totalAttempts > 0) {
            "Efectividad en servicios evaluados: ${formatReportPercent(report.effectivenessPercent)}"
        } else {
            "Sin inseminaciones registradas para esta hembra"
        },
        icon = Icons.Default.Science,
        accentColor = StatusInseminated
    ) {
        if (report.totalAttempts == 0) {
            Text(
                text = "Cuando registres servicios artificiales o de monta natural verás las tasas de acierto y desacierto.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@ReportSectionCard
        }

        val outcomeSlices = listOf(
            DonutChartSlice(
                label = "Positivas",
                count = report.positiveCount,
                percent = report.positivePercentOfTotal,
                color = StatusHealthy
            ),
            DonutChartSlice(
                label = "Fallidas",
                count = report.failedCount,
                percent = report.failedPercentOfTotal,
                color = StatusUrgent
            ),
            DonutChartSlice(
                label = "Pendientes",
                count = report.pendingCount,
                percent = report.pendingPercentOfTotal,
                color = StatusWarning
            )
        )

        PercentageDonutChart(
            slices = outcomeSlices,
            centerPrimaryText = if (report.positiveCount + report.failedCount > 0) {
                formatReportPercent(report.effectivenessPercent)
            } else "—",
            centerSecondaryText = "acierto"
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            text = "Tipo de servicio (%)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        PercentageSegmentedBar(
            slices = listOf(
                DonutChartSlice("IA Artificial", report.artificialCount, report.artificialPercent, RoyalBlue),
                DonutChartSlice("Monta natural", report.naturalCount, report.naturalPercent, StatusPregnancy)
            )
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            text = "Historial de servicios",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        report.records.forEach { ins ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val bullLabel = resolveBullDisplayWithPurity(ins.toroRaza, ins.toroPureza).ifBlank { "Sin toro" }
                    Text(
                        text = "${ServiceType.fromRaw(ins.tipoServicio).label} • $bullLabel",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = formatDisplayDate(ins.fechaInseminacion),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                InseminationResultBadge(ins.resultado)
            }
        }
    }
}

@Composable
private fun PregnancyReportCard(report: AnimalPregnancyReport) {
    ReportSectionCard(
        title = "Preñeces (${report.totalPregnancies})",
        subtitle = if (report.totalPregnancies > 0) {
            "${report.activeCount} activa(s) • ${report.completedCount} finalizada(s)"
        } else {
            "Sin registros de preñez para esta hembra"
        },
        iconPainter = painterResource(R.drawable.ic_cow_pregnant),
        accentColor = StatusPregnancy
    ) {
        if (report.totalPregnancies == 0) {
            Text(
                text = "Al confirmar preñez se mostrarán los porcentajes de gestación y avance mensual.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@ReportSectionCard
        }

        report.currentActivePregnancy?.let { active ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val displayMonths = if (report.currentActiveGestationMonths > 0L) {
                        report.currentActiveGestationMonths
                    } else {
                        active.mesesGestacion
                    }
                    PercentageProgressRow(
                        label = "Gestación actual ($displayMonths de 9 meses)",
                        countText = "Parto ${formatDisplayDate(active.fechaProbableParto)}",
                        percent = report.currentGestationPercent,
                        barColor = StatusPregnancy
                    )
                }
            }
        }

        val pregSlices = listOf(
            DonutChartSlice(
                label = "Finalizadas",
                count = report.completedCount,
                percent = report.completedPercent,
                color = StatusHealthy
            ),
            DonutChartSlice(
                label = "Activas / Próx.",
                count = report.activeCount,
                percent = report.activePercent,
                color = StatusPregnancy
            ),
            DonutChartSlice(
                label = "Pérdidas",
                count = report.lostCount,
                percent = report.lostPercent,
                color = StatusUrgent
            )
        )

        val successPct = if (report.totalPregnancies > 0) {
            ((report.completedCount + report.activeCount) * 100.0) / report.totalPregnancies.toDouble()
        } else 0.0

        PercentageDonutChart(
            slices = pregSlices,
            centerPrimaryText = formatReportPercent(successPct),
            centerSecondaryText = "logradas"
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        report.records.forEach { p ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val months = report.resolvedMonthsById[p.id] ?: p.mesesGestacion
                    val sireDisp = resolveBullDisplayWithPurity(
                        p.toroPadre,
                        report.sirePurityById[p.id].orEmpty()
                    )
                    Text(
                        text = "Conf. ${formatDisplayDate(p.fechaConfirmacion)} (${months}m)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Parto est.: ${formatDisplayDate(p.fechaProbableParto)}" +
                            if (sireDisp.isNotBlank()) " • Toro: $sireDisp" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                PregnancyStatusBadge(p.estado)
            }
        }
    }
}

@Composable
private fun CalvingReportCard(report: AnimalCalvingReport) {
    val summaryParts = buildList {
        if (report.isCow) {
            add("Indicados al registro: ${report.declaredPreviousCalvings}")
        }
        if (report.totalCalvings > 0) {
            add("${report.totalLiveCalves} cría(s) viva(s)")
            report.avgBirthWeightKg?.let { add(String.format(Locale.US, "Prom. %.1f kg", it)) }
        }
    }.joinToString(" • ")

    ReportSectionCard(
        title = if (report.isCow) {
            "Partos (${report.declaredPreviousCalvings} reg. / ${report.totalCalvings} eventos)"
        } else {
            "Partos (${report.totalCalvings} eventos)"
        },
        subtitle = summaryParts,
        icon = Icons.Default.ChildFriendly,
        accentColor = StatusCalving
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (report.isCow) {
                    WeightKpiStat(
                        label = "Número de partos (registro)",
                        value = "${report.declaredPreviousCalvings}",
                        valueColor = RoyalBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
                WeightKpiStat(
                    label = "Eventos en historial",
                    value = "${report.totalCalvings}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (report.totalCalvings == 0) {
            Text(
                text = if (report.isCow && report.declaredPreviousCalvings > 0L) {
                    "Esta vaca tiene ${report.declaredPreviousCalvings} parto(s) indicado(s) en su ficha. Los nuevos partos que registres se desglosarán aquí en gráficas."
                } else {
                    "Cuando registres partos se mostrarán porcentajes por tipo de parto y sexo de crías."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@ReportSectionCard
        }

        val typeSlices = listOf(
            DonutChartSlice(
                label = "Normal",
                count = report.normalTypeCount,
                percent = report.normalTypePercent,
                color = StatusHealthy
            ),
            DonutChartSlice(
                label = "Distócico",
                count = report.dystocicCount,
                percent = report.dystocicPercent,
                color = StatusWarning
            ),
            DonutChartSlice(
                label = "Cesárea",
                count = report.cesareanCount,
                percent = report.cesareanPercent,
                color = StatusUrgent
            )
        )

        PercentageDonutChart(
            slices = typeSlices,
            centerPrimaryText = formatReportPercent(report.normalTypePercent),
            centerSecondaryText = "normales"
        )

        val classifiedCalves = report.femaleCalvesCount + report.maleCalvesCount + report.twinCalvingsCount
        if (classifiedCalves > 0) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = "Distribución de crías (%)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            PercentageSegmentedBar(
                slices = listOf(
                    DonutChartSlice("Hembras", report.femaleCalvesCount, report.femaleCalvesPercent, StatusPregnancy),
                    DonutChartSlice("Machos", report.maleCalvesCount, report.maleCalvesPercent, RoyalBlue),
                    DonutChartSlice("Gemelar", report.twinCalvingsCount, report.twinCalvingsPercent, AzureBlue)
                )
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        report.records.forEach { c ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${formatDisplayDate(c.fechaParto)} • ${CalvingType.fromRaw(c.tipoParto).label}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val calfText = if (CalvingStatus.fromRaw(c.estadoParto) != CalvingStatus.EN_PROCESO) {
                        "Crías vivas: ${c.criasVivas} (${CalfSex.fromRaw(c.sexoCria).label})" +
                            if (c.pesoCriaKg > 0.0) " • ${c.pesoCriaKg} kg" else ""
                    } else "Parto en curso"
                    Text(
                        text = calfText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                CalvingStatusBadge(c.estadoParto)
            }
        }
    }
}

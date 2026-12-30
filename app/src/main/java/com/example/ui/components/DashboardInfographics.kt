package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Male
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Animal
import com.example.model.AnimalCategory
import com.example.model.AnimalSex
import com.example.model.CalvingRecord
import com.example.model.InseminationRecord
import com.example.model.InseminationResult
import com.example.model.LotRecord
import com.example.model.PregnancyRecord
import com.example.model.SprayBathRecord
import com.example.model.VaccinationRecord
import com.example.model.WeightRecord
import com.example.ui.theme.AzureBlue
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PastureEmerald
import com.example.ui.theme.RanchGold
import com.example.ui.theme.SlateCyan
import com.example.ui.theme.StatusCalving
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusHealthyBg
import com.example.ui.theme.StatusPregnancy
import com.example.ui.theme.StatusUrgent
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.TelemetryValueStyle
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Infografía de composición del hato: relación Hembras vs Machos + gráfica de barras por categoría.
 */
@Composable
fun HerdCompositionInfographicCard(
    animals: List<Animal>,
    onOpenInventory: () -> Unit
) {
    val total = animals.size
    val females = remember(animals) { animals.count { it.sexo == AnimalSex.HEMBRA.name } }
    val males = remember(animals) { animals.count { it.sexo == AnimalSex.MACHO.name } }
    val femalePct = if (total > 0) (females * 100f / total).roundToInt() else 0
    val malePct = if (total > 0) (100 - femalePct) else 0

    val categories = remember(animals) {
        val defs = listOf(
            Triple(AnimalCategory.VACA, "Vacas", StatusPregnancy),
            Triple(AnimalCategory.NOVILLA, "Novillas", SlateCyan),
            Triple(AnimalCategory.TERNERO, "Terneros", StatusHealthy),
            Triple(AnimalCategory.TORO, "Toros", RanchGold),
            Triple(AnimalCategory.TORETE, "Toretes", StatusCalving),
            Triple(AnimalCategory.ENGORDE, "Engorde", AzureBlue)
        )
        defs.map { (cat, shortLabel, color) ->
            CategoryBarData(
                label = shortLabel,
                count = animals.count { it.categoria == cat.name },
                color = color
            )
        }
    }
    val maxCatCount = remember(categories) { (categories.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onOpenInventory)
            .testTag("dashboard_herd_infographic")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            InfographicHeader(
                icon = Icons.Default.Pets,
                accent = PastureEmerald,
                title = "Composición del hato",
                subtitle = if (total > 0) "$total cabezas clasificadas" else "Registra animales para ver la gráfica",
                badge = "$total TOTAL"
            )

            // Sex Ratio Visual Bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Female,
                            contentDescription = null,
                            tint = StatusPregnancy,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Hembras $females ($femalePct%)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "($malePct%) $males Machos",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.Default.Male,
                            contentDescription = null,
                            tint = AzureBlue,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (total == 0) {
                        Box(modifier = Modifier.fillMaxSize())
                    } else {
                        if (females > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(females.toFloat())
                                    .fillMaxHeight()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(StatusPregnancy.copy(alpha = 0.78f), StatusPregnancy)
                                        )
                                    )
                            )
                        }
                        if (males > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(males.toFloat())
                                    .fillMaxHeight()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(AzureBlue, AzureBlue.copy(alpha = 0.78f))
                                        )
                                    )
                            )
                        }
                    }
                }
            }

            // Vertical Category Column Bar Chart
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f))
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                categories.forEach { cat ->
                    val fraction = if (cat.count > 0) {
                        (cat.count.toFloat() / maxCatCount.toFloat()).coerceIn(0.12f, 1f)
                    } else {
                        0.05f
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = "${cat.count}",
                            style = MonoCodeStyle,
                            color = if (cat.count > 0) cat.color else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.68f)
                                    .fillMaxHeight(fraction)
                                    .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                    .background(
                                        if (cat.count > 0) {
                                            Brush.verticalGradient(
                                                listOf(cat.color, cat.color.copy(alpha = 0.42f))
                                            )
                                        } else {
                                            Brush.verticalGradient(
                                                listOf(
                                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.18f)
                                                )
                                            )
                                        }
                                    )
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

private data class CategoryBarData(
    val label: String,
    val count: Int,
    val color: Color
)

/**
 * Infografía de Reproducción: dona de efectividad de servicios + embudo Servicios → Preñeces → Partos.
 */
@Composable
fun ReproductionInfographicCard(
    inseminations: List<InseminationRecord>,
    pregnancies: List<PregnancyRecord>,
    calvings: List<CalvingRecord>,
    onOpenServices: () -> Unit,
    onOpenPregnancy: () -> Unit,
    onOpenCalving: () -> Unit
) {
    val positive = remember(inseminations) { inseminations.count { it.resultado == InseminationResult.POSITIVA.name } }
    val pending = remember(inseminations) { inseminations.count { it.resultado == InseminationResult.PENDIENTE.name } }
    val failed = remember(inseminations) { inseminations.count { it.resultado == InseminationResult.NEGATIVA.name } }
    val decided = positive + failed
    val successPct = if (decided > 0) (positive * 100f / decided).roundToInt() else 0
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    val funnelMax = remember(inseminations.size, pregnancies.size, calvings.size) {
        maxOf(inseminations.size, pregnancies.size, calvings.size, 1)
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_repro_infographic")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            InfographicHeader(
                icon = Icons.Default.Science,
                accent = StatusPregnancy,
                title = "Ciclo reproductivo",
                subtitle = if (inseminations.isEmpty()) {
                    "Registra servicios para medir efectividad"
                } else {
                    "${inseminations.size} servicio(s) • $decided diagnosticado(s)"
                },
                badge = if (decided > 0) "$successPct% ÉXITO" else "SIN DIAG."
            )

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stacked = maxWidth < 330.dp
                val donutBlock: @Composable (Modifier) -> Unit = { mod ->
                    Column(
                        modifier = mod,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(104.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(104.dp)) {
                                val strokePx = 12.dp.toPx()
                                if (inseminations.isEmpty()) {
                                    drawArc(
                                        color = trackColor,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(
                                            width = strokePx,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                                        )
                                    )
                                } else {
                                    drawArc(
                                        color = trackColor,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = strokePx)
                                    )
                                    val segments = listOf(
                                        positive to StatusHealthy,
                                        pending to StatusWarning,
                                        failed to StatusUrgent
                                    ).filter { it.first > 0 }
                                    val totalF = inseminations.size.toFloat()
                                    val gap = if (segments.size > 1) 6f else 0f
                                    var start = -90f
                                    segments.forEach { (count, color) ->
                                        val rawSweep = (count / totalF) * 360f
                                        drawArc(
                                            color = color,
                                            startAngle = start + gap / 2f,
                                            sweepAngle = (rawSweep - gap).coerceAtLeast(3f),
                                            useCenter = false,
                                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                        )
                                        start += rawSweep
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (decided > 0) "$successPct%" else "—",
                                    style = TelemetryValueStyle,
                                    color = when {
                                        decided == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                                        successPct >= 60 -> StatusHealthy
                                        successPct >= 40 -> StatusWarning
                                        else -> StatusUrgent
                                    }
                                )
                                Text(
                                    text = "ACIERTO",
                                    style = MonoCodeStyle.copy(fontSize = 9.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MiniDotStat(color = StatusHealthy, label = "$positive")
                            MiniDotStat(color = StatusWarning, label = "$pending")
                            MiniDotStat(color = StatusUrgent, label = "$failed")
                        }
                    }
                }

                val funnelBlock: @Composable (Modifier) -> Unit = { mod ->
                    Column(
                        modifier = mod,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FunnelBarRow(
                            icon = Icons.Default.Science,
                            label = "Servicios",
                            count = inseminations.size,
                            fraction = inseminations.size.toFloat() / funnelMax.toFloat(),
                            color = SlateCyan,
                            onClick = onOpenServices
                        )
                        FunnelBarRow(
                            painter = painterResource(R.drawable.ic_cow_pregnant),
                            label = "Preñeces",
                            count = pregnancies.size,
                            fraction = pregnancies.size.toFloat() / funnelMax.toFloat(),
                            color = StatusPregnancy,
                            onClick = onOpenPregnancy
                        )
                        FunnelBarRow(
                            painter = painterResource(R.drawable.ic_cow_calving),
                            label = "Partos",
                            count = calvings.size,
                            fraction = calvings.size.toFloat() / funnelMax.toFloat(),
                            color = StatusCalving,
                            onClick = onOpenCalving
                        )
                    }
                }

                if (stacked) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        donutBlock(Modifier)
                        funnelBlock(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        donutBlock(Modifier.width(116.dp))
                        funnelBlock(Modifier.weight(1f))
                    }
                }
            }

            // Legend strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendPillDot(color = StatusHealthy, label = "Positivas")
                LegendPillDot(color = StatusWarning, label = "Pendientes")
                LegendPillDot(color = StatusUrgent, label = "Fallidas")
            }
        }
    }
}

@Composable
private fun FunnelBarRow(
    label: String,
    count: Int,
    fraction: Float,
    color: Color,
    icon: ImageVector? = null,
    painter: Painter? = null,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp, horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when {
                    painter != null -> Icon(painter = painter, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                    icon != null -> Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "$count",
                style = MonoCodeStyle,
                color = color
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            if (count > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0.08f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(color.copy(alpha = 0.55f), color)
                            )
                        )
                )
            }
        }
    }
}

/**
 * Infografía de Evolución de Peso: curva/área con gradiente basada en pesajes por fecha
 * o barra comparativa mín/promedio/máx si aún hay menos de 2 fechas.
 */
@Composable
fun WeightTrendInfographicCard(
    animals: List<Animal>,
    weights: List<WeightRecord>,
    onOpenWeight: () -> Unit
) {
    val datedPoints = remember(weights) {
        weights
            .filter { it.pesoKg > 0.0 && it.fechaPesaje.isNotBlank() }
            .groupBy { it.fechaPesaje.trim() }
            .entries
            .sortedBy { it.key }
            .takeLast(8)
            .map { (date, recs) -> date to (recs.sumOf { it.pesoKg } / recs.size) }
    }
    val positiveAnimalWeights = remember(animals) {
        animals.mapNotNull { it.pesoActualKg.takeIf { w -> w > 0.0 } }
    }
    val avgKg = remember(positiveAnimalWeights, weights) {
        when {
            positiveAnimalWeights.isNotEmpty() -> positiveAnimalWeights.average()
            weights.any { it.pesoKg > 0.0 } -> weights.filter { it.pesoKg > 0.0 }.map { it.pesoKg }.average()
            else -> 0.0
        }
    }
    val minKg = remember(positiveAnimalWeights, datedPoints) {
        positiveAnimalWeights.minOrNull() ?: datedPoints.minOfOrNull { it.second } ?: 0.0
    }
    val maxKg = remember(positiveAnimalWeights, datedPoints) {
        positiveAnimalWeights.maxOrNull() ?: datedPoints.maxOfOrNull { it.second } ?: 0.0
    }
    val deltaKg = if (datedPoints.size >= 2) datedPoints.last().second - datedPoints.first().second else null

    val lineColor = RanchGold
    val guideColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onOpenWeight)
            .testTag("dashboard_weight_infographic")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = lineColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, lineColor.copy(alpha = 0.4f)),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.MonitorWeight,
                                contentDescription = null,
                                tint = lineColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "Curva de peso",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (datedPoints.size >= 2) {
                                "Promedio por fecha (${datedPoints.size} jornadas)"
                            } else {
                                "Distribución de peso actual"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (deltaKg != null) {
                    val isUp = deltaKg >= 0.5
                    val badgeColor = if (isUp) StatusHealthy else if (deltaKg <= -0.5) StatusUrgent else MaterialTheme.colorScheme.onSurfaceVariant
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = badgeColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (isUp) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingFlat,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = String.format(Locale.US, "%+.0f kg", deltaKg),
                                style = MonoCodeStyle,
                                color = badgeColor
                            )
                        }
                    }
                }
            }

            if (datedPoints.size >= 2) {
                val values = datedPoints.map { it.second }
                val chartMin = (values.minOrNull() ?: 0.0) * 0.92
                val chartMax = ((values.maxOrNull() ?: 1.0) * 1.06).coerceAtLeast(chartMin + 10.0)
                val range = (chartMax - chartMin).coerceAtLeast(1.0)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(108.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.4f))
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val stepX = if (values.size > 1) w / (values.size - 1) else 0f

                        // Horizontal subtle grid lines
                        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                        listOf(0.25f, 0.55f, 0.85f).forEach { yFrac ->
                            drawLine(
                                color = guideColor.copy(alpha = 0.55f),
                                start = Offset(0f, h * yFrac),
                                end = Offset(w, h * yFrac),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = dash
                            )
                        }

                        val pts = values.mapIndexed { idx, v ->
                            val x = idx * stepX
                            val norm = ((v - chartMin) / range).toFloat().coerceIn(0f, 1f)
                            val y = h - norm * h
                            Offset(x, y)
                        }

                        val fillPath = Path().apply {
                            moveTo(pts.first().x, h)
                            pts.forEach { lineTo(it.x, it.y) }
                            lineTo(pts.last().x, h)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                listOf(lineColor.copy(alpha = 0.36f), lineColor.copy(alpha = 0.02f))
                            )
                        )

                        val linePath = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 1 until pts.size) {
                                lineTo(pts[i].x, pts[i].y)
                            }
                        }
                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )

                        pts.forEachIndexed { idx, pt ->
                            val isLast = idx == pts.lastIndex
                            drawCircle(
                                color = Color(0xFF0A0E14),
                                radius = if (isLast) 6.dp.toPx() else 4.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = lineColor,
                                radius = if (isLast) 4.dp.toPx() else 2.5.dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDisplayDate(datedPoints.first().first),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatDisplayDate(datedPoints.last().first),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (maxKg > 0.0) {
                // Visual range bar comparing min / avg / max
                val span = (maxKg - minKg).coerceAtLeast(1.0)
                val avgFrac = ((avgKg - minKg) / span).toFloat().coerceIn(0.1f, 0.9f)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.4f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Rango de peso en el hato",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(SlateCyan.copy(alpha = 0.5f), lineColor, StatusHealthy)
                                    )
                                )
                        )
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.weight(avgFrac))
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                            Spacer(modifier = Modifier.weight((1f - avgFrac).coerceAtLeast(0.05f)))
                        }
                    }
                    Text(
                        text = "Registra pesajes en distintas fechas para graficar la curva.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = "Aún no hay pesajes registrados. Toca para agregar el primero y ver la curva.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Min / Avg / Max Metric Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniMetricTile(
                    label = "Mínimo",
                    value = if (minKg > 0) String.format(Locale.US, "%.0f kg", minKg) else "—",
                    accent = SlateCyan,
                    modifier = Modifier.weight(1f)
                )
                MiniMetricTile(
                    label = "Promedio",
                    value = if (avgKg > 0) String.format(Locale.US, "%.0f kg", avgKg) else "—",
                    accent = lineColor,
                    modifier = Modifier.weight(1f)
                )
                MiniMetricTile(
                    label = "Máximo",
                    value = if (maxKg > 0) String.format(Locale.US, "%.0f kg", maxKg) else "—",
                    accent = StatusHealthy,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Fila visual de 2 medidores radiales: Cobertura Sanitaria y Distribución en Lotes.
 */
@Composable
fun SanityAndLotsInfographicRow(
    animals: List<Animal>,
    vaccinations: List<VaccinationRecord>,
    sprayBaths: List<SprayBathRecord>,
    lots: List<LotRecord>,
    onOpenVaccinations: () -> Unit,
    onOpenDistribution: () -> Unit
) {
    val totalAnimals = animals.size
    val vaccinatedIds = remember(vaccinations) {
        vaccinations.mapNotNull { it.animalId.takeIf { id -> id.isNotBlank() } }.toSet()
    }
    val vaccinatedCount = remember(animals, vaccinatedIds) {
        animals.count { it.id in vaccinatedIds }
    }
    val vaccinePct = if (totalAnimals > 0) (vaccinatedCount.toFloat() / totalAnimals.toFloat()).coerceIn(0f, 1f) else 0f

    val assignedIds = remember(lots) {
        lots.flatMap { it.animalIds }.filter { it.isNotBlank() }.toSet()
    }
    val assignedCount = remember(animals, assignedIds) {
        animals.count { it.id in assignedIds }
    }
    val lotPct = if (totalAnimals > 0) (assignedCount.toFloat() / totalAnimals.toFloat()).coerceIn(0f, 1f) else 0f

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val stack = maxWidth < 330.dp
        val sanityCard: @Composable (Modifier) -> Unit = { mod ->
            RadialGaugeCard(
                title = "Sanidad",
                icon = Icons.Default.Vaccines,
                accent = StatusHealthy,
                progress = vaccinePct,
                centerValue = "${(vaccinePct * 100).roundToInt()}%",
                centerLabel = "VACUNADOS",
                footerTop = "${vaccinations.size} vac. • ${sprayBaths.size} asp.",
                footerBottom = "$vaccinatedCount de $totalAnimals cubiertos",
                onClick = onOpenVaccinations,
                modifier = mod.testTag("dashboard_sanity_gauge")
            )
        }
        val lotsCard: @Composable (Modifier) -> Unit = { mod ->
            RadialGaugeCard(
                title = "En lotes",
                icon = Icons.Default.Layers,
                accent = AzureBlue,
                progress = lotPct,
                centerValue = "${(lotPct * 100).roundToInt()}%",
                centerLabel = "ASIGNADOS",
                footerTop = "${lots.size} ${if (lots.size == 1) "lote activo" else "lotes activos"}",
                footerBottom = "$assignedCount de $totalAnimals ubicados",
                onClick = onOpenDistribution,
                modifier = mod.testTag("dashboard_lots_gauge")
            )
        }
        if (stack) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                sanityCard(Modifier.fillMaxWidth())
                lotsCard(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                sanityCard(Modifier.weight(1f))
                lotsCard(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RadialGaugeCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    progress: Float,
    centerValue: String,
    centerLabel: String,
    footerTop: String,
    footerBottom: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }

            // Semi-circular speedometer-style gauge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Canvas(
                    modifier = Modifier
                        .size(width = 122.dp, height = 74.dp)
                        .align(Alignment.BottomCenter)
                ) {
                    val strokePx = 11.dp.toPx()
                    val diameter = size.width - strokePx
                    val topLeft = Offset(strokePx / 2f, strokePx / 2f)
                    val arcSize = Size(diameter, diameter)
                    drawArc(
                        color = trackColor,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    if (progress > 0f) {
                        drawArc(
                            color = accent,
                            startAngle = 180f,
                            sweepAngle = (180f * progress).coerceAtLeast(5f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 2.dp)
                ) {
                    Text(
                        text = centerValue,
                        style = TelemetryValueStyle,
                        color = accent
                    )
                    Text(
                        text = centerLabel,
                        style = MonoCodeStyle.copy(fontSize = 9.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = footerTop,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = footerBottom,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun InfographicHeader(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    badge: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = badge,
            style = MonoCodeStyle,
            color = accent
        )
    }
}

@Composable
private fun MiniMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MonoCodeStyle,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniDotStat(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MonoCodeStyle.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun LegendPillDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

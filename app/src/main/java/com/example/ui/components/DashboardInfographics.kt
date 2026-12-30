package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Vaccines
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Animal
import com.example.model.AnimalCategory
import com.example.model.AnimalSex
import com.example.model.CalvingRecord
import com.example.model.InseminationRecord
import com.example.model.InseminationResult
import com.example.model.LotRecord
import com.example.model.PregnancyRecord
import com.example.model.SprayBathRecord
import com.example.model.StrawRegistryEntry
import com.example.model.VaccinationRecord
import com.example.model.WeightRecord
import com.example.model.buildStrawBreedSummaries
import com.example.ui.theme.AzureBlue
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PastureEmerald
import com.example.ui.theme.RanchGold
import com.example.ui.theme.SlateCyan
import com.example.ui.theme.StatusCalving
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusPregnancy
import com.example.ui.theme.StatusUrgent
import com.example.ui.theme.StatusWarning
import java.util.Locale
import kotlin.math.roundToInt

private val BentoHairlineAlpha = 0.5f

@Composable
private fun BentoCardSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = BentoHairlineAlpha)),
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun BentoHeader(
    icon: ImageVector,
    accent: Color,
    title: String,
    trailing: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) {
            Text(
                text = trailing,
                style = MonoCodeStyle.copy(fontSize = 10.sp),
                color = accent,
                maxLines = 1
            )
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

/**
 * Tarjeta compacta de composición del hato (relación H/M + barras verticales por categoría).
 */
@Composable
fun CompactHerdCompositionTile(
    animals: List<Animal>,
    onOpenInventory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val total = animals.size
    val females = remember(animals) { animals.count { it.sexo == AnimalSex.HEMBRA.name } }
    val males = remember(animals) { animals.count { it.sexo == AnimalSex.MACHO.name } }
    val categories = remember(animals) {
        listOf(
            Triple("Vac", animals.count { it.categoria == AnimalCategory.VACA.name }, StatusPregnancy),
            Triple("Nov", animals.count { it.categoria == AnimalCategory.NOVILLA.name }, SlateCyan),
            Triple("Ter", animals.count { it.categoria == AnimalCategory.TERNERO.name }, StatusHealthy),
            Triple("Tor", animals.count { it.categoria == AnimalCategory.TORO.name || it.categoria == AnimalCategory.TORETE.name }, RanchGold),
            Triple("Eng", animals.count { it.categoria == AnimalCategory.ENGORDE.name }, AzureBlue)
        )
    }
    val maxCount = remember(categories) { (categories.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1) }

    BentoCardSurface(
        onClick = onOpenInventory,
        modifier = modifier.testTag("dashboard_herd_infographic")
    ) {
        BentoHeader(
            icon = Icons.Default.Pets,
            accent = PastureEmerald,
            title = "Composición",
            trailing = "$total"
        )

        // Vertical Mini-Bars
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f))
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            categories.forEach { (shortLabel, count, color) ->
                val frac = if (count > 0) (count.toFloat() / maxCount).coerceIn(0.16f, 1f) else 0.06f
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = "$count",
                        style = MonoCodeStyle.copy(fontSize = 9.sp),
                        color = if (count > 0) color else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .fillMaxHeight(frac)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(
                                    if (count > 0) color.copy(alpha = 0.85f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                )
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }

        // Compact Sex Ratio Strip
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                if (total > 0) {
                    if (females > 0) {
                        Box(
                            modifier = Modifier
                                .weight(females.toFloat())
                                .fillMaxHeight()
                                .background(StatusPregnancy)
                        )
                    }
                    if (males > 0) {
                        Box(
                            modifier = Modifier
                                .weight(males.toFloat())
                                .fillMaxHeight()
                                .background(AzureBlue)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "♀ $females",
                    style = MonoCodeStyle.copy(fontSize = 10.sp),
                    color = StatusPregnancy
                )
                Text(
                    text = "♂ $males",
                    style = MonoCodeStyle.copy(fontSize = 10.sp),
                    color = AzureBlue
                )
            }
        }
    }
}

/**
 * Tarjeta compacta del ciclo reproductivo (dona de acierto + contadores S / P / Pa).
 */
@Composable
fun CompactReproductionTile(
    inseminations: List<InseminationRecord>,
    pregnancies: List<PregnancyRecord>,
    calvings: List<CalvingRecord>,
    onOpenServices: () -> Unit,
    modifier: Modifier = Modifier
) {
    val positive = remember(inseminations) { inseminations.count { it.resultado == InseminationResult.POSITIVA.name } }
    val pending = remember(inseminations) { inseminations.count { it.resultado == InseminationResult.PENDIENTE.name } }
    val failed = remember(inseminations) { inseminations.count { it.resultado == InseminationResult.NEGATIVA.name } }
    val decided = positive + failed
    val successPct = if (decided > 0) (positive * 100f / decided).roundToInt() else 0
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    BentoCardSurface(
        onClick = onOpenServices,
        modifier = modifier.testTag("dashboard_repro_infographic")
    ) {
        BentoHeader(
            icon = Icons.Default.Science,
            accent = StatusPregnancy,
            title = "Reproducción",
            trailing = if (decided > 0) "$successPct%" else "—"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(62.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(62.dp)) {
                    val strokePx = 7.dp.toPx()
                    if (inseminations.isEmpty()) {
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(
                                width = strokePx,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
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
                        val gap = if (segments.size > 1) 7f else 0f
                        var start = -90f
                        segments.forEach { (count, color) ->
                            val sweep = (count / totalF) * 360f
                            drawArc(
                                color = color,
                                startAngle = start + gap / 2f,
                                sweepAngle = (sweep - gap).coerceAtLeast(4f),
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                            start += sweep
                        }
                    }
                }
                Text(
                    text = if (decided > 0) "$successPct%" else "—",
                    style = MonoCodeStyle.copy(fontSize = 11.sp),
                    fontWeight = FontWeight.Bold,
                    color = when {
                        decided == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                        successPct >= 60 -> StatusHealthy
                        successPct >= 40 -> StatusWarning
                        else -> StatusUrgent
                    }
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CompactCountLine("Serv.", inseminations.size, SlateCyan)
                CompactCountLine("Preñ.", pregnancies.size, StatusPregnancy)
                CompactCountLine("Part.", calvings.size, StatusCalving)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MiniDotStat(color = StatusHealthy, label = "$positive OK")
            MiniDotStat(color = StatusWarning, label = "$pending pend.")
            MiniDotStat(color = StatusUrgent, label = "$failed fail")
        }
    }
}

@Composable
private fun CompactCountLine(label: String, count: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "$count",
            style = MonoCodeStyle.copy(fontSize = 11.sp),
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

/**
 * Medidor radial semi-circular compacto para Sanidad.
 */
@Composable
fun CompactSanityGaugeTile(
    animals: List<Animal>,
    vaccinations: List<VaccinationRecord>,
    sprayBaths: List<SprayBathRecord>,
    onOpenVaccinations: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalAnimals = animals.size
    val vaccinatedIds = remember(vaccinations) {
        vaccinations.mapNotNull { it.animalId.takeIf { id -> id.isNotBlank() } }.toSet()
    }
    val vaccinatedCount = remember(animals, vaccinatedIds) {
        animals.count { it.id in vaccinatedIds }
    }
    val pct = if (totalAnimals > 0) (vaccinatedCount.toFloat() / totalAnimals.toFloat()).coerceIn(0f, 1f) else 0f

    CompactSemiGaugeTile(
        title = "Sanidad",
        icon = Icons.Default.Vaccines,
        accent = StatusHealthy,
        progress = pct,
        centerValue = "${(pct * 100).roundToInt()}%",
        bottomLine = "${vaccinations.size} vac. • ${sprayBaths.size} asp.",
        subLine = "$vaccinatedCount/$totalAnimals cubiertos",
        onClick = onOpenVaccinations,
        modifier = modifier.testTag("dashboard_sanity_gauge")
    )
}

/**
 * Medidor radial semi-circular compacto para Distribución en Lotes.
 */
@Composable
fun CompactLotsGaugeTile(
    animals: List<Animal>,
    lots: List<LotRecord>,
    onOpenDistribution: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalAnimals = animals.size
    val assignedIds = remember(lots) {
        lots.flatMap { it.animalIds }.filter { it.isNotBlank() }.toSet()
    }
    val assignedCount = remember(animals, assignedIds) {
        animals.count { it.id in assignedIds }
    }
    val pct = if (totalAnimals > 0) (assignedCount.toFloat() / totalAnimals.toFloat()).coerceIn(0f, 1f) else 0f

    CompactSemiGaugeTile(
        title = "En lotes",
        icon = Icons.Default.Layers,
        accent = AzureBlue,
        progress = pct,
        centerValue = "${(pct * 100).roundToInt()}%",
        bottomLine = "${lots.size} ${if (lots.size == 1) "lote" else "lotes"}",
        subLine = "$assignedCount/$totalAnimals ubicados",
        onClick = onOpenDistribution,
        modifier = modifier.testTag("dashboard_lots_gauge")
    )
}

@Composable
private fun CompactSemiGaugeTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    progress: Float,
    centerValue: String,
    bottomLine: String,
    subLine: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    BentoCardSurface(onClick = onClick, modifier = modifier) {
        BentoHeader(icon = icon, accent = accent, title = title)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Canvas(
                modifier = Modifier
                    .size(width = 98.dp, height = 56.dp)
                    .align(Alignment.BottomCenter)
            ) {
                val strokePx = 9.dp.toPx()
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
                        sweepAngle = (180f * progress).coerceAtLeast(6f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }
            Text(
                text = centerValue,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
                modifier = Modifier.padding(bottom = 1.dp)
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = bottomLine,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subLine,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Tarjeta compacta de evolución de peso (curva de área o barra de rango).
 */
@Composable
fun CompactWeightTrendTile(
    animals: List<Animal>,
    weights: List<WeightRecord>,
    onOpenWeight: () -> Unit,
    modifier: Modifier = Modifier
) {
    val datedPoints = remember(weights) {
        weights
            .filter { it.pesoKg > 0.0 && it.fechaPesaje.isNotBlank() }
            .groupBy { it.fechaPesaje.trim() }
            .entries
            .sortedBy { it.key }
            .takeLast(8)
            .map { (_, recs) -> recs.sumOf { it.pesoKg } / recs.size }
    }
    val positiveAnimalWeights = remember(animals) {
        animals.mapNotNull { it.pesoActualKg.takeIf { w -> w > 0.0 } }
    }
    val minKg = remember(positiveAnimalWeights, datedPoints) {
        positiveAnimalWeights.minOrNull() ?: datedPoints.minOrNull() ?: 0.0
    }
    val maxKg = remember(positiveAnimalWeights, datedPoints) {
        positiveAnimalWeights.maxOrNull() ?: datedPoints.maxOrNull() ?: 0.0
    }
    val deltaKg = if (datedPoints.size >= 2) datedPoints.last() - datedPoints.first() else null
    val lineColor = RanchGold
    val guideColor = MaterialTheme.colorScheme.outlineVariant

    BentoCardSurface(
        onClick = onOpenWeight,
        modifier = modifier.testTag("dashboard_weight_infographic")
    ) {
        BentoHeader(
            icon = Icons.Default.MonitorWeight,
            accent = lineColor,
            title = "Peso",
            trailing = deltaKg?.let { String.format(Locale.US, "%+.0f kg", it) }
        )

        if (datedPoints.size >= 2) {
            val chartMin = (datedPoints.minOrNull() ?: 0.0) * 0.92
            val chartMax = ((datedPoints.maxOrNull() ?: 1.0) * 1.06).coerceAtLeast(chartMin + 10.0)
            val range = (chartMax - chartMin).coerceAtLeast(1.0)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f))
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val stepX = w / (datedPoints.size - 1)
                    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    drawLine(
                        color = guideColor.copy(alpha = 0.45f),
                        start = Offset(0f, h * 0.5f),
                        end = Offset(w, h * 0.5f),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dash
                    )
                    val pts = datedPoints.mapIndexed { idx, v ->
                        Offset(
                            x = idx * stepX,
                            y = h - (((v - chartMin) / range).toFloat().coerceIn(0f, 1f) * h)
                        )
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
                        for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                    }
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawCircle(color = lineColor, radius = 3.2.dp.toPx(), center = pts.last())
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                if (maxKg > 0.0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(SlateCyan.copy(alpha = 0.55f), lineColor, StatusHealthy)
                                )
                            )
                    )
                } else {
                    Text(
                        text = "Sin pesajes",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (minKg > 0) "Mín ${String.format(Locale.US, "%.0f", minKg)}" else "Mín —",
                style = MonoCodeStyle.copy(fontSize = 10.sp),
                color = SlateCyan
            )
            Text(
                text = if (maxKg > 0) "Máx ${String.format(Locale.US, "%.0f", maxKg)}" else "Máx —",
                style = MonoCodeStyle.copy(fontSize = 10.sp),
                color = StatusHealthy
            )
        }
    }
}

/**
 * Tarjeta compacta del Banco de Semen (stock vs usadas para las 3 razas principales).
 */
@Composable
fun CompactSemenBankTile(
    entries: List<StrawRegistryEntry>,
    onOpenStraws: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = listOf(PastureEmerald, StatusPregnancy, SlateCyan, RanchGold, AzureBlue, StatusCalving)
    val breedSummaries = remember(entries) { buildStrawBreedSummaries(entries) }
    val totalAvailable = remember(entries) { entries.sumOf { it.cantidadDisponible.coerceAtLeast(0) } }
    val totalUsed = remember(entries) { entries.sumOf { it.usageCount.coerceAtLeast(0) } }
    val maxTotal = remember(breedSummaries) {
        breedSummaries.maxOfOrNull { it.totalAvailable + it.totalUsed }?.coerceAtLeast(1) ?: 1
    }

    BentoCardSurface(
        onClick = onOpenStraws,
        modifier = modifier.testTag("dashboard_straw_summary_card")
    ) {
        BentoHeader(
            icon = Icons.Default.Science,
            accent = SlateCyan,
            title = "Banco Semen",
            trailing = "$totalAvailable"
        )

        if (breedSummaries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Sin pajuelas",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically)
            ) {
                breedSummaries.take(3).forEachIndexed { index, summary ->
                    val color = palette[index % palette.size]
                    val combined = summary.totalAvailable + summary.totalUsed
                    val frac = (combined.toFloat() / maxTotal.toFloat()).coerceIn(0.12f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = summary.raza,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${summary.totalAvailable}",
                                style = MonoCodeStyle.copy(fontSize = 10.sp),
                                color = if (summary.totalAvailable > 0) color else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            if (combined > 0) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth(frac)
                                        .fillMaxHeight(),
                                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    if (summary.totalAvailable > 0) {
                                        Box(
                                            modifier = Modifier
                                                .weight(summary.totalAvailable.toFloat())
                                                .fillMaxHeight()
                                                .background(color)
                                        )
                                    }
                                    if (summary.totalUsed > 0) {
                                        Box(
                                            modifier = Modifier
                                                .weight(summary.totalUsed.toFloat())
                                                .fillMaxHeight()
                                                .background(StatusWarning.copy(alpha = 0.72f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${breedSummaries.size} ${if (breedSummaries.size == 1) "raza" else "razas"}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$totalUsed usadas",
                style = MonoCodeStyle.copy(fontSize = 10.sp),
                color = StatusWarning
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
                .size(5.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MonoCodeStyle.copy(fontSize = 9.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

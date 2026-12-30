package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Animal
import com.example.model.AnimalCategory
import com.example.model.CalvingRecord
import com.example.model.CalvingStatus
import com.example.model.InseminationRecord
import com.example.model.InseminationResult
import com.example.model.LotRecord
import com.example.model.PregnancyRecord
import com.example.model.PregnancyStatus
import com.example.model.SprayBathRecord
import com.example.model.StrawBreedSummary
import com.example.model.StrawRegistryEntry
import com.example.model.VaccinationRecord
import com.example.model.WeightRecord
import com.example.model.buildStrawBreedSummaries
import com.example.model.formatAnimalLabel
import com.example.model.resolvePregnancyGestationMonths
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HerdCompositionInfographicCard
import com.example.ui.components.ReproductionInfographicCard
import com.example.ui.components.SanityAndLotsInfographicRow
import com.example.ui.components.WeightTrendInfographicCard
import com.example.ui.components.addDaysIso
import com.example.ui.components.daysUntilIso
import com.example.ui.components.formatDisplayDate
import com.example.ui.theme.AzureBlue
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PastureEmerald
import com.example.ui.theme.RanchGold
import com.example.ui.theme.SlateCyan
import com.example.ui.theme.StatusCalving
import com.example.ui.theme.StatusCalvingBg
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusHealthyBg
import com.example.ui.theme.StatusInseminated
import com.example.ui.theme.StatusInseminatedBg
import com.example.ui.theme.StatusPregnancy
import com.example.ui.theme.StatusPregnancyBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.TelemetryHeroNumberStyle
import com.example.ui.theme.TelemetryValueStyle
import com.example.viewmodel.HerdKpis
import com.example.viewmodel.UiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    rancherName: String,
    farmName: String = "",
    ownerName: String = "",
    kpis: HerdKpis,
    animalsState: UiState<List<Animal>>,
    vaccinationsState: UiState<List<VaccinationRecord>>,
    inseminationsState: UiState<List<InseminationRecord>>,
    pregnanciesState: UiState<List<PregnancyRecord>>,
    calvingsState: UiState<List<CalvingRecord>>,
    weights: List<WeightRecord> = emptyList(),
    sprayBaths: List<SprayBathRecord> = emptyList(),
    lots: List<LotRecord> = emptyList(),
    strawRegistry: List<StrawRegistryEntry> = emptyList(),
    herdAgendaCount: Int = 0,
    syncedCalendarKeys: Set<String> = emptySet(),
    isCalendarConnected: Boolean = false,
    onQuickAddAnimal: () -> Unit,
    onQuickAddVaccination: () -> Unit,
    onQuickAddWeight: () -> Unit,
    onQuickAddInsemination: () -> Unit,
    onNavigateToInventory: () -> Unit,
    onNavigateToPregnancy: () -> Unit,
    onNavigateToCalving: () -> Unit,
    onNavigateToVaccinations: () -> Unit,
    onNavigateToWeights: () -> Unit = {},
    onNavigateToServices: () -> Unit = {},
    onNavigateToDistribution: () -> Unit = {},
    onNavigateToStraws: () -> Unit = {},
    onOpenCalendarAgenda: () -> Unit = {}
) {
    val animals = (animalsState as? UiState.Success)?.data.orEmpty()
    val vaccinations = (vaccinationsState as? UiState.Success)?.data.orEmpty()
    val inseminations = (inseminationsState as? UiState.Success)?.data.orEmpty()
    val pregnancies = (pregnanciesState as? UiState.Success)?.data.orEmpty()
    val calvings = (calvingsState as? UiState.Success)?.data.orEmpty()

    val activeLabors = calvings.filter { it.estadoParto == CalvingStatus.EN_PROCESO.name }
    val activePregnancies = pregnancies.filter {
        it.estado == PregnancyStatus.ACTIVA.name || it.estado == PregnancyStatus.PROXIMA_PARTO.name
    }
    val pendingChecks = inseminations.filter { it.resultado == InseminationResult.PENDIENTE.name }
    val upcomingVaccines = vaccinations.filter { it.proximaDosis.isNotBlank() }.take(4)

    val avgWeightDisplay = if (kpis.avgWeightKg > 0.0) {
        String.format(Locale.US, "%.0f kg", kpis.avgWeightKg)
    } else {
        "— kg"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Atmospheric Ranch Hero Header
        item {
            val greetingName = ownerName.trim().ifBlank { rancherName }
            val cleanFarm = farmName.trim()
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.85f))
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ranch_hero_1796293614377),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.24f,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xF00A0E14),
                                        Color(0xD80E1822),
                                        Color(0xCC0D231C)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = if (cleanFarm.isNotBlank()) {
                                        cleanFarm.uppercase(Locale.getDefault())
                                    } else {
                                        "PANEL DE HATO"
                                    },
                                    style = MonoCodeStyle,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = "${kpis.totalAnimals} CABEZAS",
                                    style = MonoCodeStyle,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Hola, $greetingName",
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Control sanitario, curva de peso y ciclo reproductivo en tiempo real",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Compact Quick Actions Docked Inside Hero
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickActionChipTile(
                                label = "Animal",
                                icon = Icons.Default.Pets,
                                accent = StatusHealthy,
                                onClick = onQuickAddAnimal,
                                testTag = "quick_add_animal"
                            )
                            QuickActionChipTile(
                                label = "Vacuna",
                                icon = Icons.Default.Vaccines,
                                accent = SlateCyan,
                                onClick = onQuickAddVaccination,
                                testTag = "quick_add_vaccination"
                            )
                            QuickActionChipTile(
                                label = "Pesaje",
                                icon = Icons.Default.MonitorWeight,
                                accent = RanchGold,
                                onClick = onQuickAddWeight,
                                testTag = "quick_add_weight"
                            )
                            QuickActionChipTile(
                                label = "Servicio",
                                icon = Icons.Default.Science,
                                accent = StatusPregnancy,
                                onClick = onQuickAddInsemination,
                                testTag = "quick_add_insemination"
                            )
                        }
                    }
                }
            }
        }

        // Loading / Error state
        if (animalsState is UiState.Loading) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Sincronizando datos del hato...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else if (animalsState is UiState.Error) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = animalsState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Asymmetric Telemetry Cockpit (Replaces the conventional 4-card KPI grid)
        item {
            HerdTelemetryCockpit(
                kpis = kpis,
                avgWeightDisplay = avgWeightDisplay,
                totalCalvings = calvings.size,
                onNavigateToInventory = onNavigateToInventory,
                onNavigateToPregnancy = onNavigateToPregnancy,
                onNavigateToCalving = onNavigateToCalving,
                onNavigateToVaccinations = onNavigateToVaccinations
            )
        }

        if (animalsState is UiState.Success && animals.isEmpty()) {
            item {
                StrawInventorySummaryCard(
                    entries = strawRegistry,
                    onOpenStraws = onNavigateToStraws
                )
            }
            item {
                EmptyStateCard(
                    title = "Tu inventario ganadero está listo",
                    subtitle = "Agrega tu primera vaca, novilla, ternero o toro para comenzar el control de peso, vacunación y reproducción.",
                    actionLabel = "Registrar primer animal",
                    onAction = onQuickAddAnimal
                )
            }
        } else {
            // Active Calving Priority Rail
            if (activeLabors.isNotEmpty()) {
                item {
                    Surface(
                        color = StatusCalvingBg,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, StatusCalving.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .clickable { onNavigateToCalving() }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(5.dp)
                                    .fillMaxHeight()
                                    .background(StatusCalving)
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_cow_calving),
                                        contentDescription = null,
                                        tint = StatusCalving,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Atención prioritaria: ${activeLabors.size} vaca(s) en parto",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = StatusCalving
                                    )
                                }
                                activeLabors.forEach { calving ->
                                    Text(
                                        text = "• ${formatAnimalLabel(calving.vacaArete, calving.vacaNombre)} — desde ${formatDisplayDate(calving.fechaParto)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Button(
                                    onClick = onNavigateToCalving,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = StatusCalving,
                                        contentColor = Color(0xFF281100)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Ir a Vacas en Parto", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            // Herd Composition Infographic (Sex ratio + Category vertical bars)
            item {
                HerdCompositionInfographicCard(
                    animals = animals,
                    onOpenInventory = onNavigateToInventory
                )
            }

            // Sanity & Lots Radial Semi-Arc Gauges
            item {
                SanityAndLotsInfographicRow(
                    animals = animals,
                    vaccinations = vaccinations,
                    sprayBaths = sprayBaths,
                    lots = lots,
                    onOpenVaccinations = onNavigateToVaccinations,
                    onOpenDistribution = onNavigateToDistribution
                )
            }

            // Reproduction Donut & Funnel Infographic
            item {
                ReproductionInfographicCard(
                    inseminations = inseminations,
                    pregnancies = pregnancies,
                    calvings = calvings,
                    onOpenServices = onNavigateToServices,
                    onOpenPregnancy = onNavigateToPregnancy,
                    onOpenCalving = onNavigateToCalving
                )
            }

            // Weight Trend Area / Line Chart Infographic
            item {
                WeightTrendInfographicCard(
                    animals = animals,
                    weights = weights,
                    onOpenWeight = onNavigateToWeights
                )
            }

            // Straw Inventory Summary by Breed (with visual stock vs usage bars)
            item {
                StrawInventorySummaryCard(
                    entries = strawRegistry,
                    onOpenStraws = onNavigateToStraws
                )
            }

            // Upcoming Pregnancies, Checks, Vaccines & Calendar Sync
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Agenda del hato",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "Partos, celos y refuerzos sanitarios",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            FilledTonalButton(
                                onClick = onOpenCalendarAgenda,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("dashboard_calendar_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isCalendarConnected) "Agenda" else "Conectar",
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (activePregnancies.isEmpty() && pendingChecks.isEmpty() && upcomingVaccines.isEmpty()) {
                            Text(
                                text = "No hay fechas próximas de parto, celo o vacuna. Abre Google Calendar para revisar tus eventos.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            activePregnancies.take(3).forEach { preg ->
                                val days = daysUntilIso(preg.fechaProbableParto)
                                val daysLabel = when {
                                    days == null -> formatDisplayDate(preg.fechaProbableParto)
                                    days < 0 -> "Vencida (${-days} d)"
                                    days == 0L -> "Parto hoy"
                                    else -> "Faltan $days d"
                                }
                                val gestMonths = resolvePregnancyGestationMonths(preg, inseminations)
                                AgendaRow(
                                    iconPainter = painterResource(R.drawable.ic_cow_pregnant),
                                    tint = StatusPregnancy,
                                    bg = StatusPregnancyBg,
                                    title = formatAnimalLabel(preg.vacaArete, preg.vacaNombre),
                                    tagText = "${gestMonths}m",
                                    subtitle = "Parto est.: ${formatDisplayDate(preg.fechaProbableParto)} • $daysLabel",
                                    progress = (gestMonths.toFloat() / 9f).coerceIn(0.05f, 1f),
                                    isSynced = "preg_${preg.id}" in syncedCalendarKeys,
                                    onClick = onNavigateToPregnancy
                                )
                            }
                            pendingChecks.take(2).forEach { insem ->
                                val celoDate = insem.fechaChequeoPrenez.ifBlank { addDaysIso(insem.fechaInseminacion, 21) }
                                AgendaRow(
                                    icon = Icons.Default.Science,
                                    tint = StatusWarning,
                                    bg = StatusWarningBg,
                                    title = "Próximo celo • ${formatAnimalLabel(insem.vacaArete, insem.vacaNombre)}",
                                    tagText = "21d",
                                    subtitle = "Chequeo: ${formatDisplayDate(celoDate)} • Serv. ${formatDisplayDate(insem.fechaInseminacion)}",
                                    isSynced = "insem_${insem.id}" in syncedCalendarKeys,
                                    onClick = onNavigateToPregnancy
                                )
                            }
                            upcomingVaccines.take(2).forEach { vacc ->
                                AgendaRow(
                                    icon = Icons.Default.Vaccines,
                                    tint = StatusHealthy,
                                    bg = StatusHealthyBg,
                                    title = "Refuerzo ${vacc.vacuna}",
                                    tagText = vacc.animalArete.ifBlank { null },
                                    subtitle = "${formatAnimalLabel(vacc.animalArete, vacc.animalNombre)} • ${formatDisplayDate(vacc.proximaDosis)}",
                                    isSynced = "vacc_${vacc.id}" in syncedCalendarKeys,
                                    onClick = onNavigateToVaccinations
                                )
                            }
                            if (herdAgendaCount > 0) {
                                TextButton(
                                    onClick = onOpenCalendarAgenda,
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("Ver agenda completa ($herdAgendaCount)")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HerdTelemetryCockpit(
    kpis: HerdKpis,
    avgWeightDisplay: String,
    totalCalvings: Int,
    onNavigateToInventory: () -> Unit,
    onNavigateToPregnancy: () -> Unit,
    onNavigateToCalving: () -> Unit,
    onNavigateToVaccinations: () -> Unit
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val otherHerd = (kpis.totalAnimals - kpis.pregnantCount - kpis.calvingActiveCount).coerceAtLeast(0)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Section header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TELEMETRÍA DEL HATO",
                    style = MonoCodeStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${kpis.cowsAndHeifers} hembras activas",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Asymmetric Split Cockpit (Gauge left + 3 interactive telemetry lines right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Zone: Custom Canvas Herd Ring Gauge (tap -> Inventory)
                Column(
                    modifier = Modifier
                        .weight(0.43f)
                        .fillMaxHeight()
                        .clickable(onClick = onNavigateToInventory)
                        .padding(horizontal = 12.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier.size(116.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(116.dp)) {
                            val strokeWidth = 11.dp.toPx()
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidth)
                            )
                            val total = kpis.totalAnimals.toFloat()
                            if (total > 0f) {
                                val segments = listOf(
                                    kpis.pregnantCount.toFloat() to StatusPregnancy,
                                    kpis.calvingActiveCount.toFloat() to StatusCalving,
                                    otherHerd.toFloat() to PastureEmerald
                                ).filter { it.first > 0f }
                                val gap = if (segments.size > 1) 5f else 0f
                                var start = -90f
                                segments.forEach { (count, color) ->
                                    val rawSweep = (count / total) * 360f
                                    val sweep = (rawSweep - gap).coerceAtLeast(3f)
                                    drawArc(
                                        color = color,
                                        startAngle = start + gap / 2f,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                    start += rawSweep
                                }
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${kpis.totalAnimals}",
                                style = TelemetryHeroNumberStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "INVENTARIO",
                                style = MonoCodeStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Ver animales →",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Right Zone: 3 Stacked Telemetry Readout Rows (replaces separate cards)
                Column(modifier = Modifier.weight(0.57f)) {
                    TelemetryReadoutRow(
                        label = "Vacas en preñez",
                        value = "${kpis.pregnantCount}",
                        detail = "${kpis.pendingInseminations} insem. pendientes",
                        accent = StatusPregnancy,
                        onClick = onNavigateToPregnancy
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    TelemetryReadoutRow(
                        label = "Vacas en parto",
                        value = "${kpis.calvingActiveCount}",
                        detail = "$totalCalvings partos registrados",
                        accent = StatusCalving,
                        onClick = onNavigateToCalving
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    TelemetryReadoutRow(
                        label = "Peso promedio",
                        value = avgWeightDisplay,
                        detail = "${kpis.totalVaccinations} vacunas aplicadas",
                        accent = StatusHealthy,
                        onClick = onNavigateToVaccinations
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryReadoutRow(
    label: String,
    value: String,
    detail: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = value,
            style = TelemetryValueStyle,
            color = accent
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StrawInventorySummaryCard(
    entries: List<StrawRegistryEntry>,
    onOpenStraws: () -> Unit
) {
    val palette = listOf(
        PastureEmerald,
        StatusPregnancy,
        SlateCyan,
        RanchGold,
        AzureBlue,
        StatusCalving
    )
    val breedSummaries: List<StrawBreedSummary> = remember(entries) { buildStrawBreedSummaries(entries) }
    val totalAvailable = remember(entries) { entries.sumOf { it.cantidadDisponible.coerceAtLeast(0) } }
    val totalUsed = remember(entries) { entries.sumOf { it.usageCount.coerceAtLeast(0) } }
    val barTotal = totalAvailable.coerceAtLeast(1)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onOpenStraws)
            .testTag("dashboard_straw_summary_card")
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Science,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "Banco de Semen",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (breedSummaries.isEmpty()) {
                                "Sin inventario registrado"
                            } else {
                                "${entries.size} código(s) • $totalUsed usada(s) • ${breedSummaries.size} ${if (breedSummaries.size == 1) "raza" else "razas"}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$totalAvailable DISP.",
                    style = MonoCodeStyle,
                    color = if (totalAvailable > 0) StatusHealthy else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (breedSummaries.isEmpty()) {
                Text(
                    text = "Añade pajuelas con código, nombre, raza, cantidad y fecha en Banco de Semen para ver el resumen aquí.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val withStock = breedSummaries.mapIndexedNotNull { index, summary ->
                        if (summary.totalAvailable > 0) {
                            Triple(summary, palette[index % palette.size], summary.totalAvailable)
                        } else null
                    }
                    withStock.forEach { (_, color, count) ->
                        Box(
                            modifier = Modifier
                                .weight((count.toFloat() / barTotal.toFloat()).coerceAtLeast(0.04f))
                                .fillMaxHeight()
                                .background(color)
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val maxTotal = breedSummaries.maxOfOrNull { it.totalAvailable + it.totalUsed }?.coerceAtLeast(1) ?: 1
                    breedSummaries.take(5).forEachIndexed { index, summary ->
                        val color = palette[index % palette.size]
                        val combined = summary.totalAvailable + summary.totalUsed
                        val barFraction = (combined.toFloat() / maxTotal.toFloat()).coerceIn(0.08f, 1f)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                    Text(
                                        text = summary.raza,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = buildString {
                                        append("${summary.totalAvailable} disp.")
                                        if (summary.totalUsed > 0) append(" • ${summary.totalUsed} us.")
                                    },
                                    style = MonoCodeStyle,
                                    color = if (summary.totalAvailable > 0) color else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                if (combined > 0) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth(barFraction)
                                            .fillMaxHeight(),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        if (summary.totalAvailable > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(summary.totalAvailable.toFloat())
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(color)
                                            )
                                        }
                                        if (summary.totalUsed > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(summary.totalUsed.toFloat())
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(StatusWarning.copy(alpha = 0.72f))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (breedSummaries.size > 5) {
                        Text(
                            text = "+${breedSummaries.size - 5} raza(s) más en Banco de Semen",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionChipTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun AgendaRow(
    icon: ImageVector? = null,
    iconPainter: Painter? = null,
    tint: Color,
    bg: Color,
    title: String,
    tagText: String? = null,
    subtitle: String,
    progress: Float? = null,
    isSynced: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = bg,
            border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                when {
                    iconPainter != null -> Icon(painter = iconPainter, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                    icon != null -> Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!tagText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = bg
                    ) {
                        Text(
                            text = tagText,
                            style = MonoCodeStyle,
                            color = tint,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (progress != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(tint)
                    )
                }
            }
        }
        if (isSynced) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Sincronizado en Google Calendar",
                tint = StatusHealthy,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Vaccines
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Animal
import com.example.model.CalvingRecord
import com.example.model.CalvingStatus
import com.example.model.InseminationRecord
import com.example.model.InseminationResult
import com.example.model.LotRecord
import com.example.model.PregnancyRecord
import com.example.model.PregnancyStatus
import com.example.model.SprayBathRecord
import com.example.model.StrawRegistryEntry
import com.example.model.VaccinationRecord
import com.example.model.WeightRecord
import com.example.model.formatAnimalLabel
import com.example.model.resolvePregnancyGestationMonths
import com.example.ui.components.CompactHerdCompositionTile
import com.example.ui.components.CompactLotsGaugeTile
import com.example.ui.components.CompactReproductionTile
import com.example.ui.components.CompactSanityGaugeTile
import com.example.ui.components.CompactSemenBankTile
import com.example.ui.components.CompactWeightTrendTile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.addDaysIso
import com.example.ui.components.daysUntilIso
import com.example.ui.components.formatDisplayDate
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.RanchGold
import com.example.ui.theme.StatusCalving
import com.example.ui.theme.StatusCalvingBg
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusHealthyBg
import com.example.ui.theme.StatusPregnancy
import com.example.ui.theme.StatusPregnancyBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.viewmodel.HerdKpis
import com.example.viewmodel.UiState
import java.util.Locale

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
    onQuickAddVaccination: () -> Unit = {},
    onQuickAddWeight: () -> Unit = {},
    onQuickAddInsemination: () -> Unit = {},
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
    val upcomingVaccines = vaccinations.filter { it.proximaDosis.isNotBlank() }.take(2)

    val avgWeightDisplay = if (kpis.avgWeightKg > 0.0) {
        String.format(Locale.US, "%.0f kg", kpis.avgWeightKg)
    } else {
        "— kg"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Slim Greeting Header
        item {
            val greetingName = ownerName.trim().ifBlank { rancherName }
            val cleanFarm = farmName.trim()
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .clickable(onClick = onNavigateToInventory),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ranch_hero_1796293614377),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.14f,
                        modifier = Modifier.matchParentSize()
                    )
                    val isDarkTheme = LocalIsDarkTheme.current
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.linearGradient(
                                    colors = if (isDarkTheme) {
                                        listOf(
                                            Color(0xF50A0E14),
                                            Color(0xDE0E1822),
                                            Color(0xD20D231C)
                                        )
                                    } else {
                                        listOf(
                                            Color(0xF2FFFFFF),
                                            Color(0xE8F1F8F5),
                                            Color(0xE0E5F4EE)
                                        )
                                    }
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (cleanFarm.isNotBlank()) {
                                    cleanFarm.uppercase(Locale.getDefault())
                                } else {
                                    "PANEL DE HATO"
                                },
                                style = MonoCodeStyle.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Hola, $greetingName",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${kpis.totalAnimals}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "CABEZAS",
                                style = MonoCodeStyle.copy(fontSize = 9.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sincronizando datos del hato...", style = MaterialTheme.typography.bodySmall)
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
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // 2x2 Compact KPI Mini-Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactKpiTile(
                        label = "Preñeces",
                        value = "${kpis.pregnantCount}",
                        detail = "${kpis.pendingInseminations} pend.",
                        accent = StatusPregnancy,
                        onClick = onNavigateToPregnancy,
                        modifier = Modifier.weight(1f)
                    )
                    CompactKpiTile(
                        label = "Partos",
                        value = "${kpis.calvingActiveCount}",
                        detail = "${calvings.size} total",
                        accent = StatusCalving,
                        onClick = onNavigateToCalving,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactKpiTile(
                        label = "Peso prom.",
                        value = avgWeightDisplay,
                        detail = "${weights.size} reg.",
                        accent = RanchGold,
                        onClick = onNavigateToWeights,
                        modifier = Modifier.weight(1f)
                    )
                    CompactKpiTile(
                        label = "Vacunas",
                        value = "${kpis.totalVaccinations}",
                        detail = "${sprayBaths.size} asp.",
                        accent = StatusHealthy,
                        onClick = onNavigateToVaccinations,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (animalsState is UiState.Success && animals.isEmpty()) {
            item {
                CompactSemenBankTile(
                    entries = strawRegistry,
                    onOpenStraws = onNavigateToStraws,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                EmptyStateCard(
                    title = "Tu inventario ganadero está listo",
                    subtitle = "Agrega tu primera vaca, novilla, ternero o toro para comenzar el control.",
                    actionLabel = "Registrar primer animal",
                    onAction = onQuickAddAnimal
                )
            }
        } else {
            // Compact Active Calving Alert Strip
            if (activeLabors.isNotEmpty()) {
                item {
                    Surface(
                        color = StatusCalvingBg,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, StatusCalving.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(onClick = onNavigateToCalving)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .fillMaxHeight()
                                    .background(StatusCalving)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Icon(
                                painter = painterResource(R.drawable.ic_cow_calving),
                                contentDescription = null,
                                tint = StatusCalving,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 10.dp)
                            ) {
                                Text(
                                    text = "${activeLabors.size} vaca(s) en parto activo",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusCalving,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = activeLabors.take(2).joinToString(", ") {
                                        formatAnimalLabel(it.vacaArete, it.vacaNombre)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Ver →",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = StatusCalving
                            )
                        }
                    }
                }
            }

            // Bento Grid Row 1: Composición | Reproducción
            item {
                AdaptiveBentoPair(
                    left = { mod ->
                        CompactHerdCompositionTile(
                            animals = animals,
                            onOpenInventory = onNavigateToInventory,
                            modifier = mod
                        )
                    },
                    right = { mod ->
                        CompactReproductionTile(
                            inseminations = inseminations,
                            pregnancies = pregnancies,
                            calvings = calvings,
                            onOpenServices = onNavigateToServices,
                            modifier = mod
                        )
                    }
                )
            }

            // Bento Grid Row 2: Sanidad | En lotes
            item {
                AdaptiveBentoPair(
                    left = { mod ->
                        CompactSanityGaugeTile(
                            animals = animals,
                            vaccinations = vaccinations,
                            sprayBaths = sprayBaths,
                            onOpenVaccinations = onNavigateToVaccinations,
                            modifier = mod
                        )
                    },
                    right = { mod ->
                        CompactLotsGaugeTile(
                            animals = animals,
                            lots = lots,
                            onOpenDistribution = onNavigateToDistribution,
                            modifier = mod
                        )
                    }
                )
            }

            // Bento Grid Row 3: Peso | Banco de Semen
            item {
                AdaptiveBentoPair(
                    left = { mod ->
                        CompactWeightTrendTile(
                            animals = animals,
                            weights = weights,
                            onOpenWeight = onNavigateToWeights,
                            modifier = mod
                        )
                    },
                    right = { mod ->
                        CompactSemenBankTile(
                            entries = strawRegistry,
                            onOpenStraws = onNavigateToStraws,
                            modifier = mod
                        )
                    }
                )
            }

            // Compact Agenda del Hato Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Agenda próxima",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FilledTonalButton(
                                onClick = onOpenCalendarAgenda,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dashboard_calendar_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (isCalendarConnected) "Agenda" else "Conectar",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (activePregnancies.isEmpty() && pendingChecks.isEmpty() && upcomingVaccines.isEmpty()) {
                            Text(
                                text = "Sin partos, celos ni refuerzos pendientes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            activePregnancies.take(2).forEach { preg ->
                                val days = daysUntilIso(preg.fechaProbableParto)
                                val daysLabel = when {
                                    days == null -> formatDisplayDate(preg.fechaProbableParto)
                                    days < 0 -> "Vencida (${-days}d)"
                                    days == 0L -> "Hoy"
                                    else -> "en ${days}d"
                                }
                                val gestMonths = resolvePregnancyGestationMonths(preg, inseminations)
                                AgendaRow(
                                    iconPainter = painterResource(R.drawable.ic_cow_pregnant),
                                    tint = StatusPregnancy,
                                    bg = StatusPregnancyBg,
                                    title = formatAnimalLabel(preg.vacaArete, preg.vacaNombre),
                                    tagText = "${gestMonths}m",
                                    subtitle = "Parto est. $daysLabel • ${formatDisplayDate(preg.fechaProbableParto)}",
                                    progress = (gestMonths.toFloat() / 9f).coerceIn(0.05f, 1f),
                                    isSynced = "preg_${preg.id}" in syncedCalendarKeys,
                                    onClick = onNavigateToPregnancy
                                )
                            }
                            pendingChecks.take(1).forEach { insem ->
                                val celoDate = insem.fechaChequeoPrenez.ifBlank { addDaysIso(insem.fechaInseminacion, 26) }
                                AgendaRow(
                                    icon = Icons.Default.Science,
                                    tint = StatusWarning,
                                    bg = StatusWarningBg,
                                    title = "Celo • ${formatAnimalLabel(insem.vacaArete, insem.vacaNombre)}",
                                    tagText = "26d",
                                    subtitle = "Chequeo ${formatDisplayDate(celoDate)}",
                                    isSynced = "insem_${insem.id}" in syncedCalendarKeys,
                                    onClick = onNavigateToPregnancy
                                )
                            }
                            upcomingVaccines.take(1).forEach { vacc ->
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
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .heightIn(min = 48.dp)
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
private fun AdaptiveBentoPair(
    left: @Composable (Modifier) -> Unit,
    right: @Composable (Modifier) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth < 310.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                left(Modifier.fillMaxWidth())
                right(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                left(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                right(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun CompactKpiTile(
    label: String,
    value: String,
    detail: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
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
            .padding(vertical = 5.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = bg,
            modifier = Modifier.size(32.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                when {
                    iconPainter != null -> Icon(painter = iconPainter, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                    icon != null -> Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
                }
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!tagText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = bg
                    ) {
                        Text(
                            text = tagText,
                            style = MonoCodeStyle.copy(fontSize = 9.sp),
                            color = tint,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (progress != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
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
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

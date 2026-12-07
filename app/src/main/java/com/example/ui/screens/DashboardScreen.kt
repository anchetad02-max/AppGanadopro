package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.model.PregnancyRecord
import com.example.model.PregnancyStatus
import com.example.model.VaccinationRecord
import com.example.model.formatAnimalLabel
import com.example.model.resolvePregnancyGestationMonths
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.addDaysIso
import com.example.ui.components.daysUntilIso
import com.example.ui.components.formatDisplayDate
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
import com.example.viewmodel.DriveBackupUiState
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
    herdAgendaCount: Int = 0,
    syncedCalendarKeys: Set<String> = emptySet(),
    isCalendarConnected: Boolean = false,
    driveState: DriveBackupUiState = DriveBackupUiState(),
    isOnline: Boolean = true,
    onQuickAddAnimal: () -> Unit,
    onQuickAddVaccination: () -> Unit,
    onQuickAddWeight: () -> Unit,
    onQuickAddInsemination: () -> Unit,
    onNavigateToInventory: () -> Unit,
    onNavigateToPregnancy: () -> Unit,
    onNavigateToCalving: () -> Unit,
    onNavigateToVaccinations: () -> Unit,
    onOpenCalendarAgenda: () -> Unit = {},
    onOpenDriveBackup: () -> Unit = {}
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Solid Color Header Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val greetingName = ownerName.trim().ifBlank { rancherName }
                    val cleanFarm = farmName.trim()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(
                            label = if (cleanFarm.isNotBlank()) {
                                "$cleanFarm • ${kpis.totalAnimals} cabezas"
                            } else {
                                "Hato activo • ${kpis.totalAnimals} cabezas"
                            },
                            textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            backgroundColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Hola, $greetingName",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = "Resumen sanitario, peso y ciclo reproductivo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        // Quick Actions Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Registro rápido",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionPill(
                        label = "+ Animal",
                        icon = Icons.Default.Pets,
                        onClick = onQuickAddAnimal,
                        testTag = "quick_add_animal"
                    )
                    QuickActionPill(
                        label = "+ Vacuna",
                        icon = Icons.Default.Vaccines,
                        onClick = onQuickAddVaccination,
                        testTag = "quick_add_vaccination"
                    )
                    QuickActionPill(
                        label = "+ Pesaje",
                        icon = Icons.Default.MonitorWeight,
                        onClick = onQuickAddWeight,
                        testTag = "quick_add_weight"
                    )
                    QuickActionPill(
                        label = "+ Inseminación",
                        icon = Icons.Default.Science,
                        onClick = onQuickAddInsemination,
                        testTag = "quick_add_insemination"
                    )
                }
            }
        }

        // Error or Loading Banner if applicable
        if (animalsState is UiState.Loading) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Sincronizando datos del hato...")
                }
            }
        } else if (animalsState is UiState.Error) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Text(
                        text = animalsState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // KPI Grid (2 rows of 2 cards)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiCard(
                        title = "Inventario total",
                        value = "${kpis.totalAnimals}",
                        subtitle = "${kpis.cowsAndHeifers} vacas y novillas",
                        icon = Icons.Default.Pets,
                        accent = StatusHealthy,
                        accentBg = StatusHealthyBg,
                        onClick = onNavigateToInventory,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Peso promedio",
                        value = if (kpis.avgWeightKg > 0.0) {
                            String.format(Locale.US, "%.0f kg", kpis.avgWeightKg)
                        } else "—",
                        subtitle = "${kpis.totalVaccinations} vacunas aplicadas",
                        icon = Icons.Default.MonitorWeight,
                        accent = StatusInseminated,
                        accentBg = StatusInseminatedBg,
                        onClick = onNavigateToVaccinations,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiCard(
                        title = "Vacas en preñez",
                        value = "${kpis.pregnantCount}",
                        subtitle = "${kpis.pendingInseminations} insem. por chequear",
                        iconPainter = painterResource(R.drawable.ic_cow_pregnant),
                        accent = StatusPregnancy,
                        accentBg = StatusPregnancyBg,
                        onClick = onNavigateToPregnancy,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Vacas en parto",
                        value = "${kpis.calvingActiveCount}",
                        subtitle = "${calvings.size} partos registrados",
                        iconPainter = painterResource(R.drawable.ic_cow_calving),
                        accent = StatusCalving,
                        accentBg = StatusCalvingBg,
                        onClick = onNavigateToCalving,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Empty welcome if no animals yet
        if (animalsState is UiState.Success && animals.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Tu inventario ganadero está listo",
                    subtitle = "Agrega tu primera vaca, novilla, ternero o toro para comenzar el control de peso, vacunación y reproducción.",
                    actionLabel = "Registrar primer animal",
                    onAction = onQuickAddAnimal
                )
            }
        } else {
            // Active Calving Alert
            if (activeLabors.isNotEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = StatusCalvingBg),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth().clickable { onNavigateToCalving() }
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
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
                                    text = "Atención: ${activeLabors.size} vaca(s) en labor de parto",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusCalving
                                )
                            }
                            activeLabors.forEach { calving ->
                                Text(
                                    text = "• ${formatAnimalLabel(calving.vacaArete, calving.vacaNombre)} (Desde ${formatDisplayDate(calving.fechaParto)})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Button(
                                onClick = onNavigateToCalving,
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Ir a Vacas en Parto", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            // Herd Category Breakdown
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Distribución del hato",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "${animals.size} total",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        AnimalCategory.entries.forEach { cat ->
                            val count = animals.count { it.categoria == cat.name }
                            val progress = if (animals.isNotEmpty()) count.toFloat() / animals.size.toFloat() else 0f
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(cat.label, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "$count",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }
            }

            // Upcoming Pregnancies, Checks, Vaccines & Calendar Sync
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Agenda reproductiva y sanitaria",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.weight(1f)
                            )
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
                                text = "No hay fechas próximas de parto, próximo celo o vacuna. Puedes abrir Google Calendar para revisar tus eventos.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            activePregnancies.take(3).forEach { preg ->
                                val days = daysUntilIso(preg.fechaProbableParto)
                                val daysLabel = when {
                                    days == null -> formatDisplayDate(preg.fechaProbableParto)
                                    days < 0 -> "Fecha vencida (${-days} d)"
                                    days == 0L -> "Parto probable hoy"
                                    else -> "Faltan $days días"
                                }
                                val gestMonths = resolvePregnancyGestationMonths(preg, inseminations)
                                AgendaRow(
                                    iconPainter = painterResource(R.drawable.ic_cow_pregnant),
                                    tint = StatusPregnancy,
                                    bg = StatusPregnancyBg,
                                    title = "${formatAnimalLabel(preg.vacaArete, preg.vacaNombre)} (${gestMonths}m)",
                                    subtitle = "Parto est.: ${formatDisplayDate(preg.fechaProbableParto)} • $daysLabel",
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
                                    title = "Próximo celo: ${formatAnimalLabel(insem.vacaArete, insem.vacaNombre)}",
                                    subtitle = "Est.: ${formatDisplayDate(celoDate)} • Insem. ${formatDisplayDate(insem.fechaInseminacion)}",
                                    isSynced = "insem_${insem.id}" in syncedCalendarKeys,
                                    onClick = onNavigateToPregnancy
                                )
                            }
                            upcomingVaccines.take(2).forEach { vacc ->
                                AgendaRow(
                                    icon = Icons.Default.Vaccines,
                                    tint = StatusHealthy,
                                    bg = StatusHealthyBg,
                                    title = "Refuerzo ${vacc.vacuna}: ${formatAnimalLabel(vacc.animalArete, vacc.animalNombre)}",
                                    subtitle = "Próxima dosis: ${formatDisplayDate(vacc.proximaDosis)}",
                                    isSynced = "vacc_${vacc.id}" in syncedCalendarKeys,
                                    onClick = onNavigateToVaccinations
                                )
                            }
                            if (herdAgendaCount > 0) {
                                TextButton(
                                    onClick = onOpenCalendarAgenda,
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("Ver agenda completa y calendario ($herdAgendaCount)")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Google Drive Auto-Backup Status Card
        item {
            val (driveIcon, driveTint, driveBg, driveSubtitle) = when {
                driveState.isBackingUp -> QuadrupleDrive(
                    Icons.Default.Backup,
                    StatusInseminated,
                    StatusInseminatedBg,
                    "Subiendo libro Excel y respaldo en Drive..."
                )
                driveState.pendingBackup && !isOnline -> QuadrupleDrive(
                    Icons.Default.CloudOff,
                    StatusWarning,
                    StatusWarningBg,
                    "Cambios pendientes • Se actualizará el archivo único al conectarse a internet."
                )
                driveState.isConnected && driveState.autoBackupEnabled -> QuadrupleDrive(
                    Icons.Default.CloudDone,
                    StatusHealthy,
                    StatusHealthyBg,
                    when {
                        driveState.isBackedUpToday ->
                            "Actualizado hoy • Mismo libro Excel y respaldo (${driveState.lastBackupRecordCount} reg.)"
                        driveState.lastBackupMillis > 0L ->
                            "Actualización automática activa • Se sincroniza al conectar (${driveState.lastBackupRecordCount} reg.)"
                        else ->
                            "Drive conectado • Actualiza el archivo único al conectar a internet"
                    }
                )
                else -> QuadrupleDrive(
                    Icons.Default.Backup,
                    StatusInseminated,
                    StatusInseminatedBg,
                    "Conecta Google Drive para actualizar tu libro Excel y respaldo único al conectar."
                )
            }
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenDriveBackup)
                    .testTag("dashboard_drive_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = driveBg,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = driveIcon,
                                contentDescription = null,
                                tint = driveTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Libro Excel y Respaldo Drive",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = driveSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenDriveBackup,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("dashboard_drive_button")
                    ) {
                        Text(
                            text = if (driveState.isConnected) "Drive" else "Conectar",
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

private data class QuadrupleDrive(
    val icon: ImageVector,
    val tint: Color,
    val bg: Color,
    val subtitle: String
)

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    FilledTonalButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = Modifier.heightIn(min = 48.dp).testTag(testTag),
        shape = MaterialTheme.shapes.medium
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector? = null,
    iconPainter: Painter? = null,
    accent: Color,
    accentBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = accentBg,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    when {
                        iconPainter != null -> Icon(
                            painter = iconPainter,
                            contentDescription = title,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                        icon != null -> Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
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
    subtitle: String,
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
            shape = CircleShape,
            color = bg,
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (isSynced) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Sincronizado en Google Calendar",
                tint = StatusHealthy,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

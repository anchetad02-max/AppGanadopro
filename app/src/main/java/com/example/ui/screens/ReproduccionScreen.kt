package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Animal
import java.text.SimpleDateFormat
import java.util.Locale
import com.example.model.AnimalSex
import com.example.model.BullPurityLevel
import com.example.model.CalvingRecord
import com.example.model.CalvingStatus
import com.example.model.CalvingType
import com.example.model.CalfSex
import com.example.model.InseminationRecord
import com.example.model.InseminationResult
import com.example.model.PregnancyRecord
import com.example.model.PregnancyStatus
import com.example.model.ServiceType
import com.example.model.StrawBreedSummary
import com.example.model.StrawCatalogItem
import com.example.model.StrawRegistryEntry
import com.example.model.buildStrawBreedSummaries
import com.example.model.calculateGestationFromDates
import com.example.model.daysBetweenIsoUtc
import com.example.model.filterStrawRegistry
import com.example.model.formatAnimalLabel
import com.example.model.formatGestationSummaryText
import com.example.model.normalizeStrawCode
import com.example.model.resolveBullDisplayWithPurity
import com.example.model.resolveBullPurityDisplay
import com.example.model.resolvePregnancyGestationMonths
import com.example.model.resolvePregnancyServiceDate
import com.example.model.resolvePregnancyServiceType
import com.example.model.resolvePregnancySirePurity
import com.example.ui.components.AnimalPickerField
import com.example.ui.components.AnimalSelectionField
import com.example.ui.components.CalvingStatusBadge
import com.example.ui.components.CompactFilterPill
import com.example.ui.components.CompactSearchField
import com.example.ui.components.DateFieldWithPicker
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EnumChipsRow
import com.example.ui.components.GuardedFormSheet
import com.example.ui.components.InseminationResultBadge
import com.example.ui.components.PregnancyStatusBadge
import androidx.compose.material.icons.filled.Edit
import com.example.ui.components.RecordDisplayModeToggle
import com.example.ui.components.StatusBadge
import com.example.ui.components.addDaysIso
import com.example.ui.components.daysUntilIso
import com.example.ui.components.formatDisplayDate
import com.example.ui.components.todayIsoDate
import com.example.ui.theme.StatusCalving
import com.example.ui.theme.StatusCalvingBg
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusHealthyBg
import com.example.ui.theme.StatusPregnancy
import com.example.ui.theme.StatusPregnancyBg
import com.example.ui.theme.StatusUrgent
import com.example.ui.theme.StatusUrgentBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.viewmodel.InseminationStats
import com.example.viewmodel.RecordDisplayMode
import com.example.viewmodel.UiState
import com.example.viewmodel.calculateInseminationStats

@Composable
fun ReproduccionScreen(
    initialSubTab: Int = 0,
    animals: List<Animal>,
    inseminationsState: UiState<List<InseminationRecord>>,
    pregnanciesState: UiState<List<PregnancyRecord>>,
    calvingsState: UiState<List<CalvingRecord>>,
    strawRegistry: List<StrawRegistryEntry> = emptyList(),
    displayMode: RecordDisplayMode,
    isSaving: Boolean,
    onDisplayModeChange: (RecordDisplayMode) -> Unit,
    onOpenAddInsemination: (Animal?) -> Unit,
    onOpenAddInseminationWithStraw: (StrawRegistryEntry) -> Unit = { onOpenAddInsemination(null) },
    onAddStrawCatalogItem: (StrawCatalogItem, Boolean) -> Unit = { _, _ -> },
    onRemoveStrawCatalogItem: (String) -> Unit = {},
    onOpenAddPregnancy: () -> Unit,
    onOpenAddCalving: (Animal?, PregnancyRecord?) -> Unit,
    onConfirmInseminationOutcome: (InseminationRecord, InseminationResult, String, String, Long) -> Unit,
    onUpdatePregnancy: (PregnancyRecord, Long, PregnancyStatus, String, String, String, String) -> Unit,
    onCompleteCalving: (CalvingRecord, CalvingStatus, CalvingType, Long, CalfSex, Double, String) -> Unit,
    onDeleteInsemination: (String) -> Unit,
    onDeletePregnancy: (String) -> Unit,
    onDeleteCalving: (String) -> Unit
) {
    val females = remember(animals) { animals.filter { it.sexo == AnimalSex.HEMBRA.name } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (initialSubTab) {
                        0 -> onOpenAddInsemination(null)
                        1 -> onOpenAddPregnancy()
                        else -> onOpenAddCalving(null, null)
                    }
                },
                modifier = Modifier.testTag("fab_reproduccion"),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Nuevo registro reproductivo")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            when (initialSubTab) {
                0 -> InseminationsTab(
                    state = inseminationsState,
                    females = females,
                    strawRegistry = strawRegistry,
                    displayMode = displayMode,
                    isSaving = isSaving,
                    onDisplayModeChange = onDisplayModeChange,
                    onAdd = { onOpenAddInsemination(null) },
                    onReinseminate = { cow -> onOpenAddInsemination(cow) },
                    onUseStraw = onOpenAddInseminationWithStraw,
                    onAddStraw = onAddStrawCatalogItem,
                    onRemoveStraw = onRemoveStrawCatalogItem,
                    onConfirmOutcome = onConfirmInseminationOutcome,
                    onDelete = onDeleteInsemination
                )
                1 -> PregnanciesTab(
                    state = pregnanciesState,
                    inseminations = (inseminationsState as? UiState.Success)?.data.orEmpty(),
                    allAnimals = animals,
                    females = females,
                    displayMode = displayMode,
                    isSaving = isSaving,
                    onDisplayModeChange = onDisplayModeChange,
                    onAdd = onOpenAddPregnancy,
                    onUpdatePregnancy = onUpdatePregnancy,
                    onStartCalving = { preg ->
                        val cow = females.firstOrNull { it.id == preg.vacaId }
                        onOpenAddCalving(cow, preg)
                    },
                    onDelete = onDeletePregnancy
                )
                else -> CalvingsTab(
                    state = calvingsState,
                    displayMode = displayMode,
                    isSaving = isSaving,
                    onDisplayModeChange = onDisplayModeChange,
                    onAdd = { onOpenAddCalving(null, null) },
                    onCompleteCalving = onCompleteCalving,
                    onDelete = onDeleteCalving
                )
            }
        }
    }
}

@Composable
private fun InseminationsTab(
    state: UiState<List<InseminationRecord>>,
    females: List<Animal>,
    strawRegistry: List<StrawRegistryEntry>,
    displayMode: RecordDisplayMode,
    isSaving: Boolean,
    onDisplayModeChange: (RecordDisplayMode) -> Unit,
    onAdd: () -> Unit,
    onReinseminate: (Animal) -> Unit,
    onUseStraw: (StrawRegistryEntry) -> Unit,
    onAddStraw: (StrawCatalogItem, Boolean) -> Unit,
    onRemoveStraw: (String) -> Unit,
    onConfirmOutcome: (InseminationRecord, InseminationResult, String, String, Long) -> Unit,
    onDelete: (String) -> Unit
) {
    var confirmDialogTarget by remember { mutableStateOf<InseminationRecord?>(null) }
    var detailTarget by remember { mutableStateOf<InseminationRecord?>(null) }
    var showAddStrawDialog by rememberSaveable { mutableStateOf(false) }
    var editingStrawCode by rememberSaveable { mutableStateOf<String?>(null) }
    val editingStraw = remember(editingStrawCode, strawRegistry) {
        val code = editingStrawCode ?: return@remember null
        strawRegistry.firstOrNull { normalizeStrawCode(it.codigo) == normalizeStrawCode(code) }
    }

    when (state) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        is UiState.Error -> Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
            Text(state.message, modifier = Modifier.padding(16.dp))
        }
        is UiState.Success -> {
            val list = state.data
            if (list.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StrawRegistryCard(
                        entries = strawRegistry,
                        onAddNewStraw = {
                            editingStrawCode = null
                            showAddStrawDialog = true
                        },
                        onEditStraw = { entry ->
                            editingStrawCode = entry.codigo
                            showAddStrawDialog = false
                        },
                        onUseStraw = onUseStraw,
                        onRemoveUnusedStraw = onRemoveStraw
                    )
                    EmptyStateCard(
                        title = "Sin registros de servicio",
                        subtitle = "Registra servicios artificiales o de monta natural, pajillas, inseminador y próximo celo.",
                        actionLabel = "Registrar servicio",
                        onAction = onAdd
                    )
                }
            } else {
                val stats = remember(list) { calculateInseminationStats(list) }
                val failedByCow = remember(list) {
                    list.groupBy { it.vacaId }
                        .mapValues { (_, recs) -> recs.count { it.resultado == InseminationResult.NEGATIVA.name } }
                }

                LazyColumn(
                    contentPadding = PaddingValues(bottom = 88.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        InseminationStatsCard(stats = stats)
                        Spacer(modifier = Modifier.height(10.dp))
                        StrawRegistryCard(
                            entries = strawRegistry,
                            onAddNewStraw = {
                                editingStrawCode = null
                                showAddStrawDialog = true
                            },
                            onEditStraw = { entry ->
                                editingStrawCode = entry.codigo
                                showAddStrawDialog = false
                            },
                            onUseStraw = onUseStraw,
                            onRemoveUnusedStraw = onRemoveStraw
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${list.size} servicio(s)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            RecordDisplayModeToggle(
                                mode = displayMode,
                                onModeChange = onDisplayModeChange
                            )
                        }
                    }

                    if (displayMode == RecordDisplayMode.TARJETAS) {
                        items(list, key = { it.id }) { item ->
                            val resultEnum = InseminationResult.fromRaw(item.resultado)
                            val cowFailures = failedByCow[item.vacaId] ?: 0
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                                    .clickable { detailTarget = item }
                                    .testTag("insemination_card_${item.id}")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = formatAnimalLabel(item.vacaArete, item.vacaNombre),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${formatDisplayDate(item.fechaInseminacion)} • ${ServiceType.fromRaw(item.tipoServicio).label}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDelete(item.id) }) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Eliminar inseminación",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        InseminationResultBadge(item.resultado)
                                        val bullDisplay = resolveBullDisplayWithPurity(item.toroRaza, item.toroPureza)
                                        if (bullDisplay.isNotBlank()) {
                                            StatusBadge(
                                                label = "Toro: $bullDisplay",
                                                textColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                                backgroundColor = MaterialTheme.colorScheme.secondaryContainer
                                            )
                                        }
                                        if (cowFailures > 0) {
                                            StatusBadge(
                                                label = "$cowFailures ${if (cowFailures == 1) "fallida" else "fallidas"}",
                                                textColor = StatusUrgent,
                                                backgroundColor = StatusUrgentBg
                                            )
                                        }
                                    }

                                    if (item.fechaChequeoPrenez.isNotBlank()) {
                                        Text(
                                            text = "Próximo celo: ${formatDisplayDate(item.fechaChequeoPrenez)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (resultEnum == InseminationResult.PENDIENTE) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            FilledTonalButton(
                                                onClick = { confirmDialogTarget = item },
                                                enabled = !isSaving,
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Confirmar preñez", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    onConfirmOutcome(item, InseminationResult.NEGATIVA, todayIsoDate(), "", 1L)
                                                },
                                                enabled = !isSaving,
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusUrgent),
                                                border = BorderStroke(1.dp, StatusUrgent.copy(alpha = 0.6f)),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Fallida", maxLines = 1, softWrap = false)
                                            }
                                        }
                                    } else if (resultEnum == InseminationResult.NEGATIVA) {
                                        FilledTonalButton(
                                            onClick = {
                                                val cow = females.firstOrNull { it.id == item.vacaId }
                                                    ?: Animal(
                                                        id = item.vacaId,
                                                        arete = item.vacaArete,
                                                        nombre = item.vacaNombre,
                                                        sexo = AnimalSex.HEMBRA.name
                                                    )
                                                onReinseminate(cow)
                                            },
                                            enabled = !isSaving,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Volver a inseminar", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Fecha",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(0.28f)
                                    )
                                    Text(
                                        text = "Nombre",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(0.36f)
                                    )
                                    Text(
                                        text = "Raza del toro",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(0.36f)
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        itemsIndexed(list, key = { _, item -> item.id }) { index, item ->
                        val isLast = index == list.lastIndex
                        val resultEnum = InseminationResult.fromRaw(item.resultado)
                        val cowFailures = failedByCow[item.vacaId] ?: 0
                        val resultColor = when (resultEnum) {
                            InseminationResult.PENDIENTE -> StatusWarning
                            InseminationResult.POSITIVA -> StatusHealthy
                            InseminationResult.NEGATIVA -> StatusUrgent
                        }
                        val rowShape = if (isLast) {
                            RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
                        } else {
                            RoundedCornerShape(0.dp)
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            shape = rowShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .clickable { detailTarget = item }
                                .testTag("insemination_row_${item.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(0.28f)
                                            .padding(end = 6.dp)
                                    ) {
                                        Text(
                                            text = formatShortDate(item.fechaInseminacion),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = resultEnum.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = resultColor
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(0.36f)
                                            .padding(end = 6.dp)
                                    ) {
                                        val cleanCowArete = item.vacaArete.trim()
                                        val cleanCowNombre = item.vacaNombre.trim()
                                        val hasSeparateArete = cleanCowArete.isNotBlank() &&
                                            cleanCowNombre.isNotBlank() &&
                                            !cleanCowArete.equals(cleanCowNombre, ignoreCase = true) &&
                                            !cleanCowNombre.startsWith(cleanCowArete, ignoreCase = true) &&
                                            !cleanCowArete.equals("s/n", ignoreCase = true)

                                        Text(
                                            text = formatAnimalLabel(item.vacaArete, item.vacaNombre),
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (hasSeparateArete) {
                                            Text(
                                                text = cleanCowArete,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (cowFailures > 0) {
                                            Surface(
                                                color = StatusUrgentBg,
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier.padding(top = 3.dp)
                                            ) {
                                                Text(
                                                    text = "$cowFailures ${if (cowFailures == 1) "fallida" else "fallidas"}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = StatusUrgent,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = resolveBullDisplayWithPurity(item.toroRaza, item.toroPureza).ifBlank { "—" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(0.36f)
                                    )
                                }

                                if (resultEnum == InseminationResult.PENDIENTE) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FilledTonalButton(
                                            onClick = { confirmDialogTarget = item },
                                            enabled = !isSaving,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Confirmar preñez",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onConfirmOutcome(item, InseminationResult.NEGATIVA, todayIsoDate(), "", 1L)
                                            },
                                            enabled = !isSaving,
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusUrgent),
                                            border = BorderStroke(1.dp, StatusUrgent.copy(alpha = 0.6f)),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("fail_insemination_${item.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Fallida", maxLines = 1, softWrap = false)
                                        }
                                    }
                                } else if (resultEnum == InseminationResult.NEGATIVA) {
                                    FilledTonalButton(
                                        onClick = {
                                            val cow = females.firstOrNull { it.id == item.vacaId }
                                                ?: Animal(
                                                    id = item.vacaId,
                                                    arete = item.vacaArete,
                                                    nombre = item.vacaNombre,
                                                    sexo = AnimalSex.HEMBRA.name
                                                )
                                            onReinseminate(cow)
                                        },
                                        enabled = !isSaving,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("reinseminate_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Volver a inseminar",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        if (!isLast) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        }
                    }

                    item {
                        Text(
                            text = "Toca un registro para ver próximo celo, historial de intentos de la vaca o eliminar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 10.dp, start = 4.dp)
                        )
                    }
                }
            }
        }
    }

    detailTarget?.let { item ->
        val allRecords = (state as? UiState.Success)?.data.orEmpty()
        val cowStats = remember(allRecords, item.vacaId) {
            calculateInseminationStats(allRecords.filter { it.vacaId == item.vacaId })
        }

        AlertDialog(
            onDismissRequest = { detailTarget = null },
            title = {
                Text(text = formatAnimalLabel(item.vacaArete, item.vacaNombre))
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InseminationResultBadge(item.resultado)
                    Text("Fecha de servicio: ${formatDisplayDate(item.fechaInseminacion)}")
                    Text("Raza del toro: ${item.toroRaza.ifBlank { "—" }}")
                    val bullPurityDisp = resolveBullPurityDisplay(item.toroPureza)
                    if (bullPurityDisp.isNotBlank()) {
                        Text("Pureza del toro: $bullPurityDisp")
                    }
                    Text("Tipo de servicio: ${ServiceType.fromRaw(item.tipoServicio).label}")
                    if (item.fechaChequeoPrenez.isNotBlank()) {
                        Text("Próximo celo: ${formatDisplayDate(item.fechaChequeoPrenez)}")
                    }
                    if (item.codigoPajilla.isNotBlank()) {
                        Text("Cód. Pajilla: ${item.codigoPajilla}")
                    }
                    if (item.inseminador.isNotBlank()) {
                        Text("Inseminador: ${item.inseminador}")
                    }
                    if (item.notas.isNotBlank()) {
                        Text(
                            text = "Notas: ${item.notas}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Historial de esta vaca",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Servicios: ${cowStats.totalAttempts} • Fallidas: ${cowStats.failedCount} • Preñadas: ${cowStats.positiveCount}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "Acierto: ${formatRatePercent(cowStats.successRatePercent)} • Desacierto: ${formatRatePercent(cowStats.failureRatePercent)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (item.resultado == InseminationResult.PENDIENTE.name) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    detailTarget = null
                                    confirmDialogTarget = item
                                },
                                enabled = !isSaving,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = "Confirmar preñez",
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    detailTarget = null
                                    onConfirmOutcome(item, InseminationResult.NEGATIVA, todayIsoDate(), "", 1L)
                                },
                                enabled = !isSaving,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusUrgent),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = "Marcar como fallida",
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else if (item.resultado == InseminationResult.NEGATIVA.name) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                detailTarget = null
                                val cow = females.firstOrNull { it.id == item.vacaId }
                                    ?: Animal(
                                        id = item.vacaId,
                                        arete = item.vacaArete,
                                        nombre = item.vacaNombre,
                                        sexo = AnimalSex.HEMBRA.name
                                    )
                                onReinseminate(cow)
                            },
                            enabled = !isSaving,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Volver a inseminar",
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { detailTarget = null }) {
                    Text("Cerrar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onDelete(item.id)
                        detailTarget = null
                    }
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }

    confirmDialogTarget?.let { target ->
        var fechaConf by remember(target.id) { mutableStateOf(todayIsoDate()) }
        var fechaParto by remember(target.id) { mutableStateOf(addDaysIso(target.fechaInseminacion, 283)) }
        val serviceType = ServiceType.fromRaw(target.tipoServicio)
        val todayIso = remember(target.id) { todayIsoDate() }
        val autoCalc = remember(target.fechaInseminacion, todayIso) {
            calculateGestationFromDates(target.fechaInseminacion, todayIso)
        }
        val confBeforeService = target.fechaInseminacion.isNotBlank() &&
            fechaConf.isNotBlank() &&
            (daysBetweenIsoUtc(target.fechaInseminacion, fechaConf) ?: 0L) < 0L
        val isCalcValid = autoCalc != null && !confBeforeService
        val originNoun = if (serviceType == ServiceType.MONTA_NATURAL) "monta natural" else "inseminación"
        val bullDisplay = resolveBullDisplayWithPurity(target.toroRaza, target.toroPureza)

        AlertDialog(
            onDismissRequest = { confirmDialogTarget = null },
            title = { Text("Confirmar preñez") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("${formatAnimalLabel(target.vacaArete, target.vacaNombre)} pasará automáticamente al seguimiento de Vacas en Preñez.")
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${if (serviceType == ServiceType.MONTA_NATURAL) "Monta natural" else "Inseminación"}: ${formatDisplayDate(target.fechaInseminacion)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (bullDisplay.isNotBlank()) {
                                Text(
                                    text = "Toro padre: $bullDisplay",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    DateFieldWithPicker(
                        label = "Fecha de confirmación",
                        value = fechaConf,
                        onValueChange = { fechaConf = it }
                    )
                    DateFieldWithPicker(
                        label = "Fecha probable de parto",
                        value = fechaParto,
                        onValueChange = { fechaParto = it }
                    )
                    Surface(
                        color = if (isCalcValid) StatusPregnancyBg else StatusUrgentBg,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_gestation_auto_summary")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = when {
                                    confBeforeService ->
                                        "Fecha inválida: la confirmación debe ser igual o posterior al servicio."
                                    autoCalc == null ->
                                        "Fecha inválida: el día de la $originNoun no puede ser futuro."
                                    else ->
                                        "Gestación calculada: ${formatGestationSummaryText(autoCalc.months, autoCalc.daysSinceService, serviceType)}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isCalcValid) StatusPregnancy else StatusUrgent
                            )
                            if (isCalcValid) {
                                Text(
                                    text = "Calculado desde el día de la $originNoun hasta hoy",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val months = autoCalc?.months ?: 1L
                        onConfirmOutcome(target, InseminationResult.POSITIVA, fechaConf, fechaParto, months)
                        confirmDialogTarget = null
                    },
                    enabled = !isSaving && isCalcValid
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDialogTarget = null }) { Text("Cancelar") }
            }
        )
    }

    if (showAddStrawDialog || editingStraw != null) {
        AddStrawDialog(
            existingStraws = strawRegistry,
            initialEntry = editingStraw,
            onDismiss = {
                showAddStrawDialog = false
                editingStrawCode = null
            },
            onSave = { item, addToExisting ->
                onAddStraw(item, addToExisting)
                showAddStrawDialog = false
                editingStrawCode = null
            }
        )
    }
}

@Composable
private fun PregnanciesTab(
    state: UiState<List<PregnancyRecord>>,
    inseminations: List<InseminationRecord>,
    allAnimals: List<Animal> = emptyList(),
    females: List<Animal>,
    displayMode: RecordDisplayMode,
    isSaving: Boolean,
    onDisplayModeChange: (RecordDisplayMode) -> Unit,
    onAdd: () -> Unit,
    onUpdatePregnancy: (PregnancyRecord, Long, PregnancyStatus, String, String, String, String) -> Unit,
    onStartCalving: (PregnancyRecord) -> Unit,
    onDelete: (String) -> Unit
) {
    var editingPregnancy by remember { mutableStateOf<PregnancyRecord?>(null) }
    var selectedServiceFilter by remember { mutableStateOf<ServiceType?>(null) }

    when (state) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        is UiState.Error -> Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
            Text(state.message, modifier = Modifier.padding(16.dp))
        }
        is UiState.Success -> {
            val list = state.data
            if (list.isEmpty()) {
                EmptyStateCard(
                    title = "Sin vacas en preñez",
                    subtitle = "Confirma un servicio positivo o registra directamente una vaca preñada para controlar su gestación.",
                    actionLabel = "Registrar preñez",
                    onAction = onAdd
                )
            } else {
                val iaCount = remember(list, inseminations) {
                    list.count { resolvePregnancyServiceType(it, inseminations) == ServiceType.ARTIFICIAL }
                }
                val montaCount = remember(list, inseminations) {
                    list.count { resolvePregnancyServiceType(it, inseminations) == ServiceType.MONTA_NATURAL }
                }
                val filteredList = remember(list, inseminations, selectedServiceFilter) {
                    if (selectedServiceFilter == null) {
                        list
                    } else {
                        list.filter { resolvePregnancyServiceType(it, inseminations) == selectedServiceFilter }
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CompactFilterPill(
                            selected = selectedServiceFilter == null,
                            onClick = { selectedServiceFilter = null },
                            label = "Todos (${list.size})",
                            modifier = Modifier.testTag("pregnancy_filter_all")
                        )
                        CompactFilterPill(
                            selected = selectedServiceFilter == ServiceType.ARTIFICIAL,
                            onClick = { selectedServiceFilter = ServiceType.ARTIFICIAL },
                            label = "Inseminación Artificial ($iaCount)",
                            modifier = Modifier.testTag("pregnancy_filter_artificial")
                        )
                        CompactFilterPill(
                            selected = selectedServiceFilter == ServiceType.MONTA_NATURAL,
                            onClick = { selectedServiceFilter = ServiceType.MONTA_NATURAL },
                            label = "Monta Natural ($montaCount)",
                            modifier = Modifier.testTag("pregnancy_filter_monta")
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${filteredList.size} preñez(es)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        RecordDisplayModeToggle(
                            mode = displayMode,
                            onModeChange = onDisplayModeChange
                        )
                    }

                    if (filteredList.isEmpty()) {
                        EmptyStateCard(
                            title = "Sin coincidencias en preñez",
                            subtitle = "No hay registros de preñez para ${selectedServiceFilter?.label ?: "este filtro"}.",
                            actionLabel = "Limpiar filtro",
                            onAction = { selectedServiceFilter = null }
                        )
                    } else if (displayMode == RecordDisplayMode.TARJETAS) {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredList, key = { it.id }) { preg ->
                                val isActive = preg.estado == PregnancyStatus.ACTIVA.name || preg.estado == PregnancyStatus.PROXIMA_PARTO.name
                                val daysLeft = daysUntilIso(preg.fechaProbableParto)
                                val autoMonths = resolvePregnancyGestationMonths(preg, inseminations)
                                val serviceDate = resolvePregnancyServiceDate(preg, inseminations)
                                val sirePurity = resolvePregnancySirePurity(preg, inseminations, allAnimals)
                                val sireDisplay = resolveBullDisplayWithPurity(preg.toroPadre, sirePurity)
                                val progress = (autoMonths.toFloat() / 9f).coerceIn(0.05f, 1f)
                                val serviceType = resolvePregnancyServiceType(preg, inseminations)

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = formatAnimalLabel(preg.vacaArete, preg.vacaNombre),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        val subLine = buildList {
                                            if (serviceDate.isNotBlank()) {
                                                val datePrefix = when (serviceType) {
                                                    ServiceType.ARTIFICIAL -> "Insem."
                                                    ServiceType.MONTA_NATURAL -> "Monta"
                                                    null -> "Servicio"
                                                }
                                                add("$datePrefix: ${formatDisplayDate(serviceDate)}")
                                            }
                                            add("Conf.: ${formatDisplayDate(preg.fechaConfirmacion)}")
                                            if (sireDisplay.isNotBlank()) add("Toro: $sireDisplay")
                                        }.joinToString(" • ")
                                        Text(
                                            text = subLine,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDelete(preg.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Eliminar preñez")
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PregnancyStatusBadge(preg.estado)
                                    if (serviceType != null) {
                                        StatusBadge(
                                            label = serviceType.label,
                                            textColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                            backgroundColor = MaterialTheme.colorScheme.secondaryContainer
                                        )
                                    }
                                    if (daysLeft != null && isActive) {
                                        val label = when {
                                            daysLeft < 0 -> "Atraso ${-daysLeft} días"
                                            daysLeft == 0L -> "Parto hoy"
                                            else -> "Faltan $daysLeft días"
                                        }
                                        StatusBadge(
                                            label = label,
                                            textColor = if (daysLeft <= 21) StatusCalving else StatusPregnancy,
                                            backgroundColor = if (daysLeft <= 21) StatusCalvingBg else StatusPregnancyBg
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Gestación: $autoMonths de 9 meses", style = MaterialTheme.typography.labelLarge)
                                        Text("Parto est.: ${formatDisplayDate(preg.fechaProbableParto)}", style = MaterialTheme.typography.labelMedium)
                                    }
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                        color = StatusPregnancy
                                    )
                                }

                                if (isActive) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { editingPregnancy = preg },
                                            enabled = !isSaving,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                text = "Editar avance",
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Button(
                                            onClick = { onStartCalving(preg) },
                                            enabled = !isSaving,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                text = "Registrar parto",
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                    } else {
                        LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                            itemsIndexed(filteredList, key = { _, item -> item.id }) { idx, preg ->
                                val isFirst = idx == 0
                                val isLast = idx == filteredList.lastIndex
                                val isActive = preg.estado == PregnancyStatus.ACTIVA.name || preg.estado == PregnancyStatus.PROXIMA_PARTO.name
                                val serviceType = resolvePregnancyServiceType(preg, inseminations)
                                val shape = when {
                                    isFirst && isLast -> RoundedCornerShape(16.dp)
                                    isFirst -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                                    isLast -> RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
                                    else -> RoundedCornerShape(0.dp)
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    shape = shape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(shape)
                                        .clickable(enabled = isActive) { editingPregnancy = preg }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 60.dp)
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = formatAnimalLabel(preg.vacaArete, preg.vacaNombre),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val autoMonths = resolvePregnancyGestationMonths(preg, inseminations)
                                            val sirePurity = resolvePregnancySirePurity(preg, inseminations, allAnimals)
                                            val sireDisplay = resolveBullDisplayWithPurity(preg.toroPadre, sirePurity)
                                            val meta = buildList {
                                                add("$autoMonths/9 meses")
                                                serviceType?.let { add(it.label) }
                                                if (sireDisplay.isNotBlank()) add(sireDisplay)
                                                add("Parto ${formatShortDate(preg.fechaProbableParto)}")
                                            }.joinToString(" • ")
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        PregnancyStatusBadge(preg.estado)
                                        if (isActive) {
                                            IconButton(onClick = { editingPregnancy = preg }) {
                                                Icon(Icons.Default.Edit, contentDescription = "Editar avance")
                                            }
                                        }
                                        IconButton(onClick = { onDelete(preg.id) }) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Eliminar preñez",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                if (!isLast) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingPregnancy?.let { preg ->
        var serviceDate by remember(preg.id) { mutableStateOf(resolvePregnancyServiceDate(preg, inseminations)) }
        var confirmationDate by remember(preg.id) { mutableStateOf(preg.fechaConfirmacion) }
        var status by remember(preg.id) { mutableStateOf(PregnancyStatus.fromRaw(preg.estado)) }
        var expectedDate by remember(preg.id) { mutableStateOf(preg.fechaProbableParto) }
        var notes by remember(preg.id) { mutableStateOf(preg.notas) }

        val editServiceType = resolvePregnancyServiceType(preg, inseminations)
        val todayIso = remember(preg.id) { todayIsoDate() }
        val autoCalc = remember(serviceDate, todayIso) {
            calculateGestationFromDates(serviceDate, todayIso)
        }
        val resolvedMonths = autoCalc?.months ?: preg.mesesGestacion
        val confBeforeService = serviceDate.isNotBlank() &&
            confirmationDate.isNotBlank() &&
            (daysBetweenIsoUtc(serviceDate, confirmationDate) ?: 0L) < 0L
        val hasFutureService = serviceDate.isNotBlank() && autoCalc == null
        val hasInvalidOrder = confBeforeService || hasFutureService
        val serviceDateLabel = when (editServiceType) {
            ServiceType.ARTIFICIAL -> "Fecha de inseminación"
            ServiceType.MONTA_NATURAL -> "Fecha de monta natural"
            null -> "Fecha de inseminación o monta"
        }
        val originPhrase = when (editServiceType) {
            ServiceType.ARTIFICIAL -> "la inseminación"
            ServiceType.MONTA_NATURAL -> "la monta natural"
            null -> "la inseminación o monta"
        }

        AlertDialog(
            onDismissRequest = { editingPregnancy = null },
            title = { Text("Avance de gestación • ${formatAnimalLabel(preg.vacaArete, preg.vacaNombre)}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    DateFieldWithPicker(
                        label = serviceDateLabel,
                        value = serviceDate,
                        onValueChange = { newDate ->
                            serviceDate = newDate
                            calculateGestationFromDates(newDate, todayIso)?.let { calc ->
                                expectedDate = calc.probableCalvingDateIso
                                if (calc.months >= 8L && status == PregnancyStatus.ACTIVA) {
                                    status = PregnancyStatus.PROXIMA_PARTO
                                }
                            }
                        }
                    )
                    DateFieldWithPicker(
                        label = "Fecha de confirmación",
                        value = confirmationDate,
                        onValueChange = { confirmationDate = it }
                    )
                    Surface(
                        color = if (hasInvalidOrder) StatusUrgentBg else StatusPregnancyBg,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_gestation_auto_summary")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = when {
                                    confBeforeService ->
                                        "La fecha de confirmación debe ser igual o posterior a la de servicio."
                                    hasFutureService ->
                                        "La fecha de $originPhrase no puede ser futura."
                                    else ->
                                        "Gestación calculada: ${formatGestationSummaryText(resolvedMonths, autoCalc?.daysSinceService, editServiceType)}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (hasInvalidOrder) StatusUrgent else StatusPregnancy
                            )
                            Text(
                                text = if (autoCalc != null) {
                                    "Cálculo automático desde el día de $originPhrase hasta hoy"
                                } else {
                                    "Indica la fecha de inseminación o monta para recalcular automáticamente"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text("Estado", style = MaterialTheme.typography.labelLarge)
                    EnumChipsRow(
                        items = PregnancyStatus.entries,
                        selected = status,
                        labelOf = { it.label },
                        onSelect = { status = it }
                    )
                    DateFieldWithPicker("Fecha probable de parto", expectedDate, { expectedDate = it })
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { if (it.length <= 300) notes = it },
                        label = { Text("Notas") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdatePregnancy(
                            preg,
                            resolvedMonths,
                            status,
                            expectedDate,
                            notes,
                            serviceDate.trim(),
                            confirmationDate.trim()
                        )
                        editingPregnancy = null
                    },
                    enabled = !isSaving && !hasInvalidOrder
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { editingPregnancy = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun CalvingsTab(
    state: UiState<List<CalvingRecord>>,
    displayMode: RecordDisplayMode,
    isSaving: Boolean,
    onDisplayModeChange: (RecordDisplayMode) -> Unit,
    onAdd: () -> Unit,
    onCompleteCalving: (CalvingRecord, CalvingStatus, CalvingType, Long, CalfSex, Double, String) -> Unit,
    onDelete: (String) -> Unit
) {
    var completingCalving by remember { mutableStateOf<CalvingRecord?>(null) }

    when (state) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        is UiState.Error -> Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
            Text(state.message, modifier = Modifier.padding(16.dp))
        }
        is UiState.Success -> {
            val list = state.data
            if (list.isEmpty()) {
                EmptyStateCard(
                    title = "Sin registros de parto",
                    subtitle = "Monitorea vacas actualmente en labor de parto o registra nacimientos, tipo de parto y peso de crías.",
                    actionLabel = "Registrar parto",
                    onAction = onAdd
                )
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${list.size} parto(s)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        RecordDisplayModeToggle(
                            mode = displayMode,
                            onModeChange = onDisplayModeChange
                        )
                    }

                    if (displayMode == RecordDisplayMode.TARJETAS) {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(list, key = { it.id }) { calving ->
                        val inLabor = calving.estadoParto == CalvingStatus.EN_PROCESO.name
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (inLabor) StatusCalvingBg else MaterialTheme.colorScheme.surfaceContainerLowest
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (inLabor) StatusCalving.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                            ),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = formatAnimalLabel(calving.vacaArete, calving.vacaNombre),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "Fecha: ${formatDisplayDate(calving.fechaParto)} • Tipo: ${CalvingType.fromRaw(calving.tipoParto).label}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDelete(calving.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Eliminar parto")
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CalvingStatusBadge(calving.estadoParto)
                                    if (!inLabor) {
                                        StatusBadge(
                                            label = "Crías vivas: ${calving.criasVivas} (${CalfSex.fromRaw(calving.sexoCria).label})",
                                            textColor = StatusHealthy,
                                            backgroundColor = StatusHealthyBg
                                        )
                                    }
                                }

                                if (calving.pesoCriaKg > 0.0) {
                                    Text("Peso al nacer: ${calving.pesoCriaKg} kg", style = MaterialTheme.typography.bodyMedium)
                                }
                                if (calving.observaciones.isNotBlank()) {
                                    Text(calving.observaciones, style = MaterialTheme.typography.bodyMedium)
                                }

                                if (inLabor) {
                                    Button(
                                        onClick = { completingCalving = calving },
                                        enabled = !isSaving,
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Text(
                                            text = "Finalizar y registrar nacimiento",
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                    } else {
                        LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                            itemsIndexed(list, key = { _, item -> item.id }) { idx, calving ->
                                val isFirst = idx == 0
                                val isLast = idx == list.lastIndex
                                val inLabor = calving.estadoParto == CalvingStatus.EN_PROCESO.name
                                val shape = when {
                                    isFirst && isLast -> RoundedCornerShape(16.dp)
                                    isFirst -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                                    isLast -> RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
                                    else -> RoundedCornerShape(0.dp)
                                }
                                Surface(
                                    color = if (inLabor) StatusCalvingBg else MaterialTheme.colorScheme.surfaceContainerLowest,
                                    shape = shape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(shape)
                                        .clickable(enabled = inLabor) { completingCalving = calving }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 60.dp)
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = formatAnimalLabel(calving.vacaArete, calving.vacaNombre),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val meta = buildList {
                                                add(formatShortDate(calving.fechaParto))
                                                add(CalvingType.fromRaw(calving.tipoParto).label)
                                                if (!inLabor) {
                                                    add("${calving.criasVivas} cría(s) ${CalfSex.fromRaw(calving.sexoCria).label}")
                                                }
                                            }.joinToString(" • ")
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (inLabor) {
                                            FilledTonalButton(
                                                onClick = { completingCalving = calving },
                                                enabled = !isSaving,
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier.heightIn(min = 40.dp)
                                            ) {
                                                Text("Finalizar", maxLines = 1, softWrap = false)
                                            }
                                        } else {
                                            CalvingStatusBadge(calving.estadoParto)
                                        }
                                        IconButton(onClick = { onDelete(calving.id) }) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Eliminar parto",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                if (!isLast) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    completingCalving?.let { target ->
        var newStatus by remember { mutableStateOf(CalvingStatus.COMPLETADO) }
        var tipo by remember { mutableStateOf(CalvingType.fromRaw(target.tipoParto)) }
        var crias by remember { mutableLongStateOf(1L) }
        var sexoCria by remember { mutableStateOf(CalfSex.HEMBRA) }
        var pesoCriaText by remember { mutableStateOf("34.0") }
        var obs by remember { mutableStateOf(target.observaciones) }

        AlertDialog(
            onDismissRequest = { completingCalving = null },
            title = { Text("Finalizar parto • ${formatAnimalLabel(target.vacaArete, target.vacaNombre)}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Estado final", style = MaterialTheme.typography.labelLarge)
                    EnumChipsRow(
                        items = listOf(CalvingStatus.COMPLETADO, CalvingStatus.ASISTIDO),
                        selected = newStatus,
                        labelOf = { it.label },
                        onSelect = { newStatus = it }
                    )
                    Text("Tipo de parto", style = MaterialTheme.typography.labelLarge)
                    EnumChipsRow(
                        items = CalvingType.entries,
                        selected = tipo,
                        labelOf = { it.label },
                        onSelect = { tipo = it }
                    )
                    Text("Crías vivas", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0L, 1L, 2L).forEach { c ->
                            FilterChip(selected = crias == c, onClick = { crias = c }, label = { Text("$c") })
                        }
                    }
                    Text("Sexo de la cría", style = MaterialTheme.typography.labelLarge)
                    EnumChipsRow(
                        items = CalfSex.entries,
                        selected = sexoCria,
                        labelOf = { it.label },
                        onSelect = { sexoCria = it }
                    )
                    OutlinedTextField(
                        value = pesoCriaText,
                        onValueChange = { pesoCriaText = it },
                        label = { Text("Peso cría (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = obs,
                        onValueChange = { if (it.length <= 400) obs = it },
                        label = { Text("Observaciones") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val w = pesoCriaText.replace(",", ".").toDoubleOrNull() ?: 0.0
                    onCompleteCalving(target, newStatus, tipo, crias, sexoCria, w, obs)
                    completingCalving = null
                }) { Text("Completar parto") }
            },
            dismissButton = {
                TextButton(onClick = { completingCalving = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
fun InseminationFormSheet(
    females: List<Animal>,
    bulls: List<Animal> = emptyList(),
    preselectedCows: List<Animal> = emptyList(),
    existingStraws: List<StrawRegistryEntry> = emptyList(),
    initialStraw: StrawRegistryEntry? = null,
    onAddStrawCatalogItem: (StrawCatalogItem) -> Unit = {},
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSaveBatch: (List<InseminationRecord>) -> Unit
) {
    val initialCows = remember(preselectedCows, females) {
        if (preselectedCows.isNotEmpty()) {
            val preIds = preselectedCows.map { it.id }.toSet()
            females.filter { it.id in preIds }.ifEmpty { preselectedCows }
        } else {
            females.firstOrNull()?.let { listOf(it) } ?: emptyList()
        }
    }
    val initialIds = remember(initialCows) { initialCows.map { it.id }.toSet() }
    val initialDate = remember { todayIsoDate() }
    val initialStrawCode = initialStraw?.codigo.orEmpty()
    val initialBull = initialStraw?.displayBullLabel().orEmpty()
    val initialPurity = initialStraw?.toroPureza.orEmpty()

    var selectedCows by remember(initialCows) { mutableStateOf(initialCows) }
    var fecha by remember { mutableStateOf(initialDate) }
    var tipoServicio by remember { mutableStateOf(ServiceType.ARTIFICIAL) }
    var toroRaza by remember(initialStraw) { mutableStateOf(initialBull) }
    var toroPureza by remember(initialStraw) { mutableStateOf(initialPurity) }
    var codigoPajilla by remember(initialStraw) { mutableStateOf(initialStrawCode) }
    var inseminador by remember { mutableStateOf("") }
    var fechaProximoCelo by remember { mutableStateOf(addDaysIso(initialDate, 21)) }
    var notas by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val hasUnsavedChanges = toroRaza != initialBull ||
        toroPureza != initialPurity ||
        codigoPajilla != initialStrawCode ||
        inseminador.isNotBlank() ||
        notas.isNotBlank() ||
        tipoServicio != ServiceType.ARTIFICIAL ||
        fecha != initialDate ||
        selectedCows.map { it.id }.toSet() != initialIds

    GuardedFormSheet(
        title = if (preselectedCows.size == 1) "Volver a registrar servicio" else "Registrar servicio",
        hasUnsavedChanges = hasUnsavedChanges,
        isSaving = isSaving,
        onDismiss = onDismiss
    ) {

            if (preselectedCows.size == 1) {
                val singleCow = preselectedCows.first()
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Nuevo intento para ${formatAnimalLabel(singleCow.arete, singleCow.nombre)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            } else if (preselectedCows.size > 1) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Servicio grupal para ${preselectedCows.size} hembras seleccionadas",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            AnimalSelectionField(
                animals = females,
                selectedAnimals = selectedCows,
                onSelectionChange = { selectedCows = it },
                singleLabel = "Seleccionar vaca o novilla *",
                groupLabel = "Hembras para servicio",
                emptyHint = "Registra primero una vaca o novilla (sexo Hembra) en el Inventario.",
                showReproGroupPresets = true
            )

            Text("Tipo de servicio", style = MaterialTheme.typography.labelLarge)
            EnumChipsRow(
                items = ServiceType.entries,
                selected = tipoServicio,
                labelOf = { it.label },
                onSelect = { tipoServicio = it }
            )

            if (bulls.isNotEmpty()) {
                Text(
                    text = "Toro padre del hato (opcional)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    bulls.forEach { bull ->
                        val bullLabel = formatAnimalLabel(bull.arete, bull.nombre)
                        val isSelected = toroRaza.equals(bullLabel, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                toroRaza = bullLabel
                                if (bull.nivelPureza.isNotBlank()) {
                                    toroPureza = bull.nivelPureza
                                }
                            },
                            label = { Text(resolveBullDisplayWithPurity(bullLabel, bull.nivelPureza)) },
                            modifier = Modifier.testTag("insem_herd_bull_${bull.id}")
                        )
                    }
                }
            }

            OutlinedTextField(
                value = toroRaza,
                onValueChange = { if (it.length <= 80) toroRaza = it },
                label = { Text("Toro / Raza del semen *") },
                placeholder = { Text("Ej. Angus Negro #412") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("insemination_bull_input")
            )

            Text("Nivel de pureza del toro padre (opcional)", style = MaterialTheme.typography.labelLarge)
            val selectedBullPurity = BullPurityLevel.fromRaw(toroPureza)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BullPurityLevel.entries.forEach { level ->
                    val isSelected = selectedBullPurity == level
                    FilterChip(
                        selected = isSelected,
                        onClick = { toroPureza = if (isSelected) "" else level.name },
                        label = { Text(level.shortLabel) },
                        modifier = Modifier.testTag("insem_bull_purity_${level.name}")
                    )
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stackFields = maxWidth < 380.dp
                val strawField: @Composable (Modifier) -> Unit = { mod ->
                    StrawPickerField(
                        value = codigoPajilla,
                        onValueChange = { if (it.length <= 40) codigoPajilla = it },
                        existingStraws = existingStraws,
                        requestedCount = selectedCows.size.coerceAtLeast(1),
                        onSelectStraw = { entry ->
                            codigoPajilla = entry.codigo
                            val bullLabel = entry.displayBullLabel()
                            if (bullLabel.isNotBlank()) toroRaza = bullLabel
                            if (entry.toroPureza.isNotBlank()) toroPureza = entry.toroPureza
                        },
                        onRegisterNewStraw = { newCode ->
                            onAddStrawCatalogItem(
                                StrawCatalogItem(
                                    codigo = newCode.trim().take(40),
                                    nombre = toroRaza.trim().take(80),
                                    toroRaza = toroRaza.trim().take(80),
                                    toroPureza = toroPureza.trim().take(50),
                                    cantidad = selectedCows.size.coerceAtLeast(1)
                                )
                            )
                        },
                        modifier = mod
                    )
                }
                val inseminatorField: @Composable (Modifier) -> Unit = { mod ->
                    OutlinedTextField(
                        value = inseminador,
                        onValueChange = { if (it.length <= 60) inseminador = it },
                        label = { Text("Inseminador") },
                        singleLine = true,
                        modifier = mod
                    )
                }
                if (stackFields) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        strawField(Modifier.fillMaxWidth())
                        inseminatorField(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        strawField(Modifier.weight(1f))
                        inseminatorField(Modifier.weight(1f))
                    }
                }
            }

            val serviceOrigin = if (tipoServicio == ServiceType.MONTA_NATURAL) "la monta natural" else "la inseminación"
            DateFieldWithPicker(
                label = if (tipoServicio == ServiceType.MONTA_NATURAL) {
                    "Fecha de monta natural *"
                } else {
                    "Fecha de inseminación *"
                },
                value = fecha,
                onValueChange = { newDate ->
                    fecha = newDate
                    val trimmed = newDate.trim()
                    if (Regex("""^\d{4}-\d{2}-\d{2}$""").matches(trimmed)) {
                        fechaProximoCelo = addDaysIso(trimmed, 21)
                    }
                }
            )

            DateFieldWithPicker(
                label = "Próximo celo (+21 días)",
                value = fechaProximoCelo,
                onValueChange = { fechaProximoCelo = it },
                supportingText = "Calculado automáticamente 21 días después de $serviceOrigin"
            )

            OutlinedTextField(
                value = notas,
                onValueChange = { if (it.length <= 300) notas = it },
                label = { Text("Notas") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) Text(errorMsg!!, color = MaterialTheme.colorScheme.error)

            Button(
                onClick = {
                    when {
                        selectedCows.isEmpty() -> errorMsg = "Selecciona al menos una vaca o novilla."
                        toroRaza.isBlank() -> errorMsg = "Indica el toro o raza."
                        fecha.isBlank() -> errorMsg = "Indica la fecha de inseminación o monta."
                        else -> {
                            errorMsg = null
                            onSaveBatch(
                                selectedCows.map { cow ->
                                    InseminationRecord(
                                        vacaId = cow.id,
                                        vacaArete = cow.arete,
                                        vacaNombre = cow.nombre,
                                        fechaInseminacion = fecha.trim(),
                                        tipoServicio = tipoServicio.name,
                                        toroRaza = toroRaza.trim(),
                                        toroPureza = toroPureza.trim(),
                                        codigoPajilla = codigoPajilla.trim(),
                                        inseminador = inseminador.trim(),
                                        fechaChequeoPrenez = fechaProximoCelo.trim(),
                                        resultado = InseminationResult.PENDIENTE.name,
                                        notas = notas.trim()
                                    )
                                }
                            )
                        }
                    }
                },
                enabled = !isSaving && females.isNotEmpty(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("save_insemination_button")
            ) {
                if (isSaving) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                else Text(
                    if (selectedCows.size > 1) "Guardar servicio (${selectedCows.size})"
                    else "Guardar servicio",
                    textAlign = TextAlign.Center
                )
            }
    }
}

@Composable
fun PregnancyFormSheet(
    females: List<Animal>,
    bulls: List<Animal> = emptyList(),
    inseminations: List<InseminationRecord> = emptyList(),
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (PregnancyRecord) -> Unit
) {
    fun latestServiceForCow(cowId: String?): InseminationRecord? =
        if (cowId.isNullOrBlank()) null
        else inseminations
            .filter {
                it.vacaId == cowId &&
                    it.resultado != InseminationResult.NEGATIVA.name &&
                    it.fechaInseminacion.isNotBlank()
            }
            .maxByOrNull { it.fechaInseminacion }

    val initialCow = females.firstOrNull()
    val initialService = remember(initialCow?.id, inseminations) { latestServiceForCow(initialCow?.id) }
    val todayIso = remember { todayIsoDate() }
    val defaultServiceDate = initialService?.fechaInseminacion?.trim()?.ifBlank { addDaysIso(todayIso, -60) }
        ?: addDaysIso(todayIso, -60)

    var selectedCow by remember { mutableStateOf(initialCow) }
    var linkedInseminationId by remember { mutableStateOf(initialService?.id.orEmpty()) }
    var tipoServicio by remember {
        mutableStateOf(
            if (initialService != null) ServiceType.fromRaw(initialService.tipoServicio)
            else ServiceType.ARTIFICIAL
        )
    }
    var fechaInseminacion by remember { mutableStateOf(defaultServiceDate) }
    var fechaConf by remember { mutableStateOf(todayIso) }
    val gestationCalc = remember(fechaInseminacion, todayIso) {
        calculateGestationFromDates(fechaInseminacion, todayIso)
    }
    val confBeforeService = fechaInseminacion.isNotBlank() &&
        fechaConf.isNotBlank() &&
        (daysBetweenIsoUtc(fechaInseminacion, fechaConf) ?: 0L) < 0L
    val isCalcValid = gestationCalc != null && !confBeforeService
    var fechaParto by remember {
        mutableStateOf(
            calculateGestationFromDates(defaultServiceDate, todayIso)
                ?.probableCalvingDateIso ?: addDaysIso(defaultServiceDate, 283)
        )
    }
    var toroPadre by remember { mutableStateOf(initialService?.toroRaza.orEmpty()) }
    var toroPureza by remember { mutableStateOf(initialService?.toroPureza.orEmpty()) }
    var notas by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val originNoun = if (tipoServicio == ServiceType.MONTA_NATURAL) "monta natural" else "inseminación"

    val hasUnsavedChanges = notas.isNotBlank() ||
        selectedCow?.id != initialCow?.id ||
        fechaInseminacion != defaultServiceDate ||
        fechaConf != todayIso ||
        toroPadre != initialService?.toroRaza.orEmpty() ||
        toroPureza != initialService?.toroPureza.orEmpty()

    GuardedFormSheet(
        title = "Registrar vaca en preñez",
        hasUnsavedChanges = hasUnsavedChanges,
        isSaving = isSaving,
        onDismiss = onDismiss
    ) {

            AnimalPickerField(
                animals = females,
                selectedAnimal = selectedCow,
                onSelect = { cow ->
                    selectedCow = cow
                    val matched = latestServiceForCow(cow.id)
                    if (matched != null) {
                        linkedInseminationId = matched.id
                        tipoServicio = ServiceType.fromRaw(matched.tipoServicio)
                        fechaInseminacion = matched.fechaInseminacion.trim()
                        calculateGestationFromDates(matched.fechaInseminacion, todayIso)?.let { calc ->
                            fechaParto = calc.probableCalvingDateIso
                        }
                        if (matched.toroRaza.isNotBlank()) toroPadre = matched.toroRaza
                        if (matched.toroPureza.isNotBlank()) toroPureza = matched.toroPureza
                    } else {
                        linkedInseminationId = ""
                    }
                },
                label = "Vaca preñada *",
                emptyHint = "Registra primero una vaca o novilla en el Inventario."
            )

            Text("Tipo de servicio", style = MaterialTheme.typography.labelLarge)
            EnumChipsRow(
                items = ServiceType.entries,
                selected = tipoServicio,
                labelOf = { it.label },
                onSelect = { tipoServicio = it }
            )

            DateFieldWithPicker(
                label = if (tipoServicio == ServiceType.MONTA_NATURAL) {
                    "Fecha de monta natural *"
                } else {
                    "Fecha de inseminación *"
                },
                value = fechaInseminacion,
                onValueChange = { newDate ->
                    fechaInseminacion = newDate
                    calculateGestationFromDates(newDate, todayIso)?.let { calc ->
                        fechaParto = calc.probableCalvingDateIso
                    }
                },
                modifier = Modifier.testTag("pregnancy_service_date_input")
            )

            DateFieldWithPicker(
                label = "Fecha de confirmación *",
                value = fechaConf,
                onValueChange = { fechaConf = it },
                modifier = Modifier.testTag("pregnancy_confirm_date_input")
            )

            Surface(
                color = if (isCalcValid) StatusPregnancyBg else StatusUrgentBg,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_pregnancy_gestation_auto_summary")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = when {
                            confBeforeService ->
                                "Fechas inválidas: la confirmación debe ser igual o posterior al servicio."
                            gestationCalc == null ->
                                "Fecha inválida: el día de la $originNoun no puede ser futuro."
                            else ->
                                "Gestación calculada: ${formatGestationSummaryText(gestationCalc.months, gestationCalc.daysSinceService, tipoServicio)}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isCalcValid) StatusPregnancy else StatusUrgent
                    )
                    if (isCalcValid) {
                        Text(
                            text = "Calculado desde el día de la $originNoun hasta hoy",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            DateFieldWithPicker(
                label = "Fecha probable de parto *",
                value = fechaParto,
                onValueChange = { fechaParto = it },
                supportingText = "Calculada automáticamente (+283 días desde la $originNoun)"
            )

            if (bulls.isNotEmpty()) {
                Text(
                    text = "Toro padre del hato (opcional)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    bulls.forEach { bull ->
                        val bullLabel = formatAnimalLabel(bull.arete, bull.nombre)
                        val isSelected = toroPadre.equals(bullLabel, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                toroPadre = bullLabel
                                if (bull.nivelPureza.isNotBlank()) {
                                    toroPureza = bull.nivelPureza
                                }
                            },
                            label = { Text(resolveBullDisplayWithPurity(bullLabel, bull.nivelPureza)) },
                            modifier = Modifier.testTag("preg_herd_bull_${bull.id}")
                        )
                    }
                }
            }

            OutlinedTextField(
                value = toroPadre,
                onValueChange = { if (it.length <= 80) toroPadre = it },
                label = { Text("Toro padre (opcional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Nivel de pureza del toro padre (opcional)", style = MaterialTheme.typography.labelLarge)
            val selectedBullPurity = BullPurityLevel.fromRaw(toroPureza)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BullPurityLevel.entries.forEach { level ->
                    val isSelected = selectedBullPurity == level
                    FilterChip(
                        selected = isSelected,
                        onClick = { toroPureza = if (isSelected) "" else level.name },
                        label = { Text(level.shortLabel) },
                        modifier = Modifier.testTag("preg_bull_purity_${level.name}")
                    )
                }
            }

            OutlinedTextField(
                value = notas,
                onValueChange = { if (it.length <= 300) notas = it },
                label = { Text("Notas") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) Text(errorMsg!!, color = MaterialTheme.colorScheme.error)

            Button(
                onClick = {
                    val cow = selectedCow
                    val calc = gestationCalc
                    when {
                        cow == null -> errorMsg = "Selecciona una vaca."
                        fechaInseminacion.isBlank() || fechaConf.isBlank() || fechaParto.isBlank() ->
                            errorMsg = "Completa las fechas de servicio, confirmación y parto."
                        confBeforeService ->
                            errorMsg = "La fecha de confirmación debe ser igual o posterior a la de inseminación o monta."
                        calc == null ->
                            errorMsg = "La fecha de inseminación o monta no puede ser futura."
                        else -> {
                            errorMsg = null
                            val meses = calc.months
                            val status = if (meses >= 8L) PregnancyStatus.PROXIMA_PARTO else PregnancyStatus.ACTIVA
                            onSave(
                                PregnancyRecord(
                                    vacaId = cow.id,
                                    vacaArete = cow.arete,
                                    vacaNombre = cow.nombre,
                                    inseminationId = linkedInseminationId,
                                    fechaInseminacion = fechaInseminacion.trim(),
                                    fechaConfirmacion = fechaConf.trim(),
                                    fechaProbableParto = fechaParto.trim(),
                                    toroPadre = toroPadre.trim(),
                                    toroPureza = toroPureza.trim(),
                                    tipoServicio = tipoServicio.name,
                                    mesesGestacion = meses,
                                    estado = status.name,
                                    notas = notas.trim()
                                )
                            )
                        }
                    }
                },
                enabled = !isSaving && females.isNotEmpty() && isCalcValid,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("save_pregnancy_button")
            ) {
                if (isSaving) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                else Text("Guardar preñez", textAlign = TextAlign.Center)
            }
    }
}

@Composable
fun CalvingFormSheet(
    females: List<Animal>,
    preselectedCow: Animal?,
    linkedPregnancy: PregnancyRecord?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (CalvingRecord) -> Unit
) {
    val initialCow = remember(preselectedCow, females) { preselectedCow ?: females.firstOrNull() }
    val initialDate = remember { todayIsoDate() }
    var selectedCow by remember { mutableStateOf(initialCow) }
    var fechaParto by remember { mutableStateOf(initialDate) }
    var estadoParto by remember { mutableStateOf(CalvingStatus.EN_PROCESO) }
    var tipoParto by remember { mutableStateOf(CalvingType.NORMAL) }
    var criasVivas by remember { mutableLongStateOf(1L) }
    var sexoCria by remember { mutableStateOf(CalfSex.HEMBRA) }
    var pesoCriaText by remember { mutableStateOf("") }
    var observaciones by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val hasUnsavedChanges = pesoCriaText.isNotBlank() ||
        observaciones.isNotBlank() ||
        fechaParto != initialDate ||
        estadoParto != CalvingStatus.EN_PROCESO ||
        tipoParto != CalvingType.NORMAL ||
        criasVivas != 1L ||
        sexoCria != CalfSex.HEMBRA ||
        selectedCow?.id != initialCow?.id

    GuardedFormSheet(
        title = "Registrar vaca en parto",
        hasUnsavedChanges = hasUnsavedChanges,
        isSaving = isSaving,
        onDismiss = onDismiss
    ) {

            AnimalPickerField(
                animals = females,
                selectedAnimal = selectedCow,
                onSelect = { selectedCow = it },
                label = "Vaca *",
                emptyHint = "Registra primero una vaca o novilla en el Inventario."
            )

            Text("Estado del parto", style = MaterialTheme.typography.labelLarge)
            EnumChipsRow(
                items = CalvingStatus.entries,
                selected = estadoParto,
                labelOf = { it.label },
                onSelect = { estadoParto = it }
            )

            Text("Tipo de parto", style = MaterialTheme.typography.labelLarge)
            EnumChipsRow(
                items = CalvingType.entries,
                selected = tipoParto,
                labelOf = { it.label },
                onSelect = { tipoParto = it }
            )

            DateFieldWithPicker("Fecha de parto *", fechaParto, { fechaParto = it })

            if (estadoParto != CalvingStatus.EN_PROCESO) {
                Text("Crías vivas", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0L, 1L, 2L).forEach { count ->
                        FilterChip(selected = criasVivas == count, onClick = { criasVivas = count }, label = { Text("$count") })
                    }
                }
                Text("Sexo de cría", style = MaterialTheme.typography.labelLarge)
                EnumChipsRow(
                    items = CalfSex.entries,
                    selected = sexoCria,
                    labelOf = { it.label },
                    onSelect = { sexoCria = it }
                )
                OutlinedTextField(
                    value = pesoCriaText,
                    onValueChange = { pesoCriaText = it },
                    label = { Text("Peso al nacer (kg, opcional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = observaciones,
                onValueChange = { if (it.length <= 400) observaciones = it },
                label = { Text("Observaciones") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) Text(errorMsg!!, color = MaterialTheme.colorScheme.error)

            Button(
                onClick = {
                    val cow = selectedCow
                    val pesoCria = if (pesoCriaText.isBlank()) 0.0 else pesoCriaText.replace(",", ".").toDoubleOrNull()
                    when {
                        cow == null -> errorMsg = "Selecciona una vaca."
                        fechaParto.isBlank() -> errorMsg = "Indica la fecha de parto."
                        pesoCria == null || pesoCria < 0.0 || pesoCria > 120.0 ->
                            errorMsg = "Peso de cría inválido (0 a 120 kg)."
                        else -> {
                            errorMsg = null
                            onSave(
                                CalvingRecord(
                                    vacaId = cow.id,
                                    vacaArete = cow.arete,
                                    vacaNombre = cow.nombre,
                                    pregnancyId = linkedPregnancy?.id ?: "",
                                    fechaParto = fechaParto.trim(),
                                    estadoParto = estadoParto.name,
                                    tipoParto = tipoParto.name,
                                    criasVivas = if (estadoParto == CalvingStatus.EN_PROCESO) 0L else criasVivas,
                                    sexoCria = if (estadoParto == CalvingStatus.EN_PROCESO) CalfSex.NO_APLICA.name else sexoCria.name,
                                    pesoCriaKg = if (estadoParto == CalvingStatus.EN_PROCESO) 0.0 else pesoCria,
                                    observaciones = observaciones.trim()
                                )
                            )
                        }
                    }
                },
                enabled = !isSaving && females.isNotEmpty(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("save_calving_button")
            ) {
                if (isSaving) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                else Text("Guardar parto", textAlign = TextAlign.Center)
            }
    }
}

@Composable
private fun InseminationStatsCard(stats: InseminationStats) {
    val resolved = stats.positiveCount + stats.failedCount
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("insemination_stats_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Efectividad de inseminación",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "${stats.totalAttempts} servicios",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = StatusHealthyBg,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Acierto",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusHealthy
                        )
                        Text(
                            text = formatRatePercent(stats.successRatePercent),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = StatusHealthy
                        )
                        Text(
                            text = "${stats.positiveCount} preñadas",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusHealthy
                        )
                    }
                }

                Surface(
                    color = StatusUrgentBg,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Desacierto",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusUrgent
                        )
                        Text(
                            text = formatRatePercent(stats.failureRatePercent),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = StatusUrgent
                        )
                        Text(
                            text = "${stats.failedCount} fallidas",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusUrgent
                        )
                    }
                }

                Surface(
                    color = StatusWarningBg,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(0.9f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Pendientes",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusWarning
                        )
                        Text(
                            text = "${stats.pendingCount}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = StatusWarning
                        )
                        Text(
                            text = "sin confirmar",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusWarning
                        )
                    }
                }
            }

            if (resolved > 0) {
                val successFraction = (stats.successRatePercent / 100.0).toFloat().coerceIn(0f, 1f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(StatusUrgent)
                ) {
                    if (successFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(successFraction)
                                .height(8.dp)
                                .background(StatusHealthy)
                        )
                    }
                }
            } else {
                Text(
                    text = "Marca los servicios pendientes como preñados o fallidos para calcular % de acierto y desacierto.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatRatePercent(value: Double): String {
    return if (value % 1.0 == 0.0) {
        String.format(Locale.US, "%.0f%%", value)
    } else {
        String.format(Locale.US, "%.1f%%", value)
    }
}

private fun formatShortDate(isoDate: String): String {
    if (isoDate.isBlank()) return "—"
    return runCatching {
        val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val outFmt = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        val d = inFmt.parse(isoDate.trim())
        if (d != null) outFmt.format(d) else isoDate
    }.getOrDefault(isoDate)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StrawPickerField(
    value: String,
    onValueChange: (String) -> Unit,
    existingStraws: List<StrawRegistryEntry>,
    requestedCount: Int = 1,
    onSelectStraw: (StrawRegistryEntry) -> Unit,
    onRegisterNewStraw: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val normalizedInput = normalizeStrawCode(value)
    val matchingEntry = remember(existingStraws, normalizedInput) {
        if (normalizedInput.isEmpty()) null
        else existingStraws.firstOrNull { normalizeStrawCode(it.codigo) == normalizedInput }
    }
    val alreadyRegistered = matchingEntry != null
    val filtered = remember(existingStraws, value) {
        filterStrawRegistry(existingStraws, value)
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                expanded = true
            },
            label = { Text("Cód. Pajilla") },
            placeholder = { Text("Ej. PJ-104") },
            singleLine = true,
            supportingText = when {
                matchingEntry != null -> {
                    val qty = matchingEntry.cantidadDisponible
                    val (label, color) = when {
                        qty >= requestedCount -> {
                            val deduction = if (requestedCount > 1) "se descontarán $requestedCount" else "se descontará 1"
                            "Disponible: $qty ($deduction al guardar)" to StatusHealthy
                        }
                        qty > 0 -> {
                            "Stock bajo: $qty disp. para $requestedCount hembras" to StatusWarning
                        }
                        matchingEntry.isUsed -> {
                            "Agotada • ya usada (${matchingEntry.usageCount}x)" to StatusWarning
                        }
                        else -> {
                            "Sin stock disponible (0 disp.)" to StatusWarning
                        }
                    }
                    { Text(label, color = color) }
                }
                normalizedInput.isNotEmpty() -> {
                    { Text("Nueva pajilla: puedes añadirla desde la lista", color = MaterialTheme.colorScheme.primary) }
                }
                else -> null
            },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (value.isNotBlank()) {
                        IconButton(
                            onClick = {
                                onValueChange("")
                                expanded = false
                            }
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = "Limpiar código de pajilla")
                        }
                    }
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Ver lista de pajuelas")
                    }
                }
            },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryEditable, enabled = true)
                .fillMaxWidth()
                .testTag("insemination_straw_input")
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            if (normalizedInput.isNotEmpty() && !alreadyRegistered) {
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    text = {
                        Text(
                            text = "Añadir pajuela \"${value.trim()}\" ($requestedCount disp.)",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    onClick = {
                        onRegisterNewStraw(value)
                        expanded = false
                    },
                    modifier = Modifier.testTag("straw_dropdown_add_new")
                )
                if (filtered.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            if (filtered.isEmpty() && (normalizedInput.isEmpty() || alreadyRegistered)) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Sin pajuelas registradas aún. Escribe un código para añadirla.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    onClick = { expanded = false },
                    enabled = false
                )
            } else {
                val availableFiltered = filtered.filter { it.isAvailable }
                val depletedFiltered = filtered.filterNot { it.isAvailable }
                if (availableFiltered.isNotEmpty()) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "DISPONIBLES (${availableFiltered.size})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = StatusHealthy
                            )
                        },
                        onClick = {},
                        enabled = false
                    )
                    availableFiltered.take(20).forEach { entry ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = "${entry.codigo} • ${entry.cantidadDisponible} disp.",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    val sub = buildList {
                                        if (entry.displayName.isNotBlank()) add(entry.displayName)
                                        if (entry.displayBreed.isNotBlank()) add(entry.displayBreed)
                                        val purity = resolveBullPurityDisplay(entry.toroPureza)
                                        if (purity.isNotBlank()) add(purity)
                                    }.distinct().joinToString(" • ")
                                    if (sub.isNotBlank()) {
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            onClick = {
                                onSelectStraw(entry)
                                expanded = false
                            }
                        )
                    }
                }
                if (depletedFiltered.isNotEmpty()) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "AGOTADAS / YA USADAS (${depletedFiltered.size})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = StatusWarning
                            )
                        },
                        onClick = {},
                        enabled = false
                    )
                    depletedFiltered.take(20).forEach { entry ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    val status = if (entry.isUsed) "Usada ${entry.usageCount}x" else "0 disp."
                                    Text(
                                        text = "${entry.codigo} • $status",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    val sub = buildList {
                                        if (entry.displayName.isNotBlank()) add(entry.displayName)
                                        if (entry.displayBreed.isNotBlank()) add(entry.displayBreed)
                                        if (entry.lastUsedDate.isNotBlank()) add(formatShortDate(entry.lastUsedDate))
                                    }.distinct().joinToString(" • ")
                                    if (sub.isNotBlank()) {
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            onClick = {
                                onSelectStraw(entry)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StrawRegistryCard(
    entries: List<StrawRegistryEntry>,
    onAddNewStraw: () -> Unit,
    onEditStraw: (StrawRegistryEntry) -> Unit = {},
    onUseStraw: (StrawRegistryEntry) -> Unit,
    onRemoveUnusedStraw: (String) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    val totalAvailable = remember(entries) { entries.sumOf { it.cantidadDisponible.coerceAtLeast(0) } }
    val totalUsed = remember(entries) { entries.sumOf { it.usageCount.coerceAtLeast(0) } }
    val breedSummaries: List<StrawBreedSummary> = remember(entries) { buildStrawBreedSummaries(entries) }
    val filtered = remember(entries, search) { filterStrawRegistry(entries, search) }
    val availableEntries = remember(filtered) { filtered.filter { it.isAvailable } }
    val depletedEntries = remember(filtered) { filtered.filterNot { it.isAvailable } }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("straw_registry_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Science,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Inventario de pajuelas ($totalAvailable disp.)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${entries.size} código(s) • $totalUsed usada(s) • ${breedSummaries.size} ${if (breedSummaries.size == 1) "raza" else "razas"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Ocultar inventario de pajuelas" else "Mostrar inventario de pajuelas",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (breedSummaries.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            breedSummaries.forEach { summary ->
                                val hasStock = summary.totalAvailable > 0
                                Surface(
                                    color = if (hasStock) StatusHealthyBg else MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (hasStock) StatusHealthy.copy(alpha = 0.45f)
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (hasStock) StatusHealthy else MaterialTheme.colorScheme.onSurfaceVariant)
                                        )
                                        Text(
                                            text = "${summary.raza}: ${summary.totalAvailable}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (hasStock) StatusHealthy else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (entries.isNotEmpty()) {
                        CompactSearchField(
                            query = search,
                            onQueryChange = { search = it },
                            placeholder = "Buscar por código, nombre o raza...",
                            inputTestTag = "straw_registry_search_input"
                        )
                    }

                    FilledTonalButton(
                        onClick = onAddNewStraw,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("add_straw_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Añadir pajuela al inventario", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    if (filtered.isEmpty()) {
                        Text(
                            text = if (entries.isEmpty()) {
                                "Aún no tienes pajuelas registradas. Añade código, nombre, raza y cantidad."
                            } else {
                                "No hay pajuelas que coincidan con \"$search\"."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        if (availableEntries.isNotEmpty()) {
                            Text(
                                text = "Disponibles (${availableEntries.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = StatusHealthy
                            )
                            availableEntries.forEach { entry ->
                                StrawRegistryItemRow(
                                    entry = entry,
                                    onUse = { onUseStraw(entry) },
                                    onEdit = { onEditStraw(entry) },
                                    onRemove = if (!entry.isUsed && entry.inCatalog) {
                                        { onRemoveUnusedStraw(entry.codigo) }
                                    } else {
                                        null
                                    }
                                )
                            }
                        }
                        if (depletedEntries.isNotEmpty()) {
                            Text(
                                text = "Agotadas / ya usadas (${depletedEntries.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = StatusWarning,
                                modifier = Modifier.padding(top = if (availableEntries.isNotEmpty()) 4.dp else 0.dp)
                            )
                            depletedEntries.forEach { entry ->
                                StrawRegistryItemRow(
                                    entry = entry,
                                    onUse = { onUseStraw(entry) },
                                    onEdit = { onEditStraw(entry) },
                                    onRemove = if (!entry.isUsed && entry.inCatalog) {
                                        { onRemoveUnusedStraw(entry.codigo) }
                                    } else {
                                        null
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StrawRegistryItemRow(
    entry: StrawRegistryEntry,
    onUse: () -> Unit,
    onEdit: () -> Unit,
    onRemove: (() -> Unit)?
) {
    val qty = entry.cantidadDisponible.coerceAtLeast(0)
    val badgeText = "$qty disp."
    val badgeTextColor = when {
        qty >= 3 -> StatusHealthy
        qty >= 1 -> StatusWarning
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val badgeBgColor = when {
        qty >= 3 -> StatusHealthyBg
        qty >= 1 -> StatusWarningBg
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val normalizedTag = normalizeStrawCode(entry.codigo)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("straw_item_$normalizedTag")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = entry.codigo,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                StatusBadge(
                    label = badgeText,
                    textColor = badgeTextColor,
                    backgroundColor = badgeBgColor
                )
            }

            if (entry.displayName.isNotBlank()) {
                Text(
                    text = entry.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }

            val metaLine = buildList {
                if (entry.displayBreed.isNotBlank()) add("Raza: ${entry.displayBreed}")
                val purity = resolveBullPurityDisplay(entry.toroPureza)
                if (purity.isNotBlank()) add(purity)
            }.joinToString(" • ")
            if (metaLine.isNotBlank()) {
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }

            val usageLine = if (entry.isUsed) {
                buildList {
                    add(if (entry.usageCount == 1) "Usada 1 vez" else "Usada ${entry.usageCount} veces")
                    if (entry.lastUsedDate.isNotBlank()) add("Último: ${formatShortDate(entry.lastUsedDate)}")
                }.joinToString(" • ")
            } else {
                "Sin usar todavía"
            }
            Text(
                text = usageLine,
                style = MaterialTheme.typography.labelSmall,
                color = if (entry.isUsed) StatusWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 6.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onUse,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("use_straw_$normalizedTag")
                ) {
                    Text("Usar en servicio", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_straw_$normalizedTag")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar pajuela ${entry.codigo}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (onRemove != null) {
                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier.testTag("delete_straw_$normalizedTag")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Quitar pajuela ${entry.codigo}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddStrawDialog(
    existingStraws: List<StrawRegistryEntry>,
    initialEntry: StrawRegistryEntry? = null,
    onDismiss: () -> Unit,
    onSave: (StrawCatalogItem, Boolean) -> Unit
) {
    val isEditing = initialEntry != null
    val initialCode = initialEntry?.codigo.orEmpty()
    var codigo by rememberSaveable(initialCode) { mutableStateOf(initialEntry?.codigo.orEmpty()) }
    var nombre by rememberSaveable(initialCode) {
        mutableStateOf(initialEntry?.nombre.orEmpty().ifBlank { initialEntry?.toroRaza.orEmpty() })
    }
    var raza by rememberSaveable(initialCode) { mutableStateOf(initialEntry?.raza.orEmpty()) }
    var cantidadText by rememberSaveable(initialCode) {
        mutableStateOf(initialEntry?.cantidadDisponible?.toString() ?: "1")
    }
    var toroPureza by rememberSaveable(initialCode) { mutableStateOf(initialEntry?.toroPureza.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val matchingExisting = remember(existingStraws, codigo, isEditing) {
        if (isEditing) null
        else {
            val norm = normalizeStrawCode(codigo)
            if (norm.isEmpty()) null
            else existingStraws.firstOrNull { normalizeStrawCode(it.codigo) == norm }
        }
    }
    val parsedQty = cantidadText.trim().toIntOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isEditing) "Editar pajuela ${initialEntry?.codigo}" else "Añadir pajuela al inventario")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = codigo,
                    onValueChange = {
                        if (it.length <= 40) {
                            codigo = it
                            errorMsg = null
                        }
                    },
                    enabled = !isEditing,
                    label = { Text("Código de pajuela *") },
                    placeholder = { Text("Ej. PJ-205") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_straw_code_input")
                )
                if (matchingExisting != null) {
                    Text(
                        text = if (matchingExisting.isUsed) {
                            "Ya existe (${matchingExisting.cantidadDisponible} disp., usada ${matchingExisting.usageCount}x). La cantidad ingresada se sumará al inventario."
                        } else {
                            "Ya existe (${matchingExisting.cantidadDisponible} disp.). La cantidad ingresada se sumará al inventario."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusWarning
                    )
                }
                OutlinedTextField(
                    value = nombre,
                    onValueChange = {
                        if (it.length <= 80) {
                            nombre = it
                            errorMsg = null
                        }
                    },
                    label = { Text("Nombre *") },
                    placeholder = { Text("Ej. Rey del Valle #44") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_straw_name_input")
                )
                OutlinedTextField(
                    value = raza,
                    onValueChange = {
                        if (it.length <= 60) {
                            raza = it
                            errorMsg = null
                        }
                    },
                    label = { Text("Raza *") },
                    placeholder = { Text("Ej. Brahman Gris") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_straw_breed_input")
                )
                OutlinedTextField(
                    value = cantidadText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(6)
                        cantidadText = digits
                        errorMsg = null
                    },
                    label = {
                        Text(if (isEditing) "Cantidad disponible *" else "Cantidad a añadir *")
                    },
                    placeholder = { Text("Ej. 10") },
                    supportingText = if (!isEditing && matchingExisting != null && parsedQty != null && parsedQty > 0) {
                        { Text("Nuevo total disponible: ${matchingExisting.cantidadDisponible + parsedQty}") }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_straw_quantity_input")
                )
                Text(
                    text = "Nivel de pureza (opcional)",
                    style = MaterialTheme.typography.labelLarge
                )
                val selectedPurity = BullPurityLevel.fromRaw(toroPureza)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BullPurityLevel.entries.forEach { level ->
                        val isSelected = selectedPurity == level
                        FilterChip(
                            selected = isSelected,
                            onClick = { toroPureza = if (isSelected) "" else level.name },
                            label = { Text(level.shortLabel) }
                        )
                    }
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanCode = codigo.trim()
                    val cleanName = nombre.trim()
                    val cleanBreed = raza.trim()
                    val qty = cantidadText.trim().toIntOrNull()
                    when {
                        cleanCode.isEmpty() -> errorMsg = "Ingresa el código de la pajuela."
                        cleanName.isEmpty() -> errorMsg = "Ingresa el nombre de la pajuela o toro."
                        cleanBreed.isEmpty() -> errorMsg = "Ingresa la raza."
                        qty == null || qty < 0 -> errorMsg = "Ingresa una cantidad válida."
                        !isEditing && qty == 0 -> errorMsg = "Ingresa al menos 1 unidad para añadir."
                        else -> {
                            val legacyLabel = listOf(cleanName, cleanBreed)
                                .filter { it.isNotEmpty() }
                                .distinctBy { it.lowercase(Locale.getDefault()) }
                                .joinToString(" - ")
                                .take(80)
                            onSave(
                                StrawCatalogItem(
                                    codigo = cleanCode.take(40),
                                    nombre = cleanName.take(80),
                                    raza = cleanBreed.take(60),
                                    toroRaza = legacyLabel,
                                    toroPureza = toroPureza.trim().take(50),
                                    cantidad = qty
                                ),
                                !isEditing
                            )
                        }
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_new_straw_button")
            ) {
                Text(if (isEditing) "Guardar cambios" else "Guardar pajuela")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancelar")
            }
        }
    )
}



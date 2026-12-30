package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BullPurityLevel
import com.example.model.StrawBreedSummary
import com.example.model.StrawCatalogItem
import com.example.model.StrawRegistryEntry
import com.example.model.buildStrawBreedSummaries
import com.example.model.filterStrawRegistry
import com.example.model.normalizeStrawCode
import com.example.model.resolveBullPurityDisplay
import com.example.ui.components.CompactFilterPill
import com.example.ui.components.CompactSearchField
import com.example.ui.components.DateFieldWithPicker
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RecordDisplayModeToggle
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatDisplayDate
import com.example.ui.components.todayIsoDate
import com.example.ui.theme.AzureBlue
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PastureEmerald
import com.example.ui.theme.RanchGold
import com.example.ui.theme.SlateCyan
import com.example.ui.theme.StatusCalving
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusHealthyBg
import com.example.ui.theme.StatusPregnancy
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.viewmodel.RecordDisplayMode
import java.util.Locale

private enum class StrawStatusFilter(val label: String) {
    TODAS("Todas"),
    DISPONIBLES("Disponibles"),
    AGOTADAS("Agotadas / usadas")
}

private val StrawBreedPalette = listOf(
    PastureEmerald,
    StatusPregnancy,
    SlateCyan,
    RanchGold,
    AzureBlue,
    StatusCalving
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BancoDeSemenScreen(
    entries: List<StrawRegistryEntry>,
    displayMode: RecordDisplayMode,
    onDisplayModeChange: (RecordDisplayMode) -> Unit,
    onUseStraw: (StrawRegistryEntry) -> Unit,
    onSaveStraw: (StrawCatalogItem, Boolean) -> Unit,
    onRemoveUnusedStraw: (String) -> Unit
) {
    var search by rememberSaveable { mutableStateOf("") }
    var statusFilterName by rememberSaveable { mutableStateOf(StrawStatusFilter.TODAS.name) }
    var selectedBreedKey by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var editingCode by rememberSaveable { mutableStateOf<String?>(null) }
    var detailCode by rememberSaveable { mutableStateOf<String?>(null) }

    val statusFilter = remember(statusFilterName) {
        StrawStatusFilter.entries.firstOrNull { it.name == statusFilterName } ?: StrawStatusFilter.TODAS
    }
    val editingEntry = remember(editingCode, entries) {
        val code = editingCode ?: return@remember null
        entries.firstOrNull { normalizeStrawCode(it.codigo) == normalizeStrawCode(code) }
    }
    val detailEntry = remember(detailCode, entries) {
        val code = detailCode ?: return@remember null
        entries.firstOrNull { normalizeStrawCode(it.codigo) == normalizeStrawCode(code) }
    }

    val totalAvailable = remember(entries) { entries.sumOf { it.cantidadDisponible.coerceAtLeast(0) } }
    val totalUsed = remember(entries) { entries.sumOf { it.usageCount.coerceAtLeast(0) } }
    val breedSummaries = remember(entries) { buildStrawBreedSummaries(entries) }

    val availableCount = remember(entries) { entries.count { it.isAvailable } }
    val depletedCount = remember(entries) { entries.count { !it.isAvailable } }

    val filtered = remember(entries, search, statusFilter, selectedBreedKey) {
        val bySearch = filterStrawRegistry(entries, search)
        val byStatus = when (statusFilter) {
            StrawStatusFilter.TODAS -> bySearch
            StrawStatusFilter.DISPONIBLES -> bySearch.filter { it.isAvailable }
            StrawStatusFilter.AGOTADAS -> bySearch.filterNot { it.isAvailable }
        }
        val breedKey = selectedBreedKey?.trim()?.lowercase(Locale.getDefault())
        if (breedKey.isNullOrBlank()) {
            byStatus
        } else {
            byStatus.filter { entry ->
                val raw = entry.raza.trim().ifBlank { entry.toroRaza.trim() }
                raw.lowercase(Locale.getDefault()) == breedKey
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 12.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // KPI Summary Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SemenKpiCard(
                        label = "Disponibles",
                        value = "$totalAvailable",
                        accent = StatusHealthy,
                        modifier = Modifier.weight(1f)
                    )
                    SemenKpiCard(
                        label = "Usadas",
                        value = "$totalUsed",
                        accent = StatusWarning,
                        modifier = Modifier.weight(1f)
                    )
                    SemenKpiCard(
                        label = "Razas",
                        value = "${breedSummaries.size}",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Breed Classification Summary Card
            if (breedSummaries.isNotEmpty()) {
                item {
                    SemenBreedSummaryCard(
                        breedSummaries = breedSummaries,
                        totalAvailable = totalAvailable,
                        selectedBreedKey = selectedBreedKey,
                        onSelectBreed = { breed ->
                            val key = breed.trim().lowercase(Locale.getDefault())
                            selectedBreedKey = if (selectedBreedKey == key) null else key
                        }
                    )
                }
            }

            // Search & Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (entries.isNotEmpty()) {
                        CompactSearchField(
                            query = search,
                            onQueryChange = { search = it },
                            placeholder = "Buscar por código, nombre, raza o fecha...",
                            inputTestTag = "semen_bank_search_input"
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompactFilterPill(
                            selected = statusFilter == StrawStatusFilter.TODAS,
                            onClick = { statusFilterName = StrawStatusFilter.TODAS.name },
                            label = "Todas (${entries.size})",
                            modifier = Modifier.testTag("semen_filter_all")
                        )
                        CompactFilterPill(
                            selected = statusFilter == StrawStatusFilter.DISPONIBLES,
                            onClick = { statusFilterName = StrawStatusFilter.DISPONIBLES.name },
                            label = "Disponibles ($availableCount)",
                            modifier = Modifier.testTag("semen_filter_available")
                        )
                        CompactFilterPill(
                            selected = statusFilter == StrawStatusFilter.AGOTADAS,
                            onClick = { statusFilterName = StrawStatusFilter.AGOTADAS.name },
                            label = "Agotadas / usadas ($depletedCount)",
                            modifier = Modifier.testTag("semen_filter_depleted")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${filtered.size} pajuela(s) mostrada(s)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        RecordDisplayModeToggle(
                            mode = displayMode,
                            onModeChange = onDisplayModeChange
                        )
                    }
                }
            }

            if (entries.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Banco de Semen vacío",
                        subtitle = "Registra tus pajuelas con código, nombre, raza, cantidad y fecha de registro para controlar existencias y clasificarlas por raza.",
                        actionLabel = "Añadir primera pajuela",
                        onAction = {
                            editingCode = null
                            showAddDialog = true
                        }
                    )
                }
            } else if (filtered.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Sin resultados con los filtros actuales",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Prueba limpiando la búsqueda, cambiando el estado o seleccionando todas las razas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (selectedBreedKey != null || search.isNotBlank() || statusFilter != StrawStatusFilter.TODAS) {
                                TextButton(
                                    onClick = {
                                        search = ""
                                        selectedBreedKey = null
                                        statusFilterName = StrawStatusFilter.TODAS.name
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Limpiar filtros")
                                }
                            }
                        }
                    }
                }
            } else if (displayMode == RecordDisplayMode.TARJETAS) {
                items(filtered, key = { normalizeStrawCode(it.codigo) }) { entry ->
                    SemenStrawCard(
                        entry = entry,
                        onOpenDetail = { detailCode = entry.codigo },
                        onUse = { onUseStraw(entry) },
                        onEdit = {
                            editingCode = entry.codigo
                            showAddDialog = false
                        },
                        onRemove = if (!entry.isUsed && entry.inCatalog) {
                            { onRemoveUnusedStraw(entry.codigo) }
                        } else null
                    )
                }
            } else {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Código / Nombre",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(0.46f)
                            )
                            Text(
                                text = "Raza",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(0.30f)
                            )
                            Text(
                                text = "Disp.",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(0.24f)
                            )
                        }
                    }
                }
                itemsIndexed(filtered, key = { _, e -> normalizeStrawCode(e.codigo) }) { index, entry ->
                    val isLast = index == filtered.lastIndex
                    val shape = if (isLast) {
                        RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
                    } else {
                        RoundedCornerShape(0.dp)
                    }
                    val normalizedTag = normalizeStrawCode(entry.codigo)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = shape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .clickable { detailCode = entry.codigo }
                            .testTag("straw_row_$normalizedTag")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Column(modifier = Modifier.weight(0.46f)) {
                                Text(
                                    text = entry.codigo,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (entry.displayName.isNotBlank()) {
                                    Text(
                                        text = entry.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (entry.fechaRegistro.isNotBlank()) {
                                    Text(
                                        text = "Reg: ${formatDisplayDate(entry.fechaRegistro)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = entry.displayBreed.ifBlank { "Sin raza" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(0.30f)
                            )
                            Row(
                                modifier = Modifier.weight(0.24f),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${entry.cantidadDisponible}",
                                    style = MonoCodeStyle,
                                    color = when {
                                        entry.cantidadDisponible >= 3 -> StatusHealthy
                                        entry.cantidadDisponible >= 1 -> StatusWarning
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                IconButton(
                                    onClick = {
                                        editingCode = entry.codigo
                                        showAddDialog = false
                                    },
                                    modifier = Modifier.testTag("edit_straw_row_$normalizedTag")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Editar pajuela ${entry.codigo}",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                editingCode = null
                showAddDialog = true
            },
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("Añadir pajuela") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("fab_add_straw")
        )
    }

    detailEntry?.let { entry ->
        SemenStrawDetailDialog(
            entry = entry,
            onDismiss = { detailCode = null },
            onUse = {
                detailCode = null
                onUseStraw(entry)
            },
            onEdit = {
                detailCode = null
                editingCode = entry.codigo
                showAddDialog = false
            },
            onRemove = if (!entry.isUsed && entry.inCatalog) {
                {
                    val code = entry.codigo
                    detailCode = null
                    onRemoveUnusedStraw(code)
                }
            } else null
        )
    }

    if (showAddDialog || editingEntry != null) {
        StrawFormDialog(
            existingStraws = entries,
            initialEntry = editingEntry,
            onDismiss = {
                showAddDialog = false
                editingCode = null
            },
            onSave = { item, addToExisting ->
                onSaveStraw(item, addToExisting)
                showAddDialog = false
                editingCode = null
            }
        )
    }
}

@Composable
private fun SemenKpiCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SemenBreedSummaryCard(
    breedSummaries: List<StrawBreedSummary>,
    totalAvailable: Int,
    selectedBreedKey: String?,
    onSelectBreed: (String) -> Unit
) {
    val barTotal = totalAvailable.coerceAtLeast(1)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("semen_breed_summary_card")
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
                    Text(
                        text = "Clasificación por raza",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "$totalAvailable DISP.",
                    style = MonoCodeStyle,
                    color = if (totalAvailable > 0) StatusHealthy else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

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
                        Triple(summary, StrawBreedPalette[index % StrawBreedPalette.size], summary.totalAvailable)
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

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                breedSummaries.forEachIndexed { index, summary ->
                    val color = StrawBreedPalette[index % StrawBreedPalette.size]
                    val breedKey = summary.raza.trim().lowercase(Locale.getDefault())
                    val isSelected = selectedBreedKey == breedKey
                    Surface(
                        onClick = { onSelectBreed(summary.raza) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("semen_breed_chip_$breedKey")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (summary.totalAvailable > 0) color
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                            )
                            Text(
                                text = summary.raza,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${summary.totalAvailable}",
                                style = MonoCodeStyle,
                                color = if (summary.totalAvailable > 0) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            if (summary.totalUsed > 0) {
                                Text(
                                    text = "(${summary.totalUsed} us.)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusWarning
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
private fun SemenStrawCard(
    entry: StrawRegistryEntry,
    onOpenDetail: () -> Unit,
    onUse: () -> Unit,
    onEdit: () -> Unit,
    onRemove: (() -> Unit)?
) {
    val qty = entry.cantidadDisponible.coerceAtLeast(0)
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

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetail)
            .testTag("straw_item_$normalizedTag")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = entry.codigo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                StatusBadge(
                    label = "$qty disp.",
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
                    modifier = Modifier.padding(end = 8.dp)
                )
            }

            val metaLine = buildList {
                add("Raza: ${entry.displayBreed.ifBlank { "Sin raza" }}")
                val purity = resolveBullPurityDisplay(entry.toroPureza)
                if (purity.isNotBlank()) add(purity)
            }.joinToString(" • ")
            Text(
                text = metaLine,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 8.dp)
            )

            if (entry.fechaRegistro.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Registro: ${formatDisplayDate(entry.fechaRegistro)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val usageLine = if (entry.isUsed) {
                buildList {
                    add(if (entry.usageCount == 1) "Usada 1 vez" else "Usada ${entry.usageCount} veces")
                    if (entry.lastUsedDate.isNotBlank()) add("Último: ${formatDisplayDate(entry.lastUsedDate)}")
                }.joinToString(" • ")
            } else {
                "Sin usar todavía"
            }
            Text(
                text = usageLine,
                style = MaterialTheme.typography.labelSmall,
                color = if (entry.isUsed) StatusWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp)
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
                                contentDescription = "Eliminar pajuela ${entry.codigo}",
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
private fun SemenStrawDetailDialog(
    entry: StrawRegistryEntry,
    onDismiss: () -> Unit,
    onUse: () -> Unit,
    onEdit: () -> Unit,
    onRemove: (() -> Unit)?
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text("Pajuela ${entry.codigo}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusBadge(
                    label = "${entry.cantidadDisponible} disp.",
                    textColor = when {
                        entry.cantidadDisponible >= 3 -> StatusHealthy
                        entry.cantidadDisponible >= 1 -> StatusWarning
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    backgroundColor = when {
                        entry.cantidadDisponible >= 3 -> StatusHealthyBg
                        entry.cantidadDisponible >= 1 -> StatusWarningBg
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                )
                if (entry.displayName.isNotBlank()) {
                    Text("Nombre: ${entry.displayName}", color = MaterialTheme.colorScheme.onSurface)
                }
                Text("Raza: ${entry.displayBreed.ifBlank { "Sin raza" }}", color = MaterialTheme.colorScheme.onSurface)
                val purity = resolveBullPurityDisplay(entry.toroPureza)
                if (purity.isNotBlank()) {
                    Text("Pureza: $purity", color = MaterialTheme.colorScheme.onSurface)
                }
                if (entry.fechaRegistro.isNotBlank()) {
                    Text(
                        "Fecha de registro: ${formatDisplayDate(entry.fechaRegistro)}",
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = if (entry.isUsed) {
                        "Usos registrados: ${entry.usageCount}"
                    } else {
                        "Aún no se ha utilizado en servicios."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (entry.isUsed) StatusWarning else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (entry.lastUsedDate.isNotBlank()) {
                    Text(
                        "Último uso: ${formatDisplayDate(entry.lastUsedDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (entry.servedCowLabels.isNotEmpty()) {
                    Text(
                        "Hembras servidas: ${entry.servedCowLabels.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onEdit,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Editar")
                    }
                    if (onRemove != null) {
                        TextButton(
                            onClick = onRemove,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Eliminar", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onUse,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Usar en servicio")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cerrar")
            }
        }
    )
}

@Composable
fun StrawFormDialog(
    existingStraws: List<StrawRegistryEntry>,
    initialEntry: StrawRegistryEntry? = null,
    onDismiss: () -> Unit,
    onSave: (StrawCatalogItem, Boolean) -> Unit
) {
    val isEditing = initialEntry != null
    val initialCode = initialEntry?.codigo.orEmpty()
    val defaultDate = remember { todayIsoDate() }

    var codigo by rememberSaveable(initialCode) { mutableStateOf(initialEntry?.codigo.orEmpty()) }
    var nombre by rememberSaveable(initialCode) {
        mutableStateOf(initialEntry?.nombre.orEmpty().ifBlank { initialEntry?.toroRaza.orEmpty() })
    }
    var raza by rememberSaveable(initialCode) { mutableStateOf(initialEntry?.raza.orEmpty()) }
    var cantidadText by rememberSaveable(initialCode) {
        mutableStateOf(initialEntry?.cantidadDisponible?.toString() ?: "1")
    }
    var fechaRegistro by rememberSaveable(initialCode) {
        mutableStateOf(initialEntry?.fechaRegistro.orEmpty().ifBlank { defaultDate })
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
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Text(
                if (isEditing) "Editar pajuela ${initialEntry?.codigo}"
                else "Añadir pajuela al Banco de Semen"
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextFieldWithTag(
                    value = codigo,
                    onValueChange = {
                        if (it.length <= 40) {
                            codigo = it
                            errorMsg = null
                        }
                    },
                    enabled = !isEditing,
                    label = "Código de pajuela *",
                    placeholder = "Ej. PJ-205",
                    testTag = "new_straw_code_input"
                )
                if (matchingExisting != null) {
                    Text(
                        text = if (matchingExisting.isUsed) {
                            "Ya existe (${matchingExisting.cantidadDisponible} disp., usada ${matchingExisting.usageCount}x). La cantidad ingresada se sumará al Banco de Semen."
                        } else {
                            "Ya existe (${matchingExisting.cantidadDisponible} disp.). La cantidad ingresada se sumará al Banco de Semen."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusWarning
                    )
                }
                OutlinedTextFieldWithTag(
                    value = nombre,
                    onValueChange = {
                        if (it.length <= 80) {
                            nombre = it
                            errorMsg = null
                        }
                    },
                    label = "Nombre *",
                    placeholder = "Ej. Rey del Valle #44",
                    testTag = "new_straw_name_input"
                )
                OutlinedTextFieldWithTag(
                    value = raza,
                    onValueChange = {
                        if (it.length <= 60) {
                            raza = it
                            errorMsg = null
                        }
                    },
                    label = "Raza *",
                    placeholder = "Ej. Brahman Gris",
                    testTag = "new_straw_breed_input"
                )
                androidx.compose.material3.OutlinedTextField(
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
                DateFieldWithPicker(
                    label = "Fecha de registro *",
                    value = fechaRegistro,
                    onValueChange = {
                        fechaRegistro = it
                        errorMsg = null
                    },
                    modifier = Modifier.testTag("new_straw_date_input")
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
                    val cleanDate = fechaRegistro.trim()
                    val qty = cantidadText.trim().toIntOrNull()
                    when {
                        cleanCode.isEmpty() -> errorMsg = "Ingresa el código de la pajuela."
                        cleanName.isEmpty() -> errorMsg = "Ingresa el nombre de la pajuela o toro."
                        cleanBreed.isEmpty() -> errorMsg = "Ingresa la raza."
                        qty == null || qty < 0 -> errorMsg = "Ingresa una cantidad válida."
                        !isEditing && qty == 0 -> errorMsg = "Ingresa al menos 1 unidad para añadir."
                        cleanDate.isEmpty() -> errorMsg = "Selecciona la fecha de registro."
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
                                    cantidad = qty,
                                    fechaRegistro = cleanDate.take(20)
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

@Composable
private fun OutlinedTextFieldWithTag(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    testTag: String,
    enabled: Boolean = true
) {
    androidx.compose.material3.OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

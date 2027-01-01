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
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.data.BullImageSearchClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
import com.example.ui.components.GuardedFormSheet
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
    POR_ANADIR("Por añadir"),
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
    onRemoveUnusedStraw: (String) -> Unit,
    isOnline: Boolean = true,
    onCacheStrawImage: (String, String) -> Unit = { _, _ -> }
) {
    val searchingImages = remember { mutableStateMapOf<String, Boolean>() }
    val attemptedImageKeys = remember { mutableSetOf<String>() }
    val imageScope = rememberCoroutineScope()

    val fetchNextBullPhoto: (StrawRegistryEntry, Set<String>) -> Unit = { target, excluded ->
        val normKey = normalizeStrawCode(target.codigo)
        if (searchingImages[normKey] != true) {
            searchingImages[normKey] = true
            imageScope.launch {
                val found = BullImageSearchClient.findBullImageUrl(
                    codigo = target.codigo,
                    nombre = target.displayName,
                    raza = target.displayBreed,
                    legacyBullLabel = target.toroRaza,
                    excludeUrls = excluded
                )
                if (!found.isNullOrBlank()) {
                    onCacheStrawImage(target.codigo, found)
                }
                searchingImages[normKey] = false
            }
        }
    }

    LaunchedEffect(isOnline) {
        if (isOnline) {
            attemptedImageKeys.clear()
        }
    }

    LaunchedEffect(isOnline, entries) {
        if (!isOnline) return@LaunchedEffect
        entries.forEach { entry ->
            if (entry.imageUrl.isBlank()) {
                val normKey = normalizeStrawCode(entry.codigo)
                val attemptKey = "$normKey|${entry.displayName}|${entry.displayBreed}"
                if (attemptedImageKeys.add(attemptKey)) {
                    fetchNextBullPhoto(entry, emptySet())
                }
            }
        }
    }

    val missingPhotoCount = remember(entries) { entries.count { it.imageUrl.isBlank() } }
    var search by rememberSaveable { mutableStateOf("") }
    var statusFilterName by rememberSaveable { mutableStateOf(StrawStatusFilter.TODAS.name) }
    var selectedBreedKey by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var editingCode by rememberSaveable { mutableStateOf<String?>(null) }
    var addingToBankCode by rememberSaveable { mutableStateOf<String?>(null) }
    var detailCode by rememberSaveable { mutableStateOf<String?>(null) }

    val statusFilter = remember(statusFilterName) {
        StrawStatusFilter.entries.firstOrNull { it.name == statusFilterName } ?: StrawStatusFilter.TODAS
    }
    val editingEntry = remember(editingCode, entries) {
        val code = editingCode ?: return@remember null
        entries.firstOrNull { normalizeStrawCode(it.codigo) == normalizeStrawCode(code) }
    }
    val addingToBankEntry = remember(addingToBankCode, entries) {
        val code = addingToBankCode ?: return@remember null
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
    val usedNotInBankCount = remember(entries) { entries.count { it.isUsed && !it.inCatalog } }

    LaunchedEffect(usedNotInBankCount, statusFilter) {
        if (usedNotInBankCount == 0 && statusFilter == StrawStatusFilter.POR_ANADIR) {
            statusFilterName = StrawStatusFilter.TODAS.name
        }
    }

    val filtered = remember(entries, search, statusFilter, selectedBreedKey) {
        val bySearch = filterStrawRegistry(entries, search)
        val byStatus = when (statusFilter) {
            StrawStatusFilter.TODAS -> bySearch
            StrawStatusFilter.POR_ANADIR -> bySearch.filter { it.isUsed && !it.inCatalog }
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

            if (usedNotInBankCount > 0) {
                item {
                    Surface(
                        color = StatusWarningBg,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("semen_used_not_in_bank_banner")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    tint = StatusWarning,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(20.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (usedNotInBankCount == 1) {
                                            "1 pajuela usada en servicio no está en el banco"
                                        } else {
                                            "$usedNotInBankCount pajuelas usadas en servicio no están en el banco"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Toca \"Añadir al banco\" junto a la pajuela para registrarla con sus existencias.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (statusFilter != StrawStatusFilter.POR_ANADIR) {
                                TextButton(
                                    onClick = { statusFilterName = StrawStatusFilter.POR_ANADIR.name },
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .heightIn(min = 48.dp)
                                        .testTag("semen_view_missing_bank_button")
                                ) {
                                    Text(
                                        text = "Ver por añadir ($usedNotInBankCount)",
                                        color = StatusWarning,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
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

            if (!isOnline && missingPhotoCount > 0) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("semen_offline_photo_notice")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WifiOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Sin conexión: $missingPhotoCount foto(s) se buscarán automáticamente al conectarte a internet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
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
                        if (usedNotInBankCount > 0) {
                            CompactFilterPill(
                                selected = statusFilter == StrawStatusFilter.POR_ANADIR,
                                onClick = { statusFilterName = StrawStatusFilter.POR_ANADIR.name },
                                label = "Por añadir ($usedNotInBankCount)",
                                modifier = Modifier.testTag("semen_filter_pending_bank")
                            )
                        }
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
                    val normKey = normalizeStrawCode(entry.codigo)
                    val isSearchingImage = searchingImages[normKey] == true
                    SemenStrawCard(
                        entry = entry,
                        isSearchingImage = isSearchingImage,
                        onOpenDetail = { detailCode = entry.codigo },
                        onUse = { onUseStraw(entry) },
                        onAddToBank = if (entry.isUsed && !entry.inCatalog) {
                            {
                                editingCode = null
                                showAddDialog = false
                                addingToBankCode = entry.codigo
                            }
                        } else null,
                        onEdit = {
                            addingToBankCode = null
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
                    val isSearchingImage = searchingImages[normalizedTag] == true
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.weight(0.46f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BullPhotoView(
                                    imageUrl = entry.imageUrl,
                                    contentDescription = "Foto del toro ${entry.displayName.ifBlank { entry.codigo }}",
                                    isLoading = isSearchingImage,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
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
                                    if (entry.isUsed && !entry.inCatalog) {
                                        Text(
                                            text = "Usada en servicio • No en banco",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = StatusWarning,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else if (entry.fechaRegistro.isNotBlank()) {
                                        Text(
                                            text = "Reg: ${formatDisplayDate(entry.fechaRegistro)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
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
                                if (entry.isUsed && !entry.inCatalog) {
                                    IconButton(
                                        onClick = {
                                            editingCode = null
                                            showAddDialog = false
                                            addingToBankCode = entry.codigo
                                        },
                                        modifier = Modifier.testTag("add_to_bank_row_$normalizedTag")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AddCircle,
                                            contentDescription = "Añadir pajuela ${entry.codigo} al banco",
                                            tint = StatusWarning,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = {
                                            addingToBankCode = null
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
        }

        ExtendedFloatingActionButton(
            onClick = {
                editingCode = null
                addingToBankCode = null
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
        val normKey = normalizeStrawCode(entry.codigo)
        val seenUrls = remember(normKey) { mutableSetOf<String>() }
        SemenStrawDetailDialog(
            entry = entry,
            isSearchingImage = searchingImages[normKey] == true,
            onRefreshImage = {
                if (entry.imageUrl.isNotBlank()) seenUrls.add(entry.imageUrl.trim())
                fetchNextBullPhoto(entry, seenUrls.toSet())
            },
            onDismiss = { detailCode = null },
            onUse = {
                detailCode = null
                onUseStraw(entry)
            },
            onAddToBank = if (entry.isUsed && !entry.inCatalog) {
                {
                    detailCode = null
                    editingCode = null
                    showAddDialog = false
                    addingToBankCode = entry.codigo
                }
            } else null,
            onEdit = {
                detailCode = null
                addingToBankCode = null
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

    if (showAddDialog || editingEntry != null || addingToBankEntry != null) {
        val isAddingToBank = addingToBankEntry != null
        StrawFormDialog(
            existingStraws = entries,
            initialEntry = addingToBankEntry ?: editingEntry,
            isAddingToBank = isAddingToBank,
            isOnline = isOnline,
            onDismiss = {
                showAddDialog = false
                editingCode = null
                addingToBankCode = null
            },
            onSave = { item, addToExisting ->
                onSaveStraw(item, addToExisting)
                showAddDialog = false
                editingCode = null
                addingToBankCode = null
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
private fun BullPhotoView(
    imageUrl: String,
    contentDescription: String,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        when {
            imageUrl.isNotBlank() && BullImageSearchClient.isSafeHttpsImageUrl(imageUrl) -> {
                val request = remember(context, imageUrl) {
                    BullImageSearchClient.buildCoilImageRequest(context, imageUrl)
                }
                SubcomposeAsyncImage(
                    model = request,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    },
                    error = {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.ImageSearch,
                                contentDescription = contentDescription,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                )
            }
            isLoading -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Default.ImageSearch,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun SemenStrawCard(
    entry: StrawRegistryEntry,
    isSearchingImage: Boolean,
    onOpenDetail: () -> Unit,
    onUse: () -> Unit,
    onAddToBank: (() -> Unit)?,
    onEdit: () -> Unit,
    onRemove: (() -> Unit)?
) {
    val qty = entry.cantidadDisponible.coerceAtLeast(0)
    val isPendingBank = entry.isUsed && !entry.inCatalog
    val badgeLabel = if (isPendingBank) "No en banco" else "$qty disp."
    val badgeTextColor = when {
        isPendingBank -> StatusWarning
        qty >= 3 -> StatusHealthy
        qty >= 1 -> StatusWarning
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val badgeBgColor = when {
        isPendingBank -> StatusWarningBg
        qty >= 3 -> StatusHealthyBg
        qty >= 1 -> StatusWarningBg
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val normalizedTag = normalizeStrawCode(entry.codigo)
    val bullTitle = entry.displayName.ifBlank { entry.codigo }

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
                .padding(start = 14.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .testTag("bull_photo_$normalizedTag")
                ) {
                    BullPhotoView(
                        imageUrl = entry.imageUrl,
                        contentDescription = "Imagen del toro $bullTitle",
                        isLoading = isSearchingImage,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                                )
                            )
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "$qty paj.",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                            label = badgeLabel,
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
                            overflow = TextOverflow.Ellipsis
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
                        overflow = TextOverflow.Ellipsis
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
                            add(
                                if (isPendingBank) {
                                    if (entry.usageCount == 1) "Usada en 1 servicio • No registrada en banco"
                                    else "Usada en ${entry.usageCount} servicios • No registrada en banco"
                                } else {
                                    if (entry.usageCount == 1) "Usada 1 vez" else "Usada ${entry.usageCount} veces"
                                }
                            )
                            if (entry.lastUsedDate.isNotBlank()) add("Último: ${formatDisplayDate(entry.lastUsedDate)}")
                        }.joinToString(" • ")
                    } else {
                        "Sin usar todavía"
                    }
                    Text(
                        text = usageLine,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isPendingBank) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (entry.isUsed) StatusWarning else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isPendingBank && entry.servedCowLabels.isNotEmpty()) {
                        Text(
                            text = "Servicio: ${entry.servedCowLabels.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (onAddToBank != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp, top = 2.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = onAddToBank,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("add_to_bank_button_$normalizedTag")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Añadir al banco", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton(
                        onClick = onUse,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("use_straw_$normalizedTag")
                    ) {
                        Text("Usar", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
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
}

@Composable
private fun SemenStrawDetailDialog(
    entry: StrawRegistryEntry,
    isSearchingImage: Boolean,
    onRefreshImage: () -> Unit,
    onDismiss: () -> Unit,
    onUse: () -> Unit,
    onAddToBank: (() -> Unit)?,
    onEdit: () -> Unit,
    onRemove: (() -> Unit)?
) {
    val bullTitle = entry.displayName.ifBlank { entry.codigo }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text("Pajuela ${entry.codigo}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    BullPhotoView(
                        imageUrl = entry.imageUrl,
                        contentDescription = "Foto del toro $bullTitle",
                        isLoading = isSearchingImage,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "${entry.cantidadDisponible} pajuela(s) disponible(s)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                TextButton(
                    onClick = onRefreshImage,
                    enabled = !isSearchingImage,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("refresh_bull_photo_button")
                ) {
                    Icon(
                        imageVector = if (entry.imageUrl.isBlank()) Icons.Default.ImageSearch else Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        when {
                            isSearchingImage -> "Buscando foto en internet..."
                            entry.imageUrl.isBlank() -> "Buscar foto del toro"
                            else -> "Buscar otra foto"
                        }
                    )
                }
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
                if (entry.isUsed && !entry.inCatalog) {
                    Surface(
                        color = StatusWarningBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Esta pajuela se usó en un servicio y aún no está registrada en el Banco de Semen.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = StatusWarning
                            )
                            if (onAddToBank != null) {
                                FilledTonalButton(
                                    onClick = onAddToBank,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("detail_add_to_bank_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AddCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Añadir al banco")
                                }
                            }
                        }
                    }
                }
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
    isAddingToBank: Boolean = false,
    isOnline: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (StrawCatalogItem, Boolean) -> Unit
) {
    val isEditing = initialEntry != null && !isAddingToBank
    val initialCode = initialEntry?.codigo.orEmpty()
    val defaultDate = remember { todayIsoDate() }

    var codigo by rememberSaveable(initialCode, isAddingToBank) { mutableStateOf(initialEntry?.codigo.orEmpty()) }
    var nombre by rememberSaveable(initialCode, isAddingToBank) {
        mutableStateOf(initialEntry?.nombre.orEmpty().ifBlank { initialEntry?.toroRaza.orEmpty() })
    }
    var raza by rememberSaveable(initialCode, isAddingToBank) { mutableStateOf(initialEntry?.raza.orEmpty()) }
    var cantidadText by rememberSaveable(initialCode, isAddingToBank) {
        mutableStateOf(
            if (isAddingToBank) "1"
            else initialEntry?.cantidadDisponible?.toString() ?: "1"
        )
    }
    var fechaRegistro by rememberSaveable(initialCode, isAddingToBank) {
        mutableStateOf(initialEntry?.fechaRegistro.orEmpty().ifBlank { defaultDate })
    }
    var toroPureza by rememberSaveable(initialCode, isAddingToBank) { mutableStateOf(initialEntry?.toroPureza.orEmpty()) }
    var imageUrl by rememberSaveable(initialCode, isAddingToBank) { mutableStateOf(initialEntry?.imageUrl.orEmpty()) }
    var isSearchingPhoto by remember { mutableStateOf(false) }
    var photoStatus by remember { mutableStateOf<String?>(null) }
    val triedUrls = remember(initialCode) { mutableSetOf<String>() }
    val photoScope = rememberCoroutineScope()
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isOnline, codigo, nombre, raza) {
        val cleanCode = codigo.trim()
        val cleanName = nombre.trim()
        val cleanBreed = raza.trim()
        if (imageUrl.isNotBlank()) return@LaunchedEffect
        if (cleanName.isEmpty() && cleanBreed.isEmpty()) return@LaunchedEffect
        if (!isOnline) {
            photoStatus = "Sin conexión. La foto se buscará automáticamente al conectarte a internet."
            return@LaunchedEffect
        }
        delay(650)
        if (imageUrl.isNotBlank() || isSearchingPhoto) return@LaunchedEffect
        isSearchingPhoto = true
        photoStatus = "Buscando foto automáticamente..."
        val found = BullImageSearchClient.findBullImageUrl(
            codigo = cleanCode,
            nombre = cleanName,
            raza = cleanBreed,
            excludeUrls = triedUrls.toSet()
        )
        isSearchingPhoto = false
        if (!found.isNullOrBlank()) {
            imageUrl = found
            triedUrls.add(found)
            photoStatus = "Foto encontrada automáticamente."
        } else {
            photoStatus = "No se encontró una foto aún. Se reintentará al conectarte a internet."
        }
    }

    val matchingExisting = remember(existingStraws, codigo, isEditing, isAddingToBank) {
        if (isEditing || isAddingToBank) null
        else {
            val norm = normalizeStrawCode(codigo)
            if (norm.isEmpty()) null
            else existingStraws.firstOrNull { normalizeStrawCode(it.codigo) == norm }
        }
    }
    val parsedQty = cantidadText.trim().toIntOrNull()
    val initialQtyText = if (isAddingToBank) "1" else (initialEntry?.cantidadDisponible?.toString() ?: "1")
    val hasUnsavedChanges = codigo != initialCode ||
        nombre != (initialEntry?.nombre.orEmpty().ifBlank { initialEntry?.toroRaza.orEmpty() }) ||
        raza != initialEntry?.raza.orEmpty() ||
        cantidadText != initialQtyText ||
        fechaRegistro != (initialEntry?.fechaRegistro.orEmpty().ifBlank { defaultDate }) ||
        toroPureza != initialEntry?.toroPureza.orEmpty() ||
        imageUrl != initialEntry?.imageUrl.orEmpty()

    GuardedFormSheet(
        title = when {
            isAddingToBank -> "Añadir ${initialEntry?.codigo} al banco"
            isEditing -> "Editar pajuela ${initialEntry?.codigo}"
            else -> "Añadir pajuela"
        },
        subtitle = "Banco de Semen",
        hasUnsavedChanges = hasUnsavedChanges,
        onDismiss = onDismiss,
        primaryActionLabel = when {
            isAddingToBank -> "Añadir al banco"
            isEditing -> "Actualizar"
            else -> "Guardar"
        },
        primaryActionTestTag = "save_new_straw_button",
        errorMessage = errorMsg,
        onPrimaryAction = {
            val cleanCode = codigo.trim()
            val cleanName = nombre.trim()
            val cleanBreed = raza.trim()
            val cleanDate = fechaRegistro.trim()
            val cleanImage = imageUrl.trim()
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
                            fechaRegistro = cleanDate.take(20),
                            imageUrl = cleanImage.take(500)
                        ),
                        !isEditing
                    )
                }
            }
        }
    ) {
        OutlinedTextFieldWithTag(
            value = codigo,
            onValueChange = {
                if (it.length <= 40) {
                    codigo = it
                    errorMsg = null
                }
            },
            enabled = !isEditing && !isAddingToBank,
            label = "Código de pajuela *",
            placeholder = "Ej. PJ-205",
            testTag = "new_straw_code_input"
        )
        if (isAddingToBank && initialEntry != null) {
            Text(
                text = "Esta pajuela se usó ${initialEntry.usageCount} vez/veces en servicio. Ingresa la cantidad disponible para añadirla al Banco de Semen.",
                style = MaterialTheme.typography.bodySmall,
                color = StatusWarning
            )
        } else if (matchingExisting != null) {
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
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Foto del toro (búsqueda automática)",
            style = MaterialTheme.typography.labelLarge
        )
        BullPhotoView(
            imageUrl = imageUrl,
            contentDescription = "Vista previa de la foto del toro",
            isLoading = isSearchingPhoto,
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(14.dp))
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    val cleanCode = codigo.trim()
                    val cleanName = nombre.trim()
                    val cleanBreed = raza.trim()
                    if (cleanName.isEmpty() && cleanBreed.isEmpty() && cleanCode.isEmpty()) {
                        photoStatus = "Escribe el código, nombre o raza primero."
                    } else {
                        if (imageUrl.isNotBlank()) triedUrls.add(imageUrl.trim())
                        isSearchingPhoto = true
                        photoStatus = "Buscando foto en internet..."
                        photoScope.launch {
                            val found = BullImageSearchClient.findBullImageUrl(
                                codigo = cleanCode,
                                nombre = cleanName,
                                raza = cleanBreed,
                                excludeUrls = triedUrls.toSet()
                            )
                            isSearchingPhoto = false
                            if (!found.isNullOrBlank()) {
                                imageUrl = found
                                triedUrls.add(found)
                                photoStatus = "Foto encontrada automáticamente."
                                errorMsg = null
                            } else {
                                photoStatus = if (isOnline) {
                                    "No se encontró otra foto ahora."
                                } else {
                                    "Sin conexión. La foto se buscará automáticamente al conectarte a internet."
                                }
                            }
                        }
                    }
                },
                enabled = !isSearchingPhoto,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("search_bull_photo_button")
            ) {
                Icon(
                    imageVector = if (imageUrl.isBlank()) Icons.Default.ImageSearch else Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(if (imageUrl.isBlank()) "Buscar foto" else "Otra foto")
            }
            if (imageUrl.isNotBlank()) {
                TextButton(
                    onClick = {
                        imageUrl = ""
                        photoStatus = null
                        errorMsg = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Quitar")
                }
            }
        }
        Text(
            text = photoStatus ?: if (isOnline) {
                "La app busca automáticamente la foto del toro al conectarse a internet."
            } else {
                "Sin conexión. La foto se buscará automáticamente al conectarte a internet."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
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

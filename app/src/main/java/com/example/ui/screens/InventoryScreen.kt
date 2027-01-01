package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.model.BullPurityLevel
import com.example.model.CalvingRecord
import com.example.model.EngordeClassification
import com.example.model.HealthStatus
import com.example.model.InseminationRecord
import com.example.model.PregnancyRecord
import com.example.model.ReproductiveStatus
import com.example.model.SprayBathRecord
import com.example.model.VaccinationRecord
import com.example.model.WeightRecord
import com.example.model.buildAnimalDetailedReport
import com.example.model.formatAnimalLabel
import com.example.model.resolveBullPurityDisplay
import com.example.model.resolveDamBreed
import com.example.model.resolveDamPurity
import com.example.model.resolveSireBreed
import com.example.model.resolveSirePurity
import com.example.ui.components.AnimalDetailedReportSection
import com.example.ui.components.CompactFilterPill
import com.example.ui.components.CompactSearchField
import com.example.ui.components.DateFieldWithPicker
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EnumChipsRow
import com.example.ui.components.GuardedFormSheet
import com.example.ui.components.modalSheetSafeBottomPadding
import com.example.ui.components.rememberHostNavigationBarBottomInset
import com.example.ui.components.RecordDisplayModeToggle
import com.example.ui.components.ReproductiveBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatDisplayDate
import com.example.ui.components.todayIsoDate
import com.example.ui.components.toggleGroupSelection
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusHealthyBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.TelemetryValueStyle
import com.example.viewmodel.RecordDisplayMode
import com.example.viewmodel.UiState
import java.util.Locale

@Composable
fun InventoryScreen(
    animalsState: UiState<List<Animal>>,
    vaccinations: List<VaccinationRecord>,
    weights: List<WeightRecord>,
    inseminations: List<InseminationRecord>,
    pregnancies: List<PregnancyRecord>,
    calvings: List<CalvingRecord>,
    sprayBaths: List<SprayBathRecord> = emptyList(),
    searchQuery: String,
    selectedCategory: AnimalCategory?,
    displayMode: RecordDisplayMode,
    isSaving: Boolean,
    onSearchChange: (String) -> Unit,
    onCategoryChange: (AnimalCategory?) -> Unit,
    onDisplayModeChange: (RecordDisplayMode) -> Unit,
    onOpenAddAnimal: () -> Unit,
    onEditAnimal: (Animal) -> Unit,
    onDeleteAnimal: (String) -> Unit,
    onQuickAddWeightFor: (Animal) -> Unit,
    onQuickAddVaccinationFor: (Animal) -> Unit,
    onQuickAddSprayBathFor: (Animal) -> Unit = {},
    onBatchVaccinate: (List<Animal>) -> Unit = {},
    onBatchSprayBath: (List<Animal>) -> Unit = {},
    onBatchWeigh: (List<Animal>) -> Unit = {},
    onBatchInseminate: (List<Animal>) -> Unit = {}
) {
    var selectedAnimal by remember { mutableStateOf<Animal?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(emptySet<String>()) }

    BackHandler(enabled = selectionMode) {
        selectionMode = false
        selectedIds = emptySet()
    }

    val allAnimals = (animalsState as? UiState.Success)?.data.orEmpty()
    val filteredAnimals = remember(allAnimals, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase(Locale.getDefault())
        allAnimals.filter { animal ->
            val matchesCat = selectedCategory == null || animal.categoria == selectedCategory.name
            val matchesQ = q.isEmpty() ||
                animal.arete.lowercase().contains(q) ||
                animal.nombre.lowercase().contains(q) ||
                animal.raza.lowercase().contains(q)
            matchesCat && matchesQ
        }
    }
    val selectedAnimalsList = remember(allAnimals, selectedIds) {
        allAnimals.filter { it.id in selectedIds }
    }
    val eligibleFemales = remember(selectedAnimalsList) {
        selectedAnimalsList.filter {
            it.sexo == AnimalSex.HEMBRA.name && it.categoria != AnimalCategory.ENGORDE.name
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (!selectionMode) {
                FloatingActionButton(
                    onClick = onOpenAddAnimal,
                    modifier = Modifier.testTag("fab_add_animal"),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Agregar animal")
                }
            }
        },
        bottomBar = {
            if (selectionMode && selectedAnimalsList.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inventory_batch_action_bar")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Acción para ${selectedAnimalsList.size} animal(es)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BatchActionButton(
                                icon = Icons.Default.Vaccines,
                                label = "Vacunar",
                                testTag = "batch_vaccinate_button",
                                onClick = {
                                    val batch = selectedAnimalsList
                                    selectionMode = false
                                    selectedIds = emptySet()
                                    onBatchVaccinate(batch)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            BatchActionButton(
                                icon = Icons.Default.WaterDrop,
                                label = "Baño",
                                testTag = "batch_spray_bath_button",
                                onClick = {
                                    val batch = selectedAnimalsList
                                    selectionMode = false
                                    selectedIds = emptySet()
                                    onBatchSprayBath(batch)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            BatchActionButton(
                                icon = Icons.Default.MonitorWeight,
                                label = "Pesar",
                                testTag = "batch_weigh_button",
                                onClick = {
                                    val batch = selectedAnimalsList
                                    selectionMode = false
                                    selectedIds = emptySet()
                                    onBatchWeigh(batch)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            if (eligibleFemales.isNotEmpty()) {
                                BatchActionButton(
                                    icon = Icons.Default.Science,
                                    label = if (eligibleFemales.size < selectedAnimalsList.size) {
                                        "Serv. (${eligibleFemales.size})"
                                    } else {
                                        "Servicio"
                                    },
                                    testTag = "batch_inseminate_button",
                                    onClick = {
                                        val batch = eligibleFemales
                                        selectionMode = false
                                        selectedIds = emptySet()
                                        onBatchInseminate(batch)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompactSearchField(
                    query = searchQuery,
                    onQueryChange = onSearchChange,
                    placeholder = "Buscar nombre, código o raza...",
                    modifier = Modifier.weight(1f),
                    inputTestTag = "inventory_search_input"
                )
                Surface(
                    onClick = {
                        if (selectionMode) {
                            selectionMode = false
                            selectedIds = emptySet()
                        } else {
                            selectionMode = true
                        }
                    },
                    color = if (selectionMode) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(
                        1.dp,
                        if (selectionMode) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("inventory_selection_mode_toggle")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Checklist,
                            contentDescription = if (selectionMode) "Salir de selección múltiple" else "Seleccionar varios animales",
                            tint = if (selectionMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                RecordDisplayModeToggle(
                    mode = displayMode,
                    onModeChange = onDisplayModeChange
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            val allAnimalsCount = (animalsState as? UiState.Success)?.data?.size
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompactFilterPill(
                    selected = selectedCategory == null,
                    onClick = { onCategoryChange(null) },
                    label = if (allAnimalsCount != null) "Todos ($allAnimalsCount)" else "Todos"
                )
                AnimalCategory.entries.forEach { cat ->
                    val catCount = (animalsState as? UiState.Success)?.data?.count { it.categoria == cat.name }
                    CompactFilterPill(
                        selected = selectedCategory == cat,
                        onClick = { onCategoryChange(if (selectedCategory == cat) null else cat) },
                        label = if (catCount != null && catCount > 0) "${cat.label} ($catCount)" else cat.label
                    )
                }
            }
            if (selectionMode && animalsState is UiState.Success) {
                Spacer(modifier = Modifier.height(6.dp))
                val visibleIds = remember(filteredAnimals) { filteredAnimals.map { it.id }.toSet() }
                val allVisibleSelected = visibleIds.isNotEmpty() && visibleIds.all { it in selectedIds }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedIds.size} sel.",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .testTag("inventory_selected_count")
                    )
                    if (visibleIds.isNotEmpty()) {
                        CompactFilterPill(
                            selected = allVisibleSelected,
                            label = if (allVisibleSelected) "Quitar visibles (${visibleIds.size})" else "Sel. visibles (${visibleIds.size})",
                            onClick = {
                                selectedIds = toggleGroupSelection(selectedIds, visibleIds)
                            },
                            modifier = Modifier.testTag("inventory_select_visible_pill")
                        )
                    }
                    if (selectedIds.isNotEmpty()) {
                        CompactFilterPill(
                            selected = false,
                            label = "Limpiar",
                            onClick = { selectedIds = emptySet() },
                            modifier = Modifier.testTag("inventory_clear_selection_pill")
                        )
                    }
                    CompactFilterPill(
                        selected = false,
                        label = "Salir",
                        onClick = {
                            selectionMode = false
                            selectedIds = emptySet()
                        },
                        modifier = Modifier.testTag("inventory_exit_selection_pill")
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            when (animalsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Text(
                            text = animalsState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
                is UiState.Success -> {
                    if (filteredAnimals.isEmpty()) {
                        EmptyStateCard(
                            title = if (animalsState.data.isEmpty()) "Sin animales en inventario" else "Sin coincidencias",
                            subtitle = if (animalsState.data.isEmpty()) {
                                "Registra las cabezas de tu rancho para llevar control de peso, vacunas y reproducción."
                            } else {
                                "Prueba otro nombre, código, arete o quita los filtros activos."
                            },
                            actionLabel = if (animalsState.data.isEmpty()) "Registrar animal" else null,
                            onAction = if (animalsState.data.isEmpty()) onOpenAddAnimal else null
                        )
                    } else {
                        if (searchQuery.isNotBlank()) {
                            Text(
                                text = "${filteredAnimals.size} coincidencia(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }

                        val toggleSelection = { animal: Animal ->
                            selectedIds = if (animal.id in selectedIds) {
                                selectedIds - animal.id
                            } else {
                                selectedIds + animal.id
                            }
                        }

                        if (displayMode == RecordDisplayMode.TARJETAS) {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = if (selectionMode) 24.dp else 88.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filteredAnimals, key = { it.id }) { animal ->
                                    AnimalInventoryCard(
                                        animal = animal,
                                        selectionMode = selectionMode,
                                        isSelected = animal.id in selectedIds,
                                        onEdit = { onEditAnimal(animal) },
                                        onClick = {
                                            if (selectionMode) toggleSelection(animal)
                                            else selectedAnimal = animal
                                        },
                                        onLongClick = {
                                            selectionMode = true
                                            selectedIds = selectedIds + animal.id
                                        }
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = if (selectionMode) 24.dp else 88.dp)
                            ) {
                                items(filteredAnimals.size, key = { idx -> filteredAnimals[idx].id }) { idx ->
                                    val animal = filteredAnimals[idx]
                                    val isFirst = idx == 0
                                    val isLast = idx == filteredAnimals.lastIndex
                                    val shape = when {
                                        isFirst && isLast -> RoundedCornerShape(16.dp)
                                        isFirst -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                                        isLast -> RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
                                        else -> RoundedCornerShape(0.dp)
                                    }
                                    AnimalInventoryListRow(
                                        animal = animal,
                                        shape = shape,
                                        selectionMode = selectionMode,
                                        isSelected = animal.id in selectedIds,
                                        onEdit = { onEditAnimal(animal) },
                                        onClick = {
                                            if (selectionMode) toggleSelection(animal)
                                            else selectedAnimal = animal
                                        },
                                        onLongClick = {
                                            selectionMode = true
                                            selectedIds = selectedIds + animal.id
                                        }
                                    )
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
    }

    selectedAnimal?.let { animal ->
        val allAnimalsList = (animalsState as? UiState.Success)?.data.orEmpty()
        val liveAnimal = allAnimalsList.firstOrNull { it.id == animal.id } ?: animal
        AnimalDetailSheet(
            animal = liveAnimal,
            allAnimals = allAnimalsList,
            vaccinations = vaccinations.filter { it.animalId == liveAnimal.id },
            weights = weights.filter { it.animalId == liveAnimal.id },
            inseminations = inseminations.filter { it.vacaId == liveAnimal.id },
            pregnancies = pregnancies.filter { it.vacaId == liveAnimal.id },
            calvings = calvings.filter { it.vacaId == liveAnimal.id },
            sprayBaths = sprayBaths.filter { it.animalId == liveAnimal.id },
            isSaving = isSaving,
            onSelectRelatedAnimal = { relatedId ->
                allAnimalsList.firstOrNull { it.id == relatedId }?.let { selectedAnimal = it }
            },
            onDismiss = { selectedAnimal = null },
            onEdit = {
                selectedAnimal = null
                onEditAnimal(liveAnimal)
            },
            onDelete = {
                onDeleteAnimal(liveAnimal.id)
                selectedAnimal = null
            },
            onAddWeight = {
                selectedAnimal = null
                onQuickAddWeightFor(liveAnimal)
            },
            onAddVaccination = {
                selectedAnimal = null
                onQuickAddVaccinationFor(liveAnimal)
            },
            onAddSprayBath = {
                selectedAnimal = null
                onQuickAddSprayBathFor(liveAnimal)
            }
        )
    }
}

@Composable
private fun BatchActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AnimalInventoryCard(
    animal: Animal,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onEdit: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val category = AnimalCategory.fromRaw(animal.categoria)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("animal_card_${animal.arete}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            }
        ),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    if (selectionMode) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = null,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                    val cleanArete = animal.arete.trim()
                    val cleanNombre = animal.nombre.trim()
                    val hasSeparateArete = cleanArete.isNotBlank() &&
                        cleanNombre.isNotBlank() &&
                        !cleanArete.equals(cleanNombre, ignoreCase = true) &&
                        !cleanNombre.startsWith(cleanArete, ignoreCase = true) &&
                        !cleanArete.equals("s/n", ignoreCase = true)

                    if (hasSeparateArete) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = cleanArete,
                                style = MonoCodeStyle,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Column {
                        Text(
                            text = formatAnimalLabel(animal.arete, animal.nombre),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val purityShort = resolveBullPurityDisplay(animal.nivelPureza)
                        val cardSub = listOfNotNull(
                            category.label,
                            animal.raza.takeIf { it.isNotBlank() },
                            purityShort.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        Text(
                            text = cardSub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (animal.pesoActualKg > 0.0) {
                                String.format(Locale.US, "%.1f kg", animal.pesoActualKg)
                            } else "Sin peso",
                            style = TelemetryValueStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (animal.fechaRegistro.isNotBlank()) {
                            Text(
                                text = "Reg. ${formatDisplayDate(animal.fechaRegistro)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!selectionMode) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.testTag("edit_animal_${animal.arete}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Editar ${formatAnimalLabel(animal.arete, animal.nombre)}",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            val isCow = category == AnimalCategory.VACA && animal.sexo == AnimalSex.HEMBRA.name
            val showMilkBadge = isCow && animal.promedioLecheKgDia > 0.0
            val showEngordeBadge = category == AnimalCategory.ENGORDE
            val showReproBadge = animal.sexo == AnimalSex.HEMBRA.name &&
                category != AnimalCategory.ENGORDE &&
                animal.estadoReproductivo != ReproductiveStatus.NO_APLICA.name
            if (showEngordeBadge || showReproBadge || showMilkBadge) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showEngordeBadge) {
                        val cls = EngordeClassification.fromRaw(animal.clasificacionEngorde)
                        StatusBadge(
                            label = cls.label,
                            textColor = if (cls == EngordeClassification.NEGOCIO) StatusWarning else StatusHealthy,
                            backgroundColor = if (cls == EngordeClassification.NEGOCIO) StatusWarningBg else StatusHealthyBg
                        )
                    }
                    if (showReproBadge) {
                        ReproductiveBadge(animal.estadoReproductivo)
                    }
                    if (showMilkBadge) {
                        StatusBadge(
                            label = String.format(Locale.US, "%.1f kg/día leche", animal.promedioLecheKgDia),
                            textColor = MaterialTheme.colorScheme.primary,
                            backgroundColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AnimalInventoryListRow(
    animal: Animal,
    shape: RoundedCornerShape,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onEdit: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val category = AnimalCategory.fromRaw(animal.categoria)
    Surface(
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("animal_list_row_${animal.arete}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (selectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = null
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = formatAnimalLabel(animal.arete, animal.nombre),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = buildList {
                    add(category.label)
                    if (category == AnimalCategory.ENGORDE) {
                        add(EngordeClassification.fromRaw(animal.clasificacionEngorde).label)
                    }
                    if (animal.raza.isNotBlank()) add(animal.raza)
                    val purityShort = resolveBullPurityDisplay(animal.nivelPureza)
                    if (purityShort.isNotBlank()) add(purityShort)
                    if (animal.sexo == AnimalSex.HEMBRA.name &&
                        category != AnimalCategory.ENGORDE &&
                        animal.estadoReproductivo != ReproductiveStatus.NO_APLICA.name
                    ) {
                        add(ReproductiveStatus.fromRaw(animal.estadoReproductivo).label)
                    }
                    if (category == AnimalCategory.VACA &&
                        animal.sexo == AnimalSex.HEMBRA.name &&
                        animal.promedioLecheKgDia > 0.0
                    ) {
                        add(String.format(Locale.US, "%.1f kg/d leche", animal.promedioLecheKgDia))
                    }
                }.joinToString(" • ")
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = if (animal.pesoActualKg > 0.0) {
                    String.format(Locale.US, "%.1f kg", animal.pesoActualKg)
                } else "—",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            if (!selectionMode) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_animal_${animal.arete}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Editar ${formatAnimalLabel(animal.arete, animal.nombre)}",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Ver detalle",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnimalDetailSheet(
    animal: Animal,
    allAnimals: List<Animal>,
    vaccinations: List<VaccinationRecord>,
    weights: List<WeightRecord>,
    inseminations: List<InseminationRecord>,
    pregnancies: List<PregnancyRecord>,
    calvings: List<CalvingRecord>,
    sprayBaths: List<SprayBathRecord>,
    isSaving: Boolean,
    onSelectRelatedAnimal: (String) -> Unit,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddWeight: () -> Unit,
    onAddVaccination: () -> Unit,
    onAddSprayBath: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hostBottomInset = rememberHostNavigationBarBottomInset()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 640.dp,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .modalSheetSafeBottomPadding(hostBottomInset)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatAnimalLabel(animal.arete, animal.nombre),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "${AnimalCategory.fromRaw(animal.categoria).label} • ${animal.raza} • ${AnimalSex.fromRaw(animal.sexo).label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_animal_button")) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar animal")
                    }
                    IconButton(
                        onClick = onDelete,
                        enabled = !isSaving,
                        modifier = Modifier.testTag("delete_animal_button")
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Eliminar animal",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (animal.sexo == AnimalSex.HEMBRA.name || animal.categoria == AnimalCategory.ENGORDE.name) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (animal.categoria == AnimalCategory.ENGORDE.name) {
                        val cls = EngordeClassification.fromRaw(animal.clasificacionEngorde)
                        StatusBadge(
                            label = cls.label,
                            textColor = if (cls == EngordeClassification.NEGOCIO) StatusWarning else StatusHealthy,
                            backgroundColor = if (cls == EngordeClassification.NEGOCIO) StatusWarningBg else StatusHealthyBg
                        )
                    }
                    if (animal.sexo == AnimalSex.HEMBRA.name &&
                        animal.categoria != AnimalCategory.ENGORDE.name &&
                        animal.estadoReproductivo != ReproductiveStatus.NO_APLICA.name
                    ) {
                        ReproductiveBadge(animal.estadoReproductivo)
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DetailLine("Peso actual", if (animal.pesoActualKg > 0.0) "${animal.pesoActualKg} kg" else "Sin registro")
                    if (animal.categoria == AnimalCategory.ENGORDE.name) {
                        DetailLine(
                            "Clasificación engorde",
                            EngordeClassification.fromRaw(animal.clasificacionEngorde).label
                        )
                    }
                    if (animal.fechaUltimoPeso.isNotBlank()) {
                        DetailLine("Último pesaje", formatDisplayDate(animal.fechaUltimoPeso))
                    }
                    if (animal.fechaRegistro.isNotBlank()) {
                        DetailLine("Fecha de registro", formatDisplayDate(animal.fechaRegistro))
                    }
                    if (animal.fechaNacimiento.isNotBlank()) {
                        DetailLine("Nacimiento", formatDisplayDate(animal.fechaNacimiento))
                    }
                    val isCowDetail = animal.categoria == AnimalCategory.VACA.name && animal.sexo == AnimalSex.HEMBRA.name
                    if (isCowDetail) {
                        DetailLine("Número de partos", "${animal.numeroPartos}")
                        DetailLine(
                            "Promedio de leche / día",
                            if (animal.promedioLecheKgDia > 0.0) {
                                String.format(Locale.US, "%.1f kg/día", animal.promedioLecheKgDia)
                            } else "Sin registro"
                        )
                    }
                    if (animal.fechaProbableParto.isNotBlank()) {
                        DetailLine("Parto probable", formatDisplayDate(animal.fechaProbableParto))
                    }
                    val animalPurityDisp = resolveBullPurityDisplay(animal.nivelPureza)
                    if (animalPurityDisp.isNotBlank()) {
                        DetailLine("Nivel de pureza", animalPurityDisp)
                    }
                    val madreDisplay = animal.madreId.takeIf { it.isNotBlank() }?.let { id ->
                        allAnimals.firstOrNull { it.id == id }?.let { formatAnimalLabel(it.arete, it.nombre) }
                    } ?: animal.madreNombre
                    val damBreedDisp = resolveDamBreed(animal, allAnimals)
                    val damPurityDisp = resolveBullPurityDisplay(resolveDamPurity(animal, allAnimals))
                    val padreDisplay = animal.padreId.takeIf { it.isNotBlank() }?.let { id ->
                        allAnimals.firstOrNull { it.id == id }?.let { formatAnimalLabel(it.arete, it.nombre) }
                    } ?: animal.padreNombre
                    val sireBreedDisp = resolveSireBreed(animal, allAnimals)
                    val sirePurityDisp = resolveBullPurityDisplay(resolveSirePurity(animal, allAnimals))
                    if (madreDisplay.isNotBlank()) {
                        DetailLine("Madre", madreDisplay)
                    }
                    if (damBreedDisp.isNotBlank()) {
                        DetailLine("Raza de la madre", damBreedDisp)
                    }
                    if (damPurityDisp.isNotBlank()) {
                        DetailLine("Pureza madre", damPurityDisp)
                    }
                    if (padreDisplay.isNotBlank()) {
                        DetailLine("Padre", padreDisplay)
                    }
                    if (sireBreedDisp.isNotBlank()) {
                        DetailLine("Raza del padre", sireBreedDisp)
                    }
                    if (sirePurityDisp.isNotBlank()) {
                        DetailLine("Pureza padre", sirePurityDisp)
                    }
                    if (animal.notas.isNotBlank()) {
                        DetailLine("Notas", animal.notas)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onAddWeight,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.MonitorWeight, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pesar", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onAddVaccination,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Vaccines, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Vacunar", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onAddSprayBath,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.WaterDrop, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Baño", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            HorizontalDivider()

            val detailedReport = remember(animal, allAnimals, vaccinations, inseminations, pregnancies, calvings, weights, sprayBaths) {
                buildAnimalDetailedReport(
                    animal = animal,
                    vaccinations = vaccinations,
                    inseminations = inseminations,
                    pregnancies = pregnancies,
                    calvings = calvings,
                    weights = weights,
                    allAnimals = allAnimals,
                    sprayBaths = sprayBaths
                )
            }
            AnimalDetailedReportSection(
                report = detailedReport,
                onSelectRelatedAnimal = onSelectRelatedAnimal
            )
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnimalFormSheet(
    initialAnimal: Animal?,
    defaultCategory: AnimalCategory = AnimalCategory.VACA,
    allAnimals: List<Animal> = emptyList(),
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (Animal) -> Unit
) {
    var identificador by remember(initialAnimal) {
        mutableStateOf(
            if (initialAnimal == null) ""
            else formatAnimalLabel(initialAnimal.arete, initialAnimal.nombre)
        )
    }
    var categoria by remember(initialAnimal, defaultCategory) {
        mutableStateOf(AnimalCategory.fromRaw(initialAnimal?.categoria ?: defaultCategory.name))
    }
    var clasificacionEngorde by remember(initialAnimal) {
        mutableStateOf(EngordeClassification.fromRaw(initialAnimal?.clasificacionEngorde ?: ""))
    }
    var raza by remember { mutableStateOf(initialAnimal?.raza ?: "Holstein") }
    var sexo by remember { mutableStateOf(AnimalSex.fromRaw(initialAnimal?.sexo ?: AnimalSex.HEMBRA.name)) }
    var pesoText by remember {
        mutableStateOf(
            if (initialAnimal != null && initialAnimal.pesoActualKg > 0.0) {
                initialAnimal.pesoActualKg.toString()
            } else ""
        )
    }
    var fechaRegistro by remember(initialAnimal, defaultCategory) {
        mutableStateOf(
            initialAnimal?.fechaRegistro?.takeIf { it.isNotBlank() }
                ?: if ((initialAnimal?.categoria ?: defaultCategory.name) == AnimalCategory.ENGORDE.name) {
                    todayIsoDate()
                } else ""
        )
    }
    var fechaNacimiento by remember(initialAnimal) { mutableStateOf(initialAnimal?.fechaNacimiento ?: "") }
    var estadoRepro by remember(initialAnimal, defaultCategory) {
        val initialCat = AnimalCategory.fromRaw(initialAnimal?.categoria ?: defaultCategory.name)
        val initialStatus = ReproductiveStatus.fromRaw(initialAnimal?.estadoReproductivo ?: ReproductiveStatus.VACIA.name)
        mutableStateOf(
            if (initialCat == AnimalCategory.ENGORDE) ReproductiveStatus.NO_APLICA else initialStatus
        )
    }
    var numeroPartosText by remember(initialAnimal) {
        mutableStateOf(
            if (initialAnimal != null && initialAnimal.numeroPartos > 0L) {
                initialAnimal.numeroPartos.toString()
            } else "0"
        )
    }
    var promedioLecheText by remember(initialAnimal) {
        mutableStateOf(
            if (initialAnimal != null && initialAnimal.promedioLecheKgDia > 0.0) {
                initialAnimal.promedioLecheKgDia.toString()
            } else ""
        )
    }
    var nivelPureza by remember(initialAnimal) { mutableStateOf(initialAnimal?.nivelPureza.orEmpty()) }
    var madreId by remember(initialAnimal) { mutableStateOf(initialAnimal?.madreId.orEmpty()) }
    var madreNombre by remember(initialAnimal) {
        val resolved = initialAnimal?.madreId?.takeIf { it.isNotBlank() }?.let { id ->
            allAnimals.firstOrNull { it.id == id }?.let { formatAnimalLabel(it.arete, it.nombre) }
        } ?: initialAnimal?.madreNombre.orEmpty()
        mutableStateOf(resolved)
    }
    var madreRaza by remember(initialAnimal, allAnimals) {
        val resolved = initialAnimal?.madreId?.takeIf { it.isNotBlank() }?.let { id ->
            allAnimals.firstOrNull { it.id == id }?.raza
        }?.takeIf { it.isNotBlank() } ?: initialAnimal?.madreRaza.orEmpty()
        mutableStateOf(resolved)
    }
    var madrePureza by remember(initialAnimal) { mutableStateOf(initialAnimal?.madrePureza.orEmpty()) }
    var padreId by remember(initialAnimal) { mutableStateOf(initialAnimal?.padreId.orEmpty()) }
    var padreNombre by remember(initialAnimal) {
        val resolved = initialAnimal?.padreId?.takeIf { it.isNotBlank() }?.let { id ->
            allAnimals.firstOrNull { it.id == id }?.let { formatAnimalLabel(it.arete, it.nombre) }
        } ?: initialAnimal?.padreNombre.orEmpty()
        mutableStateOf(resolved)
    }
    var padreRaza by remember(initialAnimal, allAnimals) {
        val resolved = initialAnimal?.padreId?.takeIf { it.isNotBlank() }?.let { id ->
            allAnimals.firstOrNull { it.id == id }?.raza
        }?.takeIf { it.isNotBlank() } ?: initialAnimal?.padreRaza.orEmpty()
        mutableStateOf(resolved)
    }
    var padrePureza by remember(initialAnimal) { mutableStateOf(initialAnimal?.padrePureza.orEmpty()) }
    var notas by remember { mutableStateOf(initialAnimal?.notas ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val motherCandidates = remember(allAnimals, initialAnimal) {
        allAnimals.filter {
            it.id != initialAnimal?.id &&
                it.sexo == AnimalSex.HEMBRA.name &&
                it.categoria != AnimalCategory.ENGORDE.name
        }.sortedBy { formatAnimalLabel(it.arete, it.nombre).lowercase(Locale.getDefault()) }
    }
    val fatherCandidates = remember(allAnimals, initialAnimal) {
        allAnimals.filter {
            it.id != initialAnimal?.id &&
                it.sexo == AnimalSex.MACHO.name &&
                it.categoria != AnimalCategory.ENGORDE.name
        }.sortedBy { formatAnimalLabel(it.arete, it.nombre).lowercase(Locale.getDefault()) }
    }

    val initialIdentificador = remember(initialAnimal) {
        if (initialAnimal == null) "" else formatAnimalLabel(initialAnimal.arete, initialAnimal.nombre)
    }
    val initialCategoria = remember(initialAnimal, defaultCategory) {
        AnimalCategory.fromRaw(initialAnimal?.categoria ?: defaultCategory.name)
    }
    val initialClasificacion = remember(initialAnimal) {
        EngordeClassification.fromRaw(initialAnimal?.clasificacionEngorde ?: "")
    }
    val initialRaza = remember(initialAnimal) { initialAnimal?.raza ?: "Holstein" }
    val initialSexo = remember(initialAnimal) {
        AnimalSex.fromRaw(initialAnimal?.sexo ?: AnimalSex.HEMBRA.name)
    }
    val initialPesoText = remember(initialAnimal) {
        if (initialAnimal != null && initialAnimal.pesoActualKg > 0.0) initialAnimal.pesoActualKg.toString() else ""
    }
    val initialFechaRegistro = remember(initialAnimal, defaultCategory) {
        initialAnimal?.fechaRegistro?.takeIf { it.isNotBlank() }
            ?: if ((initialAnimal?.categoria ?: defaultCategory.name) == AnimalCategory.ENGORDE.name) todayIsoDate() else ""
    }
    val initialFechaNacimiento = remember(initialAnimal) { initialAnimal?.fechaNacimiento ?: "" }
    val initialEstadoRepro = remember(initialAnimal, defaultCategory) {
        val cat = AnimalCategory.fromRaw(initialAnimal?.categoria ?: defaultCategory.name)
        val status = ReproductiveStatus.fromRaw(initialAnimal?.estadoReproductivo ?: ReproductiveStatus.VACIA.name)
        if (cat == AnimalCategory.ENGORDE) ReproductiveStatus.NO_APLICA else status
    }
    val initialPartosText = remember(initialAnimal) {
        if (initialAnimal != null && initialAnimal.numeroPartos > 0L) initialAnimal.numeroPartos.toString() else "0"
    }
    val initialPromedioLecheText = remember(initialAnimal) {
        if (initialAnimal != null && initialAnimal.promedioLecheKgDia > 0.0) initialAnimal.promedioLecheKgDia.toString() else ""
    }
    val initialPureza = remember(initialAnimal) { initialAnimal?.nivelPureza.orEmpty() }
    val initialMadreId = remember(initialAnimal) { initialAnimal?.madreId.orEmpty() }
    val initialMadreNombre = remember(initialAnimal, allAnimals) {
        initialAnimal?.madreId?.takeIf { it.isNotBlank() }?.let { id ->
            allAnimals.firstOrNull { it.id == id }?.let { formatAnimalLabel(it.arete, it.nombre) }
        } ?: initialAnimal?.madreNombre.orEmpty()
    }
    val initialMadreRaza = remember(initialAnimal, allAnimals) {
        initialAnimal?.madreId?.takeIf { it.isNotBlank() }?.let { id ->
            allAnimals.firstOrNull { it.id == id }?.raza
        }?.takeIf { it.isNotBlank() } ?: initialAnimal?.madreRaza.orEmpty()
    }
    val initialMadrePureza = remember(initialAnimal) { initialAnimal?.madrePureza.orEmpty() }
    val initialPadreId = remember(initialAnimal) { initialAnimal?.padreId.orEmpty() }
    val initialPadreNombre = remember(initialAnimal, allAnimals) {
        initialAnimal?.padreId?.takeIf { it.isNotBlank() }?.let { id ->
            allAnimals.firstOrNull { it.id == id }?.let { formatAnimalLabel(it.arete, it.nombre) }
        } ?: initialAnimal?.padreNombre.orEmpty()
    }
    val initialPadreRaza = remember(initialAnimal, allAnimals) {
        initialAnimal?.padreId?.takeIf { it.isNotBlank() }?.let { id ->
            allAnimals.firstOrNull { it.id == id }?.raza
        }?.takeIf { it.isNotBlank() } ?: initialAnimal?.padreRaza.orEmpty()
    }
    val initialPadrePureza = remember(initialAnimal) { initialAnimal?.padrePureza.orEmpty() }
    val initialNotas = remember(initialAnimal) { initialAnimal?.notas ?: "" }

    val hasUnsavedChanges = identificador != initialIdentificador ||
        categoria != initialCategoria ||
        clasificacionEngorde != initialClasificacion ||
        raza != initialRaza ||
        sexo != initialSexo ||
        pesoText != initialPesoText ||
        fechaRegistro != initialFechaRegistro ||
        fechaNacimiento != initialFechaNacimiento ||
        estadoRepro != initialEstadoRepro ||
        numeroPartosText != initialPartosText ||
        promedioLecheText != initialPromedioLecheText ||
        nivelPureza != initialPureza ||
        madreId != initialMadreId ||
        madreNombre != initialMadreNombre ||
        madreRaza != initialMadreRaza ||
        madrePureza != initialMadrePureza ||
        padreId != initialPadreId ||
        padreNombre != initialPadreNombre ||
        padreRaza != initialPadreRaza ||
        padrePureza != initialPadrePureza ||
        notas != initialNotas

    GuardedFormSheet(
        title = if (initialAnimal == null) "Registrar nuevo animal" else "Editar animal",
        hasUnsavedChanges = hasUnsavedChanges,
        isSaving = isSaving,
        onDismiss = onDismiss,
        primaryActionLabel = if (initialAnimal == null) "Guardar" else "Actualizar",
        primaryActionEnabled = !isSaving,
        primaryActionTestTag = "save_animal_button",
        errorMessage = validationError,
        onPrimaryAction = {
            val weightVal = if (pesoText.isBlank()) 0.0 else pesoText.replace(",", ".").toDoubleOrNull()
            val isCow = categoria == AnimalCategory.VACA && sexo == AnimalSex.HEMBRA
            val partosParsed = if (isCow) {
                if (numeroPartosText.isBlank()) 0L else numeroPartosText.toLongOrNull()
            } else 0L
            val lecheParsed = if (isCow) {
                if (promedioLecheText.isBlank()) 0.0 else promedioLecheText.replace(",", ".").toDoubleOrNull()
            } else 0.0
            when {
                identificador.isBlank() -> validationError = "Ingresa el nombre, código o arete del animal."
                raza.isBlank() -> validationError = "Ingresa la raza del animal."
                categoria == AnimalCategory.ENGORDE && fechaRegistro.isBlank() ->
                    validationError = "Ingresa la fecha de registro."
                weightVal == null || weightVal < 0.0 || weightVal > 2500.0 ->
                    validationError = "Ingresa un peso válido entre 0 y 2500 kg."
                partosParsed == null || partosParsed < 0L || partosParsed > 50L ->
                    validationError = "Ingresa un número de partos válido (entre 0 y 50)."
                lecheParsed == null || lecheParsed < 0.0 || lecheParsed > 150.0 ->
                    validationError = "Ingresa un promedio de leche válido (entre 0 y 150 kg/día)."
                else -> {
                    validationError = null
                    val cleanIdentificador = identificador.trim()
                    val selfId = initialAnimal?.id.orEmpty()
                    val cleanMadreId = madreId.takeIf { it.isNotBlank() && it != selfId }.orEmpty()
                    val cleanPadreId = padreId.takeIf { it.isNotBlank() && it != selfId }.orEmpty()
                    val updated = (initialAnimal ?: Animal()).copy(
                        arete = cleanIdentificador.take(30),
                        nombre = cleanIdentificador.take(60),
                        categoria = categoria.name,
                        clasificacionEngorde = if (categoria == AnimalCategory.ENGORDE) {
                            clasificacionEngorde.name
                        } else "",
                        raza = raza.trim(),
                        sexo = sexo.name,
                        nivelPureza = nivelPureza.trim().take(50),
                        fechaRegistro = if (categoria == AnimalCategory.ENGORDE) fechaRegistro.trim().take(20) else "",
                        fechaNacimiento = fechaNacimiento.trim().take(20),
                        lote = "",
                        estadoSalud = HealthStatus.SANO.name,
                        estadoReproductivo = if (sexo == AnimalSex.MACHO || categoria == AnimalCategory.ENGORDE) {
                            ReproductiveStatus.NO_APLICA.name
                        } else {
                            estadoRepro.name
                        },
                        pesoActualKg = weightVal,
                        fechaUltimoPeso = if (weightVal > 0.0 && (initialAnimal == null || initialAnimal.pesoActualKg != weightVal)) {
                            todayIsoDate()
                        } else {
                            initialAnimal?.fechaUltimoPeso ?: ""
                        },
                        numeroPartos = partosParsed,
                        promedioLecheKgDia = lecheParsed,
                        madreId = cleanMadreId,
                        madreNombre = madreNombre.trim().take(80),
                        madreRaza = madreRaza.trim().take(50).ifBlank {
                            allAnimals.firstOrNull { it.id == cleanMadreId }?.raza.orEmpty().take(50)
                        },
                        madrePureza = if (cleanMadreId.isBlank() && madreNombre.isNotBlank()) madrePureza.trim().take(50) else "",
                        padreId = cleanPadreId,
                        padreNombre = padreNombre.trim().take(80),
                        padreRaza = padreRaza.trim().take(50).ifBlank {
                            allAnimals.firstOrNull { it.id == cleanPadreId }?.raza.orEmpty().take(50)
                        },
                        padrePureza = if (cleanPadreId.isBlank() && padreNombre.isNotBlank()) padrePureza.trim().take(50) else "",
                        notas = notas.trim()
                    )
                    onSave(updated)
                }
            }
        }
    ) {

            OutlinedTextField(
                value = identificador,
                onValueChange = { if (it.length <= 60) identificador = it },
                label = { Text("Nombre, código o arete *") },
                placeholder = { Text("Ej. Maravilla o ARE-104") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("animal_nombre_input")
            )

            Text("Categoría", style = MaterialTheme.typography.labelLarge)
            EnumChipsRow(
                items = AnimalCategory.entries,
                selected = categoria,
                labelOf = { it.label },
                onSelect = { cat ->
                    categoria = cat
                    if (cat == AnimalCategory.TORO || cat == AnimalCategory.TORETE) {
                        sexo = AnimalSex.MACHO
                        estadoRepro = ReproductiveStatus.NO_APLICA
                    } else if (cat == AnimalCategory.ENGORDE) {
                        estadoRepro = ReproductiveStatus.NO_APLICA
                        if (fechaRegistro.isBlank()) {
                            fechaRegistro = todayIsoDate()
                        }
                    } else if (cat == AnimalCategory.VACA || cat == AnimalCategory.NOVILLA) {
                        sexo = AnimalSex.HEMBRA
                        if (estadoRepro == ReproductiveStatus.NO_APLICA) estadoRepro = ReproductiveStatus.VACIA
                    } else if (sexo == AnimalSex.HEMBRA && estadoRepro == ReproductiveStatus.NO_APLICA) {
                        estadoRepro = ReproductiveStatus.VACIA
                    }
                }
            )

            Text("Sexo", style = MaterialTheme.typography.labelLarge)
            EnumChipsRow(
                items = AnimalSex.entries,
                selected = sexo,
                labelOf = { it.label },
                onSelect = {
                    sexo = it
                    estadoRepro = if (it == AnimalSex.MACHO || categoria == AnimalCategory.ENGORDE) {
                        ReproductiveStatus.NO_APLICA
                    } else if (estadoRepro == ReproductiveStatus.NO_APLICA) {
                        ReproductiveStatus.VACIA
                    } else {
                        estadoRepro
                    }
                }
            )

            OutlinedTextField(
                value = raza,
                onValueChange = { if (it.length <= 50) raza = it },
                label = { Text("Raza *") },
                placeholder = { Text("Ej. Brahman, Holstein, Gyr") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("animal_raza_input")
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val selectedPurityEnum = BullPurityLevel.fromRaw(nivelPureza)
                    val purityTitle = if (sexo == AnimalSex.MACHO) {
                        "Nivel de pureza del toro (opcional)"
                    } else {
                        "Nivel de pureza de la vaca / ejemplar (opcional)"
                    }
                    Text(
                        text = purityTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BullPurityLevel.entries.forEach { level ->
                            val isSelected = selectedPurityEnum == level
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    nivelPureza = if (isSelected) "" else level.name
                                },
                                label = { Text(level.shortLabel) },
                                modifier = Modifier.testTag("animal_purity_chip_${level.name}")
                            )
                        }
                    }
                    if (nivelPureza.isNotBlank()) {
                        Text(
                            text = "Pureza seleccionada: ${BullPurityLevel.fromRaw(nivelPureza)?.label ?: nivelPureza} (se usará en el árbol genealógico)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Indica el porcentaje racial para calcular la pureza heredada en el árbol genealógico.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (categoria == AnimalCategory.ENGORDE) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Datos de engorde",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Clasificación *",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        EnumChipsRow(
                            items = EngordeClassification.entries,
                            selected = clasificacionEngorde,
                            labelOf = { it.label },
                            onSelect = { clasificacionEngorde = it }
                        )
                        DateFieldWithPicker(
                            label = "Fecha de registro *",
                            value = fechaRegistro,
                            onValueChange = { if (it.length <= 20) fechaRegistro = it },
                            modifier = Modifier.testTag("animal_fecha_registro_input")
                        )
                        DateFieldWithPicker(
                            label = "Fecha de nacimiento (opcional)",
                            value = fechaNacimiento,
                            onValueChange = { if (it.length <= 20) fechaNacimiento = it },
                            modifier = Modifier.testTag("animal_fecha_nacimiento_input")
                        )
                        OutlinedTextField(
                            value = pesoText,
                            onValueChange = { pesoText = it },
                            label = { Text("Peso (kg)") },
                            placeholder = { Text("380") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("animal_peso_input")
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = pesoText,
                    onValueChange = { pesoText = it },
                    label = { Text("Peso actual (kg)") },
                    placeholder = { Text("420") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("animal_peso_input")
                )

                DateFieldWithPicker(
                    label = "Fecha de nacimiento (opcional)",
                    value = fechaNacimiento,
                    onValueChange = { if (it.length <= 20) fechaNacimiento = it },
                    modifier = Modifier.testTag("animal_fecha_nacimiento_input")
                )
            }

            if (sexo == AnimalSex.HEMBRA && categoria != AnimalCategory.ENGORDE) {
                Text("Estado reproductivo", style = MaterialTheme.typography.labelLarge)
                EnumChipsRow(
                    items = ReproductiveStatus.entries.filter { it != ReproductiveStatus.NO_APLICA },
                    selected = estadoRepro,
                    labelOf = { it.label },
                    onSelect = { estadoRepro = it }
                )

                if (categoria == AnimalCategory.VACA) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Producción de leche (opcional)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedTextField(
                                value = promedioLecheText,
                                onValueChange = { raw ->
                                    val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }.take(7)
                                    promedioLecheText = filtered
                                },
                                label = { Text("Promedio de leche por día (kg/día)") },
                                placeholder = { Text("Ej. 18.5") },
                                supportingText = { Text("Promedio diario estimado en kilogramos") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("animal_promedio_leche_input")
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Número de partos",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val currentPartos = numeroPartosText.toLongOrNull() ?: 0L
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(0L, 1L, 2L, 3L, 4L, 5L).forEach { option ->
                                    val isSelected = if (option < 5L) currentPartos == option else currentPartos >= 5L
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            numeroPartosText = if (option == 5L && currentPartos > 5L) {
                                                currentPartos.toString()
                                            } else {
                                                option.toString()
                                            }
                                        },
                                        label = { Text(if (option == 5L) "5+" else "$option") },
                                        modifier = Modifier.testTag("animal_partos_chip_$option")
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = numeroPartosText,
                                onValueChange = { raw ->
                                    val digitsOnly = raw.filter { it.isDigit() }.take(2)
                                    numeroPartosText = digitsOnly
                                },
                                label = { Text("Cantidad de partos anteriores / registrados") },
                                placeholder = { Text("0") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("animal_numero_partos_input")
                            )
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountTree,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Genealogía y linaje (opcional)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "Selecciona padres del hato o escribe un nombre externo para calcular afinidad y consanguinidad.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ParentLineageField(
                        label = "Madre (Vaca / Hembra)",
                        placeholder = "Seleccionar del hato o escribir nombre/arete",
                        candidates = motherCandidates,
                        selectedId = madreId,
                        textValue = madreNombre,
                        fieldTag = "animal_madre_input",
                        onSelectCandidate = { selected ->
                            madreId = selected.id
                            madreNombre = formatAnimalLabel(selected.arete, selected.nombre)
                            madreRaza = selected.raza
                            madrePureza = selected.nivelPureza
                        },
                        onCustomTextChange = { text ->
                            madreNombre = text.take(80)
                            madreId = ""
                        },
                        onClear = {
                            madreId = ""
                            madreNombre = ""
                            madreRaza = ""
                            madrePureza = ""
                        }
                    )
                    val linkedMother = remember(madreId, allAnimals) {
                        madreId.takeIf { it.isNotBlank() }?.let { id -> allAnimals.firstOrNull { it.id == id } }
                    }
                    OutlinedTextField(
                        value = madreRaza,
                        onValueChange = { if (it.length <= 50) madreRaza = it },
                        label = { Text("Raza de la madre (opcional)") },
                        placeholder = { Text("Ej. Holstein, Brahman, Gyr") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("animal_madre_raza_input")
                    )
                    if (linkedMother != null && linkedMother.nivelPureza.isNotBlank()) {
                        Text(
                            text = "Pureza de madre en hato: ${BullPurityLevel.fromRaw(linkedMother.nivelPureza)?.label ?: linkedMother.nivelPureza}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else if (linkedMother == null && madreNombre.isNotBlank()) {
                        Text(
                            text = "Pureza de madre externa (opcional)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val selectedDamPurity = BullPurityLevel.fromRaw(madrePureza)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BullPurityLevel.entries.forEach { level ->
                                val isSelected = selectedDamPurity == level
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { madrePureza = if (isSelected) "" else level.name },
                                    label = { Text(level.shortLabel) },
                                    modifier = Modifier.testTag("madre_purity_chip_${level.name}")
                                )
                            }
                        }
                    }

                    ParentLineageField(
                        label = "Padre (Toro / Pajilla)",
                        placeholder = "Seleccionar del hato o escribir nombre/pajilla",
                        candidates = fatherCandidates,
                        selectedId = padreId,
                        textValue = padreNombre,
                        fieldTag = "animal_padre_input",
                        onSelectCandidate = { selected ->
                            padreId = selected.id
                            padreNombre = formatAnimalLabel(selected.arete, selected.nombre)
                            padreRaza = selected.raza
                            padrePureza = selected.nivelPureza
                        },
                        onCustomTextChange = { text ->
                            padreNombre = text.take(80)
                            padreId = ""
                        },
                        onClear = {
                            padreId = ""
                            padreNombre = ""
                            padreRaza = ""
                            padrePureza = ""
                        }
                    )
                    val linkedFather = remember(padreId, allAnimals) {
                        padreId.takeIf { it.isNotBlank() }?.let { id -> allAnimals.firstOrNull { it.id == id } }
                    }
                    OutlinedTextField(
                        value = padreRaza,
                        onValueChange = { if (it.length <= 50) padreRaza = it },
                        label = { Text("Raza del padre (opcional)") },
                        placeholder = { Text("Ej. Angus, Brahman, Holstein") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("animal_padre_raza_input")
                    )
                    if (linkedFather != null && linkedFather.nivelPureza.isNotBlank()) {
                        Text(
                            text = "Pureza de toro padre en hato: ${BullPurityLevel.fromRaw(linkedFather.nivelPureza)?.label ?: linkedFather.nivelPureza}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else if (linkedFather == null && padreNombre.isNotBlank()) {
                        Text(
                            text = "Pureza de toro padre externo / pajilla (opcional)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val selectedSirePurity = BullPurityLevel.fromRaw(padrePureza)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BullPurityLevel.entries.forEach { level ->
                                val isSelected = selectedSirePurity == level
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { padrePureza = if (isSelected) "" else level.name },
                                    label = { Text(level.shortLabel) },
                                    modifier = Modifier.testTag("padre_purity_chip_${level.name}")
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notas,
                onValueChange = { if (it.length <= 500) notas = it },
                label = { Text("Notas adicionales") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ParentLineageField(
    label: String,
    placeholder: String,
    candidates: List<Animal>,
    selectedId: String,
    textValue: String,
    fieldTag: String,
    onSelectCandidate: (Animal) -> Unit,
    onCustomTextChange: (String) -> Unit,
    onClear: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = textValue,
            onValueChange = onCustomTextChange,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            singleLine = true,
            supportingText = if (selectedId.isNotBlank()) {
                { Text("Vinculado al inventario del hato", color = MaterialTheme.colorScheme.primary) }
            } else null,
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (textValue.isNotBlank() || selectedId.isNotBlank()) {
                        IconButton(onClick = {
                            onClear()
                            expanded = false
                        }) {
                            Icon(Icons.Default.Clear, contentDescription = "Limpiar $label")
                        }
                    }
                    if (candidates.isNotEmpty()) {
                        IconButton(onClick = { expanded = !expanded }) {
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Elegir $label")
                        }
                    }
                }
            },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryEditable, enabled = true)
                .fillMaxWidth()
                .testTag(fieldTag)
        )
        if (candidates.isNotEmpty()) {
            val query = textValue.trim().lowercase(Locale.getDefault())
            val filtered = if (query.isBlank() || selectedId.isNotBlank()) {
                candidates
            } else {
                candidates.filter {
                    formatAnimalLabel(it.arete, it.nombre).lowercase(Locale.getDefault()).contains(query) ||
                        it.raza.lowercase(Locale.getDefault()).contains(query)
                }.ifEmpty { candidates }
            }
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                filtered.take(25).forEach { cand ->
                    val display = formatAnimalLabel(cand.arete, cand.nombre)
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(display, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${AnimalCategory.fromRaw(cand.categoria).label} • ${cand.raza}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        onClick = {
                            onSelectCandidate(cand)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

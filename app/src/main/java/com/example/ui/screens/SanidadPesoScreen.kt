package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Animal
import com.example.model.AnimalCategory
import com.example.model.EngordeClassification
import com.example.model.VaccinationRecord
import com.example.model.WeightRecord
import com.example.model.buildEngordeAnimalReport
import com.example.model.filterPesajeAnimals
import com.example.model.formatAnimalLabel
import com.example.ui.components.AnimalPickerField
import com.example.ui.components.DateFieldWithPicker
import com.example.ui.components.EmptyStateCard
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.draw.clip
import com.example.ui.components.RecordDisplayModeToggle
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatDisplayDate
import com.example.ui.components.todayIsoDate
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusHealthyBg
import com.example.ui.theme.StatusInseminated
import com.example.ui.theme.StatusInseminatedBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.viewmodel.RecordDisplayMode
import com.example.viewmodel.UiState

@Composable
fun SanidadPesoScreen(
    initialSubTab: Int = 0,
    animals: List<Animal>,
    vaccinationsState: UiState<List<VaccinationRecord>>,
    weightsState: UiState<List<WeightRecord>>,
    displayMode: RecordDisplayMode,
    isSaving: Boolean,
    onDisplayModeChange: (RecordDisplayMode) -> Unit,
    onOpenAddVaccination: () -> Unit,
    onOpenAddWeight: () -> Unit,
    onOpenAddEngordeAnimal: () -> Unit,
    onAddEngordeCheckup: (Animal, Int, WeightRecord?, VaccinationRecord?, () -> Unit) -> Unit,
    onUpdateEngordeClassification: (Animal, EngordeClassification) -> Unit,
    onDeleteVaccination: (String) -> Unit,
    onDeleteWeight: (String) -> Unit
) {
    var selectedSubTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    var selectedPesajeAnimalId by remember { mutableStateOf<String?>(null) }
    var selectedCategory by remember { mutableStateOf<AnimalCategory?>(null) }
    var selectedClassification by remember { mutableStateOf<EngordeClassification?>(null) }
    var pesajeSearchQuery by remember { mutableStateOf("") }

    val vaccinationsList = (vaccinationsState as? UiState.Success)?.data.orEmpty()
    val weightsList = (weightsState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (selectedSubTab == 0) {
                        onOpenAddVaccination()
                    } else if (animals.isNotEmpty()) {
                        onOpenAddWeight()
                    } else {
                        onOpenAddEngordeAnimal()
                    }
                },
                modifier = Modifier.testTag(if (selectedSubTab == 0) "fab_add_vaccination" else "fab_add_weight"),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = if (selectedSubTab == 0) "Registrar vacuna" else "Registrar pesaje"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedSubTab == 0,
                    onClick = { selectedSubTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = { Icon(Icons.Default.Vaccines, contentDescription = null, modifier = Modifier.size(18.dp)) }
                ) {
                    Text(
                        text = "Vacunación",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SegmentedButton(
                    selected = selectedSubTab == 1,
                    onClick = { selectedSubTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = { Icon(Icons.Default.MonitorWeight, contentDescription = null, modifier = Modifier.size(18.dp)) }
                ) {
                    Text(
                        text = "Pesaje",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (selectedSubTab == 0) {
                VaccinationsContent(
                    vaccinationsState = vaccinationsState,
                    displayMode = displayMode,
                    onDisplayModeChange = onDisplayModeChange,
                    onAdd = onOpenAddVaccination,
                    onDelete = onDeleteVaccination
                )
            } else {
                WeightControlContent(
                    animals = animals,
                    weightsState = weightsState,
                    vaccinations = vaccinationsList,
                    displayMode = displayMode,
                    selectedCategory = selectedCategory,
                    selectedClassification = selectedClassification,
                    searchQuery = pesajeSearchQuery,
                    onDisplayModeChange = onDisplayModeChange,
                    onCategoryChange = { cat ->
                        selectedCategory = cat
                        if (cat != AnimalCategory.ENGORDE) {
                            selectedClassification = null
                        }
                    },
                    onClassificationChange = { selectedClassification = it },
                    onSearchQueryChange = { pesajeSearchQuery = it },
                    onSelectAnimal = { animal -> selectedPesajeAnimalId = animal.id },
                    onAddAnimal = onOpenAddEngordeAnimal
                )
            }
        }
    }

    selectedPesajeAnimalId?.let { animalId ->
        val targetAnimal = animals.firstOrNull { it.id == animalId }
        if (targetAnimal == null) {
            selectedPesajeAnimalId = null
        } else {
            val report = remember(targetAnimal, weightsList, vaccinationsList) {
                buildEngordeAnimalReport(
                    animal = targetAnimal,
                    allWeights = weightsList,
                    allVaccinations = vaccinationsList
                )
            }
            EngordeDetailReportSheet(
                report = report,
                allAnimals = animals,
                isSaving = isSaving,
                onSelectAnimal = { selectedId -> selectedPesajeAnimalId = selectedId },
                onDismiss = { selectedPesajeAnimalId = null },
                onUpdateClassification = { newClass ->
                    onUpdateEngordeClassification(targetAnimal, newClass)
                },
                onSaveCheckup = onAddEngordeCheckup,
                onDeleteWeight = onDeleteWeight,
                onDeleteVaccination = onDeleteVaccination
            )
        }
    }
}

@Composable
private fun VaccinationsContent(
    vaccinationsState: UiState<List<VaccinationRecord>>,
    displayMode: RecordDisplayMode,
    onDisplayModeChange: (RecordDisplayMode) -> Unit,
    onAdd: () -> Unit,
    onDelete: (String) -> Unit
) {
    when (vaccinationsState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
            Text(vaccinationsState.message, modifier = Modifier.padding(16.dp))
        }
        is UiState.Success -> {
            val list = vaccinationsState.data
            if (list.isEmpty()) {
                EmptyStateCard(
                    title = "Sin registros de vacunación",
                    subtitle = "Lleva el historial de Aftosa, Brucelosis, Rabia y refuerzos programados.",
                    actionLabel = "Registrar vacunación",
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
                            text = "${list.size} vacunación(es)",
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
                            items(list, key = { it.id }) { item ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    shape = MaterialTheme.shapes.large
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.vacuna,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = formatAnimalLabel(item.animalArete, item.animalNombre),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            IconButton(onClick = { onDelete(item.id) }) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Eliminar registro",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            StatusBadge(
                                                label = "Dosis: ${item.dosis}",
                                                textColor = StatusHealthy,
                                                backgroundColor = StatusHealthyBg
                                            )
                                            StatusBadge(
                                                label = formatDisplayDate(item.fechaAplicacion),
                                                textColor = StatusInseminated,
                                                backgroundColor = StatusInseminatedBg
                                            )
                                        }
                                        if (item.proximaDosis.isNotBlank()) {
                                            StatusBadge(
                                                label = "Próxima dosis: ${formatDisplayDate(item.proximaDosis)}",
                                                textColor = StatusWarning,
                                                backgroundColor = StatusWarningBg
                                            )
                                        }
                                        val details = buildList {
                                            if (item.loteVacuna.isNotBlank()) add("Lote: ${item.loteVacuna}")
                                            if (item.veterinario.isNotBlank()) add("Vet: ${item.veterinario}")
                                        }.joinToString(" • ")
                                        if (details.isNotBlank()) {
                                            Text(
                                                text = details,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (item.observaciones.isNotBlank()) {
                                            Text(
                                                text = item.observaciones,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 88.dp)
                        ) {
                            items(list.size, key = { idx -> list[idx].id }) { idx ->
                                val item = list[idx]
                                val isFirst = idx == 0
                                val isLast = idx == list.lastIndex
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
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 58.dp)
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "${item.vacuna} (${item.dosis})",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val meta = buildList {
                                                add(formatAnimalLabel(item.animalArete, item.animalNombre))
                                                add(formatDisplayDate(item.fechaAplicacion))
                                                if (item.proximaDosis.isNotBlank()) {
                                                    add("Próx. ${formatDisplayDate(item.proximaDosis)}")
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
                                        IconButton(onClick = { onDelete(item.id) }) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Eliminar registro",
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
}

@Composable
private fun WeightControlContent(
    animals: List<Animal>,
    weightsState: UiState<List<WeightRecord>>,
    vaccinations: List<VaccinationRecord>,
    displayMode: RecordDisplayMode,
    selectedCategory: AnimalCategory?,
    selectedClassification: EngordeClassification?,
    searchQuery: String,
    onDisplayModeChange: (RecordDisplayMode) -> Unit,
    onCategoryChange: (AnimalCategory?) -> Unit,
    onClassificationChange: (EngordeClassification?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectAnimal: (Animal) -> Unit,
    onAddAnimal: () -> Unit
) {
    when (weightsState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
            Text(weightsState.message, modifier = Modifier.padding(16.dp))
        }
        is UiState.Success -> {
            val allWeights = weightsState.data
            if (animals.isEmpty()) {
                EmptyStateCard(
                    title = "Sin animales en el inventario",
                    subtitle = "Registra un animal para controlar sus pesajes, ganancia de peso y vacunas.",
                    actionLabel = "Registrar animal",
                    onAction = onAddAnimal
                )
            } else {
                val categoryCounts = remember(animals) {
                    AnimalCategory.entries.associateWith { cat ->
                        animals.count { AnimalCategory.fromRaw(it.categoria) == cat }
                    }
                }
                val engordeAnimals = remember(animals) {
                    animals.filter { AnimalCategory.fromRaw(it.categoria) == AnimalCategory.ENGORDE }
                }
                val negocioCount = remember(engordeAnimals) {
                    engordeAnimals.count {
                        EngordeClassification.fromRaw(it.clasificacionEngorde) == EngordeClassification.NEGOCIO
                    }
                }
                val propiosCount = remember(engordeAnimals) {
                    engordeAnimals.count {
                        EngordeClassification.fromRaw(it.clasificacionEngorde) == EngordeClassification.PROPIOS
                    }
                }
                val filteredAnimals = remember(animals, selectedCategory, selectedClassification, searchQuery) {
                    filterPesajeAnimals(
                        animals = animals,
                        category = selectedCategory,
                        classification = selectedClassification,
                        query = searchQuery
                    )
                }

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Limpiar búsqueda")
                                }
                            }
                        },
                        placeholder = {
                            Text(
                                text = "Buscar en pesaje (nombre, arete o categoría)",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pesaje_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { onCategoryChange(null) },
                            label = { Text("Todos (${animals.size})") },
                            modifier = Modifier.testTag("pesaje_cat_all")
                        )
                        AnimalCategory.entries.forEach { cat ->
                            val count = categoryCounts[cat] ?: 0
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { onCategoryChange(cat) },
                                label = { Text("${cat.label} ($count)") },
                                modifier = Modifier.testTag("pesaje_cat_${cat.name.lowercase()}")
                            )
                        }
                    }

                    if (selectedCategory == AnimalCategory.ENGORDE) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedClassification == null,
                                onClick = { onClassificationChange(null) },
                                label = { Text("Todos (${engordeAnimals.size})") },
                                modifier = Modifier.testTag("pesaje_filter_todos")
                            )
                            FilterChip(
                                selected = selectedClassification == EngordeClassification.PROPIOS,
                                onClick = { onClassificationChange(EngordeClassification.PROPIOS) },
                                label = { Text("Propios ($propiosCount)") },
                                modifier = Modifier.testTag("pesaje_filter_propios")
                            )
                            FilterChip(
                                selected = selectedClassification == EngordeClassification.NEGOCIO,
                                onClick = { onClassificationChange(EngordeClassification.NEGOCIO) },
                                label = { Text("Negocio ($negocioCount)") },
                                modifier = Modifier.testTag("pesaje_filter_negocio")
                            )
                        }
                    }

                    if (filteredAnimals.isEmpty()) {
                        EmptyStateCard(
                            title = "Sin coincidencias en Pesaje",
                            subtitle = "No hay animales que coincidan con el filtro o búsqueda actual.",
                            actionLabel = "Limpiar filtros",
                            onAction = {
                                onCategoryChange(null)
                                onClassificationChange(null)
                                onSearchQueryChange("")
                            }
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val countLabel = if (selectedCategory == null) {
                                "${filteredAnimals.size} animal(es)"
                            } else {
                                "${filteredAnimals.size} en ${selectedCategory.label}"
                            }
                            Text(
                                text = countLabel,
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
                                items(filteredAnimals, key = { it.id }) { animal ->
                                    val report = remember(animal, allWeights, vaccinations) {
                                        buildEngordeAnimalReport(
                                            animal = animal,
                                            allWeights = allWeights,
                                            allVaccinations = vaccinations
                                        )
                                    }
                                    EngordeAnimalCard(
                                        report = report,
                                        onClick = { onSelectAnimal(animal) }
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 88.dp)
                            ) {
                                items(filteredAnimals.size, key = { idx -> filteredAnimals[idx].id }) { idx ->
                                    val animal = filteredAnimals[idx]
                                    val report = remember(animal, allWeights, vaccinations) {
                                        buildEngordeAnimalReport(
                                            animal = animal,
                                            allWeights = allWeights,
                                            allVaccinations = vaccinations
                                        )
                                    }
                                    val isFirst = idx == 0
                                    val isLast = idx == filteredAnimals.lastIndex
                                    val shape = when {
                                        isFirst && isLast -> RoundedCornerShape(16.dp)
                                        isFirst -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                                        isLast -> RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
                                        else -> RoundedCornerShape(0.dp)
                                    }
                                    EngordeAnimalListRow(
                                        report = report,
                                        shape = shape,
                                        onClick = { onSelectAnimal(animal) }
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaccinationFormSheet(
    animals: List<Animal>,
    preselectedAnimal: Animal?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (VaccinationRecord) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedAnimal by remember { mutableStateOf(preselectedAnimal ?: animals.firstOrNull()) }
    var vacuna by remember { mutableStateOf("") }
    var dosis by remember { mutableStateOf("5 ml SC") }
    var loteVacuna by remember { mutableStateOf("") }
    var fechaAplicacion by remember { mutableStateOf(todayIsoDate()) }
    var proximaDosis by remember { mutableStateOf("") }
    var veterinario by remember { mutableStateOf("") }
    var observaciones by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val commonVaccines = listOf("Fiebre Aftosa", "Brucelosis", "Rabia Bovina", "Triple Viral", "Carbón Bacteridiano", "Ivermectina")

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Registrar vacunación", style = MaterialTheme.typography.headlineSmall)

            AnimalPickerField(
                animals = animals,
                selectedAnimal = selectedAnimal,
                onSelect = { selectedAnimal = it }
            )

            Text("Vacunas frecuentes", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                commonVaccines.forEach { preset ->
                    FilterChip(
                        selected = vacuna == preset,
                        onClick = { vacuna = preset },
                        label = { Text(preset) }
                    )
                }
            }

            OutlinedTextField(
                value = vacuna,
                onValueChange = { if (it.length <= 80) vacuna = it },
                label = { Text("Vacuna o biológico *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("vaccine_name_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dosis,
                    onValueChange = { if (it.length <= 40) dosis = it },
                    label = { Text("Dosis *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = loteVacuna,
                    onValueChange = { if (it.length <= 40) loteVacuna = it },
                    label = { Text("Lote") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            DateFieldWithPicker(
                label = "Fecha de aplicación *",
                value = fechaAplicacion,
                onValueChange = { fechaAplicacion = it }
            )

            DateFieldWithPicker(
                label = "Próxima dosis / Refuerzo (opcional)",
                value = proximaDosis,
                onValueChange = { proximaDosis = it }
            )

            OutlinedTextField(
                value = veterinario,
                onValueChange = { if (it.length <= 60) veterinario = it },
                label = { Text("Veterinario / Responsable") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = observaciones,
                onValueChange = { if (it.length <= 300) observaciones = it },
                label = { Text("Observaciones") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Button(
                onClick = {
                    val animal = selectedAnimal
                    when {
                        animal == null -> errorMsg = "Selecciona un animal del inventario."
                        vacuna.isBlank() -> errorMsg = "Ingresa el nombre de la vacuna."
                        dosis.isBlank() -> errorMsg = "Ingresa la dosis aplicada."
                        fechaAplicacion.isBlank() -> errorMsg = "Indica la fecha de aplicación."
                        else -> {
                            errorMsg = null
                            onSave(
                                VaccinationRecord(
                                    animalId = animal.id,
                                    animalArete = animal.arete,
                                    animalNombre = animal.nombre,
                                    vacuna = vacuna.trim(),
                                    dosis = dosis.trim(),
                                    loteVacuna = loteVacuna.trim(),
                                    fechaAplicacion = fechaAplicacion.trim(),
                                    proximaDosis = proximaDosis.trim(),
                                    veterinario = veterinario.trim(),
                                    observaciones = observaciones.trim()
                                )
                            )
                        }
                    }
                },
                enabled = !isSaving && animals.isNotEmpty(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("save_vaccination_button")
            ) {
                if (isSaving) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                else Text("Guardar vacunación", textAlign = TextAlign.Center)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeightFormSheet(
    animals: List<Animal>,
    preselectedAnimal: Animal?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (WeightRecord) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedAnimal by remember { mutableStateOf(preselectedAnimal ?: animals.firstOrNull()) }
    var pesoText by remember {
        mutableStateOf(
            selectedAnimal?.pesoActualKg?.takeIf { it > 0.0 }?.toString() ?: ""
        )
    }
    var fechaPesaje by remember { mutableStateOf(todayIsoDate()) }
    var notas by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Registrar control de peso", style = MaterialTheme.typography.headlineSmall)

            AnimalPickerField(
                animals = animals,
                selectedAnimal = selectedAnimal,
                onSelect = { selectedAnimal = it }
            )

            OutlinedTextField(
                value = pesoText,
                onValueChange = { pesoText = it },
                label = { Text("Peso medido (kg) *") },
                placeholder = { Text("Ej. 465.5") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("weight_value_input")
            )

            DateFieldWithPicker(
                label = "Fecha de pesaje *",
                value = fechaPesaje,
                onValueChange = { fechaPesaje = it }
            )

            OutlinedTextField(
                value = notas,
                onValueChange = { if (it.length <= 300) notas = it },
                label = { Text("Notas") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Button(
                onClick = {
                    val animal = selectedAnimal
                    val peso = pesoText.replace(",", ".").toDoubleOrNull()
                    when {
                        animal == null -> errorMsg = "Selecciona un animal."
                        peso == null || peso < 1.0 || peso > 2500.0 ->
                            errorMsg = "Ingresa un peso válido entre 1 y 2500 kg."
                        fechaPesaje.isBlank() -> errorMsg = "Ingresa la fecha de pesaje."
                        else -> {
                            errorMsg = null
                            onSave(
                                WeightRecord(
                                    animalId = animal.id,
                                    animalArete = animal.arete,
                                    animalNombre = animal.nombre,
                                    pesoKg = peso,
                                    fechaPesaje = fechaPesaje.trim(),
                                    notas = notas.trim()
                                )
                            )
                        }
                    }
                },
                enabled = !isSaving && animals.isNotEmpty(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("save_weight_button")
            ) {
                if (isSaving) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                else Text("Guardar pesaje", textAlign = TextAlign.Center)
            }
        }
    }
}

package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.model.SprayBathRecord
import com.example.model.VaccinationRecord
import com.example.model.WeightRecord
import com.example.model.buildEngordeAnimalReport
import com.example.model.filterPesajeAnimals
import com.example.model.formatAnimalLabel
import com.example.ui.components.AnimalSelectionField
import com.example.ui.components.CompactFilterPill
import com.example.ui.components.CompactSearchField
import com.example.ui.components.CompactSubTabBar
import com.example.ui.components.DateFieldWithPicker
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GuardedFormSheet
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.draw.clip
import com.example.ui.components.RecordDisplayModeToggle
import com.example.ui.components.StatusBadge
import com.example.ui.components.SubTabOption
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
    sprayBathsState: UiState<List<SprayBathRecord>>,
    displayMode: RecordDisplayMode,
    isSaving: Boolean,
    onDisplayModeChange: (RecordDisplayMode) -> Unit,
    onOpenAddVaccination: () -> Unit,
    onOpenAddWeight: () -> Unit,
    onOpenAddSprayBath: () -> Unit,
    onOpenAddEngordeAnimal: () -> Unit,
    onAddEngordeCheckup: (Animal, Int, WeightRecord?, VaccinationRecord?, () -> Unit) -> Unit,
    onUpdateEngordeClassification: (Animal, EngordeClassification) -> Unit,
    onEditVaccination: (VaccinationRecord) -> Unit,
    onEditWeight: (WeightRecord) -> Unit,
    onEditSprayBath: (SprayBathRecord) -> Unit,
    onDeleteVaccination: (String) -> Unit,
    onDeleteWeight: (String) -> Unit,
    onDeleteSprayBath: (String) -> Unit
) {
    var selectedPesajeAnimalId by rememberSaveable { mutableStateOf<String?>(null) }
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
                    when (initialSubTab) {
                        0 -> onOpenAddVaccination()
                        1 -> if (animals.isNotEmpty()) onOpenAddWeight() else onOpenAddEngordeAnimal()
                        else -> onOpenAddSprayBath()
                    }
                },
                modifier = Modifier.testTag(
                    when (initialSubTab) {
                        0 -> "fab_add_vaccination"
                        1 -> "fab_add_weight"
                        else -> "fab_add_spray_bath"
                    }
                ),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = when (initialSubTab) {
                        0 -> "Registrar vacuna"
                        1 -> "Registrar pesaje"
                        else -> "Registrar baño de aspersión"
                    }
                )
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
                0 -> VaccinationsContent(
                    vaccinationsState = vaccinationsState,
                    displayMode = displayMode,
                    onDisplayModeChange = onDisplayModeChange,
                    onAdd = onOpenAddVaccination,
                    onEdit = onEditVaccination,
                    onDelete = onDeleteVaccination
                )
                1 -> WeightControlContent(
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
                else -> SprayBathsContent(
                    sprayBathsState = sprayBathsState,
                    displayMode = displayMode,
                    onDisplayModeChange = onDisplayModeChange,
                    onAdd = onOpenAddSprayBath,
                    onEdit = onEditSprayBath,
                    onDelete = onDeleteSprayBath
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
                onEditWeight = onEditWeight,
                onEditVaccination = onEditVaccination,
                onDeleteWeight = onDeleteWeight,
                onDeleteVaccination = onDeleteVaccination
            )
        }
    }
}

private data class VaccinationDateGroup(
    val dateKey: String,
    val records: List<VaccinationRecord>,
    val vaccineSummaries: List<String>,
    val previewText: String,
    val sharedNextDose: String?,
    val sharedMeta: String?,
    val sharedObservation: String?
)

private fun groupVaccinationsByDate(records: List<VaccinationRecord>): List<VaccinationDateGroup> {
    return records
        .groupBy { it.fechaAplicacion.trim().ifBlank { "Sin fecha" } }
        .entries
        .sortedByDescending { it.key }
        .map { (dateKey, dayRecords) ->
            val sortedRecords = dayRecords.sortedWith(
                compareBy<VaccinationRecord> { it.animalArete.lowercase() }
                    .thenBy { it.animalNombre.lowercase() }
            )
            val vaccineSummaries = sortedRecords
                .map { rec ->
                    val name = rec.vacuna.trim().ifBlank { "Sin vacuna" }
                    val dose = rec.dosis.trim()
                    if (dose.isNotBlank()) "$name • $dose" else name
                }
                .distinct()
            val labels = sortedRecords.map { formatAnimalLabel(it.animalArete, it.animalNombre) }.distinct()
            val previewText = when {
                labels.isEmpty() -> "Sin animales"
                labels.size <= 3 -> labels.joinToString(", ")
                else -> "${labels.take(3).joinToString(", ")} y ${labels.size - 3} más"
            }
            val nextDoses = sortedRecords.map { it.proximaDosis.trim() }.filter { it.isNotBlank() }.distinct()
            val sharedNextDose = if (nextDoses.size == 1) nextDoses.first() else null
            val metas = sortedRecords.map { rec ->
                buildList {
                    if (rec.loteVacuna.isNotBlank()) add("Lote: ${rec.loteVacuna.trim()}")
                    if (rec.veterinario.isNotBlank()) add("Vet: ${rec.veterinario.trim()}")
                }.joinToString(" • ")
            }.filter { it.isNotBlank() }.distinct()
            val sharedMeta = if (metas.size == 1) metas.first() else null
            val obsList = sortedRecords.map { it.observaciones.trim() }.filter { it.isNotBlank() }.distinct()
            val sharedObs = if (obsList.size == 1) obsList.first() else null
            VaccinationDateGroup(
                dateKey = dateKey,
                records = sortedRecords,
                vaccineSummaries = vaccineSummaries,
                previewText = previewText,
                sharedNextDose = sharedNextDose,
                sharedMeta = sharedMeta,
                sharedObservation = sharedObs
            )
        }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VaccinationsContent(
    vaccinationsState: UiState<List<VaccinationRecord>>,
    displayMode: RecordDisplayMode,
    onDisplayModeChange: (RecordDisplayMode) -> Unit,
    onAdd: () -> Unit,
    onEdit: (VaccinationRecord) -> Unit,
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
                val groups = remember(list) { groupVaccinationsByDate(list) }
                val expandedDates = remember { mutableStateMapOf<String, Boolean>() }

                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val dateLabel = if (groups.size == 1) "1 fecha" else "${groups.size} fechas"
                        val animalCountLabel = if (list.size == 1) "1 animal" else "${list.size} animales"
                        Text(
                            text = "$dateLabel • $animalCountLabel",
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
                            items(groups, key = { it.dateKey }) { group ->
                                val isExpanded = expandedDates[group.dateKey] == true
                                val displayDate = if (group.dateKey == "Sin fecha") {
                                    "Sin fecha"
                                } else {
                                    formatDisplayDate(group.dateKey)
                                }
                                val uniqueCount = group.records.map { it.animalId.ifBlank { it.id } }.distinct().size
                                val countText = if (uniqueCount == 1) "1 animal" else "$uniqueCount animales"
                                val hasMixedVaccines = group.vaccineSummaries.size > 1

                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    shape = MaterialTheme.shapes.large,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("vaccination_group_${group.dateKey}")
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    expandedDates[group.dateKey] = !isExpanded
                                                }
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Vaccines,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Text(
                                                            text = displayDate,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    Text(
                                                        text = if (isExpanded) {
                                                            "Mostrando $countText seleccionados"
                                                        } else {
                                                            group.previewText
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = if (isExpanded) 1 else 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    StatusBadge(
                                                        label = countText,
                                                        textColor = StatusInseminated,
                                                        backgroundColor = StatusInseminatedBg
                                                    )
                                                    Icon(
                                                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                        contentDescription = if (isExpanded) "Ocultar animales" else "Ver animales del grupo",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }

                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                group.vaccineSummaries.forEach { summary ->
                                                    StatusBadge(
                                                        label = summary,
                                                        textColor = StatusHealthy,
                                                        backgroundColor = StatusHealthyBg
                                                    )
                                                }
                                                if (!group.sharedNextDose.isNullOrBlank()) {
                                                    StatusBadge(
                                                        label = "Próx.: ${formatDisplayDate(group.sharedNextDose)}",
                                                        textColor = StatusWarning,
                                                        backgroundColor = StatusWarningBg
                                                    )
                                                }
                                            }

                                            if (!group.sharedMeta.isNullOrBlank()) {
                                                Text(
                                                    text = group.sharedMeta,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (!group.sharedObservation.isNullOrBlank()) {
                                                Text(
                                                    text = group.sharedObservation,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        AnimatedVisibility(visible = isExpanded) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                group.records.forEachIndexed { idx, item ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 52.dp)
                                                            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.weight(1f),
                                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                                        ) {
                                                            Text(
                                                                text = formatAnimalLabel(item.animalArete, item.animalNombre),
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = MaterialTheme.colorScheme.onSurface
                                                            )
                                                            val detailParts = buildList {
                                                                if (hasMixedVaccines) {
                                                                    val vName = item.vacuna.trim()
                                                                    val dose = item.dosis.trim()
                                                                    add(if (dose.isNotBlank()) "$vName • $dose" else vName)
                                                                }
                                                                if (group.sharedNextDose == null && item.proximaDosis.isNotBlank()) {
                                                                    add("Próx.: ${formatDisplayDate(item.proximaDosis)}")
                                                                }
                                                                if (group.sharedMeta == null) {
                                                                    if (item.loteVacuna.isNotBlank()) add("Lote: ${item.loteVacuna.trim()}")
                                                                    if (item.veterinario.isNotBlank()) add("Vet: ${item.veterinario.trim()}")
                                                                }
                                                                if (group.sharedObservation == null && item.observaciones.isNotBlank()) {
                                                                    add(item.observaciones.trim())
                                                                }
                                                            }
                                                            if (detailParts.isNotEmpty()) {
                                                                Text(
                                                                    text = detailParts.joinToString(" • "),
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                        }
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            IconButton(
                                                                onClick = { onEdit(item) },
                                                                modifier = Modifier.testTag("edit_vaccination_${item.id}")
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.Edit,
                                                                    contentDescription = "Editar vacunación de ${formatAnimalLabel(item.animalArete, item.animalNombre)}",
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(20.dp)
                                                                )
                                                            }
                                                            IconButton(
                                                                onClick = { onDelete(item.id) },
                                                                modifier = Modifier.testTag("delete_vaccination_${item.id}")
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.Delete,
                                                                    contentDescription = "Eliminar vacunación de ${formatAnimalLabel(item.animalArete, item.animalNombre)}",
                                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    modifier = Modifier.size(20.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    if (idx < group.records.lastIndex) {
                                                        HorizontalDivider(
                                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                                            modifier = Modifier.padding(horizontal = 16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 88.dp)
                        ) {
                            items(groups.size, key = { idx -> groups[idx].dateKey }) { idx ->
                                val group = groups[idx]
                                val isExpanded = expandedDates[group.dateKey] == true
                                val isFirst = idx == 0
                                val isLast = idx == groups.lastIndex
                                val shape = when {
                                    isFirst && isLast -> RoundedCornerShape(16.dp)
                                    isFirst -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                                    isLast -> RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
                                    else -> RoundedCornerShape(0.dp)
                                }
                                val displayDate = if (group.dateKey == "Sin fecha") {
                                    "Sin fecha"
                                } else {
                                    formatDisplayDate(group.dateKey)
                                }
                                val uniqueCount = group.records.map { it.animalId.ifBlank { it.id } }.distinct().size
                                val countText = if (uniqueCount == 1) "1 animal" else "$uniqueCount animales"
                                val summaryText = buildList {
                                    addAll(group.vaccineSummaries)
                                    if (!group.sharedNextDose.isNullOrBlank()) {
                                        add("Próx. ${formatDisplayDate(group.sharedNextDose)}")
                                    }
                                }.joinToString(" • ")

                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    shape = shape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(shape)
                                        .testTag("vaccination_group_${group.dateKey}")
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 60.dp)
                                                .clickable {
                                                    expandedDates[group.dateKey] = !isExpanded
                                                }
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "$displayDate • $countText",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = summaryText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = if (isExpanded) "Ocultar animales" else "Ver animales del grupo",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }

                                        AnimatedVisibility(visible = isExpanded) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                HorizontalDivider(
                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                                )
                                                group.records.forEachIndexed { recIdx, item ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 48.dp)
                                                            .padding(start = 24.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = formatAnimalLabel(item.animalArete, item.animalNombre),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                fontWeight = FontWeight.Medium,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            val rowDetail = buildList {
                                                                if (group.vaccineSummaries.size > 1) {
                                                                    add("${item.vacuna} (${item.dosis})")
                                                                }
                                                                if (group.sharedNextDose == null && item.proximaDosis.isNotBlank()) {
                                                                    add("Próx. ${formatDisplayDate(item.proximaDosis)}")
                                                                }
                                                            }.joinToString(" • ")
                                                            if (rowDetail.isNotEmpty()) {
                                                                Text(
                                                                    text = rowDetail,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                        }
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            IconButton(
                                                                onClick = { onEdit(item) },
                                                                modifier = Modifier.testTag("edit_vaccination_${item.id}")
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.Edit,
                                                                    contentDescription = "Editar vacunación de ${formatAnimalLabel(item.animalArete, item.animalNombre)}",
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                            IconButton(
                                                                onClick = { onDelete(item.id) },
                                                                modifier = Modifier.testTag("delete_vaccination_${item.id}")
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.Delete,
                                                                    contentDescription = "Eliminar vacunación de ${formatAnimalLabel(item.animalArete, item.animalNombre)}",
                                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    if (recIdx < group.records.lastIndex) {
                                                        HorizontalDivider(
                                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                                            modifier = Modifier.padding(start = 24.dp, end = 14.dp)
                                                        )
                                                    }
                                                }
                                            }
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
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompactSearchField(
                            query = searchQuery,
                            onQueryChange = onSearchQueryChange,
                            placeholder = "Buscar en pesaje (nombre o arete)",
                            modifier = Modifier.weight(1f),
                            inputTestTag = "pesaje_search_input"
                        )
                        RecordDisplayModeToggle(
                            mode = displayMode,
                            onModeChange = onDisplayModeChange
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CompactFilterPill(
                            selected = selectedCategory == null,
                            onClick = { onCategoryChange(null) },
                            label = "Todos (${animals.size})",
                            modifier = Modifier.testTag("pesaje_cat_all")
                        )
                        AnimalCategory.entries.forEach { cat ->
                            val count = categoryCounts[cat] ?: 0
                            CompactFilterPill(
                                selected = selectedCategory == cat,
                                onClick = { onCategoryChange(cat) },
                                label = "${cat.label} ($count)",
                                modifier = Modifier.testTag("pesaje_cat_${cat.name.lowercase()}")
                            )
                        }
                    }

                    if (selectedCategory == AnimalCategory.ENGORDE) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CompactFilterPill(
                                selected = selectedClassification == null,
                                onClick = { onClassificationChange(null) },
                                label = "Todos (${engordeAnimals.size})",
                                modifier = Modifier.testTag("pesaje_filter_todos")
                            )
                            CompactFilterPill(
                                selected = selectedClassification == EngordeClassification.PROPIOS,
                                onClick = { onClassificationChange(EngordeClassification.PROPIOS) },
                                label = "Propios ($propiosCount)",
                                modifier = Modifier.testTag("pesaje_filter_propios")
                            )
                            CompactFilterPill(
                                selected = selectedClassification == EngordeClassification.NEGOCIO,
                                onClick = { onClassificationChange(EngordeClassification.NEGOCIO) },
                                label = "Negocio ($negocioCount)",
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
                        if (searchQuery.isNotBlank()) {
                            Text(
                                text = "${filteredAnimals.size} coincidencia(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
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

@Composable
fun VaccinationFormSheet(
    animals: List<Animal>,
    preselectedAnimals: List<Animal> = emptyList(),
    initialRecord: VaccinationRecord? = null,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSaveBatch: (List<VaccinationRecord>) -> Unit
) {
    val isEditing = initialRecord != null
    val initialSelection = remember(initialRecord, preselectedAnimals, animals) {
        when {
            initialRecord != null -> {
                val match = animals.firstOrNull { it.id == initialRecord.animalId }
                listOf(
                    match ?: Animal(
                        id = initialRecord.animalId,
                        arete = initialRecord.animalArete,
                        nombre = initialRecord.animalNombre
                    )
                )
            }
            preselectedAnimals.isNotEmpty() -> {
                val preIds = preselectedAnimals.map { it.id }.toSet()
                animals.filter { it.id in preIds }.ifEmpty { preselectedAnimals }
            }
            else -> animals.firstOrNull()?.let { listOf(it) } ?: emptyList()
        }
    }
    val initialIds = remember(initialSelection) { initialSelection.map { it.id }.toSet() }
    val initialDate = remember(initialRecord) { initialRecord?.fechaAplicacion?.ifBlank { todayIsoDate() } ?: todayIsoDate() }
    val initialVacuna = remember(initialRecord) { initialRecord?.vacuna.orEmpty() }
    val initialDosis = remember(initialRecord) { initialRecord?.dosis?.ifBlank { "5 ml SC" } ?: "5 ml SC" }
    val initialLote = remember(initialRecord) { initialRecord?.loteVacuna.orEmpty() }
    val initialProxima = remember(initialRecord) { initialRecord?.proximaDosis.orEmpty() }
    val initialVet = remember(initialRecord) { initialRecord?.veterinario.orEmpty() }
    val initialObs = remember(initialRecord) { initialRecord?.observaciones.orEmpty() }

    var selectedAnimals by remember(initialSelection) { mutableStateOf(initialSelection) }
    var vacuna by remember(initialRecord) { mutableStateOf(initialVacuna) }
    var dosis by remember(initialRecord) { mutableStateOf(initialDosis) }
    var loteVacuna by remember(initialRecord) { mutableStateOf(initialLote) }
    var fechaAplicacion by remember(initialRecord) { mutableStateOf(initialDate) }
    var proximaDosis by remember(initialRecord) { mutableStateOf(initialProxima) }
    var veterinario by remember(initialRecord) { mutableStateOf(initialVet) }
    var observaciones by remember(initialRecord) { mutableStateOf(initialObs) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val hasUnsavedChanges = vacuna != initialVacuna ||
        dosis != initialDosis ||
        loteVacuna != initialLote ||
        fechaAplicacion != initialDate ||
        proximaDosis != initialProxima ||
        veterinario != initialVet ||
        observaciones != initialObs ||
        (!isEditing && selectedAnimals.map { it.id }.toSet() != initialIds)

    val commonVaccines = listOf("Fiebre Aftosa", "Brucelosis", "Rabia Bovina", "Triple Viral", "Carbón Bacteridiano", "Ivermectina")

    GuardedFormSheet(
        title = if (isEditing) "Editar vacunación" else "Registrar vacunación",
        subtitle = initialRecord?.let { formatAnimalLabel(it.animalArete, it.animalNombre) },
        hasUnsavedChanges = hasUnsavedChanges,
        isSaving = isSaving,
        onDismiss = onDismiss,
        primaryActionLabel = when {
            isEditing -> "Actualizar"
            selectedAnimals.size > 1 -> "Guardar (${selectedAnimals.size})"
            else -> "Guardar"
        },
        primaryActionEnabled = !isSaving && (isEditing || animals.isNotEmpty()),
        primaryActionTestTag = "save_vaccination_button",
        errorMessage = errorMsg,
        onPrimaryAction = {
            when {
                !isEditing && selectedAnimals.isEmpty() -> errorMsg = "Selecciona al menos un animal del inventario."
                vacuna.isBlank() -> errorMsg = "Ingresa el nombre de la vacuna."
                dosis.isBlank() -> errorMsg = "Ingresa la dosis aplicada."
                fechaAplicacion.isBlank() -> errorMsg = "Indica la fecha de aplicación."
                isEditing && initialRecord != null -> {
                    errorMsg = null
                    onSaveBatch(
                        listOf(
                            initialRecord.copy(
                                vacuna = vacuna.trim(),
                                dosis = dosis.trim(),
                                loteVacuna = loteVacuna.trim(),
                                fechaAplicacion = fechaAplicacion.trim(),
                                proximaDosis = proximaDosis.trim(),
                                veterinario = veterinario.trim(),
                                observaciones = observaciones.trim()
                            )
                        )
                    )
                }
                else -> {
                    errorMsg = null
                    onSaveBatch(
                        selectedAnimals.map { animal ->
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
                        }
                    )
                }
            }
        }
    ) {

            if (isEditing && initialRecord != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Animal: ${formatAnimalLabel(initialRecord.animalArete, initialRecord.animalNombre)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            } else {
                AnimalSelectionField(
                    animals = animals,
                    selectedAnimals = selectedAnimals,
                    onSelectionChange = { selectedAnimals = it },
                    singleLabel = "Seleccionar animal",
                    groupLabel = "Animales a vacunar"
                )
            }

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
    }
}

@Composable
fun WeightFormSheet(
    animals: List<Animal>,
    preselectedAnimals: List<Animal> = emptyList(),
    initialRecord: WeightRecord? = null,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSaveBatch: (List<WeightRecord>) -> Unit
) {
    val isEditing = initialRecord != null
    val initialSelection = remember(initialRecord, preselectedAnimals, animals) {
        when {
            initialRecord != null -> {
                val match = animals.firstOrNull { it.id == initialRecord.animalId }
                listOf(
                    match ?: Animal(
                        id = initialRecord.animalId,
                        arete = initialRecord.animalArete,
                        nombre = initialRecord.animalNombre
                    )
                )
            }
            preselectedAnimals.isNotEmpty() -> {
                val preIds = preselectedAnimals.map { it.id }.toSet()
                animals.filter { it.id in preIds }.ifEmpty { preselectedAnimals }
            }
            else -> animals.firstOrNull()?.let { listOf(it) } ?: emptyList()
        }
    }
    val initialIds = remember(initialSelection) { initialSelection.map { it.id }.toSet() }
    val initialDate = remember(initialRecord) { initialRecord?.fechaPesaje?.ifBlank { todayIsoDate() } ?: todayIsoDate() }
    val initialNotas = remember(initialRecord) { initialRecord?.notas.orEmpty() }
    val initialPesoText = remember(initialRecord, initialSelection) {
        initialRecord?.pesoKg?.takeIf { it > 0.0 }?.toString()
            ?: initialSelection.firstOrNull()?.pesoActualKg?.takeIf { it > 0.0 }?.toString()
            ?: ""
    }
    val initialWeightsSnapshot = remember(initialSelection) {
        initialSelection.associate { animal ->
            animal.id to (animal.pesoActualKg.takeIf { it > 0.0 }?.toString() ?: "")
        }
    }
    var selectedAnimals by remember(initialSelection) { mutableStateOf(initialSelection) }
    var useIndividualWeights by remember { mutableStateOf(true) }
    var pesoText by remember(initialPesoText) { mutableStateOf(initialPesoText) }
    val weightsByAnimalId = remember {
        mutableStateMapOf<String, String>().apply {
            initialSelection.forEach { animal ->
                if (animal.pesoActualKg > 0.0) {
                    put(animal.id, animal.pesoActualKg.toString())
                }
            }
        }
    }
    var fechaPesaje by remember(initialDate) { mutableStateOf(initialDate) }
    var notas by remember(initialNotas) { mutableStateOf(initialNotas) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val hasUnsavedChanges = notas != initialNotas ||
        fechaPesaje != initialDate ||
        (!isEditing && selectedAnimals.map { it.id }.toSet() != initialIds) ||
        (selectedAnimals.size <= 1 && pesoText != initialPesoText) ||
        (!isEditing && selectedAnimals.size > 1 && (
            (!useIndividualWeights && pesoText != initialPesoText) ||
                (useIndividualWeights && selectedAnimals.any {
                    weightsByAnimalId[it.id].orEmpty() != initialWeightsSnapshot[it.id].orEmpty()
                })
            ))

    GuardedFormSheet(
        title = if (isEditing) "Editar control de peso" else "Registrar control de peso",
        subtitle = initialRecord?.let { formatAnimalLabel(it.animalArete, it.animalNombre) },
        hasUnsavedChanges = hasUnsavedChanges,
        isSaving = isSaving,
        onDismiss = onDismiss,
        primaryActionLabel = when {
            isEditing -> "Actualizar"
            selectedAnimals.size > 1 -> "Guardar (${selectedAnimals.size})"
            else -> "Guardar"
        },
        primaryActionEnabled = !isSaving && (isEditing || animals.isNotEmpty()),
        primaryActionTestTag = "save_weight_button",
        errorMessage = errorMsg,
        onPrimaryAction = {
            when {
                !isEditing && selectedAnimals.isEmpty() -> errorMsg = "Selecciona al menos un animal."
                fechaPesaje.isBlank() -> errorMsg = "Ingresa la fecha de pesaje."
                isEditing && initialRecord != null -> {
                    val peso = pesoText.replace(",", ".").toDoubleOrNull()
                    if (peso == null || peso < 1.0 || peso > 2500.0) {
                        errorMsg = "Ingresa un peso válido entre 1 y 2500 kg."
                    } else {
                        errorMsg = null
                        onSaveBatch(
                            listOf(
                                initialRecord.copy(
                                    pesoKg = peso,
                                    fechaPesaje = fechaPesaje.trim(),
                                    notas = notas.trim()
                                )
                            )
                        )
                    }
                }
                selectedAnimals.size <= 1 || !useIndividualWeights -> {
                    val peso = pesoText.replace(",", ".").toDoubleOrNull()
                    if (peso == null || peso < 1.0 || peso > 2500.0) {
                        errorMsg = "Ingresa un peso válido entre 1 y 2500 kg."
                    } else {
                        errorMsg = null
                        onSaveBatch(
                            selectedAnimals.map { animal ->
                                WeightRecord(
                                    animalId = animal.id,
                                    animalArete = animal.arete,
                                    animalNombre = animal.nombre,
                                    pesoKg = peso,
                                    fechaPesaje = fechaPesaje.trim(),
                                    notas = notas.trim()
                                )
                            }
                        )
                    }
                }
                else -> {
                    val records = mutableListOf<WeightRecord>()
                    var invalidAnimal: Animal? = null
                    for (animal in selectedAnimals) {
                        val raw = weightsByAnimalId[animal.id].orEmpty()
                        val peso = raw.replace(",", ".").toDoubleOrNull()
                        if (peso == null || peso < 1.0 || peso > 2500.0) {
                            invalidAnimal = animal
                            break
                        }
                        records += WeightRecord(
                            animalId = animal.id,
                            animalArete = animal.arete,
                            animalNombre = animal.nombre,
                            pesoKg = peso,
                            fechaPesaje = fechaPesaje.trim(),
                            notas = notas.trim()
                        )
                    }
                    if (invalidAnimal != null) {
                        errorMsg = "Ingresa un peso válido (1-2500 kg) para ${formatAnimalLabel(invalidAnimal.arete, invalidAnimal.nombre)}."
                    } else {
                        errorMsg = null
                        onSaveBatch(records)
                    }
                }
            }
        }
    ) {

            if (isEditing && initialRecord != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Animal: ${formatAnimalLabel(initialRecord.animalArete, initialRecord.animalNombre)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            } else {
                AnimalSelectionField(
                    animals = animals,
                    selectedAnimals = selectedAnimals,
                    onSelectionChange = { nextList ->
                        selectedAnimals = nextList
                        nextList.forEach { animal ->
                            if (!weightsByAnimalId.containsKey(animal.id) && animal.pesoActualKg > 0.0) {
                                weightsByAnimalId[animal.id] = animal.pesoActualKg.toString()
                            }
                        }
                        if (nextList.size == 1) {
                            val single = nextList.first()
                            pesoText = weightsByAnimalId[single.id]
                                ?: single.pesoActualKg.takeIf { it > 0.0 }?.toString()
                                ?: ""
                        }
                    },
                    singleLabel = "Seleccionar animal",
                    groupLabel = "Animales a pesar"
                )
            }

            if (selectedAnimals.size <= 1) {
                OutlinedTextField(
                    value = pesoText,
                    onValueChange = { value ->
                        pesoText = value
                        selectedAnimals.firstOrNull()?.let { weightsByAnimalId[it.id] = value }
                    },
                    label = { Text("Peso medido (kg) *") },
                    placeholder = { Text("Ej. 465.5") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("weight_value_input")
                )
            } else {
                CompactSubTabBar(
                    options = listOf(
                        SubTabOption("Peso individual"),
                        SubTabOption("Mismo peso")
                    ),
                    selectedIndex = if (useIndividualWeights) 0 else 1,
                    onSelect = { idx -> useIndividualWeights = idx == 0 },
                    modifier = Modifier.testTag("weight_group_mode_tabs")
                )

                if (useIndividualWeights) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Peso por animal (${selectedAnimals.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                selectedAnimals.forEach { animal ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = formatAnimalLabel(animal.arete, animal.nombre),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (animal.pesoActualKg > 0.0) {
                                                    "Actual: ${animal.pesoActualKg} kg"
                                                } else {
                                                    "Sin peso previo"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        OutlinedTextField(
                                            value = weightsByAnimalId[animal.id] ?: "",
                                            onValueChange = { weightsByAnimalId[animal.id] = it },
                                            label = { Text("kg *") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier
                                                .width(116.dp)
                                                .testTag("batch_weight_input_${animal.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = pesoText,
                        onValueChange = { pesoText = it },
                        label = { Text("Peso para todos (${selectedAnimals.size} animales) en kg *") },
                        placeholder = { Text("Ej. 420.0") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("weight_value_input")
                    )
                }
            }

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
    }
}

private data class SprayBathDateGroup(
    val dateKey: String,
    val records: List<SprayBathRecord>,
    val componentSummaries: List<String>,
    val previewText: String,
    val sharedObservation: String?
)

private fun groupSprayBathsByDate(records: List<SprayBathRecord>): List<SprayBathDateGroup> {
    return records
        .groupBy { it.fechaAplicacion.trim().ifBlank { "Sin fecha" } }
        .entries
        .sortedByDescending { it.key }
        .map { (dateKey, dayRecords) ->
            val sortedRecords = dayRecords.sortedWith(
                compareBy<SprayBathRecord> { it.animalArete.lowercase() }
                    .thenBy { it.animalNombre.lowercase() }
            )
            val componentSummaries = sortedRecords
                .map { rec ->
                    val comp = rec.componente.trim().ifBlank { "Sin componente" }
                    val dose = rec.dosis.trim()
                    if (dose.isNotBlank()) "$comp • $dose" else comp
                }
                .distinct()
            val labels = sortedRecords.map { formatAnimalLabel(it.animalArete, it.animalNombre) }.distinct()
            val previewText = when {
                labels.isEmpty() -> "Sin animales"
                labels.size <= 3 -> labels.joinToString(", ")
                else -> "${labels.take(3).joinToString(", ")} y ${labels.size - 3} más"
            }
            val obsList = sortedRecords.map { it.observaciones.trim() }.filter { it.isNotBlank() }.distinct()
            val sharedObs = if (obsList.size == 1) obsList.first() else null
            SprayBathDateGroup(
                dateKey = dateKey,
                records = sortedRecords,
                componentSummaries = componentSummaries,
                previewText = previewText,
                sharedObservation = sharedObs
            )
        }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SprayBathsContent(
    sprayBathsState: UiState<List<SprayBathRecord>>,
    displayMode: RecordDisplayMode,
    onDisplayModeChange: (RecordDisplayMode) -> Unit,
    onAdd: () -> Unit,
    onEdit: (SprayBathRecord) -> Unit,
    onDelete: (String) -> Unit
) {
    when (sprayBathsState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
            Text(sprayBathsState.message, modifier = Modifier.padding(16.dp))
        }
        is UiState.Success -> {
            val list = sprayBathsState.data
            if (list.isEmpty()) {
                EmptyStateCard(
                    title = "Sin registros de baño de aspersión",
                    subtitle = "Registra el componente, fecha y dosis aplicada para llevar el historial sanitario de cada jornada.",
                    actionLabel = "Registrar baño de aspersión",
                    onAction = onAdd
                )
            } else {
                val groups = remember(list) { groupSprayBathsByDate(list) }
                val expandedDates = remember { mutableStateMapOf<String, Boolean>() }

                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val dateLabel = if (groups.size == 1) "1 fecha" else "${groups.size} fechas"
                        val animalCountLabel = if (list.size == 1) "1 animal" else "${list.size} animales"
                        Text(
                            text = "$dateLabel • $animalCountLabel",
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
                            items(groups, key = { it.dateKey }) { group ->
                                val isExpanded = expandedDates[group.dateKey] == true
                                val displayDate = if (group.dateKey == "Sin fecha") {
                                    "Sin fecha"
                                } else {
                                    formatDisplayDate(group.dateKey)
                                }
                                val uniqueCount = group.records.map { it.animalId.ifBlank { it.id } }.distinct().size
                                val countText = if (uniqueCount == 1) "1 animal" else "$uniqueCount animales"
                                val hasMixedComponents = group.componentSummaries.size > 1

                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    shape = MaterialTheme.shapes.large,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("spray_bath_group_${group.dateKey}")
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    expandedDates[group.dateKey] = !isExpanded
                                                }
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.WaterDrop,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Text(
                                                            text = displayDate,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    Text(
                                                        text = if (isExpanded) {
                                                            "Mostrando $countText seleccionados"
                                                        } else {
                                                            group.previewText
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = if (isExpanded) 1 else 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    StatusBadge(
                                                        label = countText,
                                                        textColor = StatusInseminated,
                                                        backgroundColor = StatusInseminatedBg
                                                    )
                                                    Icon(
                                                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                        contentDescription = if (isExpanded) "Ocultar animales" else "Ver animales del grupo",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }

                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                group.componentSummaries.forEach { summary ->
                                                    StatusBadge(
                                                        label = summary,
                                                        textColor = StatusHealthy,
                                                        backgroundColor = StatusHealthyBg
                                                    )
                                                }
                                            }

                                            if (!group.sharedObservation.isNullOrBlank()) {
                                                Text(
                                                    text = group.sharedObservation,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        AnimatedVisibility(visible = isExpanded) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                group.records.forEachIndexed { idx, item ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 52.dp)
                                                            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.weight(1f),
                                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                                        ) {
                                                            Text(
                                                                text = formatAnimalLabel(item.animalArete, item.animalNombre),
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = MaterialTheme.colorScheme.onSurface
                                                            )
                                                            val detailParts = buildList {
                                                                if (hasMixedComponents) {
                                                                    val comp = item.componente.trim()
                                                                    val dose = item.dosis.trim()
                                                                    add(if (dose.isNotBlank()) "$comp • $dose" else comp)
                                                                }
                                                                if (group.sharedObservation == null && item.observaciones.isNotBlank()) {
                                                                    add(item.observaciones.trim())
                                                                }
                                                            }
                                                            if (detailParts.isNotEmpty()) {
                                                                Text(
                                                                    text = detailParts.joinToString(" — "),
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                        }
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            IconButton(
                                                                onClick = { onEdit(item) },
                                                                modifier = Modifier.testTag("edit_spray_bath_${item.id}")
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.Edit,
                                                                    contentDescription = "Editar baño de ${formatAnimalLabel(item.animalArete, item.animalNombre)}",
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(20.dp)
                                                                )
                                                            }
                                                            IconButton(
                                                                onClick = { onDelete(item.id) },
                                                                modifier = Modifier.testTag("delete_spray_bath_${item.id}")
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.Delete,
                                                                    contentDescription = "Eliminar baño de ${formatAnimalLabel(item.animalArete, item.animalNombre)}",
                                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    modifier = Modifier.size(20.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    if (idx < group.records.lastIndex) {
                                                        HorizontalDivider(
                                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                                            modifier = Modifier.padding(horizontal = 16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 88.dp)
                        ) {
                            items(groups.size, key = { idx -> groups[idx].dateKey }) { idx ->
                                val group = groups[idx]
                                val isExpanded = expandedDates[group.dateKey] == true
                                val isFirst = idx == 0
                                val isLast = idx == groups.lastIndex
                                val shape = when {
                                    isFirst && isLast -> RoundedCornerShape(16.dp)
                                    isFirst -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                                    isLast -> RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
                                    else -> RoundedCornerShape(0.dp)
                                }
                                val displayDate = if (group.dateKey == "Sin fecha") {
                                    "Sin fecha"
                                } else {
                                    formatDisplayDate(group.dateKey)
                                }
                                val uniqueCount = group.records.map { it.animalId.ifBlank { it.id } }.distinct().size
                                val countText = if (uniqueCount == 1) "1 animal" else "$uniqueCount animales"
                                val summaryText = group.componentSummaries.joinToString(" • ")

                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    shape = shape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(shape)
                                        .testTag("spray_bath_group_${group.dateKey}")
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 60.dp)
                                                .clickable {
                                                    expandedDates[group.dateKey] = !isExpanded
                                                }
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "$displayDate • $countText",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = summaryText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = if (isExpanded) "Ocultar animales" else "Ver animales del grupo",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }

                                        AnimatedVisibility(visible = isExpanded) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                HorizontalDivider(
                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                                )
                                                group.records.forEachIndexed { recIdx, item ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 48.dp)
                                                            .padding(start = 24.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = formatAnimalLabel(item.animalArete, item.animalNombre),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                fontWeight = FontWeight.Medium,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            if (group.componentSummaries.size > 1) {
                                                                Text(
                                                                    text = "${item.componente} (${item.dosis})",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                        }
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            IconButton(
                                                                onClick = { onEdit(item) },
                                                                modifier = Modifier.testTag("edit_spray_bath_${item.id}")
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.Edit,
                                                                    contentDescription = "Editar baño de ${formatAnimalLabel(item.animalArete, item.animalNombre)}",
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                            IconButton(
                                                                onClick = { onDelete(item.id) },
                                                                modifier = Modifier.testTag("delete_spray_bath_${item.id}")
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.Delete,
                                                                    contentDescription = "Eliminar baño de ${formatAnimalLabel(item.animalArete, item.animalNombre)}",
                                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    if (recIdx < group.records.lastIndex) {
                                                        HorizontalDivider(
                                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                                            modifier = Modifier.padding(start = 24.dp, end = 14.dp)
                                                        )
                                                    }
                                                }
                                            }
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
fun SprayBathFormSheet(
    animals: List<Animal>,
    preselectedAnimals: List<Animal> = emptyList(),
    initialRecord: SprayBathRecord? = null,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSaveBatch: (List<SprayBathRecord>) -> Unit
) {
    val isEditing = initialRecord != null
    val initialSelection = remember(initialRecord, preselectedAnimals, animals) {
        when {
            initialRecord != null -> {
                val match = animals.firstOrNull { it.id == initialRecord.animalId }
                listOf(
                    match ?: Animal(
                        id = initialRecord.animalId,
                        arete = initialRecord.animalArete,
                        nombre = initialRecord.animalNombre
                    )
                )
            }
            preselectedAnimals.isNotEmpty() -> {
                val preIds = preselectedAnimals.map { it.id }.toSet()
                animals.filter { it.id in preIds }.ifEmpty { preselectedAnimals }
            }
            else -> animals.firstOrNull()?.let { listOf(it) } ?: emptyList()
        }
    }
    val initialIds = remember(initialSelection) { initialSelection.map { it.id }.toSet() }
    val initialDate = remember(initialRecord) { initialRecord?.fechaAplicacion?.ifBlank { todayIsoDate() } ?: todayIsoDate() }
    val initialComponente = remember(initialRecord) { initialRecord?.componente.orEmpty() }
    val initialDosis = remember(initialRecord) { initialRecord?.dosis.orEmpty() }
    val initialObs = remember(initialRecord) { initialRecord?.observaciones.orEmpty() }

    var selectedAnimals by remember(initialSelection) { mutableStateOf(initialSelection) }
    var componente by remember(initialRecord) { mutableStateOf(initialComponente) }
    var dosis by remember(initialRecord) { mutableStateOf(initialDosis) }
    var fechaAplicacion by remember(initialRecord) { mutableStateOf(initialDate) }
    var observaciones by remember(initialRecord) { mutableStateOf(initialObs) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val hasUnsavedChanges = componente != initialComponente ||
        dosis != initialDosis ||
        fechaAplicacion != initialDate ||
        observaciones != initialObs ||
        (!isEditing && selectedAnimals.map { it.id }.toSet() != initialIds)

    val commonComponents = listOf(
        "Amitraz",
        "Cipermetrina",
        "Ivermectina",
        "Coumafos",
        "Flumetrina",
        "Deltametrina"
    )

    GuardedFormSheet(
        title = if (isEditing) "Editar baño de aspersión" else "Registrar baño de aspersión",
        subtitle = initialRecord?.let { formatAnimalLabel(it.animalArete, it.animalNombre) },
        hasUnsavedChanges = hasUnsavedChanges,
        isSaving = isSaving,
        onDismiss = onDismiss,
        primaryActionLabel = when {
            isEditing -> "Actualizar"
            selectedAnimals.size > 1 -> "Guardar (${selectedAnimals.size})"
            else -> "Guardar"
        },
        primaryActionEnabled = !isSaving && (isEditing || animals.isNotEmpty()),
        primaryActionTestTag = "save_spray_bath_button",
        errorMessage = errorMsg,
        onPrimaryAction = {
            when {
                !isEditing && selectedAnimals.isEmpty() -> errorMsg = "Selecciona al menos un animal del inventario."
                componente.isBlank() -> errorMsg = "Ingresa el componente aplicado."
                dosis.isBlank() -> errorMsg = "Ingresa la dosis aplicada."
                fechaAplicacion.isBlank() -> errorMsg = "Indica la fecha del baño de aspersión."
                isEditing && initialRecord != null -> {
                    errorMsg = null
                    onSaveBatch(
                        listOf(
                            initialRecord.copy(
                                componente = componente.trim(),
                                dosis = dosis.trim(),
                                fechaAplicacion = fechaAplicacion.trim(),
                                observaciones = observaciones.trim()
                            )
                        )
                    )
                }
                else -> {
                    errorMsg = null
                    onSaveBatch(
                        selectedAnimals.map { animal ->
                            SprayBathRecord(
                                animalId = animal.id,
                                animalArete = animal.arete,
                                animalNombre = animal.nombre,
                                componente = componente.trim(),
                                dosis = dosis.trim(),
                                fechaAplicacion = fechaAplicacion.trim(),
                                observaciones = observaciones.trim()
                            )
                        }
                    )
                }
            }
        }
    ) {

            if (isEditing && initialRecord != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Animal: ${formatAnimalLabel(initialRecord.animalArete, initialRecord.animalNombre)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            } else {
                AnimalSelectionField(
                    animals = animals,
                    selectedAnimals = selectedAnimals,
                    onSelectionChange = { selectedAnimals = it },
                    singleLabel = "Seleccionar animal",
                    groupLabel = "Animales a bañar"
                )
            }

            Text("Componentes frecuentes", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                commonComponents.forEach { preset ->
                    FilterChip(
                        selected = componente == preset,
                        onClick = { componente = preset },
                        label = { Text(preset) }
                    )
                }
            }

            OutlinedTextField(
                value = componente,
                onValueChange = { if (it.length <= 80) componente = it },
                label = { Text("Componente *") },
                placeholder = { Text("Ej. Amitraz 12.5%, Cipermetrina...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("spray_component_input")
            )

            OutlinedTextField(
                value = dosis,
                onValueChange = { if (it.length <= 40) dosis = it },
                label = { Text("Dosis *") },
                placeholder = { Text("Ej. 1 ml/L agua, 20 ml en 20 L") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("spray_dose_input")
            )

            DateFieldWithPicker(
                label = "Fecha *",
                value = fechaAplicacion,
                onValueChange = { fechaAplicacion = it }
            )

            OutlinedTextField(
                value = observaciones,
                onValueChange = { if (it.length <= 300) observaciones = it },
                label = { Text("Observaciones (opcional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
    }
}

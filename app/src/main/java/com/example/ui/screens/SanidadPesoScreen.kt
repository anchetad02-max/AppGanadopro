package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MonitorWeight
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
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.model.VaccinationRecord
import com.example.model.WeightRecord
import com.example.model.formatAnimalLabel
import com.example.ui.components.AnimalPickerField
import com.example.ui.components.DateFieldWithPicker
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.WeightSparklineCanvas
import com.example.ui.components.formatDisplayDate
import com.example.ui.components.todayIsoDate
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusHealthyBg
import com.example.ui.theme.StatusInseminated
import com.example.ui.theme.StatusInseminatedBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.viewmodel.UiState
import java.util.Locale

@Composable
fun SanidadPesoScreen(
    initialSubTab: Int = 0,
    animals: List<Animal>,
    vaccinationsState: UiState<List<VaccinationRecord>>,
    weightsState: UiState<List<WeightRecord>>,
    onOpenAddVaccination: () -> Unit,
    onOpenAddWeight: () -> Unit,
    onDeleteVaccination: (String) -> Unit,
    onDeleteWeight: (String) -> Unit
) {
    var selectedSubTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    var weightAnimalFilterId by remember { mutableStateOf<String?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { if (selectedSubTab == 0) onOpenAddVaccination() else onOpenAddWeight() },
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
                        text = "Control peso",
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
                    onAdd = onOpenAddVaccination,
                    onDelete = onDeleteVaccination
                )
            } else {
                WeightControlContent(
                    animals = animals,
                    weightsState = weightsState,
                    selectedAnimalId = weightAnimalFilterId,
                    onSelectAnimalFilter = { weightAnimalFilterId = it },
                    onAdd = onOpenAddWeight,
                    onDelete = onDeleteWeight
                )
            }
        }
    }
}

@Composable
private fun VaccinationsContent(
    vaccinationsState: UiState<List<VaccinationRecord>>,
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
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(list, key = { it.id }) { item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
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
            }
        }
    }
}

@Composable
private fun WeightControlContent(
    animals: List<Animal>,
    weightsState: UiState<List<WeightRecord>>,
    selectedAnimalId: String?,
    onSelectAnimalFilter: (String?) -> Unit,
    onAdd: () -> Unit,
    onDelete: (String) -> Unit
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
            if (allWeights.isEmpty()) {
                EmptyStateCard(
                    title = "Sin registros de pesaje",
                    subtitle = "Registra el peso periódico y condición corporal (1–5) para monitorear la ganancia diaria.",
                    actionLabel = "Registrar pesaje",
                    onAction = onAdd
                )
            } else {
                val filtered = remember(allWeights, selectedAnimalId) {
                    if (selectedAnimalId == null) allWeights
                    else allWeights.filter { it.animalId == selectedAnimalId }
                }

                LazyColumn(
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (animals.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = selectedAnimalId == null,
                                    onClick = { onSelectAnimalFilter(null) },
                                    label = { Text("Todos (${allWeights.size})") }
                                )
                                animals.forEach { animal ->
                                    FilterChip(
                                        selected = selectedAnimalId == animal.id,
                                        onClick = {
                                            onSelectAnimalFilter(if (selectedAnimalId == animal.id) null else animal.id)
                                        },
                                        label = { Text(formatAnimalLabel(animal.arete, animal.nombre)) }
                                    )
                                }
                            }
                        }
                    }

                    if (selectedAnimalId != null && filtered.isNotEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                                ),
                                shape = MaterialTheme.shapes.large
                            ) {
                                WeightSparklineCanvas(
                                    records = filtered,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }

                    items(filtered, key = { it.id }) { weight ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = formatAnimalLabel(weight.animalArete, weight.animalNombre),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${formatDisplayDate(weight.fechaPesaje)} • Condición corporal: ${weight.condicionCorporal}/5",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (weight.notas.isNotBlank()) {
                                        Text(weight.notas, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            text = String.format(Locale.US, "%.1f kg", weight.pesoKg),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDelete(weight.id) }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Eliminar pesaje",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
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
    var bcs by remember { mutableLongStateOf(3L) }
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

            Text("Condición corporal (1 = Muy flaca, 5 = Obesa)", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1L..5L).forEach { score ->
                    FilterChip(
                        selected = bcs == score,
                        onClick = { bcs = score },
                        label = { Text("$score") }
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
                                    condicionCorporal = bcs,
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

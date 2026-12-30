package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Animal
import com.example.model.AnimalCategory
import com.example.model.LotRecord
import com.example.model.filterLots
import com.example.model.formatAnimalLabel
import com.example.model.resolveLotAnimals
import com.example.ui.components.CompactSearchField
import com.example.ui.components.DateFieldWithPicker
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GuardedFormSheet
import com.example.ui.components.RecordDisplayModeToggle
import com.example.ui.components.StatusBadge
import com.example.ui.components.filterAnimalsForPicker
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
import java.util.Locale

@Composable
fun DistribucionScreen(
    lotsState: UiState<List<LotRecord>>,
    animals: List<Animal>,
    displayMode: RecordDisplayMode,
    isSaving: Boolean,
    onDisplayModeChange: (RecordDisplayMode) -> Unit,
    onOpenAddLot: () -> Unit,
    onEditLot: (LotRecord) -> Unit,
    onDeleteLot: (String) -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var detailLotId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteLotId by rememberSaveable { mutableStateOf<String?>(null) }

    val lotsList = (lotsState as? UiState.Success)?.data.orEmpty()
    val detailLot = remember(detailLotId, lotsList) {
        detailLotId?.let { id -> lotsList.firstOrNull { it.id == id } }
    }
    val deleteTargetLot = remember(deleteLotId, lotsList) {
        deleteLotId?.let { id -> lotsList.firstOrNull { it.id == id } }
    }

    val animalsById = remember(animals) { animals.associateBy { it.id } }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (lotsState) {
                is UiState.Loading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }

                is UiState.Error -> Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = lotsState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }

                is UiState.Success -> {
                    val lots = lotsState.data
                    val totalAssignedUnique = remember(lots, animalsById) {
                        lots.flatMap { it.animalIds }.filter { it in animalsById }.toSet().size
                    }
                    val distinctLocations = remember(lots) {
                        lots.map { it.ubicacion.trim().lowercase(Locale.getDefault()) }
                            .filter { it.isNotEmpty() }
                            .toSet()
                            .size
                    }

                    DistributionSummaryStrip(
                        totalLots = lots.size,
                        assignedAnimals = totalAssignedUnique,
                        totalLocations = distinctLocations
                    )

                    if (lots.isEmpty()) {
                        EmptyStateCard(
                            title = "Sin lotes de distribución",
                            subtitle = "Clasifica tu hato en lotes con nombre, ubicación, fecha y los animales asignados a cada uno.",
                            actionLabel = "Crear primer lote",
                            onAction = onOpenAddLot,
                            modifier = Modifier.testTag("empty_lots_card")
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactSearchField(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                placeholder = "Buscar lote, ubicación o animal...",
                                modifier = Modifier.weight(1f),
                                inputTestTag = "lot_search_input"
                            )
                            RecordDisplayModeToggle(
                                mode = displayMode,
                                onModeChange = onDisplayModeChange
                            )
                        }

                        val filteredLots = remember(lots, animals, searchQuery) {
                            filterLots(lots, animals, searchQuery)
                        }

                        Text(
                            text = if (searchQuery.isBlank()) {
                                "${lots.size} lote(s) registrado(s)"
                            } else {
                                "${filteredLots.size} de ${lots.size} lote(s)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (filteredLots.isEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                shape = MaterialTheme.shapes.large,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Sin lotes que coincidan",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Prueba con otro nombre de lote, ubicación, arete o nombre de animal.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else if (displayMode == RecordDisplayMode.TARJETAS) {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filteredLots, key = { it.id }) { lot ->
                                    val assigned = remember(lot.animalIds, animals) {
                                        resolveLotAnimals(lot, animals)
                                    }
                                    LotCard(
                                        lot = lot,
                                        assignedAnimals = assigned,
                                        onOpenDetail = { detailLotId = lot.id },
                                        onEdit = { onEditLot(lot) },
                                        onDelete = { deleteLotId = lot.id }
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 96.dp)
                            ) {
                                items(filteredLots.size, key = { idx -> filteredLots[idx].id }) { idx ->
                                    val lot = filteredLots[idx]
                                    val assigned = remember(lot.animalIds, animals) {
                                        resolveLotAnimals(lot, animals)
                                    }
                                    val isFirst = idx == 0
                                    val isLast = idx == filteredLots.lastIndex
                                    val shape = when {
                                        isFirst && isLast -> RoundedCornerShape(16.dp)
                                        isFirst -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                                        isLast -> RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
                                        else -> RoundedCornerShape(0.dp)
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        shape = shape,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { detailLotId = lot.id }
                                            .testTag("lot_list_row_${lot.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 60.dp)
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = lot.nombre,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${lot.ubicacion} • ${formatDisplayDate(lot.fecha)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            StatusBadge(
                                                label = "${assigned.size}",
                                                textColor = if (assigned.isNotEmpty()) StatusHealthy else StatusWarning,
                                                backgroundColor = if (assigned.isNotEmpty()) StatusHealthyBg else StatusWarningBg
                                            )
                                            IconButton(
                                                onClick = { onEditLot(lot) },
                                                modifier = Modifier.testTag("edit_lot_row_${lot.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "Editar lote",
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
            }
        }

        ExtendedFloatingActionButton(
            onClick = onOpenAddLot,
            icon = {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null
                )
            },
            text = { Text("Nuevo lote") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("fab_add_lot")
        )
    }

    if (detailLot != null) {
        LotDetailDialog(
            lot = detailLot,
            assignedAnimals = resolveLotAnimals(detailLot, animals),
            onDismiss = { detailLotId = null },
            onEdit = {
                val target = detailLot
                detailLotId = null
                onEditLot(target)
            },
            onDelete = {
                val id = detailLot.id
                detailLotId = null
                deleteLotId = id
            }
        )
    }

    if (deleteTargetLot != null) {
        AlertDialog(
            onDismissRequest = { if (!isSaving) deleteLotId = null },
            title = { Text("Eliminar lote") },
            text = {
                Text(
                    "¿Deseas eliminar el lote \"${deleteTargetLot.nombre}\"? Los animales no serán eliminados del inventario.",
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = deleteTargetLot.id
                        deleteLotId = null
                        onDeleteLot(id)
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_lot_button")
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteLotId = null },
                    enabled = !isSaving
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun DistributionSummaryStrip(
    totalLots: Int,
    assignedAnimals: Int,
    totalLocations: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SummaryMetricTile(
            label = "Lotes",
            value = "$totalLots",
            icon = Icons.Default.Layers,
            accent = StatusHealthy,
            modifier = Modifier.weight(1f)
        )
        SummaryMetricTile(
            label = "Animales",
            value = "$assignedAnimals",
            icon = Icons.Default.Pets,
            accent = StatusInseminated,
            modifier = Modifier.weight(1f)
        )
        SummaryMetricTile(
            label = "Ubicaciones",
            value = "$totalLocations",
            icon = Icons.Default.LocationOn,
            accent = StatusWarning,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SummaryMetricTile(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LotCard(
    lot: LotRecord,
    assignedAnimals: List<Animal>,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        onClick = onOpenDetail,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lot_card_${lot.id}")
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
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = lot.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = lot.ubicacion,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_lot_${lot.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar lote",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_lot_${lot.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Eliminar lote",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusBadge(
                    label = formatDisplayDate(lot.fecha),
                    textColor = StatusInseminated,
                    backgroundColor = StatusInseminatedBg
                )
                StatusBadge(
                    label = if (assignedAnimals.size == 1) {
                        "1 animal"
                    } else {
                        "${assignedAnimals.size} animales"
                    },
                    textColor = if (assignedAnimals.isNotEmpty()) StatusHealthy else StatusWarning,
                    backgroundColor = if (assignedAnimals.isNotEmpty()) StatusHealthyBg else StatusWarningBg
                )
            }

            if (assignedAnimals.isNotEmpty()) {
                val previewLimit = 4
                val preview = assignedAnimals.take(previewLimit)
                val extra = assignedAnimals.size - preview.size
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Animales en el lote",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        preview.forEach { animal ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = formatAnimalLabel(animal.arete, animal.nombre),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (extra > 0) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "+$extra más",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "Sin animales asignados todavía. Toca editar para agregarlos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (lot.notas.isNotBlank()) {
                Text(
                    text = lot.notas,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LotDetailDialog(
    lot: LotRecord,
    assignedAnimals: List<Animal>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = lot.nombre,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Ubicación: ${lot.ubicacion}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Fecha: ${formatDisplayDate(lot.fecha)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Text(
                    text = "Animales en el lote (${assignedAnimals.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (assignedAnimals.isEmpty()) {
                    Text(
                        text = "Este lote no tiene animales asignados.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            assignedAnimals.forEachIndexed { idx, animal ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = formatAnimalLabel(animal.arete, animal.nombre),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val meta = listOfNotNull(
                                        AnimalCategory.fromRaw(animal.categoria).label,
                                        animal.raza.takeIf { it.isNotBlank() },
                                        animal.pesoActualKg.takeIf { it > 0.0 }
                                            ?.let { String.format(Locale.US, "%.1f kg", it) }
                                    ).joinToString(" • ")
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (idx < assignedAnimals.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }

                if (lot.notas.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Notas",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = lot.notas,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Eliminar", maxLines = 1)
                    }
                    Button(
                        onClick = onEdit,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Editar", maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}

@Composable
fun LotFormSheet(
    initialLot: LotRecord? = null,
    allAnimals: List<Animal>,
    existingLots: List<LotRecord> = emptyList(),
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (LotRecord) -> Unit
) {
    val isEditing = initialLot != null
    val defaultDate = remember { todayIsoDate() }
    var nombre by rememberSaveable(initialLot?.id) { mutableStateOf(initialLot?.nombre.orEmpty()) }
    var ubicacion by rememberSaveable(initialLot?.id) { mutableStateOf(initialLot?.ubicacion.orEmpty()) }
    var fecha by rememberSaveable(initialLot?.id) {
        mutableStateOf(initialLot?.fecha?.takeIf { it.isNotBlank() } ?: defaultDate)
    }
    var selectedAnimalIds by rememberSaveable(initialLot?.id) {
        mutableStateOf(initialLot?.animalIds.orEmpty().distinct())
    }
    var notas by rememberSaveable(initialLot?.id) { mutableStateOf(initialLot?.notas.orEmpty()) }
    var animalSearch by rememberSaveable { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val selectedIdSet = remember(selectedAnimalIds) { selectedAnimalIds.toSet() }
    val otherLotByAnimalId = remember(existingLots, initialLot?.id) {
        val map = mutableMapOf<String, String>()
        existingLots
            .filter { it.id != initialLot?.id }
            .forEach { other ->
                other.animalIds.forEach { aId ->
                    map.putIfAbsent(aId, other.nombre)
                }
            }
        map
    }
    val filteredAnimals = remember(allAnimals, animalSearch) {
        filterAnimalsForPicker(allAnimals, animalSearch)
    }

    val initialIdSet = remember(initialLot) { initialLot?.animalIds.orEmpty().toSet() }
    val hasUnsavedChanges = if (isEditing) {
        nombre != initialLot?.nombre.orEmpty() ||
            ubicacion != initialLot?.ubicacion.orEmpty() ||
            fecha != initialLot?.fecha.orEmpty() ||
            selectedIdSet != initialIdSet ||
            notas != initialLot?.notas.orEmpty()
    } else {
        nombre.isNotBlank() ||
            ubicacion.isNotBlank() ||
            fecha != defaultDate ||
            selectedAnimalIds.isNotEmpty() ||
            notas.isNotBlank()
    }

    GuardedFormSheet(
        title = if (isEditing) "Editar lote" else "Nuevo lote",
        subtitle = "Clasifica animales por nombre de lote, ubicación y fecha",
        hasUnsavedChanges = hasUnsavedChanges,
        isSaving = isSaving,
        onDismiss = onDismiss
    ) {
        OutlinedTextField(
            value = nombre,
            onValueChange = {
                nombre = it.take(60)
                validationError = null
            },
            label = { Text("Nombre de lote *") },
            placeholder = { Text("Ej. Lote Norte, Destete 2026...") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("lot_name_input")
        )

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val wide = maxWidth >= 460.dp
            if (wide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = ubicacion,
                        onValueChange = {
                            ubicacion = it.take(80)
                            validationError = null
                        },
                        label = { Text("Ubicación *") },
                        placeholder = { Text("Ej. Potrero La Palma") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lot_location_input")
                    )
                    DateFieldWithPicker(
                        label = "Fecha *",
                        value = fecha,
                        onValueChange = {
                            fecha = it
                            validationError = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = ubicacion,
                        onValueChange = {
                            ubicacion = it.take(80)
                            validationError = null
                        },
                        label = { Text("Ubicación *") },
                        placeholder = { Text("Ej. Potrero La Palma") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lot_location_input")
                    )
                    DateFieldWithPicker(
                        label = "Fecha *",
                        value = fecha,
                        onValueChange = {
                            fecha = it
                            validationError = null
                        }
                    )
                }
            }
        }

        // Animales en el lote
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Animales en el lote",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${selectedAnimalIds.size} seleccionado(s) de ${allAnimals.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedAnimalIds.isNotEmpty()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    if (allAnimals.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            TextButton(
                                onClick = {
                                    val target = filteredAnimals.map { it.id }
                                    selectedAnimalIds = (selectedAnimalIds + target).distinct()
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("lot_select_all_animals_button")
                            ) {
                                Text("Todos")
                            }
                            if (selectedAnimalIds.isNotEmpty()) {
                                TextButton(
                                    onClick = { selectedAnimalIds = emptyList() },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("lot_clear_animals_button")
                                ) {
                                    Text("Limpiar")
                                }
                            }
                        }
                    }
                }

                if (allAnimals.isEmpty()) {
                    Text(
                        text = "No hay animales en el inventario todavía. Puedes crear el lote y asignarlos luego.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    CompactSearchField(
                        query = animalSearch,
                        onQueryChange = { animalSearch = it },
                        placeholder = "Buscar por arete, nombre o raza...",
                        inputTestTag = "lot_animal_search_input"
                    )

                    if (filteredAnimals.isEmpty()) {
                        Text(
                            text = "Sin animales que coincidan con \"$animalSearch\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            filteredAnimals.forEachIndexed { idx, animal ->
                                val isChecked = animal.id in selectedIdSet
                                val otherLotName = otherLotByAnimalId[animal.id]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(MaterialTheme.shapes.small)
                                        .background(
                                            if (isChecked) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                            } else {
                                                Color.Transparent
                                            }
                                        )
                                        .clickable {
                                            selectedAnimalIds = if (isChecked) {
                                                selectedAnimalIds - animal.id
                                            } else {
                                                (selectedAnimalIds + animal.id).distinct()
                                            }
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                        .testTag("lot_animal_row_${animal.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = null
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = formatAnimalLabel(animal.arete, animal.nombre),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val details = listOfNotNull(
                                            AnimalCategory.fromRaw(animal.categoria).label,
                                            animal.raza.takeIf { it.isNotBlank() }
                                        ).joinToString(" • ")
                                        Text(
                                            text = details,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (otherLotName != null) {
                                        Surface(
                                            color = StatusWarningBg,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "En: $otherLotName",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StatusWarning,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                if (idx < filteredAnimals.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = notas,
            onValueChange = { notas = it.take(400) },
            label = { Text("Notas (opcional)") },
            placeholder = { Text("Observaciones del potrero, agua, rotación...") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("lot_notes_input")
        )

        validationError?.let { msg ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Button(
            onClick = {
                val cleanName = nombre.trim()
                val cleanLoc = ubicacion.trim()
                val cleanDate = fecha.trim()
                when {
                    cleanName.isEmpty() -> validationError = "Ingresa el nombre del lote."
                    cleanLoc.isEmpty() -> validationError = "Ingresa la ubicación del lote."
                    cleanDate.isEmpty() -> validationError = "Selecciona la fecha del lote."
                    else -> {
                        validationError = null
                        onSave(
                            LotRecord(
                                id = initialLot?.id.orEmpty(),
                                nombre = cleanName,
                                ubicacion = cleanLoc,
                                fecha = cleanDate,
                                animalIds = selectedAnimalIds.distinct(),
                                notas = notas.trim()
                            )
                        )
                    }
                }
            },
            enabled = !isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("save_lot_button")
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(if (isEditing) "Actualizar lote" else "Guardar lote")
        }
    }
}

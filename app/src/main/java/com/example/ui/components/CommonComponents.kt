package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Animal
import com.example.model.AnimalCategory
import com.example.model.CalvingStatus
import com.example.model.EngordeClassification
import com.example.model.InseminationResult
import com.example.model.PregnancyStatus
import com.example.model.ReproductiveStatus
import com.example.model.formatAnimalLabel
import com.example.viewmodel.RecordDisplayMode
import com.example.ui.theme.StatusCalving
import com.example.ui.theme.StatusCalvingBg
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusHealthyBg
import com.example.ui.theme.StatusInseminated
import com.example.ui.theme.StatusInseminatedBg
import com.example.ui.theme.StatusPregnancy
import com.example.ui.theme.StatusPregnancyBg
import com.example.ui.theme.StatusUrgent
import com.example.ui.theme.StatusUrgentBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

fun todayIsoDate(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(Date())
}

fun addDaysIso(baseIso: String, days: Int): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    val parsed = runCatching { sdf.parse(baseIso) }.getOrNull()
    if (parsed != null) cal.time = parsed
    cal.add(Calendar.DAY_OF_YEAR, days)
    return sdf.format(cal.time)
}

fun formatDisplayDate(isoDate: String): String {
    if (isoDate.isBlank()) return "Sin fecha"
    return runCatching {
        val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val outFmt = SimpleDateFormat("dd MMM yyyy", Locale("es", "ES"))
        val d = inFmt.parse(isoDate)
        if (d != null) outFmt.format(d) else isoDate
    }.getOrDefault(isoDate)
}

fun daysUntilIso(isoDate: String): Long? {
    if (isoDate.isBlank()) return null
    return runCatching {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val target = sdf.parse(isoDate) ?: return null
        val today = sdf.parse(todayIsoDate()) ?: return null
        TimeUnit.MILLISECONDS.toDays(target.time - today.time)
    }.getOrNull()
}

@Composable
fun StatusBadge(
    label: String,
    textColor: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, textColor.copy(alpha = 0.28f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun CompactSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    inputTestTag: String = "compact_search_input"
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }
    val isActive = isFocused || query.isNotEmpty()
    val containerColor = when {
        isFocused -> MaterialTheme.colorScheme.surfaceContainer
        query.isNotEmpty() -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        else -> MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val borderColor = when {
        isFocused -> MaterialTheme.colorScheme.primary
        query.isNotEmpty() -> MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
        else -> MaterialTheme.colorScheme.outline
    }
    val borderWidth = if (isFocused) 2.dp else if (query.isNotEmpty()) 1.5.dp else 1.dp

    Surface(
        color = containerColor,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier
            .height(40.dp)
            .clickable { focusRequester.requestFocus() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = if (isActive) "Buscador activo" else null,
                tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isFocused) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { isFocused = it.isFocused }
                        .testTag(inputTestTag)
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Limpiar búsqueda",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            } else if (isFocused) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { focusManager.clearFocus() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar búsqueda",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CompactFilterPill(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.height(32.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

data class SubTabOption(
    val label: String,
    val icon: ImageVector? = null,
    val iconPainter: Painter? = null
)

@Composable
fun CompactSubTabBar(
    options: List<SubTabOption>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, option ->
                val selected = index == selectedIndex
                val fg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                Surface(
                    onClick = { onSelect(index) },
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (option.iconPainter != null) {
                            Icon(
                                painter = option.iconPainter,
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        } else if (option.icon != null) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = fg,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RecordDisplayModeToggle(
    mode: RecordDisplayMode,
    onModeChange: (RecordDisplayMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.height(40.dp)
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            RecordDisplayMode.entries.forEach { option ->
                val selected = mode == option
                val icon = if (option == RecordDisplayMode.TARJETAS) {
                    Icons.Default.ViewAgenda
                } else {
                    Icons.AutoMirrored.Filled.FormatListBulleted
                }
                Surface(
                    onClick = { onModeChange(option) },
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .width(36.dp)
                        .testTag("display_mode_${option.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = option.label,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReproductiveBadge(statusRaw: String, modifier: Modifier = Modifier) {
    val status = ReproductiveStatus.fromRaw(statusRaw)
    val (fg, bg) = when (status) {
        ReproductiveStatus.VACIA -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceVariant
        ReproductiveStatus.INSEMINADA -> StatusInseminated to StatusInseminatedBg
        ReproductiveStatus.PRENADA -> StatusPregnancy to StatusPregnancyBg
        ReproductiveStatus.EN_PARTO -> StatusCalving to StatusCalvingBg
        ReproductiveStatus.NO_APLICA -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceVariant
    }
    StatusBadge(label = status.label, textColor = fg, backgroundColor = bg, modifier = modifier)
}

@Composable
fun InseminationResultBadge(resultRaw: String, modifier: Modifier = Modifier) {
    val result = InseminationResult.fromRaw(resultRaw)
    val (fg, bg) = when (result) {
        InseminationResult.PENDIENTE -> StatusWarning to StatusWarningBg
        InseminationResult.POSITIVA -> StatusHealthy to StatusHealthyBg
        InseminationResult.NEGATIVA -> StatusUrgent to StatusUrgentBg
    }
    StatusBadge(label = result.label, textColor = fg, backgroundColor = bg, modifier = modifier)
}

@Composable
fun PregnancyStatusBadge(statusRaw: String, modifier: Modifier = Modifier) {
    val status = PregnancyStatus.fromRaw(statusRaw)
    val (fg, bg) = when (status) {
        PregnancyStatus.ACTIVA -> StatusPregnancy to StatusPregnancyBg
        PregnancyStatus.PROXIMA_PARTO -> StatusCalving to StatusCalvingBg
        PregnancyStatus.FINALIZADA -> StatusHealthy to StatusHealthyBg
        PregnancyStatus.PERDIDA -> StatusUrgent to StatusUrgentBg
    }
    StatusBadge(label = status.label, textColor = fg, backgroundColor = bg, modifier = modifier)
}

@Composable
fun CalvingStatusBadge(statusRaw: String, modifier: Modifier = Modifier) {
    val status = CalvingStatus.fromRaw(statusRaw)
    val (fg, bg) = when (status) {
        CalvingStatus.EN_PROCESO -> StatusCalving to StatusCalvingBg
        CalvingStatus.COMPLETADO -> StatusHealthy to StatusHealthyBg
        CalvingStatus.ASISTIDO -> StatusInseminated to StatusInseminatedBg
    }
    StatusBadge(label = status.label, textColor = fg, backgroundColor = bg, modifier = modifier)
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    showIllustration: Boolean = true,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showIllustration) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_herd_1796293614397),
                    contentDescription = "Ilustración ganadera",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(MaterialTheme.shapes.medium)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Button(
                    onClick = onAction,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("empty_state_action_button")
                ) {
                    Text(actionLabel, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimalPickerField(
    animals: List<Animal>,
    selectedAnimal: Animal?,
    onSelect: (Animal) -> Unit,
    label: String = "Seleccionar animal",
    emptyHint: String = "Registra primero un animal en el Inventario.",
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    if (animals.isEmpty()) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.small,
            modifier = modifier.fillMaxWidth()
        ) {
            Text(
                text = emptyHint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(12.dp)
            )
        }
        return
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedAnimal?.let { "${formatAnimalLabel(it.arete, it.nombre)} (${it.raza})" } ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text("Toca para elegir del hato") },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Desplegar animales"
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .testTag("animal_picker_field")
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            animals.forEach { animal ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = formatAnimalLabel(animal.arete, animal.nombre),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${animal.raza} • ${animal.pesoActualKg} kg",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    onClick = {
                        onSelect(animal)
                        expanded = false
                    }
                )
            }
        }
    }
}

data class AnimalSelectionGroup(
    val id: String,
    val label: String,
    val animalIds: Set<String>
)

fun buildAnimalSelectionGroups(
    animals: List<Animal>,
    showReproGroups: Boolean = false
): List<AnimalSelectionGroup> {
    if (animals.isEmpty()) return emptyList()
    val groups = mutableListOf<AnimalSelectionGroup>()
    groups += AnimalSelectionGroup(
        id = "all",
        label = "Todos (${animals.size})",
        animalIds = animals.map { it.id }.toSet()
    )
    AnimalCategory.entries.forEach { category ->
        val matchingIds = animals.filter { it.categoria == category.name }.map { it.id }.toSet()
        if (matchingIds.isNotEmpty()) {
            groups += AnimalSelectionGroup(
                id = "cat_${category.name}",
                label = "${category.label} (${matchingIds.size})",
                animalIds = matchingIds
            )
        }
    }
    val engordeAnimals = animals.filter { it.categoria == AnimalCategory.ENGORDE.name }
    if (engordeAnimals.isNotEmpty()) {
        val propiosIds = engordeAnimals
            .filter { EngordeClassification.fromRaw(it.clasificacionEngorde) == EngordeClassification.PROPIOS }
            .map { it.id }
            .toSet()
        val negocioIds = engordeAnimals
            .filter { EngordeClassification.fromRaw(it.clasificacionEngorde) == EngordeClassification.NEGOCIO }
            .map { it.id }
            .toSet()
        if (propiosIds.isNotEmpty() && negocioIds.isNotEmpty()) {
            groups += AnimalSelectionGroup(
                id = "engorde_propios",
                label = "Engorde Propios (${propiosIds.size})",
                animalIds = propiosIds
            )
            groups += AnimalSelectionGroup(
                id = "engorde_negocio",
                label = "Engorde Negocio (${negocioIds.size})",
                animalIds = negocioIds
            )
        }
    }
    if (showReproGroups) {
        val vaciasIds = animals
            .filter { ReproductiveStatus.fromRaw(it.estadoReproductivo) == ReproductiveStatus.VACIA }
            .map { it.id }
            .toSet()
        if (vaciasIds.isNotEmpty()) {
            groups += AnimalSelectionGroup(
                id = "repro_vacias",
                label = "Vacías (${vaciasIds.size})",
                animalIds = vaciasIds
            )
        }
        val inseminadasIds = animals
            .filter { ReproductiveStatus.fromRaw(it.estadoReproductivo) == ReproductiveStatus.INSEMINADA }
            .map { it.id }
            .toSet()
        if (inseminadasIds.isNotEmpty()) {
            groups += AnimalSelectionGroup(
                id = "repro_inseminadas",
                label = "Inseminadas (${inseminadasIds.size})",
                animalIds = inseminadasIds
            )
        }
    }
    return groups
}

fun toggleGroupSelection(
    currentIds: Set<String>,
    groupIds: Set<String>
): Set<String> {
    if (groupIds.isEmpty()) return currentIds
    return if (groupIds.all { it in currentIds }) {
        currentIds - groupIds
    } else {
        currentIds + groupIds
    }
}

fun filterAnimalsForPicker(
    animals: List<Animal>,
    query: String
): List<Animal> {
    val q = query.trim().lowercase(Locale.getDefault())
    if (q.isEmpty()) return animals
    return animals.filter { animal ->
        animal.arete.lowercase(Locale.getDefault()).contains(q) ||
            animal.nombre.lowercase(Locale.getDefault()).contains(q) ||
            animal.raza.lowercase(Locale.getDefault()).contains(q) ||
            AnimalCategory.fromRaw(animal.categoria).label.lowercase(Locale.getDefault()).contains(q)
    }
}

@Composable
fun AnimalSelectionField(
    animals: List<Animal>,
    selectedAnimals: List<Animal>,
    onSelectionChange: (List<Animal>) -> Unit,
    singleLabel: String = "Seleccionar animal",
    groupLabel: String = "Seleccionar animales o grupo",
    emptyHint: String = "Registra primero un animal en el Inventario.",
    showReproGroupPresets: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (animals.isEmpty()) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.small,
            modifier = modifier.fillMaxWidth()
        ) {
            Text(
                text = emptyHint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(12.dp)
            )
        }
        return
    }

    var isGroupMode by remember { mutableStateOf(selectedAnimals.size > 1) }
    var searchQuery by remember { mutableStateOf("") }
    val selectedIdSet = remember(selectedAnimals) { selectedAnimals.map { it.id }.toSet() }
    val groups = remember(animals, showReproGroupPresets) {
        buildAnimalSelectionGroups(animals, showReproGroups = showReproGroupPresets)
    }
    val filteredAnimals = remember(animals, searchQuery) {
        filterAnimalsForPicker(animals, searchQuery)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompactSubTabBar(
            options = listOf(
                SubTabOption("Individual", Icons.Default.Person),
                SubTabOption("Grupo", Icons.Default.Groups)
            ),
            selectedIndex = if (isGroupMode) 1 else 0,
            onSelect = { idx ->
                val toGroup = idx == 1
                isGroupMode = toGroup
                if (!toGroup && selectedAnimals.size > 1) {
                    onSelectionChange(listOf(selectedAnimals.first()))
                }
            },
            modifier = Modifier.testTag("animal_selection_mode_tabs")
        )

        if (!isGroupMode) {
            if (animals.size > 8) {
                CompactSearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Filtrar lista por nombre, arete o raza...",
                    inputTestTag = "single_animal_search_input"
                )
            }
            val singleOptions = if (searchQuery.isBlank()) animals else filteredAnimals
            AnimalPickerField(
                animals = singleOptions,
                selectedAnimal = selectedAnimals.firstOrNull(),
                onSelect = { animal -> onSelectionChange(listOf(animal)) },
                label = singleLabel,
                emptyHint = if (searchQuery.isNotBlank()) "Sin coincidencias para \"$searchQuery\"." else emptyHint
            )
        } else {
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
                                text = groupLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${selectedAnimals.size} seleccionado(s) de ${animals.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selectedAnimals.isNotEmpty()) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.testTag("group_selection_count_text")
                            )
                        }
                        if (selectedAnimals.isNotEmpty()) {
                            TextButton(
                                onClick = { onSelectionChange(emptyList()) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("group_selection_clear_button")
                            ) {
                                Text("Limpiar")
                            }
                        }
                    }

                    if (groups.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            groups.forEach { group ->
                                val groupSelected = group.animalIds.isNotEmpty() &&
                                    group.animalIds.all { it in selectedIdSet }
                                CompactFilterPill(
                                    selected = groupSelected,
                                    label = group.label,
                                    onClick = {
                                        val nextIds = toggleGroupSelection(selectedIdSet, group.animalIds)
                                        onSelectionChange(animals.filter { it.id in nextIds })
                                    },
                                    modifier = Modifier.testTag("group_preset_${group.id}")
                                )
                            }
                        }
                    }

                    CompactSearchField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Buscar animal por arete, nombre o raza...",
                        inputTestTag = "group_animal_search_input"
                    )

                    if (filteredAnimals.isEmpty()) {
                        Text(
                            text = "Sin coincidencias para \"$searchQuery\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 216.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            filteredAnimals.forEachIndexed { idx, animal ->
                                val isChecked = animal.id in selectedIdSet
                                val categoryLabel = AnimalCategory.fromRaw(animal.categoria).label
                                val weightLabel = if (animal.pesoActualKg > 0.0) {
                                    String.format(Locale.US, "%.1f kg", animal.pesoActualKg)
                                } else {
                                    "Sin peso"
                                }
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
                                            val nextIds = if (isChecked) {
                                                selectedIdSet - animal.id
                                            } else {
                                                selectedIdSet + animal.id
                                            }
                                            onSelectionChange(animals.filter { it.id in nextIds })
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                        .testTag("group_animal_row_${animal.id}"),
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
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val sub = listOfNotNull(
                                            categoryLabel,
                                            animal.raza.takeIf { it.isNotBlank() },
                                            weightLabel
                                        ).joinToString(" • ")
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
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
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateFieldWithPicker(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null
) {
    var showPicker by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text("AAAA-MM-DD") },
        supportingText = if (supportingText != null) {
            { Text(supportingText) }
        } else null,
        singleLine = true,
        trailingIcon = {
            IconButton(onClick = { showPicker = true }) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = "Elegir fecha"
                )
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .clickable { showPicker = true }
    )

    if (showPicker) {
        val initialMillis = remember(value) {
            runCatching {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                sdf.parse(value)?.time
            }.getOrNull() ?: System.currentTimeMillis()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                            sdf.timeZone = TimeZone.getTimeZone("UTC")
                            onValueChange(sdf.format(Date(millis)))
                        }
                        showPicker = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun <T> EnumChipsRow(
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            FilterChip(
                selected = item == selected,
                onClick = { onSelect(item) },
                label = { Text(labelOf(item)) }
            )
        }
    }
}

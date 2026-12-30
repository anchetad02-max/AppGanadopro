package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AnimalCategory
import com.example.model.AnimalGenealogyReport
import com.example.model.AnimalSex
import com.example.model.InbreedingRiskLevel
import com.example.model.PedigreeNode
import com.example.model.PedigreeTreeData
import com.example.model.formatAnimalLabel
import com.example.model.resolveBullPurityDisplay
import com.example.ui.theme.AzureBlue
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.RanchBlue
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusHealthyBg
import com.example.ui.theme.StatusInseminated
import com.example.ui.theme.StatusInseminatedBg
import com.example.ui.theme.StatusPregnancy
import com.example.ui.theme.StatusUrgent
import com.example.ui.theme.StatusUrgentBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import java.util.Locale

private fun riskColors(risk: InbreedingRiskLevel): Pair<Color, Color> = when (risk) {
    InbreedingRiskLevel.NULA -> StatusHealthy to StatusHealthyBg
    InbreedingRiskLevel.BAJA -> StatusInseminated to StatusInseminatedBg
    InbreedingRiskLevel.MODERADA -> StatusWarning to StatusWarningBg
    InbreedingRiskLevel.ALTA -> StatusUrgent to StatusUrgentBg
}

private fun formatGeneticPct(value: Double): String = String.format(Locale.US, "%.1f%%", value)

@Composable
fun GenealogyReportCard(
    report: AnimalGenealogyReport,
    onSelectAnimal: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val (riskFg, riskBg) = riskColors(report.inbreedingRisk)
    var showAllMatings by remember(report.subject.id) { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large,
        modifier = modifier
            .fillMaxWidth()
            .testTag("genealogy_report_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = RoyalBlue.copy(alpha = 0.14f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AccountTree,
                            contentDescription = null,
                            tint = RoyalBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Árbol genealógico y consanguinidad",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            report.parentsAreRelated ->
                                "Padres con afinidad genética (${formatGeneticPct(report.parentsAffinityPercent)})"
                            report.pedigreeTree.hasRecordedParents ->
                                "Padres sin consanguinidad detectada"
                            else ->
                                "Registra madre y padre para trazar linaje completo"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Inbreeding KPI Summary
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Coeficiente de consanguinidad (F)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatGeneticPct(report.inbreedingPercent),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = riskFg,
                            modifier = Modifier.testTag("genealogy_inbreeding_percent")
                        )
                    }
                    Surface(
                        color = riskBg,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = report.inbreedingRisk.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = riskFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Visual Multi-generation Pedigree Tree
            PedigreeTreeDiagram(
                tree = report.pedigreeTree,
                subjectInbreedingRisk = report.inbreedingRisk,
                onSelectAnimal = onSelectAnimal
            )

            // Genetic Affinity With Relatives in Herd
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = "Afinidad genética en el hato (${report.relatives.size})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            if (report.relatives.isEmpty()) {
                Text(
                    text = "Sin familiares con linaje compartido en el inventario. Al asignar madre o padre a los animales se calculará la afinidad automática.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                report.relatives.forEach { rel ->
                    val (relFg, relBg) = riskColors(rel.riskLevel)
                    val isClickable = onSelectAnimal != null && rel.animal.id.isNotBlank()
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .then(
                                if (isClickable) {
                                    Modifier.clickable { onSelectAnimal?.invoke(rel.animal.id) }
                                } else Modifier
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = formatAnimalLabel(rel.animal.arete, rel.animal.nombre),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val relPurity = resolveBullPurityDisplay(rel.animal.nivelPureza)
                                    val relSub = listOfNotNull(
                                        rel.relationshipLabel,
                                        AnimalCategory.fromRaw(rel.animal.categoria).label,
                                        relPurity.takeIf { it.isNotBlank() }?.let { "Pureza $it" }
                                    ).joinToString(" • ")
                                    Text(
                                        text = relSub,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = relBg,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "Afinidad ${formatGeneticPct(rel.geneticAffinityPercent)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = relFg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { (rel.geneticAffinityPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                                color = relFg,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Text(
                                text = "Consanguinidad esperada en cría si se cruzan: ${formatGeneticPct(rel.expectedCalfInbreedingPercent)} (${rel.riskLevel.shortLabel})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Mating Compatibility Recommendations
            if (report.matingRecommendations.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Compatibilidad reproductiva recomendada",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                val visibleMatings = if (showAllMatings) {
                    report.matingRecommendations
                } else {
                    report.matingRecommendations.take(5)
                }
                visibleMatings.forEach { rec ->
                    val (recFg, recBg) = riskColors(rec.riskLevel)
                    val isClickable = onSelectAnimal != null && rec.candidate.id.isNotBlank()
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .then(
                                if (isClickable) {
                                    Modifier.clickable { onSelectAnimal?.invoke(rec.candidate.id) }
                                } else Modifier
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (rec.isRecommended) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = recFg,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = formatAnimalLabel(rec.candidate.arete, rec.candidate.nombre),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val candPurity = resolveBullPurityDisplay(rec.candidate.nivelPureza)
                                    val candSub = buildList {
                                        add(rec.relationshipLabel)
                                        if (rec.candidate.raza.isNotBlank()) add(rec.candidate.raza)
                                        if (candPurity.isNotBlank()) add("Pureza $candPurity")
                                    }.joinToString(" • ")
                                    Text(
                                        text = candSub,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (rec.expectedCalfPurityLabel.isNotBlank()) {
                                        Text(
                                            text = "Pureza est. cría: ${rec.expectedCalfPurityLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = RoyalBlue,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Surface(
                                color = recBg,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = if (rec.expectedCalfInbreedingPercent <= 0.001) {
                                        "Óptimo (0%)"
                                    } else {
                                        "Cría ${formatGeneticPct(rec.expectedCalfInbreedingPercent)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = recFg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
                if (report.matingRecommendations.size > 5) {
                    TextButton(
                        onClick = { showAllMatings = !showAllMatings },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(
                            if (showAllMatings) "Ver menos opciones"
                            else "Ver las ${report.matingRecommendations.size} opciones de cruce"
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PedigreeTreeDiagram(
    tree: PedigreeTreeData,
    subjectInbreedingRisk: InbreedingRiskLevel,
    onSelectAnimal: ((String) -> Unit)?
) {
    val lineColor = MaterialTheme.colorScheme.outline

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pedigree_tree_diagram")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (tree.hasRecordedGrandparents) {
                Text(
                    text = "Abuelos",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Maternal grandparents
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TreeCompactNodeBox(
                            roleLabel = "Abuela M.",
                            node = tree.maternalGrandmother,
                            accentColor = StatusPregnancy,
                            onSelectAnimal = onSelectAnimal,
                            modifier = Modifier.weight(1f)
                        )
                        TreeCompactNodeBox(
                            roleLabel = "Abuelo M.",
                            node = tree.maternalGrandfather,
                            accentColor = RoyalBlue,
                            onSelectAnimal = onSelectAnimal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // Paternal grandparents
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TreeCompactNodeBox(
                            roleLabel = "Abuela P.",
                            node = tree.paternalGrandmother,
                            accentColor = StatusPregnancy,
                            onSelectAnimal = onSelectAnimal,
                            modifier = Modifier.weight(1f)
                        )
                        TreeCompactNodeBox(
                            roleLabel = "Abuelo P.",
                            node = tree.paternalGrandfather,
                            accentColor = RoyalBlue,
                            onSelectAnimal = onSelectAnimal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                TwoPairToParentsConnector(lineColor = lineColor)
            }

            Text(
                text = "Padres",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TreeParentNodeBox(
                    roleLabel = "Madre (♀)",
                    node = tree.mother,
                    accentColor = StatusPregnancy,
                    onSelectAnimal = onSelectAnimal,
                    modifier = Modifier.weight(1f)
                )
                TreeParentNodeBox(
                    roleLabel = "Padre (♂)",
                    node = tree.father,
                    accentColor = RoyalBlue,
                    onSelectAnimal = onSelectAnimal,
                    modifier = Modifier.weight(1f)
                )
            }

            ParentsToSubjectConnector(lineColor = lineColor)

            val (subjectFg, subjectBg) = riskColors(subjectInbreedingRisk)
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.5.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(12.dp)
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Animal evaluado",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = tree.subject.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = tree.subject.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Surface(
                        color = subjectBg,
                        border = BorderStroke(1.dp, subjectFg.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "F ${formatGeneticPct(tree.subject.inbreedingPercent)}",
                            style = MonoCodeStyle,
                            color = subjectFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (tree.offspring.isNotEmpty()) {
                SubjectToOffspringConnector(lineColor = lineColor)
                Text(
                    text = "Descendencia directa (${tree.offspring.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tree.offspring.forEach { child ->
                        val isClickable = onSelectAnimal != null && child.animalId != null
                        val childAccent = if (child.sex == AnimalSex.HEMBRA) StatusPregnancy else AzureBlue
                        Surface(
                            color = childAccent.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, childAccent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .then(
                                    if (isClickable) {
                                        Modifier.clickable { child.animalId?.let { onSelectAnimal?.invoke(it) } }
                                    } else Modifier
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = child.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val childPurity = resolveBullPurityDisplay(child.purity)
                                val childMeta = buildList {
                                    add(if (child.sex == AnimalSex.HEMBRA) "Hija" else "Hijo")
                                    if (childPurity.isNotBlank()) add(childPurity)
                                    add("F ${formatGeneticPct(child.inbreedingPercent)}")
                                }.joinToString(" • ")
                                Text(
                                    text = childMeta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun TreeCompactNodeBox(
    roleLabel: String,
    node: PedigreeNode?,
    accentColor: Color,
    onSelectAnimal: ((String) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val isClickable = node?.animalId != null && onSelectAnimal != null
    Surface(
        color = if (node != null) accentColor.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .border(
                width = 1.dp,
                color = if (node != null) accentColor.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(8.dp)
            )
            .then(
                if (isClickable) {
                    Modifier.clickable { node?.animalId?.let { onSelectAnimal?.invoke(it) } }
                } else Modifier
            )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = roleLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (node != null) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = node?.label ?: "—",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (node != null) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (node != null && node.breed.isNotBlank()) {
                Text(
                    text = node.breed,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val purityDisp = node?.let { resolveBullPurityDisplay(it.purity) }.orEmpty()
            if (purityDisp.isNotBlank()) {
                Text(
                    text = purityDisp,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TreeParentNodeBox(
    roleLabel: String,
    node: PedigreeNode?,
    accentColor: Color,
    onSelectAnimal: ((String) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val isClickable = node?.animalId != null && onSelectAnimal != null
    Surface(
        color = if (node != null) accentColor.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .border(
                width = 1.dp,
                color = if (node != null) accentColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(10.dp)
            )
            .then(
                if (isClickable) {
                    Modifier.clickable { node?.animalId?.let { onSelectAnimal?.invoke(it) } }
                } else Modifier
            )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = roleLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (node != null) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = node?.label ?: "No registrado",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (node != null) FontWeight.Bold else FontWeight.Normal,
                color = if (node != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (node != null) {
                if (node.breed.isNotBlank()) {
                    Text(
                        text = "Raza: ${node.breed}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val purityDisp = resolveBullPurityDisplay(node.purity)
                if (purityDisp.isNotBlank()) {
                    Text(
                        text = "Pureza: $purityDisp",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (node.isRegisteredInHerd) {
                        "Afinidad ${formatGeneticPct(node.affinityPercent)} • F ${formatGeneticPct(node.inbreedingPercent)}"
                    } else {
                        node.subtitle
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TwoPairToParentsConnector(lineColor: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
    ) {
        val w = size.width
        val h = size.height
        val midY = h * 0.5f
        val stroke = 2.dp.toPx()

        // Left pair centers (~12.5% and ~37.5% -> merge to ~25%)
        val lm1 = w * 0.12f
        val lm2 = w * 0.37f
        val leftParentX = w * 0.245f
        drawLine(lineColor, Offset(lm1, 0f), Offset(lm1, midY), stroke, StrokeCap.Round)
        drawLine(lineColor, Offset(lm2, 0f), Offset(lm2, midY), stroke, StrokeCap.Round)
        drawLine(lineColor, Offset(lm1, midY), Offset(lm2, midY), stroke, StrokeCap.Round)
        drawLine(lineColor, Offset(leftParentX, midY), Offset(leftParentX, h), stroke, StrokeCap.Round)

        // Right pair centers (~63% and ~88% -> merge to ~75.5%)
        val rm1 = w * 0.63f
        val rm2 = w * 0.88f
        val rightParentX = w * 0.755f
        drawLine(lineColor, Offset(rm1, 0f), Offset(rm1, midY), stroke, StrokeCap.Round)
        drawLine(lineColor, Offset(rm2, 0f), Offset(rm2, midY), stroke, StrokeCap.Round)
        drawLine(lineColor, Offset(rm1, midY), Offset(rm2, midY), stroke, StrokeCap.Round)
        drawLine(lineColor, Offset(rightParentX, midY), Offset(rightParentX, h), stroke, StrokeCap.Round)
    }
}

@Composable
private fun ParentsToSubjectConnector(lineColor: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
    ) {
        val w = size.width
        val h = size.height
        val midY = h * 0.5f
        val leftX = w * 0.25f
        val rightX = w * 0.75f
        val centerX = w * 0.5f
        val stroke = 2.dp.toPx()

        drawLine(lineColor, Offset(leftX, 0f), Offset(leftX, midY), stroke, StrokeCap.Round)
        drawLine(lineColor, Offset(rightX, 0f), Offset(rightX, midY), stroke, StrokeCap.Round)
        drawLine(lineColor, Offset(leftX, midY), Offset(rightX, midY), stroke, StrokeCap.Round)
        drawLine(lineColor, Offset(centerX, midY), Offset(centerX, h), stroke, StrokeCap.Round)
    }
}

@Composable
private fun SubjectToOffspringConnector(lineColor: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(18.dp)
    ) {
        val centerX = size.width * 0.5f
        val stroke = 2.dp.toPx()
        drawLine(lineColor, Offset(centerX, 0f), Offset(centerX, size.height), stroke, StrokeCap.Round)
    }
}

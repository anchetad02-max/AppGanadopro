package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.AzureBlue
import com.example.ui.theme.PastureEmerald
import com.example.ui.theme.RanchGold
import com.example.ui.theme.SlateCyan
import com.example.ui.theme.StatusPregnancy
import kotlinx.coroutines.launch

private data class GuideTip(
    val icon: ImageVector,
    val title: String,
    val description: String
)

private data class GuidePage(
    val title: String,
    val subtitle: String,
    val accent: Color,
    val primaryIcon: ImageVector? = null,
    @DrawableRes val primaryDrawable: Int? = null,
    val secondaryIcon: ImageVector? = null,
    @DrawableRes val heroImageRes: Int? = null,
    val tips: List<GuideTip>
)

private val guidePages = listOf(
    GuidePage(
        title = "¡Bienvenido a GanadoPro!",
        subtitle = "Controla tu finca de forma sencilla desde el campo o desde tu casa.",
        accent = PastureEmerald,
        heroImageRes = R.drawable.img_ranch_hero_1796293614377,
        tips = listOf(
            GuideTip(
                icon = Icons.Default.VerifiedUser,
                title = "Tu hato separado y seguro",
                description = "Cada usuario ve únicamente sus propios animales y registros."
            ),
            GuideTip(
                icon = Icons.Default.CloudDone,
                title = "Funciona con o sin señal",
                description = "Registra datos en el campo sin internet y sincroniza al reconectarte."
            ),
            GuideTip(
                icon = Icons.Default.Security,
                title = "Confirmación antes de guardar",
                description = "Revisa cada cambio importante con Validar o Rechazar para evitar errores."
            )
        )
    ),
    GuidePage(
        title = "Tu hato y tus lotes",
        subtitle = "Organiza cada animal por categoría, sexo y potrero.",
        accent = AzureBlue,
        primaryIcon = Icons.Default.Pets,
        secondaryIcon = Icons.Default.Layers,
        tips = listOf(
            GuideTip(
                icon = Icons.Default.Menu,
                title = "Abre el menú lateral",
                description = "Toca el ícono de menú (≡) arriba a la izquierda para ir a Inventario o Distribución."
            ),
            GuideTip(
                icon = Icons.Default.AddCircle,
                title = "Añade con el botón +",
                description = "Registra arete, nombre, raza, fecha de nacimiento y categoría en segundos."
            ),
            GuideTip(
                icon = Icons.Default.Layers,
                title = "Agrupa por lotes",
                description = "Separa tus animales por potrero o etapa y cambia entre vista de tarjetas o lista."
            )
        )
    ),
    GuidePage(
        title = "Sanidad, baños y peso",
        subtitle = "Lleva al día el cuidado sanitario y el desarrollo de tu ganado.",
        accent = SlateCyan,
        primaryIcon = Icons.Default.Vaccines,
        secondaryIcon = Icons.Default.MonitorWeight,
        tips = listOf(
            GuideTip(
                icon = Icons.Default.Vaccines,
                title = "Vacunas y baños por fecha",
                description = "Cada fecha agrupa todos los animales atendidos para mantener la lista corta y clara."
            ),
            GuideTip(
                icon = Icons.Default.CalendarMonth,
                title = "Despliega para ver detalles",
                description = "Toca un grupo por fecha cuando quieras revisar qué animales se incluyeron."
            ),
            GuideTip(
                icon = Icons.Default.MonitorWeight,
                title = "Seguimiento de pesajes",
                description = "Anota pesos periódicos para controlar el engorde y detectar alertas a tiempo."
            )
        )
    ),
    GuidePage(
        title = "Reproducción y Banco de Semen",
        subtitle = "Controla servicios, preñeces, partos y tus pajuelas disponibles.",
        accent = StatusPregnancy,
        primaryDrawable = R.drawable.ic_cow_pregnant,
        secondaryIcon = Icons.Default.Science,
        tips = listOf(
            GuideTip(
                icon = Icons.Default.Science,
                title = "Ciclo reproductivo completo",
                description = "Registra inseminaciones, gestaciones y partos vinculados a cada hembra."
            ),
            GuideTip(
                icon = Icons.Default.AddAPhoto,
                title = "Fotos manuales optimizadas",
                description = "Sube la foto del toro al registrar la pajuela; se comprime automáticamente sin perder calidad."
            ),
            GuideTip(
                icon = Icons.Default.AddCircle,
                title = "Pajuelas usadas sin registrar",
                description = "Si usas una pajuela fuera del banco, verás un aviso con el botón Añadir al banco."
            )
        )
    ),
    GuidePage(
        title = "Herramientas cuando las necesites",
        subtitle = "Todo lo adicional está ordenado en el menú desplegable Herramientas.",
        accent = RanchGold,
        primaryIcon = Icons.Default.Tune,
        secondaryIcon = Icons.Default.Backup,
        tips = listOf(
            GuideTip(
                icon = Icons.Default.CalendarMonth,
                title = "Agenda y Google Drive",
                description = "Toca HERRAMIENTAS en el menú lateral para abrir tu Agenda o respaldar en Drive."
            ),
            GuideTip(
                icon = Icons.Default.DarkMode,
                title = "Modo claro u oscuro",
                description = "Cambia la apariencia desde Herramientas o desde Finca y cuenta según la luz del día."
            ),
            GuideTip(
                icon = Icons.Default.School,
                title = "Siempre disponible",
                description = "Puedes volver a abrir esta guía cuando quieras en Herramientas → Guía de uso."
            )
        )
    )
)

@Composable
fun OnboardingGuideSheet(
    onFinish: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { guidePages.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == guidePages.lastIndex

    BackHandler {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else {
            onFinish()
        }
    }

    Dialog(
        onDismissRequest = onFinish,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .heightIn(max = 680.dp)
                .testTag("onboarding_guide_sheet")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Header: step badge + skip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val activeAccent by animateColorAsState(
                        targetValue = guidePages[pagerState.currentPage].accent,
                        label = "guide_step_accent"
                    )
                    Surface(
                        color = activeAccent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "Paso ${pagerState.currentPage + 1} de ${guidePages.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = activeAccent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    TextButton(
                        onClick = onFinish,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_skip_button")
                    ) {
                        Text(
                            text = if (isLastPage) "Cerrar" else "Omitir",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                ) { pageIndex ->
                    GuidePageContent(page = guidePages[pageIndex])
                }

                // Dots + Navigation Controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(guidePages.size) { index ->
                            val isSelected = pagerState.currentPage == index
                            val dotWidth by animateDpAsState(
                                targetValue = if (isSelected) 24.dp else 8.dp,
                                label = "guide_dot_width"
                            )
                            val dotColor by animateColorAsState(
                                targetValue = if (isSelected) {
                                    guidePages[pagerState.currentPage].accent
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                label = "guide_dot_color"
                            )
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .height(8.dp)
                                    .width(dotWidth)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (pagerState.currentPage > 0) {
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("onboarding_prev_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Anterior")
                            }
                        } else {
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Button(
                            onClick = {
                                if (isLastPage) {
                                    onFinish()
                                } else {
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag(if (isLastPage) "onboarding_finish_button" else "onboarding_next_button")
                        ) {
                            Text(
                                text = if (isLastPage) "¡Empezar!" else "Siguiente",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = if (isLastPage) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuidePageContent(page: GuidePage) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (page.heroImageRes != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(page.heroImageRes),
                    contentDescription = "Ilustración de bienvenida a GanadoPro",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_ganado_logo_1796293614589),
                        contentDescription = "Logo de GanadoPro",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Text(
                        text = "GanadoPro",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        } else {
            Surface(
                color = page.accent.copy(alpha = 0.12f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, page.accent.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = page.accent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when {
                                page.primaryDrawable != null -> Icon(
                                    painter = painterResource(page.primaryDrawable),
                                    contentDescription = null,
                                    tint = page.accent,
                                    modifier = Modifier.size(34.dp)
                                )
                                page.primaryIcon != null -> Icon(
                                    imageVector = page.primaryIcon,
                                    contentDescription = null,
                                    tint = page.accent,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                    if (page.secondaryIcon != null) {
                        Spacer(Modifier.width(16.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = page.secondaryIcon,
                                    contentDescription = null,
                                    tint = page.accent,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = page.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = page.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            page.tips.forEach { tip ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = page.accent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = tip.icon,
                                    contentDescription = null,
                                    tint = page.accent,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = tip.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tip.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

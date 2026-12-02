package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.SkillLevel
import com.example.data.model.TrickCategory
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BailRed
import com.example.ui.theme.ConcreteDark
import com.example.ui.theme.ConcreteElevated
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GripTapeSurface
import com.example.ui.theme.HazardYellow
import com.example.ui.theme.MutedConcrete
import com.example.ui.theme.NeonLime
import com.example.ui.theme.SpecialOrange
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TrickPurple
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ArcadeTopBar(
    title: String,
    subtitle: String? = null,
    accentColor: Color = HazardYellow,
    onBack: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar",
                        tint = accentColor
                    )
                }
            }
            Column(modifier = Modifier.weight(1f).padding(start = if (onBack == null) 8.dp else 4.dp)) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                trailing()
            }
        }
        HazardStripeBar(accentColor = accentColor)
    }
}

@Composable
fun HazardStripeBar(
    accentColor: Color = HazardYellow,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(5.dp)
            .background(AsphaltBlack)
    ) {
        val stripeWidth = 18f
        var x = -size.height
        while (x < size.width + size.height) {
            val path = Path().apply {
                moveTo(x, size.height)
                lineTo(x + stripeWidth * 0.55f, size.height)
                lineTo(x + stripeWidth * 0.55f + size.height, 0f)
                lineTo(x + size.height, 0f)
                close()
            }
            drawPath(path = path, color = accentColor)
            x += stripeWidth
        }
    }
}

@Composable
fun ArcadeBadge(
    text: String,
    containerColor: Color,
    contentColor: Color = AsphaltBlack,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp),
        color = containerColor
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

fun categoryColor(category: TrickCategory): Color = when (category) {
    TrickCategory.SOLO -> HazardYellow
    TrickCategory.BORDA -> ElectricCyan
    TrickCategory.GRIND -> SpecialOrange
    TrickCategory.AEREO -> TrickPurple
    TrickCategory.TRANSITION -> NeonLime
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryMultiSelectRow(
    selectedCategories: Set<TrickCategory>,
    onToggleCategory: (TrickCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TrickCategory.entries.forEach { category ->
            val selected = category in selectedCategories
            val color = categoryColor(category)
            val bgColor by animateColorAsState(
                targetValue = if (selected) color else ConcreteElevated,
                label = "catBg"
            )
            val textColor = if (selected) AsphaltBlack else MutedConcrete
            val borderColor = if (selected) color else SteelBorder

            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
                    .clickable { onToggleCategory(category) }
                    .testTag("category_chip_${category.name.lowercase()}"),
                shape = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp),
                color = bgColor,
                border = BorderStroke(1.5.dp, borderColor)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = category.displayName.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = textColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun LevelSelectorRow(
    selectedLevels: Set<Int>,
    onToggleLevel: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SkillLevel.entries.forEach { skill ->
            val selected = skill.level in selectedLevels
            val accent = when (skill.level) {
                1, 2 -> NeonLime
                3 -> ElectricCyan
                else -> SpecialOrange
            }
            val bgColor by animateColorAsState(
                targetValue = if (selected) accent else ConcreteElevated,
                label = "lvlBg"
            )
            val fgColor = if (selected) AsphaltBlack else MaterialTheme.colorScheme.onSurface

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
                    .clickable { onToggleLevel(skill.level) }
                    .testTag("level_button_${skill.level}"),
                shape = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp),
                color = bgColor,
                border = BorderStroke(1.5.dp, if (selected) accent else SteelBorder)
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "N${skill.level}",
                        style = MaterialTheme.typography.titleMedium,
                        color = fgColor
                    )
                    Text(
                        text = when (skill.level) {
                            1, 2 -> "INICIAL"
                            3 -> "INTER"
                            else -> "AVANÇ"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) AsphaltBlack else MutedConcrete,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Interactive animated skateboard stage synced to mode selection.
 * As the user swipes/taps modes, the skateboard performs a spring-physics pop, flip, and grind!
 */
@Composable
fun SkateModeAnimatedStage(
    selectedIndex: Int,
    pageOffsetFraction: Float,
    accentColor: Color,
    modeTag: String,
    modifier: Modifier = Modifier
) {
    val trickBounce = remember { Animatable(0f) }
    val trickSpin = remember { Animatable(0f) }

    LaunchedEffect(selectedIndex) {
        trickBounce.snapTo(0f)
        trickSpin.snapTo(0f)
        trickBounce.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }
    LaunchedEffect(selectedIndex) {
        trickSpin.animateTo(
            targetValue = 360f,
            animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "skateLoop")
    val sparkPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spark"
    )
    val wheelSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wheel"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(172.dp)
            .clip(CutCornerShape(topStart = 16.dp, bottomEnd = 16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(ConcreteDark, ConcreteElevated, AsphaltBlack)
                )
            )
            .border(
                width = 1.5.dp,
                color = accentColor.copy(alpha = 0.65f),
                shape = CutCornerShape(topStart = 16.dp, bottomEnd = 16.dp)
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Background speed grid lines
            for (i in 1..4) {
                val y = h * (i / 5f)
                drawLine(
                    color = SteelBorder.copy(alpha = 0.35f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.5f
                )
            }

            // Halfpipe / Street rail geometry
            val railY = h * 0.72f
            val rampPath = Path().apply {
                moveTo(0f, h * 0.42f)
                quadraticTo(w * 0.14f, railY + 12f, w * 0.30f, railY)
                lineTo(w * 0.72f, railY)
                quadraticTo(w * 0.88f, railY + 12f, w, h * 0.40f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = rampPath,
                brush = Brush.verticalGradient(
                    colors = listOf(GripTapeSurface, AsphaltBlack),
                    startY = h * 0.40f,
                    endY = h
                )
            )

            // Glowing coping / grind rail along the deck
            drawLine(
                color = accentColor,
                start = Offset(w * 0.08f, railY - 2f),
                end = Offset(w * 0.92f, railY - 2f),
                strokeWidth = 6f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = accentColor.copy(alpha = 0.28f),
                start = Offset(w * 0.08f, railY - 2f),
                end = Offset(w * 0.92f, railY - 2f),
                strokeWidth = 16f,
                cap = StrokeCap.Round
            )

            // Mode position markers along the rail (5 spots)
            for (idx in 0..4) {
                val mx = w * (0.16f + idx * 0.17f)
                val isCurrent = idx == selectedIndex
                drawCircle(
                    color = if (isCurrent) accentColor else SteelBorder,
                    radius = if (isCurrent) 8f else 4.5f,
                    center = Offset(mx, railY + 18f)
                )
            }

            // Continuous board position along rail based on selectedIndex + live pager drag
            val continuousIdx = (selectedIndex + pageOffsetFraction).coerceIn(0f, 4f)
            val boardX = w * (0.16f + continuousIdx * 0.17f)

            // Parabolic ollie / kickflip arc height from trickBounce (0->1)
            val jumpProgress = trickBounce.value
            val popArc = sin(jumpProgress * PI).toFloat() * 58f
            val bobOffset = sin(sparkPhase * 2f * PI).toFloat() * 3f
            val boardCenterY = (railY - 22f) - popArc + bobOffset

            // Shadow on the concrete
            val shadowScale = (1f - (popArc / 95f)).coerceIn(0.45f, 1f)
            drawOval(
                color = Color.Black.copy(alpha = 0.45f * shadowScale),
                topLeft = Offset(boardX - 48f * shadowScale, railY + 4f),
                size = Size(96f * shadowScale, 12f * shadowScale)
            )

            // Speed trail / sparks behind the board
            for (s in 0..5) {
                val trailX = boardX - 28f - (s * 16f) - (sparkPhase * 18f)
                val trailY = boardCenterY + 12f + (sin((s + sparkPhase * 6f).toDouble()).toFloat() * 8f)
                drawCircle(
                    color = accentColor.copy(alpha = (1f - s / 6f) * 0.7f),
                    radius = (4.5f - s * 0.5f).coerceAtLeast(1.5f),
                    center = Offset(trailX, trailY)
                )
            }

            // Animated Skateboard (Deck + Trucks + Spinning Wheels)
            val spinAngle = trickSpin.value + (pageOffsetFraction * 28f)
            withTransform({
                translate(left = boardX, top = boardCenterY)
                rotate(degrees = spinAngle, pivot = Offset.Zero)
            }) {
                // Deck tail & nose curved silhouette
                val deckPath = Path().apply {
                    moveTo(-54f, -6f)
                    lineTo(-38f, 2f)
                    lineTo(38f, 2f)
                    lineTo(54f, -6f)
                    lineTo(50f, -13f)
                    lineTo(35f, -5f)
                    lineTo(-35f, -5f)
                    lineTo(-50f, -13f)
                    close()
                }
                drawPath(path = deckPath, color = accentColor)
                // Grip tape top stripe
                drawLine(
                    color = AsphaltBlack,
                    start = Offset(-36f, -4f),
                    end = Offset(36f, -4f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )

                // Trucks
                drawRect(
                    color = ChalkWhiteFallback,
                    topLeft = Offset(-30f, 2f),
                    size = Size(10f, 7f)
                )
                drawRect(
                    color = ChalkWhiteFallback,
                    topLeft = Offset(20f, 2f),
                    size = Size(10f, 7f)
                )

                // Spinning wheels
                listOf(-25f, 25f).forEach { wx ->
                    drawCircle(
                        color = ElectricCyan,
                        radius = 8.5f,
                        center = Offset(wx, 11f)
                    )
                    rotate(degrees = wheelSpin, pivot = Offset(wx, 11f)) {
                        drawLine(
                            color = AsphaltBlack,
                            start = Offset(wx - 5f, 11f),
                            end = Offset(wx + 5f, 11f),
                            strokeWidth = 2f
                        )
                    }
                }
            }
        }

        // Top HUD corner tag inside the skate stage
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArcadeBadge(
                text = modeTag,
                containerColor = accentColor,
                contentColor = AsphaltBlack
            )
            Text(
                text = "DESLIZE OU TOQUE PARA TROCAR",
                style = MaterialTheme.typography.labelSmall,
                color = MutedConcrete
            )
        }
    }
}

private val ChalkWhiteFallback = Color(0xFFF5F7FA)

@Composable
fun GyroOscilloscopeCanvas(
    gyroHistory: List<Float>,
    accelHistory: List<Float>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(118.dp)
            .clip(CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp))
            .background(AsphaltBlack)
            .border(1.dp, SteelBorder, CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp))
    ) {
        val w = size.width
        val h = size.height

        // Grid lines
        for (i in 1..3) {
            val y = h * (i / 4f)
            drawLine(
                color = SteelBorder.copy(alpha = 0.4f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1f
            )
        }

        fun drawSignal(samples: List<Float>, maxVal: Float, color: Color) {
            if (samples.size < 2) return
            val path = Path()
            val stepX = w / (samples.size - 1).coerceAtLeast(1)
            samples.forEachIndexed { idx, value ->
                val norm = (value / maxVal).coerceIn(0f, 1f)
                val x = idx * stepX
                val y = h - 10f - (norm * (h - 20f))
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )
        }

        drawSignal(accelHistory, 22f, ElectricCyan)
        drawSignal(gyroHistory, 12f, accentColor)
    }
}

package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import com.example.ui.theme.FreestylePink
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
    TrickCategory.FREESTYLE -> FreestylePink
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
 * Displays a mode-specific illustration with kinetic motion and a live THPS rail indicator.
 */
@Composable
fun SkateModeAnimatedStage(
    selectedIndex: Int,
    @DrawableRes imageResId: Int,
    accentColor: Color,
    modeTag: String,
    modeTitle: String,
    modeDetails: String,
    totalModes: Int = 4,
    onStageClick: (() -> Unit)? = null,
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
            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
        )
    }

    val animatedBoardIdx by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "boardIdx"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "skateLoop")
    val kenBurnsScale by infiniteTransition.animateFloat(
        initialValue = 1.02f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kenBurns"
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

    val cardShape = CutCornerShape(topStart = 16.dp, bottomEnd = 16.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(cardShape)
            .background(ConcreteDark)
            .border(
                width = 1.5.dp,
                color = accentColor.copy(alpha = 0.8f),
                shape = cardShape
            )
            .then(
                if (onStageClick != null) Modifier.clickable(onClick = onStageClick) else Modifier
            )
    ) {
        AnimatedContent(
            targetState = Triple(selectedIndex, imageResId, modeTitle),
            transitionSpec = {
                val forward = targetState.first >= initialState.first
                (slideInHorizontally(
                    animationSpec = tween(320, easing = FastOutSlowInEasing),
                    initialOffsetX = { if (forward) it / 3 else -it / 3 }
                ) + scaleIn(
                    initialScale = 0.94f,
                    animationSpec = tween(320)
                ) + fadeIn(animationSpec = tween(260))) togetherWith
                    (slideOutHorizontally(
                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                        targetOffsetX = { if (forward) -it / 4 else it / 4 }
                    ) + fadeOut(animationSpec = tween(220)))
            },
            label = "modeStageImage"
        ) { (_, resId, title) ->
            Image(
                painter = painterResource(id = resId),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = kenBurnsScale
                        scaleY = kenBurnsScale
                    }
            )
        }

        // Dark THPS vignette for legible HUD text & glowing rail
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to AsphaltBlack.copy(alpha = 0.52f),
                        0.45f to AsphaltBlack.copy(alpha = 0.25f),
                        0.78f to AsphaltBlack.copy(alpha = 0.82f),
                        1.0f to AsphaltBlack.copy(alpha = 0.95f)
                    )
                )
        )

        // Top HUD corner tag
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArcadeBadge(
                text = modeTag,
                containerColor = accentColor,
                contentColor = AsphaltBlack
            )
            Text(
                text = "TOQUE PARA ENTRAR",
                style = MaterialTheme.typography.labelSmall,
                color = ChalkWhiteFallback.copy(alpha = 0.85f)
            )
        }

        // Bottom HUD Mode Info + Kinetic Skateboard Rail Overlay
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = modeTitle,
                style = MaterialTheme.typography.titleLarge,
                color = ChalkWhiteFallback,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = modeDetails,
                style = MaterialTheme.typography.bodySmall,
                color = ChalkWhiteFallback.copy(alpha = 0.82f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
            ) {
                val w = size.width
                val railY = size.height * 0.65f
                val safeTotal = totalModes.coerceAtLeast(2)
                val maxIdx = (safeTotal - 1).coerceAtLeast(1)

                drawLine(
                    color = accentColor.copy(alpha = 0.35f),
                    start = Offset(w * 0.06f, railY),
                    end = Offset(w * 0.94f, railY),
                    strokeWidth = 10f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accentColor,
                    start = Offset(w * 0.06f, railY),
                    end = Offset(w * 0.94f, railY),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )

                for (idx in 0 until safeTotal) {
                    val mx = w * (0.14f + (idx.toFloat() / maxIdx) * 0.72f)
                    val isCurrent = idx == selectedIndex
                    drawCircle(
                        color = if (isCurrent) accentColor else SteelBorder,
                        radius = if (isCurrent) 6f else 3.5f,
                        center = Offset(mx, railY + 7f)
                    )
                }

                val continuousIdx = animatedBoardIdx.coerceIn(0f, maxIdx.toFloat())
                val boardX = w * (0.14f + (continuousIdx / maxIdx) * 0.72f)
                val popArc = sin(trickBounce.value * PI).toFloat() * 14f
                val boardCenterY = (railY - 9f) - popArc
                val spinAngle = trickSpin.value

                withTransform({
                    translate(left = boardX, top = boardCenterY)
                    rotate(degrees = spinAngle, pivot = Offset.Zero)
                }) {
                    val deckPath = Path().apply {
                        moveTo(-26f, -3f)
                        lineTo(-18f, 1.5f)
                        lineTo(18f, 1.5f)
                        lineTo(26f, -3f)
                        lineTo(24f, -6.5f)
                        lineTo(16f, -2.5f)
                        lineTo(-16f, -2.5f)
                        lineTo(-24f, -6.5f)
                        close()
                    }
                    drawPath(path = deckPath, color = accentColor)
                    listOf(-12f, 12f).forEach { wx ->
                        drawCircle(color = ElectricCyan, radius = 4f, center = Offset(wx, 5f))
                        rotate(degrees = wheelSpin, pivot = Offset(wx, 5f)) {
                            drawLine(
                                color = AsphaltBlack,
                                start = Offset(wx - 2.5f, 5f),
                                end = Offset(wx + 2.5f, 5f),
                                strokeWidth = 1.5f
                            )
                        }
                    }
                }
            }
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

package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.example.R
import com.example.ui.components.ArcadeBadge
import com.example.ui.components.HazardStripeBar
import com.example.ui.components.SkateModeAnimatedStage
import com.example.ui.navigation.Routes
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.ConcreteDark
import com.example.ui.theme.ConcreteElevated
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HazardYellow
import com.example.ui.theme.MutedConcrete
import com.example.ui.theme.NeonLime
import com.example.ui.theme.SpecialOrange
import com.example.ui.theme.SteelBorder
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

private data class SkateModeDeck(
    val number: String,
    val route: String,
    val tag: String,
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val details: String,
    val accent: Color,
    val icon: ImageVector,
    val badgeText: String,
    @DrawableRes val imageRes: Int
)

private val SKATE_MODES = listOf(
    SkateModeDeck(
        number = "01",
        route = Routes.TRAINING,
        tag = "MODO 01 • TREINO",
        title = "TREINO DE MANOBRAS",
        shortTitle = "TREINO",
        subtitle = "5 Níveis + Giroscópio",
        details = "Iniciais, intermediárias e avançadas com modo giroscópio integrado e gravação automática.",
        accent = HazardYellow,
        icon = Icons.Default.Bolt,
        badgeText = "NÍVEL 1-5",
        imageRes = R.drawable.img_mode_training
    ),
    SkateModeDeck(
        number = "02",
        route = Routes.GAME_OF_SKATE,
        tag = "MODO 02 • BATALHA",
        title = "GAME OF S.K.A.T.E.",
        shortTitle = "S.K.A.T.E.",
        subtitle = "Vs. Máquina ou Amigo",
        details = "Enfrente a CPU com nível ajustável ou marque letras e placar contra um amigo.",
        accent = ElectricCyan,
        icon = Icons.Default.SportsScore,
        badgeText = "1P / 2P",
        imageRes = R.drawable.img_mode_game_skate
    ),
    SkateModeDeck(
        number = "03",
        route = Routes.LINE_MODE,
        tag = "MODO 03 • COMBO",
        title = "MODO LINHA",
        shortTitle = "LINHA",
        subtitle = "2 a 6 Manobras • N1–N5",
        details = "Monte linhas aleatórias de 2 a 6 manobras escolhendo múltiplos níveis e categorias.",
        accent = SpecialOrange,
        icon = Icons.Default.Route,
        badgeText = "2x A 6x",
        imageRes = R.drawable.img_mode_line
    ),
    SkateModeDeck(
        number = "04",
        route = Routes.SESSIONS,
        tag = "MODO 04 • DIÁRIO",
        title = "REGISTRO DE SESSÕES",
        shortTitle = "SESSÕES",
        subtitle = "Resumos & Histórico",
        details = "Consulte o resumo automático de cada sessão realizada nos modos do app.",
        accent = NeonLime,
        icon = Icons.Default.CalendarMonth,
        badgeText = "RESUMOS",
        imageRes = R.drawable.img_mode_sessions
    )
)

@Composable
fun HomeScreen(
    isOfflineMode: Boolean,
    onNavigateToMode: (String) -> Unit
) {
    val userDisplayName = remember(isOfflineMode) {
        if (isOfflineMode) {
            "OFFLINE"
        } else {
            Firebase.auth.currentUser?.displayName?.substringBefore(" ")?.uppercase() ?: "SKATER"
        }
    }

    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    val activeMode = SKATE_MODES[selectedIndex.coerceIn(SKATE_MODES.indices)]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltBlack)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_skatepark_hero),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            contentScale = ContentScale.Crop,
            alpha = 0.22f
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, AsphaltBlack)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 540.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp)
        ) {
            // Top Arcade HUD Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ArcadeBadge(
                            text = if (isOfflineMode) "MODO OFFLINE" else "NUVEM GOOGLE",
                            containerColor = if (isOfflineMode) SpecialOrange else HazardYellow,
                            contentColor = AsphaltBlack
                        )
                        Text(
                            text = "OLÁ, $userDisplayName",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "SKATEPARK PRO",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                IconButton(
                    onClick = { onNavigateToMode(Routes.SETTINGS) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Configurações",
                        tint = HazardYellow
                    )
                }
            }

            HazardStripeBar(accentColor = activeMode.accent)
            Spacer(modifier = Modifier.height(10.dp))

            // Animated Mode-Specific Artwork Stage
            SkateModeAnimatedStage(
                selectedIndex = selectedIndex,
                imageResId = activeMode.imageRes,
                accentColor = activeMode.accent,
                modeTag = activeMode.tag,
                modeTitle = activeMode.title,
                modeDetails = activeMode.details,
                totalModes = SKATE_MODES.size,
                onStageClick = { onNavigateToMode(activeMode.route) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 4 Square Mode Selector Grid (all 4 visible on screen at once)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeSquareTile(
                        mode = SKATE_MODES[0],
                        isSelected = selectedIndex == 0,
                        onClick = {
                            if (selectedIndex == 0) {
                                onNavigateToMode(SKATE_MODES[0].route)
                            } else {
                                selectedIndex = 0
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ModeSquareTile(
                        mode = SKATE_MODES[1],
                        isSelected = selectedIndex == 1,
                        onClick = {
                            if (selectedIndex == 1) {
                                onNavigateToMode(SKATE_MODES[1].route)
                            } else {
                                selectedIndex = 1
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeSquareTile(
                        mode = SKATE_MODES[2],
                        isSelected = selectedIndex == 2,
                        onClick = {
                            if (selectedIndex == 2) {
                                onNavigateToMode(SKATE_MODES[2].route)
                            } else {
                                selectedIndex = 2
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ModeSquareTile(
                        mode = SKATE_MODES[3],
                        isSelected = selectedIndex == 3,
                        onClick = {
                            if (selectedIndex == 3) {
                                onNavigateToMode(SKATE_MODES[3].route)
                            } else {
                                selectedIndex = 3
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Drop-In Action CTA
            Button(
                onClick = { onNavigateToMode(activeMode.route) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(54.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("enter_mode_button"),
                shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = activeMode.accent,
                    contentColor = AsphaltBlack
                )
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "DROPAR: ${activeMode.title}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ModeSquareTile(
    mode: SkateModeDeck,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp)
    Surface(
        modifier = modifier
            .aspectRatio(1f)
            .minimumInteractiveComponentSize()
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("mode_tab_${mode.route}"),
        shape = shape,
        color = if (isSelected) ConcreteElevated else ConcreteDark,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) mode.accent else SteelBorder
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = mode.imageRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = if (isSelected) 0.34f else 0.16f,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                AsphaltBlack.copy(alpha = 0.45f),
                                AsphaltBlack.copy(alpha = 0.85f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CutCornerShape(4.dp),
                        color = if (isSelected) mode.accent else AsphaltBlack.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, mode.accent.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = mode.number,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) AsphaltBlack else mode.accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Icon(
                        imageVector = mode.icon,
                        contentDescription = null,
                        tint = mode.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = mode.shortTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (isSelected) mode.accent else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = mode.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedConcrete,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

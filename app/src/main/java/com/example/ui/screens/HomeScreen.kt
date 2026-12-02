package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Explore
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
import androidx.compose.runtime.remember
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
import com.example.ui.theme.TrickPurple
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private data class SkateModeDeck(
    val route: String,
    val tag: String,
    val title: String,
    val subtitle: String,
    val details: String,
    val accent: Color,
    val icon: ImageVector,
    val badgeText: String
)

private val SKATE_MODES = listOf(
    SkateModeDeck(
        route = Routes.TRAINING,
        tag = "MODO 01 • TREINO",
        title = "TREINO DE MANOBRAS",
        subtitle = "5 Níveis • Multi-Categoria",
        details = "Iniciais, intermediárias e avançadas em Solo, Borda, Grind, Aéreo e Transition. Registre acertos e erros.",
        accent = HazardYellow,
        icon = Icons.Default.Bolt,
        badgeText = "NÍVEL 1 AO 5"
    ),
    SkateModeDeck(
        route = Routes.GAME_OF_SKATE,
        tag = "MODO 02 • BATALHA",
        title = "GAME OF S.K.A.T.E.",
        subtitle = "Vs. Máquina ou Vs. Amigo",
        details = "Enfrente a CPU com nível ajustável e manobras aleatórias ou marque letras e placar contra um amigo.",
        accent = ElectricCyan,
        icon = Icons.Default.SportsScore,
        badgeText = "S-K-A-T-E"
    ),
    SkateModeDeck(
        route = Routes.LINE_MODE,
        tag = "MODO 03 • COMBO",
        title = "MODO LINHA (3x)",
        subtitle = "Sugestão Aleatória de Linha",
        details = "Gere uma linha de 3 manobras combinando o nível escolhido e múltiplas categorias da pista.",
        accent = SpecialOrange,
        icon = Icons.Default.Route,
        badgeText = "3 MANOBRAS"
    ),
    SkateModeDeck(
        route = Routes.SESSIONS,
        tag = "MODO 04 • DIÁRIO",
        title = "REGISTRO DE SESSÕES",
        subtitle = "Histórico Diário na Nuvem",
        details = "Consulte e salve os acertos e erros de cada manobra por dia de treino com estatísticas completas.",
        accent = NeonLime,
        icon = Icons.Default.CalendarMonth,
        badgeText = "CLOUD SYNC"
    ),
    SkateModeDeck(
        route = Routes.GYRO_TEST,
        tag = "MODO 05 • BETA LAB",
        title = "DETECTOR GIROSCÓPIO",
        subtitle = "Teste Automático no Bolso",
        details = "Selecione a manobra, coloque no bolso e o sensor analisa se o skate continuou andando (Acerto) ou parou (Erro).",
        accent = TrickPurple,
        icon = Icons.Default.Explore,
        badgeText = "MODO TESTE"
    )
)

@Composable
fun HomeScreen(
    isOfflineMode: Boolean,
    onNavigateToMode: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val userDisplayName = remember(isOfflineMode) {
        if (isOfflineMode) {
            "OFFLINE"
        } else {
            Firebase.auth.currentUser?.displayName?.substringBefore(" ")?.uppercase() ?: "SKATER"
        }
    }

    val pagerState = rememberPagerState(pageCount = { SKATE_MODES.size })
    val activeMode = SKATE_MODES[pagerState.currentPage]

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
                .height(260.dp),
            contentScale = ContentScale.Crop,
            alpha = 0.25f
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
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
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            // Top Arcade HUD Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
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
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "SKATEPARK PRO",
                        style = MaterialTheme.typography.headlineLarge,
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
            Spacer(modifier = Modifier.height(14.dp))

            // Animated Skateboard Ramp Stage synced to pager
            SkateModeAnimatedStage(
                selectedIndex = pagerState.currentPage,
                pageOffsetFraction = pagerState.currentPageOffsetFraction,
                accentColor = activeMode.accent,
                modeTag = activeMode.tag,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Swipeable Mode Deck Pager
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 24.dp),
                pageSpacing = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                val mode = SKATE_MODES[page]
                ModeDeckCard(
                    mode = mode,
                    isSelected = page == pagerState.currentPage,
                    onClick = { onNavigateToMode(mode.route) }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Skate-Board Selector Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(SKATE_MODES) { index, mode ->
                    val selected = index == pagerState.currentPage
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(index) }
                            }
                            .testTag("mode_tab_${mode.route}"),
                        shape = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp),
                        color = if (selected) mode.accent else ConcreteElevated,
                        border = BorderStroke(1.5.dp, if (selected) mode.accent else SteelBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = mode.icon,
                                contentDescription = null,
                                tint = if (selected) AsphaltBlack else mode.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = mode.title.substringBefore(" ("),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) AsphaltBlack else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Primary Drop-In Action CTA
            Button(
                onClick = { onNavigateToMode(activeMode.route) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(58.dp)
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
private fun ModeDeckCard(
    mode: SkateModeDeck,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp))
            .clickable(onClick = onClick)
            .testTag("mode_card_${mode.route}"),
        shape = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp),
        color = if (isSelected) ConcreteElevated else ConcreteDark,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) mode.accent else SteelBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = mode.icon,
                        contentDescription = null,
                        tint = mode.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = mode.subtitle.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = mode.accent
                    )
                }
                ArcadeBadge(
                    text = mode.badgeText,
                    containerColor = mode.accent.copy(alpha = 0.2f),
                    contentColor = mode.accent
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = mode.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = mode.details,
                style = MaterialTheme.typography.bodyMedium,
                color = MutedConcrete,
                minLines = 2,
                maxLines = 3
            )
        }
    }
}

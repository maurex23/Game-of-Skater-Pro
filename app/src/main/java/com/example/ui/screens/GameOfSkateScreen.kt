package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.SkateTrick
import com.example.ui.components.ArcadeBadge
import com.example.ui.components.ArcadeTopBar
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BailRed
import com.example.ui.theme.ConcreteDark
import com.example.ui.theme.ConcreteElevated
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HazardYellow
import com.example.ui.theme.MutedConcrete
import com.example.ui.theme.NeonLime
import com.example.ui.theme.SpecialOrange
import com.example.ui.theme.SteelBorder
import com.example.ui.viewmodel.CpuDifficulty
import com.example.ui.viewmodel.CpuTurnPhase
import com.example.ui.viewmodel.GameOfSkateSubMode
import com.example.ui.viewmodel.GameOfSkateUiState
import com.example.ui.viewmodel.GameOfSkateViewModel

@Composable
fun GameOfSkateScreen(
    viewModel: GameOfSkateViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        containerColor = AsphaltBlack,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            ArcadeTopBar(
                title = "Game of S.K.A.T.E.",
                subtitle = if (uiState.subMode == GameOfSkateSubMode.VS_CPU) {
                    "Contra a Máquina • ${uiState.difficulty.label}"
                } else {
                    "Placar Local • 2 Jogadores"
                },
                accentColor = ElectricCyan,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Sub-mode tabs
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SubModeTabButton(
                            title = "VS. MÁQUINA",
                            selected = uiState.subMode == GameOfSkateSubMode.VS_CPU,
                            onClick = { viewModel.selectSubMode(GameOfSkateSubMode.VS_CPU) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gos_tab_cpu")
                        )
                        SubModeTabButton(
                            title = "VS. AMIGO",
                            selected = uiState.subMode == GameOfSkateSubMode.VS_FRIEND,
                            onClick = { viewModel.selectSubMode(GameOfSkateSubMode.VS_FRIEND) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gos_tab_friend")
                        )
                    }
                }

                if (uiState.subMode == GameOfSkateSubMode.VS_CPU) {
                    // Difficulty selector
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "DIFICULDADE DA MÁQUINA",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CpuDifficulty.entries.forEach { diff ->
                                    val selected = uiState.difficulty == diff
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(CutCornerShape(6.dp))
                                            .clickable { viewModel.startNewCpuMatch(diff) }
                                            .testTag("cpu_diff_${diff.name.lowercase()}"),
                                        shape = CutCornerShape(6.dp),
                                        color = if (selected) HazardYellow else ConcreteElevated,
                                        border = BorderStroke(1.dp, if (selected) HazardYellow else SteelBorder)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = diff.label.substringBefore(" "),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) AsphaltBlack else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Scoreboard
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SkateLettersRow(
                                playerName = "VOCÊ",
                                lettersCount = uiState.playerLetters,
                                accent = HazardYellow,
                                isActiveTurn = uiState.cpuTurnPhase == CpuTurnPhase.PLAYER_SET_CHOOSE
                            )
                            SkateLettersRow(
                                playerName = "MÁQUINA (CPU)",
                                lettersCount = uiState.cpuLetters,
                                accent = ElectricCyan,
                                isActiveTurn = uiState.cpuTurnPhase == CpuTurnPhase.PLAYER_DEFEND ||
                                    uiState.cpuTurnPhase == CpuTurnPhase.CPU_SET_TRICK
                            )
                        }
                    }

                    // Active CPU Turn Panel
                    item {
                        CpuTurnPanel(
                            uiState = uiState,
                            onDefend = viewModel::onPlayerDefendResult,
                            onSetAttempt = viewModel::onPlayerAttemptSetTrick,
                            onRerollOptions = viewModel::rerollPlayerTrickOptions,
                            onNewMatch = { viewModel.startNewCpuMatch() }
                        )
                    }

                    // Embedded Session Summary (Vs. CPU)
                    item {
                        val hasActivity = uiState.activeCpuSessionId != null && uiState.loggedTricks.isNotEmpty()
                        val executed = uiState.loggedTricks.values
                            .filter { it.hits > 0 || it.misses > 0 }
                            .sortedByDescending { it.hits + it.misses }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = ConcreteDark,
                            border = BorderStroke(1.5.dp, if (hasActivity) NeonLime else SteelBorder),
                            shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "RESUMO DA SESSÃO • VS. MÁQUINA",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (hasActivity) NeonLime else MutedConcrete
                                    )
                                    ArcadeBadge(
                                        text = if (hasActivity) {
                                            uiState.cpuAutoSaveStatus?.uppercase() ?: "GRAVADO AUTO"
                                        } else {
                                            "AGUARDANDO 1º LANCE"
                                        },
                                        containerColor = if (hasActivity) NeonLime.copy(alpha = 0.2f) else ConcreteElevated,
                                        contentColor = if (hasActivity) NeonLime else MutedConcrete
                                    )
                                }
                                if (hasActivity) {
                                    Text(
                                        text = "Placar: Você (${GameOfSkateViewModel.formatLetters(uiState.playerLetters)}) x " +
                                            "CPU (${GameOfSkateViewModel.formatLetters(uiState.cpuLetters)}) • " +
                                            (uiState.winnerLabel ?: "Partida em andamento"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = executed.joinToString(" • ") { "${it.trick.name}: ${it.hits}A/${it.misses}E" },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ElectricCyan
                                    )
                                } else {
                                    Text(
                                        text = "Ao executar sua primeira manobra contra a máquina, a partida e as manobras passam a ser gravadas automaticamente.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedConcrete
                                    )
                                }
                            }
                        }
                    }

                    // History
                    if (uiState.matchHistory.isNotEmpty()) {
                        item {
                            Text(
                                text = "LANCES DA PARTIDA",
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedConcrete
                            )
                        }
                        items(uiState.matchHistory) { ev ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = ConcreteDark,
                                border = BorderStroke(
                                    1.dp,
                                    if (ev.isPositive) NeonLime.copy(alpha = 0.5f) else BailRed.copy(alpha = 0.5f)
                                ),
                                shape = CutCornerShape(8.dp)
                            ) {
                                Text(
                                    text = ev.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                } else {
                    // VS. FRIEND SCOREBOARD
                    item {
                        FriendScoreboardSection(
                            uiState = uiState,
                            onUpdateNames = viewModel::updateFriendNames,
                            onAddLetter = viewModel::addLetterToFriend,
                            onToggleTurn = viewModel::toggleFriendTurn,
                            onUndo = viewModel::undoFriendLetter,
                            onSuggestTrick = viewModel::suggestFriendTrick,
                            onReset = viewModel::resetFriendMatch
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubModeTabButton(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp))
            .clickable(onClick = onClick),
        shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
        color = if (selected) ElectricCyan else ConcreteElevated,
        border = BorderStroke(1.5.dp, if (selected) ElectricCyan else SteelBorder)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) AsphaltBlack else MutedConcrete
            )
        }
    }
}

@Composable
private fun SkateLettersRow(
    playerName: String,
    lettersCount: Int,
    accent: Color,
    isActiveTurn: Boolean = false
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ConcreteElevated,
        border = BorderStroke(if (isActiveTurn) 2.dp else 1.dp, if (isActiveTurn) accent else SteelBorder),
        shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = playerName.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = accent
                )
                if (isActiveTurn) {
                    ArcadeBadge(
                        text = "VEZ DE PUXAR",
                        containerColor = accent,
                        contentColor = AsphaltBlack
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameOfSkateViewModel.SKATE_LETTERS.forEachIndexed { idx, letter ->
                    val hasLetter = idx < lettersCount
                    Surface(
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = CutCornerShape(6.dp),
                        color = if (hasLetter) BailRed else AsphaltBlack,
                        border = BorderStroke(1.5.dp, if (hasLetter) BailRed else SteelBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = letter.toString(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (hasLetter) AsphaltBlack else MutedConcrete.copy(alpha = 0.45f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CpuTurnPanel(
    uiState: GameOfSkateUiState,
    onDefend: (Boolean) -> Unit,
    onSetAttempt: (SkateTrick, Boolean) -> Unit,
    onRerollOptions: () -> Unit,
    onNewMatch: () -> Unit
) {
    var pickedTrick by remember(uiState.playerTrickOptions, uiState.playerSetTrick) {
        mutableStateOf(uiState.playerSetTrick ?: uiState.playerTrickOptions.firstOrNull())
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ConcreteDark,
        border = BorderStroke(2.dp, HazardYellow),
        shape = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (uiState.cpuTurnPhase) {
                CpuTurnPhase.PLAYER_DEFEND -> {
                    val trick = uiState.activeTrick
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArcadeBadge(
                            text = "DEFENDA (${uiState.defenseTriesLeft} TENT.)",
                            containerColor = SpecialOrange,
                            contentColor = AsphaltBlack
                        )
                        ArcadeBadge(
                            text = "PARA PUXAR: ${uiState.playerDefendStreak}/2",
                            containerColor = if (uiState.playerDefendStreak >= 1) NeonLime else ConcreteElevated,
                            contentColor = if (uiState.playerDefendStreak >= 1) AsphaltBlack else MutedConcrete
                        )
                    }
                    Text(
                        text = trick?.name?.uppercase() ?: "MANOBRA",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (trick != null) {
                        Text(
                            text = trick.tip,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedConcrete
                        )
                    }
                    Text(
                        text = if (uiState.playerDefendStreak == 1) {
                            "1/2 concluído! Acerte esta manobra da Máquina para passar a puxar."
                        } else {
                            "Acerte 2 manobras seguidas da Máquina para passar a puxar."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (uiState.playerDefendStreak == 1) NeonLime else ElectricCyan
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onDefend(true) },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("gos_defend_hit"),
                            shape = CutCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonLime,
                                contentColor = AsphaltBlack
                            )
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("ACERTEI", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = { onDefend(false) },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("gos_defend_miss"),
                            shape = CutCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BailRed,
                                contentColor = AsphaltBlack
                            )
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("ERREI", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                CpuTurnPhase.PLAYER_SET_CHOOSE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArcadeBadge(
                            text = "SUA VEZ DE PUXAR",
                            containerColor = NeonLime,
                            contentColor = AsphaltBlack
                        )
                        OutlinedButton(
                            onClick = onRerollOptions,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                            shape = CutCornerShape(6.dp),
                            border = BorderStroke(1.dp, ElectricCyan)
                        ) {
                            Icon(Icons.Default.Casino, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("SORTEAR", color = ElectricCyan, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    ArcadeBadge(
                        text = "MESMA MANOBRA: ${uiState.playerConsecutiveHits}/2",
                        containerColor = if (uiState.playerConsecutiveHits == 1) HazardYellow else ConcreteElevated,
                        contentColor = if (uiState.playerConsecutiveHits == 1) AsphaltBlack else MutedConcrete
                    )

                    val lockedTrick = uiState.playerSetTrick
                    val isMatchingLocked = uiState.playerConsecutiveHits == 1 &&
                        lockedTrick != null &&
                        pickedTrick?.id == lockedTrick.id
                    Text(
                        text = when {
                            isMatchingLocked && lockedTrick != null ->
                                "1/2 em ${lockedTrick.name}! Acerte ${lockedTrick.name} de novo para dar 1 letra na Máquina."
                            uiState.playerConsecutiveHits == 1 && lockedTrick != null ->
                                "Você tem 1/2 em ${lockedTrick.name}. Trocar de manobra reinicia a sequência para 1/2."
                            else ->
                                "Escolha uma manobra e acerte 2x seguidas para a Máquina ganhar 1 letra (se errar, ela puxa)."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = when {
                            isMatchingLocked -> NeonLime
                            uiState.playerConsecutiveHits == 1 -> SpecialOrange
                            else -> MutedConcrete
                        }
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.playerTrickOptions.forEach { option ->
                            val selected = pickedTrick?.id == option.id
                            val hasStreak = uiState.playerConsecutiveHits == 1 &&
                                uiState.playerSetTrick?.id == option.id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CutCornerShape(6.dp))
                                    .clickable { pickedTrick = option }
                                    .testTag("gos_set_option_${option.id}"),
                                shape = CutCornerShape(6.dp),
                                color = if (selected) HazardYellow.copy(alpha = 0.2f) else ConcreteElevated,
                                border = BorderStroke(1.5.dp, if (selected) HazardYellow else SteelBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = option.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) HazardYellow else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (hasStreak) "1/2 • Nív. ${option.level}" else "Nív. ${option.level}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (hasStreak) NeonLime else MutedConcrete
                                    )
                                }
                            }
                        }
                    }

                    val targetTrick = pickedTrick
                    if (targetTrick != null) {
                        val hitLabel = if (isMatchingLocked) "MANDEI (2/2)!" else "MANDEI!"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onSetAttempt(targetTrick, true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("gos_set_hit"),
                                shape = CutCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonLime, contentColor = AsphaltBlack)
                            ) {
                                Text(hitLabel, style = MaterialTheme.typography.labelLarge)
                            }
                            Button(
                                onClick = { onSetAttempt(targetTrick, false) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("gos_set_miss"),
                                shape = CutCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BailRed, contentColor = AsphaltBlack)
                            ) {
                                Text("ERREI", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                CpuTurnPhase.MATCH_OVER -> {
                    ArcadeBadge(
                        text = "FIM DE JOGO",
                        containerColor = HazardYellow,
                        contentColor = AsphaltBlack
                    )
                    Text(
                        text = uiState.winnerLabel ?: "Partida Encerrada",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Button(
                        onClick = onNewMatch,
                        modifier = Modifier.fillMaxWidth().height(50.dp).minimumInteractiveComponentSize(),
                        shape = CutCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = AsphaltBlack)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("REVANCHE (NOVA SESSÃO)", style = MaterialTheme.typography.labelLarge)
                    }
                }

                CpuTurnPhase.CPU_SET_TRICK -> {
                    Text(
                        text = "Máquina preparando manobra...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MutedConcrete
                    )
                }
            }
        }
    }
}

@Composable
private fun FriendScoreboardSection(
    uiState: GameOfSkateUiState,
    onUpdateNames: (String, String) -> Unit,
    onAddLetter: (Int) -> Unit,
    onToggleTurn: () -> Unit,
    onUndo: () -> Unit,
    onSuggestTrick: () -> Unit,
    onReset: () -> Unit
) {
    var name1 by remember(uiState.friend1Name) { mutableStateOf(uiState.friend1Name) }
    var name2 by remember(uiState.friend2Name) { mutableStateOf(uiState.friend2Name) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = name1,
                onValueChange = {
                    name1 = it
                    onUpdateNames(it, name2)
                },
                label = { Text("Skater 1") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = HazardYellow,
                    unfocusedBorderColor = SteelBorder
                )
            )
            OutlinedTextField(
                value = name2,
                onValueChange = {
                    name2 = it
                    onUpdateNames(name1, it)
                },
                label = { Text("Skater 2") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = SteelBorder
                )
            )
        }

        SkateLettersRow(
            playerName = uiState.friend1Name,
            lettersCount = uiState.friend1Letters,
            accent = HazardYellow,
            isActiveTurn = uiState.friendTurn == 1 && uiState.friendWinner == null
        )

        SkateLettersRow(
            playerName = uiState.friend2Name,
            lettersCount = uiState.friend2Letters,
            accent = ElectricCyan,
            isActiveTurn = uiState.friendTurn == 2 && uiState.friendWinner == null
        )

        if (uiState.friendWinner != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = NeonLime.copy(alpha = 0.16f),
                border = BorderStroke(2.dp, NeonLime),
                shape = CutCornerShape(10.dp)
            ) {
                Text(
                    text = "CAMPEÃO: ${uiState.friendWinner?.uppercase()}!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = NeonLime,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { onAddLetter(1) },
                enabled = uiState.friendWinner == null,
                modifier = Modifier.weight(1f).height(52.dp).minimumInteractiveComponentSize().testTag("friend_p1_letter"),
                shape = CutCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HazardYellow, contentColor = AsphaltBlack)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("LETRA P1", style = MaterialTheme.typography.labelLarge)
            }
            Button(
                onClick = { onAddLetter(2) },
                enabled = uiState.friendWinner == null,
                modifier = Modifier.weight(1f).height(52.dp).minimumInteractiveComponentSize().testTag("friend_p2_letter"),
                shape = CutCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = AsphaltBlack)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("LETRA P2", style = MaterialTheme.typography.labelLarge)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onToggleTurn,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                shape = CutCornerShape(8.dp),
                border = BorderStroke(1.dp, SteelBorder)
            ) {
                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.width(4.dp))
                Text("VEZ", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                onClick = onUndo,
                enabled = uiState.friendUndoStack.isNotEmpty(),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                shape = CutCornerShape(8.dp),
                border = BorderStroke(1.dp, SteelBorder)
            ) {
                Icon(Icons.Default.Undo, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.width(4.dp))
                Text("DESFAZER", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                onClick = onReset,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                shape = CutCornerShape(8.dp),
                border = BorderStroke(1.dp, BailRed)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = BailRed)
                Spacer(Modifier.width(4.dp))
                Text("ZERAR", color = BailRed, style = MaterialTheme.typography.labelSmall)
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = ConcreteDark,
            border = BorderStroke(1.dp, SteelBorder),
            shape = CutCornerShape(10.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SUGESTÃO DE MANOBRA",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedConcrete
                    )
                    Text(
                        text = uiState.friendSuggestedTrick?.name ?: "Toque em sortear se precisar de ideia",
                        style = MaterialTheme.typography.titleMedium,
                        color = HazardYellow
                    )
                }
                OutlinedButton(
                    onClick = onSuggestTrick,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                    shape = CutCornerShape(8.dp),
                    border = BorderStroke(1.dp, HazardYellow)
                ) {
                    Icon(Icons.Default.Casino, contentDescription = null, tint = HazardYellow)
                }
            }
        }

        // Embedded Session Summary (Vs. Friend)
        val hasFriendActivity = uiState.activeFriendSessionId != null
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = ConcreteDark,
            border = BorderStroke(1.5.dp, if (hasFriendActivity) NeonLime else SteelBorder),
            shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RESUMO DA SESSÃO • VS. AMIGO",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (hasFriendActivity) NeonLime else MutedConcrete
                    )
                    ArcadeBadge(
                        text = if (hasFriendActivity) {
                            uiState.friendAutoSaveStatus?.uppercase() ?: "GRAVADO AUTO"
                        } else {
                            "AGUARDANDO 1ª LETRA"
                        },
                        containerColor = if (hasFriendActivity) NeonLime.copy(alpha = 0.2f) else ConcreteElevated,
                        contentColor = if (hasFriendActivity) NeonLime else MutedConcrete
                    )
                }
                if (hasFriendActivity) {
                    Text(
                        text = "${uiState.friend1Name} (${GameOfSkateViewModel.formatLetters(uiState.friend1Letters)}) x " +
                            "${uiState.friend2Name} (${GameOfSkateViewModel.formatLetters(uiState.friend2Letters)}) • " +
                            (uiState.friendWinner?.let { "Campeão: $it" } ?: "Em andamento"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                } else {
                    Text(
                        text = "Assim que você marcar a primeira letra no placar, o resumo do duelo é gravado automaticamente.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedConcrete
                    )
                }
            }
        }
    }
}

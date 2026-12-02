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
import androidx.compose.material.icons.filled.Save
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
                                accent = HazardYellow
                            )
                            SkateLettersRow(
                                playerName = "MÁQUINA (CPU)",
                                lettersCount = uiState.cpuLetters,
                                accent = ElectricCyan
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
                            onNewMatch = { viewModel.startNewCpuMatch() },
                            onSaveSession = viewModel::saveCpuTricksToSession
                        )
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
    onNewMatch: () -> Unit,
    onSaveSession: () -> Unit
) {
    var pickedTrick by remember(uiState.playerTrickOptions) {
        mutableStateOf(uiState.playerTrickOptions.firstOrNull())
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
                    ArcadeBadge(
                        text = "DEFENDA A MANOBRA (${uiState.defenseTriesLeft} TENTATIVA)",
                        containerColor = SpecialOrange,
                        contentColor = AsphaltBlack
                    )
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

                    Text(
                        text = "Escolha uma manobra para mandar na base:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedConcrete
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.playerTrickOptions.forEach { option ->
                            val selected = pickedTrick?.id == option.id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CutCornerShape(6.dp))
                                    .clickable { pickedTrick = option },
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
                                        text = "Nív. ${option.level}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedConcrete
                                    )
                                }
                            }
                        }
                    }

                    val targetTrick = pickedTrick
                    if (targetTrick != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onSetAttempt(targetTrick, true) },
                                modifier = Modifier.weight(1f).height(50.dp).minimumInteractiveComponentSize(),
                                shape = CutCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonLime, contentColor = AsphaltBlack)
                            ) {
                                Text("MANDEI!", style = MaterialTheme.typography.labelLarge)
                            }
                            Button(
                                onClick = { onSetAttempt(targetTrick, false) },
                                modifier = Modifier.weight(1f).height(50.dp).minimumInteractiveComponentSize(),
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onNewMatch,
                            modifier = Modifier.weight(1f).height(50.dp).minimumInteractiveComponentSize(),
                            shape = CutCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = AsphaltBlack)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("REVANCHE", style = MaterialTheme.typography.labelLarge)
                        }
                        if (uiState.loggedTricks.isNotEmpty()) {
                            Button(
                                onClick = onSaveSession,
                                enabled = !uiState.isSaving,
                                modifier = Modifier.weight(1f).height(50.dp).minimumInteractiveComponentSize(),
                                shape = CutCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonLime, contentColor = AsphaltBlack)
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("SALVAR", style = MaterialTheme.typography.labelLarge)
                            }
                        }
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
    }
}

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.SkillLevel
import com.example.ui.components.ArcadeBadge
import com.example.ui.components.ArcadeTopBar
import com.example.ui.components.CategoryMultiSelectRow
import com.example.ui.components.categoryColor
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
import com.example.ui.viewmodel.LineModeViewModel
import com.example.ui.viewmodel.LineSlot

@Composable
fun LineModeScreen(
    viewModel: LineModeViewModel,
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
                title = "Modo Linha (3x)",
                subtitle = "Combo de 3 Manobras • Nível ${uiState.selectedLevel}",
                accentColor = SpecialOrange,
                onBack = onBack,
                trailing = {
                    ArcadeBadge(
                        text = "${uiState.totalLinePoints} PTS",
                        containerColor = SpecialOrange,
                        contentColor = AsphaltBlack
                    )
                }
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
                // Level picker 1..5
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "NÍVEL DA LINHA (1 A 5)",
                            style = MaterialTheme.typography.labelMedium,
                            color = SpecialOrange
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SkillLevel.entries.forEach { skill ->
                                val selected = uiState.selectedLevel == skill.level
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(CutCornerShape(6.dp))
                                        .clickable { viewModel.selectLevel(skill.level) }
                                        .testTag("line_level_${skill.level}"),
                                    shape = CutCornerShape(6.dp),
                                    color = if (selected) SpecialOrange else ConcreteElevated,
                                    border = BorderStroke(1.5.dp, if (selected) SpecialOrange else SteelBorder)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "N${skill.level}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (selected) AsphaltBlack else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Multi-select categories
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "TIPOS DE MANOBRA NA LINHA",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                        CategoryMultiSelectRow(
                            selectedCategories = uiState.selectedCategories,
                            onToggleCategory = viewModel::toggleCategory
                        )
                    }
                }

                // Combo Line HUD Header
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = ConcreteDark,
                        border = BorderStroke(1.5.dp, SpecialOrange),
                        shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "LINHA DA SESSÃO (3 MANOBRAS)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SpecialOrange
                                )
                                Text(
                                    text = "Linhas fechadas hoje: ${uiState.completedLinesCount}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedConcrete
                                )
                            }
                            Button(
                                onClick = viewModel::generateLine,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("generate_line_button"),
                                shape = CutCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HazardYellow,
                                    contentColor = AsphaltBlack
                                )
                            ) {
                                Icon(Icons.Default.Casino, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("GERAR", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                // 3 Line Slot Cards
                itemsIndexed(uiState.lineSlots) { idx, slot ->
                    LineSlotCard(
                        index = idx,
                        slot = slot,
                        onToggleLock = { viewModel.toggleLock(idx) },
                        onMarkResult = { landed -> viewModel.markSlotResult(idx, landed) }
                    )
                }

                // Save Line Results
                item {
                    Button(
                        onClick = viewModel::saveLineToSession,
                        enabled = !uiState.isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("save_line_button"),
                        shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonLime,
                            contentColor = AsphaltBlack
                        )
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = AsphaltBlack,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Save, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "SALVAR RESULTADOS DA LINHA",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LineSlotCard(
    index: Int,
    slot: LineSlot,
    onToggleLock: () -> Unit,
    onMarkResult: (Boolean) -> Unit
) {
    val catColor = categoryColor(slot.trick.category)
    val borderColor = when (slot.landed) {
        true -> NeonLime
        false -> BailRed
        null -> if (slot.locked) HazardYellow else SteelBorder
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ConcreteElevated,
        border = BorderStroke(2.dp, borderColor),
        shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    ArcadeBadge(
                        text = "0${index + 1}",
                        containerColor = SpecialOrange,
                        contentColor = AsphaltBlack
                    )
                    ArcadeBadge(
                        text = slot.trick.category.displayName,
                        containerColor = catColor.copy(alpha = 0.22f),
                        contentColor = catColor
                    )
                    ArcadeBadge(
                        text = "N${slot.trick.level}",
                        containerColor = AsphaltBlack,
                        contentColor = MutedConcrete
                    )
                }

                IconButton(
                    onClick = onToggleLock,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (slot.locked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = if (slot.locked) "Destravar manobra" else "Travar manobra",
                        tint = if (slot.locked) HazardYellow else MutedConcrete
                    )
                }
            }

            Text(
                text = slot.trick.name.uppercase(),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = slot.trick.tip,
                style = MaterialTheme.typography.bodyMedium,
                color = MutedConcrete
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onMarkResult(true) },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                    shape = CutCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (slot.landed == true) NeonLime else ConcreteDark,
                        contentColor = if (slot.landed == true) AsphaltBlack else NeonLime
                    ),
                    border = BorderStroke(1.dp, NeonLime)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ACERTOU", style = MaterialTheme.typography.labelMedium)
                }

                Button(
                    onClick = { onMarkResult(false) },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                    shape = CutCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (slot.landed == false) BailRed else ConcreteDark,
                        contentColor = if (slot.landed == false) AsphaltBlack else BailRed
                    ),
                    border = BorderStroke(1.dp, BailRed)
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ERROU", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

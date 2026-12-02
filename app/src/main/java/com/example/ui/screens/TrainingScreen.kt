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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.SkateTrick
import com.example.ui.components.ArcadeBadge
import com.example.ui.components.ArcadeTopBar
import com.example.ui.components.CategoryMultiSelectRow
import com.example.ui.components.LevelSelectorRow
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
import com.example.ui.viewmodel.TrainingViewModel

@Composable
fun TrainingScreen(
    viewModel: TrainingViewModel,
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
                title = "Treino de Manobras",
                subtitle = "5 Níveis • Múltiplas Categorias",
                accentColor = HazardYellow,
                onBack = onBack,
                trailing = {
                    ArcadeBadge(
                        text = "${uiState.totalHits}A / ${uiState.totalMisses}E",
                        containerColor = if (uiState.totalHits > 0) NeonLime else ConcreteElevated,
                        contentColor = if (uiState.totalHits > 0) AsphaltBlack else HazardYellow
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
                // Tier presets + 5 levels
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "NÍVEIS (1 A 5)",
                            style = MaterialTheme.typography.labelMedium,
                            color = HazardYellow
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PresetTierButton(
                                label = "INICIAIS (1-2)",
                                active = uiState.selectedLevels == setOf(1, 2),
                                onClick = { viewModel.selectPresetTier(setOf(1, 2)) },
                                modifier = Modifier.weight(1f)
                            )
                            PresetTierButton(
                                label = "INTER (3)",
                                active = uiState.selectedLevels == setOf(3),
                                onClick = { viewModel.selectPresetTier(setOf(3)) },
                                modifier = Modifier.weight(1f)
                            )
                            PresetTierButton(
                                label = "AVANÇADAS (4-5)",
                                active = uiState.selectedLevels == setOf(4, 5),
                                onClick = { viewModel.selectPresetTier(setOf(4, 5)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        LevelSelectorRow(
                            selectedLevels = uiState.selectedLevels,
                            onToggleLevel = viewModel::toggleLevel
                        )
                    }
                }

                // Multi-select categories
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "TIPOS DE MANOBRA (SELECIONE 1 OU MAIS)",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                        CategoryMultiSelectRow(
                            selectedCategories = uiState.selectedCategories,
                            onToggleCategory = viewModel::toggleCategory
                        )
                    }
                }

                // Active Trick Training Card
                item {
                    val trick = uiState.currentTrick
                    if (trick != null) {
                        val trickStats = uiState.sessionLog[trick.id]
                        ActiveTrainingDeckCard(
                            trick = trick,
                            hits = trickStats?.hits ?: 0,
                            misses = trickStats?.misses ?: 0,
                            combo = uiState.currentCombo,
                            bestCombo = uiState.bestCombo,
                            onHit = viewModel::recordHit,
                            onMiss = viewModel::recordMiss,
                            onNext = viewModel::nextTrick,
                            onRandom = viewModel::randomTrick
                        )
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = ConcreteDark,
                            border = BorderStroke(1.dp, SteelBorder),
                            shape = CutCornerShape(10.dp)
                        ) {
                            Text(
                                text = "Nenhuma manobra encontrada para esta combinação de nível e categoria.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MutedConcrete,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                // Spot + Save Session to Firestore
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = ConcreteDark,
                        border = BorderStroke(1.dp, SteelBorder),
                        shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "SALVAR TREINO NA SESSÃO DE HOJE",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonLime
                            )
                            OutlinedTextField(
                                value = uiState.spotName,
                                onValueChange = viewModel::updateSpotName,
                                label = { Text("Pista / Pico (opcional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = HazardYellow,
                                    unfocusedBorderColor = SteelBorder,
                                    focusedLabelColor = HazardYellow
                                )
                            )
                            Button(
                                onClick = viewModel::saveSessionToCloud,
                                enabled = !uiState.isSaving && (uiState.totalHits + uiState.totalMisses > 0),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("save_training_session_button"),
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
                                        text = "SALVAR (${uiState.totalHits} ACERTOS • ${uiState.totalMisses} ERROS)",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }

                // Filtered tricks list
                item {
                    Text(
                        text = "LISTA DE MANOBRAS (${uiState.filteredTricks.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedConcrete
                    )
                }

                items(uiState.filteredTricks, key = { it.id }) { itemTrick ->
                    val isCurrent = uiState.currentTrick?.id == itemTrick.id
                    val count = uiState.sessionLog[itemTrick.id]
                    val catColor = categoryColor(itemTrick.category)

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
                            .clickable { viewModel.selectTrick(itemTrick) }
                            .testTag("trick_row_${itemTrick.id}"),
                        shape = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp),
                        color = if (isCurrent) ConcreteElevated else ConcreteDark,
                        border = BorderStroke(
                            width = if (isCurrent) 2.dp else 1.dp,
                            color = if (isCurrent) HazardYellow else SteelBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = itemTrick.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ArcadeBadge(
                                        text = itemTrick.category.displayName,
                                        containerColor = catColor.copy(alpha = 0.22f),
                                        contentColor = catColor
                                    )
                                    ArcadeBadge(
                                        text = "NÍVEL ${itemTrick.level}",
                                        containerColor = SteelBorder,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            if (count != null && (count.hits > 0 || count.misses > 0)) {
                                Text(
                                    text = "${count.hits}A / ${count.misses}E",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NeonLime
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
private fun PresetTierButton(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CutCornerShape(6.dp))
            .clickable(onClick = onClick),
        shape = CutCornerShape(6.dp),
        color = if (active) HazardYellow else ConcreteDark,
        border = BorderStroke(1.dp, if (active) HazardYellow else SteelBorder)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (active) AsphaltBlack else MutedConcrete,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ActiveTrainingDeckCard(
    trick: SkateTrick,
    hits: Int,
    misses: Int,
    combo: Int,
    bestCombo: Int,
    onHit: () -> Unit,
    onMiss: () -> Unit,
    onNext: () -> Unit,
    onRandom: () -> Unit
) {
    val catColor = categoryColor(trick.category)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ConcreteElevated,
        border = BorderStroke(2.dp, HazardYellow),
        shape = CutCornerShape(topStart = 16.dp, bottomEnd = 16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArcadeBadge(
                        text = trick.category.displayName,
                        containerColor = catColor,
                        contentColor = AsphaltBlack
                    )
                    ArcadeBadge(
                        text = "NÍVEL ${trick.level}",
                        containerColor = AsphaltBlack,
                        contentColor = HazardYellow
                    )
                }
                ArcadeBadge(
                    text = "COMBO x$combo • REC x$bestCombo",
                    containerColor = SpecialOrange.copy(alpha = 0.2f),
                    contentColor = SpecialOrange
                )
            }

            Text(
                text = trick.name.uppercase(),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = trick.tip,
                style = MaterialTheme.typography.bodyMedium,
                color = MutedConcrete
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "ACERTOS NA MANOBRA: $hits",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonLime
                )
                Text(
                    text = "ERROS: $misses",
                    style = MaterialTheme.typography.labelMedium,
                    color = BailRed
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onHit,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("training_hit_button"),
                    shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonLime,
                        contentColor = AsphaltBlack
                    )
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("ACERTOU", style = MaterialTheme.typography.labelLarge)
                }

                Button(
                    onClick = onMiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("training_miss_button"),
                    shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BailRed,
                        contentColor = AsphaltBlack
                    )
                ) {
                    Icon(Icons.Default.Close, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("ERROU", style = MaterialTheme.typography.labelLarge)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRandom,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("training_random_button"),
                    shape = CutCornerShape(8.dp),
                    border = BorderStroke(1.dp, ElectricCyan)
                ) {
                    Icon(Icons.Default.Shuffle, contentDescription = null, tint = ElectricCyan)
                    Spacer(Modifier.width(6.dp))
                    Text("ALEATÓRIA", color = ElectricCyan, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onNext,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("training_next_button"),
                    shape = CutCornerShape(8.dp),
                    border = BorderStroke(1.dp, HazardYellow)
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = null, tint = HazardYellow)
                    Spacer(Modifier.width(6.dp))
                    Text("PRÓXIMA", color = HazardYellow, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.sensor.GyroPhase
import com.example.ui.components.ArcadeBadge
import com.example.ui.components.ArcadeTopBar
import com.example.ui.components.CategoryMultiSelectRow
import com.example.ui.components.GyroOscilloscopeCanvas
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
import com.example.ui.theme.TrickPurple
import com.example.ui.viewmodel.TrainingUiState
import com.example.ui.viewmodel.TrainingViewModel
import java.util.Locale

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

                // Integrated Pocket Gyroscope Detection Mode inside Training
                if (uiState.currentTrick != null) {
                    item {
                        TrainingGyroPanel(
                            uiState = uiState,
                            onToggleExpand = viewModel::toggleGyroPanel,
                            onStart = viewModel::startGyroMonitoring,
                            onStop = viewModel::stopGyroMonitoring,
                            onRearm = viewModel::rearmGyroNow,
                            onSensitivityChange = viewModel::updateGyroSensitivity,
                            onToggleAutoRearm = viewModel::toggleGyroAutoRearm,
                            onClearGyroLog = viewModel::clearGyroLog
                        )
                    }
                }

                // Embedded Session Summary & Auto-Record Panel
                item {
                    val hasActivity = (uiState.totalHits + uiState.totalMisses) > 0
                    val executedList = uiState.sessionLog.values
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "RESUMO DA SESSÃO • TREINO",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (hasActivity) NeonLime else MutedConcrete
                                )
                                ArcadeBadge(
                                    text = if (hasActivity) {
                                        uiState.autoSaveStatus?.uppercase() ?: "GRAVADO AUTO"
                                    } else {
                                        "AGUARDANDO 1ª MANOBRA"
                                    },
                                    containerColor = if (hasActivity) NeonLime.copy(alpha = 0.2f) else ConcreteElevated,
                                    contentColor = if (hasActivity) NeonLime else MutedConcrete
                                )
                            }

                            if (hasActivity) {
                                val modeText = if (uiState.usedGyroInSession) {
                                    "Modo Treino + Giroscópio"
                                } else {
                                    "Modo Treino de Manobras"
                                }
                                Text(
                                    text = "$modeText • ${uiState.totalHits} acerto(s), ${uiState.totalMisses} erro(s) • Melhor combo: ${uiState.bestCombo}x",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = executedList.joinToString(" • ") { "${it.trick.name}: ${it.hits}A/${it.misses}E" },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricCyan
                                )
                            } else {
                                Text(
                                    text = "Assim que você acertar ou errar a primeira manobra (manual ou giroscópio), a sessão é gravada automaticamente.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedConcrete
                                )
                            }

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

                            if (hasActivity) {
                                OutlinedButton(
                                    onClick = viewModel::startNewTrainingSession,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("new_training_session_button"),
                                    shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
                                    border = BorderStroke(1.5.dp, HazardYellow)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, tint = HazardYellow)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "INICIAR NOVA SESSÃO",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = HazardYellow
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
private fun TrainingGyroPanel(
    uiState: TrainingUiState,
    onToggleExpand: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRearm: () -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onToggleAutoRearm: () -> Unit,
    onClearGyroLog: () -> Unit
) {
    val phaseColor = when (uiState.gyroTelemetry.phase) {
        GyroPhase.IDLE -> TrickPurple
        GyroPhase.ARMING -> HazardYellow
        GyroPhase.ROLLING_WAIT -> ElectricCyan
        GyroPhase.IN_AIR_TRICK -> SpecialOrange
        GyroPhase.LANDING_CHECK -> TrickPurple
        GyroPhase.RESULT_LANDED -> NeonLime
        GyroPhase.RESULT_BAILED -> BailRed
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("training_gyro_panel"),
        color = ConcreteDark,
        border = BorderStroke(
            width = if (uiState.isGyroMonitoring) 2.dp else 1.5.dp,
            color = if (uiState.isGyroMonitoring) phaseColor else TrickPurple
        ),
        shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("training_gyro_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = null,
                        tint = if (uiState.isGyroMonitoring) phaseColor else TrickPurple
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "MODO GIROSCÓPIO (BOLSO)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            ArcadeBadge(
                                text = if (uiState.isGyroMonitoring) "ATIVO" else "AUTO",
                                containerColor = if (uiState.isGyroMonitoring) phaseColor else TrickPurple.copy(alpha = 0.25f),
                                contentColor = if (uiState.isGyroMonitoring) AsphaltBlack else TrickPurple
                            )
                        }
                        Text(
                            text = if (uiState.isGyroMonitoring) {
                                uiState.gyroTelemetry.statusDetail
                            } else {
                                "Conta acertos/erros automaticamente na manobra selecionada"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedConcrete
                        )
                    }
                }
                Icon(
                    imageVector = if (uiState.gyroPanelExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (uiState.gyroPanelExpanded) "Recolher modo giroscópio" else "Expandir modo giroscópio",
                    tint = TrickPurple
                )
            }

            AnimatedVisibility(visible = uiState.gyroPanelExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!uiState.gyroTelemetry.hasGyroscope) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = SpecialOrange.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SpecialOrange),
                            shape = CutCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (uiState.gyroTelemetry.hasAccelerometer) {
                                    "Giroscópio ausente neste aparelho; usando acelerômetro de movimento como fallback."
                                } else {
                                    "Sensores de movimento indisponíveis neste dispositivo."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = SpecialOrange,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArcadeBadge(
                            text = uiState.gyroTelemetry.phase.label,
                            containerColor = phaseColor,
                            contentColor = AsphaltBlack
                        )
                        Text(
                            text = "MANOBRA: ${uiState.currentTrick?.name ?: ""}",
                            style = MaterialTheme.typography.labelMedium,
                            color = HazardYellow
                        )
                    }

                    GyroOscilloscopeCanvas(
                        gyroHistory = uiState.gyroTelemetry.gyroHistory,
                        accelHistory = uiState.gyroTelemetry.accelHistory,
                        accentColor = TrickPurple
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "GIRO: ${String.format(Locale.US, "%.2f", uiState.gyroTelemetry.gyroMag)} rad/s",
                            style = MaterialTheme.typography.labelSmall,
                            color = TrickPurple
                        )
                        Text(
                            text = "ACEL: ${String.format(Locale.US, "%.2f", uiState.gyroTelemetry.accelMag)} m/s²",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                        Text(
                            text = "PICO: ${String.format(Locale.US, "%.1f", uiState.gyroTelemetry.peakGyroInAttempt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SpecialOrange
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SENSIBILIDADE",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.1f", uiState.gyroSensitivity)}x",
                            style = MaterialTheme.typography.labelMedium,
                            color = HazardYellow
                        )
                    }
                    Slider(
                        value = uiState.gyroSensitivity,
                        onValueChange = onSensitivityChange,
                        valueRange = 0.6f..1.5f,
                        colors = SliderDefaults.colors(
                            thumbColor = HazardYellow,
                            activeTrackColor = TrickPurple
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Re-armar automático após lance",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = uiState.gyroAutoRearm,
                            onCheckedChange = { onToggleAutoRearm() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AsphaltBlack,
                                checkedTrackColor = NeonLime
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (uiState.isGyroMonitoring) onStop() else onStart()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("training_gyro_start_stop"),
                            shape = CutCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (uiState.isGyroMonitoring) BailRed else TrickPurple,
                                contentColor = AsphaltBlack
                            )
                        ) {
                            Icon(
                                imageVector = if (uiState.isGyroMonitoring) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (uiState.isGyroMonitoring) "PARAR GIROSCÓPIO" else "INICIAR NO BOLSO",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        if (uiState.isGyroMonitoring) {
                            OutlinedButton(
                                onClick = onRearm,
                                modifier = Modifier
                                    .height(50.dp)
                                    .minimumInteractiveComponentSize(),
                                shape = CutCornerShape(8.dp),
                                border = BorderStroke(1.5.dp, ElectricCyan)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Re-armar", tint = ElectricCyan)
                            }
                        }
                    }

                    if (uiState.lastGyroEvents.isNotEmpty() || uiState.gyroSessionLog.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "REGISTRO DO GIROSCÓPIO (${uiState.lastGyroEvents.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedConcrete
                            )
                            OutlinedButton(
                                onClick = onClearGyroLog,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("training_gyro_clear_button"),
                                shape = CutCornerShape(6.dp),
                                border = BorderStroke(1.dp, BailRed)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = null,
                                    tint = BailRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "LIMPAR REGISTRO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BailRed
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            uiState.lastGyroEvents.forEach { ev ->
                                val evColor = if (ev.landed) NeonLime else BailRed
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = AsphaltBlack,
                                    border = BorderStroke(1.dp, evColor.copy(alpha = 0.55f)),
                                    shape = CutCornerShape(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (ev.landed) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                            contentDescription = null,
                                            tint = evColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "${ev.trickName} • ${if (ev.landed) "+1 ACERTO" else "+1 ERRO"}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = evColor
                                            )
                                            Text(
                                                text = ev.reason,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MutedConcrete
                                            )
                                        }
                                    }
                                }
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
                text = "Base: ${trick.base} • Direção: ${trick.direction} • ${trick.modality}",
                style = MaterialTheme.typography.labelMedium,
                color = ElectricCyan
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

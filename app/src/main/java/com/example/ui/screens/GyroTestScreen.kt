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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.model.TrickCategory
import com.example.sensor.GyroPhase
import com.example.ui.components.ArcadeBadge
import com.example.ui.components.ArcadeTopBar
import com.example.ui.components.GyroOscilloscopeCanvas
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
import com.example.ui.viewmodel.GyroTestViewModel
import java.util.Locale

@Composable
fun GyroTestScreen(
    viewModel: GyroTestViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    val phaseColor = when (uiState.telemetry.phase) {
        GyroPhase.IDLE -> MutedConcrete
        GyroPhase.ARMING -> HazardYellow
        GyroPhase.ROLLING_WAIT -> ElectricCyan
        GyroPhase.IN_AIR_TRICK -> SpecialOrange
        GyroPhase.LANDING_CHECK -> TrickPurple
        GyroPhase.RESULT_LANDED -> NeonLime
        GyroPhase.RESULT_BAILED -> BailRed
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
                title = "Detector Gyroscópio",
                subtitle = "MODO TESTE • Análise no Bolso",
                accentColor = TrickPurple,
                onBack = onBack,
                trailing = {
                    ArcadeBadge(
                        text = "MODO TESTE",
                        containerColor = TrickPurple,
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
                // Experimental Mode Test Banner
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = TrickPurple.copy(alpha = 0.14f),
                        border = BorderStroke(1.5.dp, TrickPurple),
                        shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Science,
                                contentDescription = null,
                                tint = TrickPurple
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "MODO TESTE EXPERIMENTAL",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TrickPurple
                                )
                                Text(
                                    text = "Selecione uma manobra abaixo, inicie e coloque o celular no bolso. O giroscópio analisa se o skate continuou andando (Acerto) ou parou/caiu (Erro). Quando validado 100%, será integrado ao modo Treino.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Sensor hardware warning if missing
                if (!uiState.telemetry.hasGyroscope) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = SpecialOrange.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, SpecialOrange),
                            shape = CutCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (uiState.telemetry.hasAccelerometer) {
                                    "Aviso: Giroscópio dedicado ausente neste hardware; usando acelerômetro de movimento como fallback."
                                } else {
                                    "Sensores de giroscópio e acelerômetro não detectados neste dispositivo."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = SpecialOrange,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // Mandatory trick selection before starting
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "1. SELECIONE A MANOBRA (OBRIGATÓRIO)",
                            style = MaterialTheme.typography.labelMedium,
                            color = HazardYellow
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                CategoryChipPill(
                                    label = "TODAS",
                                    selected = uiState.selectedCategoryFilter == null,
                                    color = HazardYellow,
                                    onClick = { viewModel.selectCategoryFilter(null) }
                                )
                            }
                            items(TrickCategory.entries) { cat ->
                                CategoryChipPill(
                                    label = cat.displayName.uppercase(),
                                    selected = uiState.selectedCategoryFilter == cat,
                                    color = categoryColor(cat),
                                    onClick = { viewModel.selectCategoryFilter(cat) }
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(uiState.availableTricks, key = { it.id }) { trick ->
                                val selected = uiState.selectedTrick?.id == trick.id
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CutCornerShape(8.dp))
                                        .clickable(enabled = !uiState.isMonitoring) {
                                            viewModel.selectTrick(trick)
                                        }
                                        .testTag("gyro_trick_${trick.id}"),
                                    shape = CutCornerShape(8.dp),
                                    color = if (selected) HazardYellow else ConcreteElevated,
                                    border = BorderStroke(1.5.dp, if (selected) HazardYellow else SteelBorder)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = trick.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (selected) AsphaltBlack else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${trick.category.displayName} • Nív. ${trick.level}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) AsphaltBlack else MutedConcrete
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Telemetry HUD + Live Oscilloscope
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = ConcreteDark,
                        border = BorderStroke(2.dp, phaseColor),
                        shape = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp)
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
                                ArcadeBadge(
                                    text = uiState.telemetry.phase.label,
                                    containerColor = phaseColor,
                                    contentColor = AsphaltBlack
                                )
                                Text(
                                    text = uiState.selectedTrick?.name ?: "Nenhuma selecionada",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = HazardYellow
                                )
                            }

                            Text(
                                text = uiState.telemetry.statusDetail,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            GyroOscilloscopeCanvas(
                                gyroHistory = uiState.telemetry.gyroHistory,
                                accelHistory = uiState.telemetry.accelHistory,
                                accentColor = TrickPurple
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "GIRO: ${String.format(Locale.US, "%.2f", uiState.telemetry.gyroMag)} rad/s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TrickPurple
                                )
                                Text(
                                    text = "ACEL: ${String.format(Locale.US, "%.2f", uiState.telemetry.accelMag)} m/s²",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan
                                )
                                Text(
                                    text = "PICO: ${String.format(Locale.US, "%.1f", uiState.telemetry.peakGyroInAttempt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SpecialOrange
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                ArcadeBadge(
                                    text = "ACERTOS: ${uiState.hits}",
                                    containerColor = NeonLime.copy(alpha = 0.2f),
                                    contentColor = NeonLime
                                )
                                ArcadeBadge(
                                    text = "ERROS: ${uiState.misses}",
                                    containerColor = BailRed.copy(alpha = 0.2f),
                                    contentColor = BailRed
                                )
                            }
                        }
                    }
                }

                // Sensitivity & Auto-rearm controls
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = ConcreteElevated,
                        border = BorderStroke(1.dp, SteelBorder),
                        shape = CutCornerShape(10.dp)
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
                                    text = "SENSIBILIDADE DO SENSOR",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricCyan
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", uiState.sensitivity)}x",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = HazardYellow
                                )
                            }
                            Slider(
                                value = uiState.sensitivity,
                                onValueChange = viewModel::updateSensitivity,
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
                                    text = "Re-armar automático após resultado",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Switch(
                                    checked = uiState.autoRearm,
                                    onCheckedChange = { viewModel.toggleAutoRearm() },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = AsphaltBlack,
                                        checkedTrackColor = NeonLime
                                    )
                                )
                            }
                        }
                    }
                }

                // Start / Stop / Rearm / Save buttons
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (uiState.isMonitoring) viewModel.stopTestSession()
                                    else viewModel.startTestSession()
                                },
                                enabled = uiState.selectedTrick != null || uiState.isMonitoring,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("gyro_start_stop_button"),
                                shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (uiState.isMonitoring) BailRed else TrickPurple,
                                    contentColor = AsphaltBlack
                                )
                            ) {
                                Icon(
                                    imageVector = if (uiState.isMonitoring) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = null
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (uiState.isMonitoring) "PARAR TESTE" else "INICIAR NO BOLSO",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            if (uiState.isMonitoring) {
                                OutlinedButton(
                                    onClick = viewModel::rearmNow,
                                    modifier = Modifier
                                        .height(54.dp)
                                        .minimumInteractiveComponentSize(),
                                    shape = CutCornerShape(10.dp),
                                    border = BorderStroke(1.5.dp, ElectricCyan)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Re-armar", tint = ElectricCyan)
                                }
                            }
                        }

                        Button(
                            onClick = viewModel::saveResultsToSession,
                            enabled = !uiState.isSaving && (uiState.hits + uiState.misses > 0),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("gyro_save_button"),
                            shape = CutCornerShape(8.dp),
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
                                    text = "SALVAR NA SESSÃO (${uiState.hits}A / ${uiState.misses}E)",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                // Attempt History
                if (uiState.attemptHistory.isNotEmpty() || uiState.hits > 0 || uiState.misses > 0) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ÚLTIMAS DETECÇÕES (${uiState.attemptHistory.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedConcrete
                            )
                            OutlinedButton(
                                onClick = viewModel::clearAttemptHistory,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("gyro_clear_history_button"),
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
                                    text = "LIMPAR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BailRed
                                )
                            }
                        }
                    }
                    items(uiState.attemptHistory) { item ->
                        val color = if (item.landed) NeonLime else BailRed
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = ConcreteDark,
                            border = BorderStroke(1.dp, color.copy(alpha = 0.6f)),
                            shape = CutCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (item.landed) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = color
                                )
                                Column {
                                    Text(
                                        text = "${item.trickName} — ${if (item.landed) "ACERTO" else "ERRO"}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = color
                                    )
                                    Text(
                                        text = item.reason,
                                        style = MaterialTheme.typography.bodyMedium,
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

@Composable
private fun CategoryChipPill(
    label: String,
    selected: Boolean,
    color: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CutCornerShape(6.dp))
            .clickable(onClick = onClick),
        shape = CutCornerShape(6.dp),
        color = if (selected) color else ConcreteElevated,
        border = BorderStroke(1.dp, if (selected) color else SteelBorder)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) AsphaltBlack else MutedConcrete
            )
        }
    }
}

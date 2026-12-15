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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.catalog.TrickCatalog
import com.example.data.model.SessionTrickEntry
import com.example.data.model.SkateTrick
import com.example.data.model.TrainingSession
import com.example.data.model.UiState
import com.example.data.repository.SessionRepository
import com.example.ui.components.ArcadeBadge
import com.example.ui.components.ArcadeTopBar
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
import com.example.ui.viewmodel.SessionsViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun SessionsScreen(
    viewModel: SessionsViewModel,
    onBack: () -> Unit
) {
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val selectedSessionId by viewModel.selectedSessionId.collectAsStateWithLifecycle()
    val entriesState by viewModel.selectedEntriesState.collectAsStateWithLifecycle()
    val actionState by viewModel.actionState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showLogDialog by remember { mutableStateOf(false) }

    LaunchedEffect(actionState.message) {
        val msg = actionState.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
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
                title = "Registro de Sessões",
                subtitle = "Acertos e Erros por Dia",
                accentColor = NeonLime,
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showLogDialog = true },
                containerColor = NeonLime,
                contentColor = AsphaltBlack,
                shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
                modifier = Modifier.testTag("add_session_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Registrar sessão")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (val state = sessionsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NeonLime)
                    }
                }

                is UiState.Error -> {
                    Surface(
                        modifier = Modifier
                            .padding(20.dp)
                            .widthIn(max = 520.dp),
                        color = BailRed.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, BailRed),
                        shape = CutCornerShape(10.dp)
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = BailRed,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                is UiState.Success -> {
                    val sessions = state.data
                    if (sessions.isEmpty()) {
                        EmptySessionsView(onCreateSession = { showLogDialog = true })
                    } else {
                        val totalHits = sessions.sumOf { it.totalHits }
                        val totalMisses = sessions.sumOf { it.totalMisses }
                        val totalAttempts = totalHits + totalMisses
                        val accuracyPct = if (totalAttempts > 0) ((totalHits * 100) / totalAttempts).toInt() else 0

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 640.dp),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 16.dp,
                                bottom = 92.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = ConcreteElevated,
                                    border = BorderStroke(1.5.dp, NeonLime),
                                    shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        StatColumn("SESSÕES", "${sessions.size}", HazardYellow)
                                        StatColumn("ACERTOS", "$totalHits", NeonLime)
                                        StatColumn("ERROS", "$totalMisses", BailRed)
                                        StatColumn("TAXA", "$accuracyPct%", ElectricCyan)
                                    }
                                }
                            }

                            items(sessions, key = { it.id }) { session ->
                                val expanded = selectedSessionId == session.id
                                SessionDayCard(
                                    session = session,
                                    expanded = expanded,
                                    entriesState = if (expanded) entriesState else UiState.Success(emptyList()),
                                    onToggleExpand = {
                                        viewModel.selectSession(if (expanded) null else session.id)
                                    },
                                    onAdjustEntry = { entry, newHits, newMisses ->
                                        viewModel.adjustEntry(session.id, entry, newHits, newMisses)
                                    },
                                    onDelete = { viewModel.deleteSession(session.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogDialog) {
        LogSessionDialog(
            isSubmitting = actionState.isSubmitting,
            onDismiss = { showLogDialog = false },
            onSaveTrick = { dateKey, spotName, notes, trick, hits, misses ->
                if (trick != null && (hits > 0 || misses > 0)) {
                    viewModel.logTrickToSession(dateKey, spotName, notes, trick, hits, misses)
                } else {
                    viewModel.saveSessionDay(dateKey, spotName, notes)
                }
                showLogDialog = false
            }
        )
    }
}

@Composable
private fun StatColumn(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.headlineMedium, color = color)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MutedConcrete)
    }
}

@Composable
private fun EmptySessionsView(onCreateSession: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .widthIn(max = 480.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
            shape = CutCornerShape(topStart = 16.dp, bottomEnd = 16.dp),
            border = BorderStroke(1.5.dp, SteelBorder),
            color = ConcreteDark
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_sessions),
                contentDescription = "Skate apoiado na borda da pista",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = "NENHUMA SESSÃO SALVA",
            style = MaterialTheme.typography.headlineMedium,
            color = HazardYellow
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Treine no modo Treino, Game of S.K.A.T.E. ou Modo Linha — cada sessão usada é gravada automaticamente com seu resumo.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedConcrete
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onCreateSession,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .minimumInteractiveComponentSize()
                .testTag("empty_create_session_button"),
            shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonLime, contentColor = AsphaltBlack)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("REGISTRAR SESSÃO DE HOJE", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun SessionDayCard(
    session: TrainingSession,
    expanded: Boolean,
    entriesState: UiState<List<SessionTrickEntry>>,
    onToggleExpand: () -> Unit,
    onAdjustEntry: (SessionTrickEntry, Long, Long) -> Unit,
    onDelete: () -> Unit
) {
    val total = session.totalHits + session.totalMisses
    val ratio = if (total > 0) session.totalHits.toFloat() / total.toFloat() else 0f
    val (modeTag, modeColor) = remember(session.id, session.spotName) {
        val spot = session.spotName.lowercase()
        when {
            "_treino_" in session.id || "treino" in spot -> "TREINO" to HazardYellow
            "_gos_" in session.id || "game of s.k.a.t.e" in spot -> "GAME OF S.K.A.T.E." to ElectricCyan
            "_linha_" in session.id || "modo linha" in spot -> "MODO LINHA" to SpecialOrange
            else -> "DIÁRIO" to NeonLime
        }
    }
    val timeLabel = remember(session.updatedAt) {
        session.updatedAt?.toDate()?.let { date ->
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp))
            .clickable(onClick = onToggleExpand),
        shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
        color = if (expanded) ConcreteElevated else ConcreteDark,
        border = BorderStroke(if (expanded) 2.dp else 1.dp, if (expanded) NeonLime else SteelBorder)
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = modeColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (timeLabel != null) "${session.dateKey} • $timeLabel" else session.dateKey,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            ArcadeBadge(
                                text = modeTag,
                                containerColor = modeColor.copy(alpha = 0.22f),
                                contentColor = modeColor
                            )
                        }
                        if (session.spotName.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = session.spotName,
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Excluir sessão",
                            tint = BailRed
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Recolher" else "Expandir",
                        tint = NeonLime
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArcadeBadge(
                    text = "${session.totalHits} ACERTOS",
                    containerColor = NeonLime.copy(alpha = 0.2f),
                    contentColor = NeonLime
                )
                ArcadeBadge(
                    text = "${session.totalMisses} ERROS",
                    containerColor = BailRed.copy(alpha = 0.2f),
                    contentColor = BailRed
                )
                Spacer(Modifier.weight(1f))
                if (total > 0) {
                    Text(
                        text = "${(ratio * 100).toInt()}%",
                        style = MaterialTheme.typography.titleMedium,
                        color = HazardYellow
                    )
                }
            }

            if (total > 0) {
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = NeonLime,
                    trackColor = BailRed.copy(alpha = 0.35f)
                )
            }

            if (session.notes.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = AsphaltBlack.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, SteelBorder),
                    shape = CutCornerShape(6.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "RESUMO DA SESSÃO",
                            style = MaterialTheme.typography.labelSmall,
                            color = modeColor
                        )
                        Text(
                            text = session.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (expanded) {
                when (entriesState) {
                    is UiState.Loading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = NeonLime,
                            strokeWidth = 2.dp
                        )
                    }

                    is UiState.Error -> {
                        Text(
                            text = entriesState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = BailRed
                        )
                    }

                    is UiState.Success -> {
                        if (entriesState.data.isEmpty()) {
                            Text(
                                text = "Nenhuma manobra registrada ainda neste dia.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedConcrete
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                entriesState.data.forEach { entry ->
                                    EntryBreakdownRow(
                                        entry = entry,
                                        onAdjust = { nh, nm -> onAdjustEntry(entry, nh, nm) }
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
private fun EntryBreakdownRow(
    entry: SessionTrickEntry,
    onAdjust: (Long, Long) -> Unit
) {
    val catColor = categoryColor(entry.trickCategory())
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AsphaltBlack,
        border = BorderStroke(1.dp, SteelBorder),
        shape = CutCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.trickName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                ArcadeBadge(
                    text = entry.trickCategory().displayName,
                    containerColor = catColor.copy(alpha = 0.2f),
                    contentColor = catColor
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Acertos:", style = MaterialTheme.typography.labelSmall, color = NeonLime)
                    IconButton(
                        onClick = { onAdjust((entry.hits - 1).coerceAtLeast(0L), entry.misses) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Diminuir acertos", tint = MutedConcrete)
                    }
                    Text("${entry.hits}", style = MaterialTheme.typography.titleMedium, color = NeonLime)
                    IconButton(
                        onClick = { onAdjust(entry.hits + 1, entry.misses) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Aumentar acertos", tint = NeonLime)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Erros:", style = MaterialTheme.typography.labelSmall, color = BailRed)
                    IconButton(
                        onClick = { onAdjust(entry.hits, (entry.misses - 1).coerceAtLeast(0L)) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Diminuir erros", tint = MutedConcrete)
                    }
                    Text("${entry.misses}", style = MaterialTheme.typography.titleMedium, color = BailRed)
                    IconButton(
                        onClick = { onAdjust(entry.hits, entry.misses + 1) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Aumentar erros", tint = BailRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun LogSessionDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSaveTrick: (
        dateKey: String,
        spotName: String,
        notes: String,
        trick: SkateTrick?,
        hits: Int,
        misses: Int
    ) -> Unit
) {
    var dateKey by remember { mutableStateOf(SessionRepository.todayDateKey()) }
    var spotName by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedTrick by remember { mutableStateOf<SkateTrick?>(TrickCatalog.allTricks.firstOrNull()) }
    var hits by remember { mutableIntStateOf(3) }
    var misses by remember { mutableIntStateOf(1) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ConcreteDark,
        title = {
            Text(
                text = "REGISTRAR SESSÃO DO DIA",
                style = MaterialTheme.typography.titleLarge,
                color = HazardYellow
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dateKey,
                    onValueChange = { dateKey = it.take(10) },
                    label = { Text("Data (AAAA-MM-DD)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HazardYellow,
                        unfocusedBorderColor = SteelBorder
                    )
                )
                OutlinedTextField(
                    value = spotName,
                    onValueChange = { spotName = it.take(60) },
                    label = { Text("Pista / Pico") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = SteelBorder
                    )
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(200) },
                    label = { Text("Observações do treino") },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = SteelBorder
                    )
                )
                Text(
                    text = "Manobra para registrar:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedConcrete
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TrickCatalog.allTricks, key = { it.id }) { trick ->
                        val active = selectedTrick?.id == trick.id
                        Surface(
                            modifier = Modifier
                                .clip(CutCornerShape(6.dp))
                                .clickable { selectedTrick = trick },
                            shape = CutCornerShape(6.dp),
                            color = if (active) HazardYellow else ConcreteElevated,
                            border = BorderStroke(1.dp, if (active) HazardYellow else SteelBorder)
                        ) {
                            Text(
                                text = trick.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) AsphaltBlack else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Acertos: $hits", color = NeonLime, style = MaterialTheme.typography.labelLarge)
                        IconButton(onClick = { if (hits > 0) hits-- }) {
                            Icon(Icons.Default.Remove, contentDescription = "Menos acertos", tint = MutedConcrete)
                        }
                        IconButton(onClick = { hits++ }) {
                            Icon(Icons.Default.Add, contentDescription = "Mais acertos", tint = NeonLime)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Erros: $misses", color = BailRed, style = MaterialTheme.typography.labelLarge)
                        IconButton(onClick = { if (misses > 0) misses-- }) {
                            Icon(Icons.Default.Remove, contentDescription = "Menos erros", tint = MutedConcrete)
                        }
                        IconButton(onClick = { misses++ }) {
                            Icon(Icons.Default.Add, contentDescription = "Mais erros", tint = BailRed)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveTrick(dateKey, spotName, notes, selectedTrick, hits, misses) },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = NeonLime, contentColor = AsphaltBlack)
            ) {
                Text("SALVAR", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCELAR", color = MutedConcrete)
            }
        }
    )
}

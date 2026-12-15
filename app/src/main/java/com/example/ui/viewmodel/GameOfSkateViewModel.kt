package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.data.catalog.TrickCatalog
import com.example.data.model.SkateTrick
import com.example.data.model.TrickCategory
import com.example.data.model.TrickLogInput
import com.example.data.repository.ModeSessionSnapshot
import com.example.data.repository.SessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class GameOfSkateSubMode { VS_CPU, VS_FRIEND }

enum class CpuDifficulty(
    val label: String,
    val maxLevel: Int
) {
    INICIAL("Inicial (Nív. 1-2)", 2),
    INTERMEDIARIO("Intermediário (Nív. 1-3)", 3),
    AVANCADO("Avançado (Nív. 1-5)", 5)
}

enum class CpuTurnPhase {
    CPU_SET_TRICK,
    PLAYER_DEFEND,
    PLAYER_SET_CHOOSE,
    MATCH_OVER
}

data class GameOfSkateEvent(
    val message: String,
    val isPositive: Boolean
)

data class GameOfSkateUiState(
    val subMode: GameOfSkateSubMode = GameOfSkateSubMode.VS_CPU,
    val difficulty: CpuDifficulty = CpuDifficulty.INICIAL,
    val cpuTurnPhase: CpuTurnPhase = CpuTurnPhase.CPU_SET_TRICK,
    val playerLetters: Int = 0,
    val cpuLetters: Int = 0,
    val activeTrick: SkateTrick? = null,
    val playerTrickOptions: List<SkateTrick> = emptyList(),
    val playerSetTrick: SkateTrick? = null,
    val playerConsecutiveHits: Int = 0,
    val playerDefendStreak: Int = 0,
    val defenseTriesLeft: Int = 1,
    val matchHistory: List<GameOfSkateEvent> = emptyList(),
    val winnerLabel: String? = null,
    val loggedTricks: Map<String, TrickAttemptCount> = emptyMap(),
    val activeCpuSessionId: String? = null,
    val cpuAutoSaveStatus: String? = null,
    // Vs. Friend state
    val friend1Name: String = "Jogador 1",
    val friend2Name: String = "Jogador 2",
    val friend1Letters: Int = 0,
    val friend2Letters: Int = 0,
    val friendTurn: Int = 1,
    val friendUndoStack: List<Pair<Int, Int>> = emptyList(),
    val friendSuggestedTrick: SkateTrick? = null,
    val activeFriendSessionId: String? = null,
    val friendAutoSaveStatus: String? = null,
    val isSaving: Boolean = false,
    val feedbackMessage: String? = null
) {
    val friendWinner: String?
        get() = when {
            friend1Letters >= 5 -> friend2Name
            friend2Letters >= 5 -> friend1Name
            else -> null
        }
}

class GameOfSkateViewModel(
    private val repository: SessionRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameOfSkateUiState())
    val uiState: StateFlow<GameOfSkateUiState> = _uiState.asStateFlow()

    init {
        startNewCpuMatch(CpuDifficulty.INICIAL)
    }

    fun selectSubMode(subMode: GameOfSkateSubMode) {
        _uiState.update { it.copy(subMode = subMode) }
    }

    fun startNewCpuMatch(difficulty: CpuDifficulty = _uiState.value.difficulty) {
        val pool = TrickCatalog.tricksUpToLevel(difficulty.maxLevel, setOf(TrickCategory.SOLO, TrickCategory.BORDA))
        val firstTrick = pool.randomOrNull() ?: TrickCatalog.allTricks.first()
        _uiState.update {
            it.copy(
                difficulty = difficulty,
                cpuTurnPhase = CpuTurnPhase.PLAYER_DEFEND,
                playerLetters = 0,
                cpuLetters = 0,
                activeTrick = firstTrick,
                playerTrickOptions = pool.shuffled().take(4),
                playerSetTrick = null,
                playerConsecutiveHits = 0,
                playerDefendStreak = 0,
                defenseTriesLeft = 1,
                matchHistory = listOf(
                    GameOfSkateEvent("Máquina puxou: ${firstTrick.name}! Acerte 2 seguidas para passar a puxar.", true)
                ),
                winnerLabel = null,
                loggedTricks = emptyMap(),
                activeCpuSessionId = null,
                cpuAutoSaveStatus = null
            )
        }
    }

    fun cpuRollNewSetTrick() {
        val state = _uiState.value
        val pool = TrickCatalog.tricksUpToLevel(
            state.difficulty.maxLevel,
            setOf(TrickCategory.SOLO, TrickCategory.BORDA)
        )
        val previousTrickId = state.activeTrick?.id
        val trick = pool.filter { it.id != previousTrickId }.ifEmpty { pool }.randomOrNull() ?: return
        val triesOnLastLetter = if (state.playerLetters == 4) 2 else 1

        _uiState.update {
            it.copy(
                cpuTurnPhase = CpuTurnPhase.PLAYER_DEFEND,
                activeTrick = trick,
                defenseTriesLeft = triesOnLastLetter,
                matchHistory = (listOf(GameOfSkateEvent("Máquina puxou ${trick.name}. Defenda!", true)) + it.matchHistory).take(12)
            )
        }
    }

    fun onPlayerDefendResult(landed: Boolean) {
        val state = _uiState.value
        val trick = state.activeTrick ?: return
        val updatedLog = updateAttemptLog(state.loggedTricks, trick, landed)
        val sessionId = state.activeCpuSessionId ?: SessionRepository.newModeSessionId("gos_cpu")

        if (landed) {
            val nextDefendStreak = state.playerDefendStreak + 1
            if (nextDefendStreak >= 2) {
                val pool = TrickCatalog.tricksUpToLevel(
                    state.difficulty.maxLevel,
                    setOf(TrickCategory.SOLO, TrickCategory.BORDA)
                )
                _uiState.update {
                    it.copy(
                        activeCpuSessionId = sessionId,
                        loggedTricks = updatedLog,
                        cpuTurnPhase = CpuTurnPhase.PLAYER_SET_CHOOSE,
                        activeTrick = null,
                        playerTrickOptions = pool.shuffled().take(4),
                        playerSetTrick = null,
                        playerConsecutiveHits = 0,
                        playerDefendStreak = 0,
                        cpuAutoSaveStatus = "Salvando...",
                        matchHistory = (listOf(
                            GameOfSkateEvent("Você acertou 2 manobras da Máquina (${trick.name})! Você voltou a puxar!", true)
                        ) + it.matchHistory).take(12)
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        activeCpuSessionId = sessionId,
                        loggedTricks = updatedLog,
                        cpuTurnPhase = CpuTurnPhase.CPU_SET_TRICK,
                        playerDefendStreak = nextDefendStreak,
                        cpuAutoSaveStatus = "Salvando...",
                        matchHistory = (listOf(
                            GameOfSkateEvent("Você defendeu ${trick.name} (1/2)! Acerte mais 1 da Máquina para voltar a puxar.", true)
                        ) + it.matchHistory).take(12)
                    )
                }
                cpuRollNewSetTrick()
            }
        } else {
            val remainingTries = state.defenseTriesLeft - 1
            if (remainingTries > 0) {
                _uiState.update {
                    it.copy(
                        activeCpuSessionId = sessionId,
                        loggedTricks = updatedLog,
                        defenseTriesLeft = remainingTries,
                        cpuAutoSaveStatus = "Salvando...",
                        matchHistory = (listOf(GameOfSkateEvent("Última letra (E): você tem mais 1 tentativa em ${trick.name}!", false)) + it.matchHistory).take(12)
                    )
                }
            } else {
                val nextLetters = (state.playerLetters + 1).coerceAtMost(5)
                val letterChar = SKATE_LETTERS.getOrNull(nextLetters - 1) ?: 'E'
                if (nextLetters >= 5) {
                    _uiState.update {
                        it.copy(
                            activeCpuSessionId = sessionId,
                            playerLetters = 5,
                            loggedTricks = updatedLog,
                            playerDefendStreak = 0,
                            cpuTurnPhase = CpuTurnPhase.MATCH_OVER,
                            winnerLabel = "Máquina venceu (S.K.A.T.E.)",
                            cpuAutoSaveStatus = "Salvando...",
                            matchHistory = (listOf(GameOfSkateEvent("Você levou a letra $letterChar em ${trick.name}. Fim de jogo!", false)) + it.matchHistory).take(12)
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            activeCpuSessionId = sessionId,
                            playerLetters = nextLetters,
                            loggedTricks = updatedLog,
                            playerDefendStreak = 0,
                            cpuTurnPhase = CpuTurnPhase.CPU_SET_TRICK,
                            cpuAutoSaveStatus = "Salvando...",
                            matchHistory = (listOf(GameOfSkateEvent("Você errou ${trick.name} -> Letra '$letterChar'!", false)) + it.matchHistory).take(12)
                        )
                    }
                    cpuRollNewSetTrick()
                }
            }
        }
        persistCpuSession(_uiState.value)
    }

    fun rerollPlayerTrickOptions() {
        val state = _uiState.value
        val pool = TrickCatalog.tricksUpToLevel(
            state.difficulty.maxLevel,
            setOf(TrickCategory.SOLO, TrickCategory.BORDA)
        )
        val lockedTrick = state.playerSetTrick?.takeIf { state.playerConsecutiveHits > 0 }
        val options = if (lockedTrick != null) {
            listOf(lockedTrick) + pool.filter { it.id != lockedTrick.id }.shuffled().take(3)
        } else {
            pool.shuffled().take(4)
        }
        _uiState.update { it.copy(playerTrickOptions = options) }
    }

    fun onPlayerAttemptSetTrick(trick: SkateTrick, landed: Boolean) {
        val state = _uiState.value
        val updatedLog = updateAttemptLog(state.loggedTricks, trick, landed)
        val sessionId = state.activeCpuSessionId ?: SessionRepository.newModeSessionId("gos_cpu")

        if (!landed) {
            _uiState.update {
                it.copy(
                    activeCpuSessionId = sessionId,
                    loggedTricks = updatedLog,
                    cpuTurnPhase = CpuTurnPhase.CPU_SET_TRICK,
                    playerSetTrick = null,
                    playerConsecutiveHits = 0,
                    playerDefendStreak = 0,
                    cpuAutoSaveStatus = "Salvando...",
                    matchHistory = (listOf(
                        GameOfSkateEvent("Você errou ${trick.name}. A Máquina passou a puxar!", false)
                    ) + it.matchHistory).take(12)
                )
            }
            cpuRollNewSetTrick()
            persistCpuSession(_uiState.value)
            return
        }

        val isSameTrick = state.playerSetTrick?.id == trick.id
        val nextStreak = if (isSameTrick) state.playerConsecutiveHits + 1 else 1

        if (nextStreak < 2) {
            val currentOptions = if (state.playerTrickOptions.any { it.id == trick.id }) {
                state.playerTrickOptions
            } else {
                listOf(trick) + state.playerTrickOptions.take(3)
            }
            _uiState.update {
                it.copy(
                    activeCpuSessionId = sessionId,
                    loggedTricks = updatedLog,
                    cpuTurnPhase = CpuTurnPhase.PLAYER_SET_CHOOSE,
                    playerTrickOptions = currentOptions,
                    playerSetTrick = trick,
                    playerConsecutiveHits = 1,
                    cpuAutoSaveStatus = "Salvando...",
                    matchHistory = (listOf(
                        GameOfSkateEvent("1/2 em ${trick.name}! Acerte ${trick.name} mais 1x seguida para dar uma letra na Máquina.", true)
                    ) + it.matchHistory).take(12)
                )
            }
        } else {
            val nextCpuLetters = (state.cpuLetters + 1).coerceAtMost(5)
            val letterChar = SKATE_LETTERS.getOrNull(nextCpuLetters - 1) ?: 'E'
            if (nextCpuLetters >= 5) {
                _uiState.update {
                    it.copy(
                        activeCpuSessionId = sessionId,
                        cpuLetters = 5,
                        loggedTricks = updatedLog,
                        playerSetTrick = null,
                        playerConsecutiveHits = 0,
                        cpuTurnPhase = CpuTurnPhase.MATCH_OVER,
                        winnerLabel = "Você venceu a Máquina!",
                        cpuAutoSaveStatus = "Salvando...",
                        matchHistory = (listOf(
                            GameOfSkateEvent("2/2 seguidas em ${trick.name}! Máquina levou '$letterChar' e fechou S.K.A.T.E.! Vitória!", true)
                        ) + it.matchHistory).take(12)
                    )
                }
            } else {
                val pool = TrickCatalog.tricksUpToLevel(
                    state.difficulty.maxLevel,
                    setOf(TrickCategory.SOLO, TrickCategory.BORDA)
                )
                _uiState.update {
                    it.copy(
                        activeCpuSessionId = sessionId,
                        cpuLetters = nextCpuLetters,
                        loggedTricks = updatedLog,
                        cpuTurnPhase = CpuTurnPhase.PLAYER_SET_CHOOSE,
                        playerTrickOptions = pool.shuffled().take(4),
                        playerSetTrick = null,
                        playerConsecutiveHits = 0,
                        cpuAutoSaveStatus = "Salvando...",
                        matchHistory = (listOf(
                            GameOfSkateEvent("2/2 seguidas em ${trick.name}! Máquina ganhou a letra '$letterChar'! Continue puxando.", true)
                        ) + it.matchHistory).take(12)
                    )
                }
            }
        }
        persistCpuSession(_uiState.value)
    }

    // === VS FRIEND MODE ===
    fun updateFriendNames(name1: String, name2: String) {
        _uiState.update {
            it.copy(
                friend1Name = name1.take(18).ifBlank { "Jogador 1" },
                friend2Name = name2.take(18).ifBlank { "Jogador 2" }
            )
        }
        persistFriendSession(_uiState.value)
    }

    fun addLetterToFriend(playerIndex: Int) {
        _uiState.update { state ->
            if (state.friendWinner != null) return@update state
            val snapshot = state.friend1Letters to state.friend2Letters
            val sessionId = state.activeFriendSessionId ?: SessionRepository.newModeSessionId("gos_amigo")
            if (playerIndex == 1) {
                val next = (state.friend1Letters + 1).coerceAtMost(5)
                state.copy(
                    activeFriendSessionId = sessionId,
                    friend1Letters = next,
                    friendUndoStack = state.friendUndoStack + snapshot,
                    friendTurn = if (next < 5) 2 else state.friendTurn,
                    friendAutoSaveStatus = "Salvando..."
                )
            } else {
                val next = (state.friend2Letters + 1).coerceAtMost(5)
                state.copy(
                    activeFriendSessionId = sessionId,
                    friend2Letters = next,
                    friendUndoStack = state.friendUndoStack + snapshot,
                    friendTurn = if (next < 5) 1 else state.friendTurn,
                    friendAutoSaveStatus = "Salvando..."
                )
            }
        }
        persistFriendSession(_uiState.value)
    }

    fun toggleFriendTurn() {
        _uiState.update { it.copy(friendTurn = if (it.friendTurn == 1) 2 else 1) }
    }

    fun undoFriendLetter() {
        _uiState.update { state ->
            val prev = state.friendUndoStack.lastOrNull() ?: return@update state
            state.copy(
                friend1Letters = prev.first,
                friend2Letters = prev.second,
                friendUndoStack = state.friendUndoStack.dropLast(1),
                friendAutoSaveStatus = if (state.activeFriendSessionId != null) "Salvando..." else null
            )
        }
        persistFriendSession(_uiState.value)
    }

    fun suggestFriendTrick() {
        val tricks = TrickCatalog.tricksUpToLevel(4, setOf(TrickCategory.SOLO, TrickCategory.BORDA))
        _uiState.update { it.copy(friendSuggestedTrick = tricks.randomOrNull()) }
    }

    fun resetFriendMatch() {
        _uiState.update {
            it.copy(
                friend1Letters = 0,
                friend2Letters = 0,
                friendTurn = 1,
                friendUndoStack = emptyList(),
                friendSuggestedTrick = null,
                activeFriendSessionId = null,
                friendAutoSaveStatus = null
            )
        }
    }

    private fun persistCpuSession(state: GameOfSkateUiState) {
        val sessionId = state.activeCpuSessionId ?: return
        val entries = state.loggedTricks.values
            .filter { it.hits > 0 || it.misses > 0 }
            .sortedByDescending { it.hits + it.misses }
            .map { TrickLogInput(it.trick, it.hits, it.misses) }
        if (entries.isEmpty()) return

        val status = state.winnerLabel ?: "Em andamento"
        val tricksSummary = entries.joinToString(", ") { "${it.trick.name} (${it.hits}A/${it.misses}E)" }
        val summary = "Modo: Game of S.K.A.T.E. vs Máquina (${state.difficulty.label.substringBefore(" ")}) • " +
            "Placar: Você (${formatLetters(state.playerLetters)}) x CPU (${formatLetters(state.cpuLetters)}) • " +
            "$status • $tricksSummary"

        val snapshot = ModeSessionSnapshot(
            sessionId = sessionId,
            dateKey = SessionRepository.todayDateKey(),
            spotName = "Game of S.K.A.T.E. • Vs. Máquina",
            summaryNotes = summary.take(300),
            totalHits = entries.sumOf { it.hits.toLong() },
            totalMisses = entries.sumOf { it.misses.toLong() },
            entries = entries
        )

        repository.enqueueModeSessionSave(currentUserId, snapshot) { res ->
            _uiState.update { current ->
                if (current.activeCpuSessionId == sessionId) {
                    current.copy(
                        cpuAutoSaveStatus = if (res.isSuccess) "Gravado automaticamente" else "Erro ao gravar"
                    )
                } else {
                    current
                }
            }
        }
    }

    private fun persistFriendSession(state: GameOfSkateUiState) {
        val sessionId = state.activeFriendSessionId ?: return
        val winnerPart = state.friendWinner?.let { "Campeão: $it" } ?: "Partida em andamento"
        val suggestionPart = state.friendSuggestedTrick?.let { " • Última sugestão: ${it.name}" } ?: ""
        val summary = "Modo: Game of S.K.A.T.E. vs Amigo • " +
            "${state.friend1Name} (${formatLetters(state.friend1Letters)}) x " +
            "${state.friend2Name} (${formatLetters(state.friend2Letters)}) • $winnerPart$suggestionPart"

        val snapshot = ModeSessionSnapshot(
            sessionId = sessionId,
            dateKey = SessionRepository.todayDateKey(),
            spotName = "Game of S.K.A.T.E. • Vs. Amigo",
            summaryNotes = summary.take(300),
            totalHits = 0L,
            totalMisses = (state.friend1Letters + state.friend2Letters).toLong(),
            entries = emptyList()
        )

        repository.enqueueModeSessionSave(currentUserId, snapshot) { res ->
            _uiState.update { current ->
                if (current.activeFriendSessionId == sessionId) {
                    current.copy(
                        friendAutoSaveStatus = if (res.isSuccess) "Gravado automaticamente" else "Erro ao gravar"
                    )
                } else {
                    current
                }
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    private fun updateAttemptLog(
        map: Map<String, TrickAttemptCount>,
        trick: SkateTrick,
        landed: Boolean
    ): Map<String, TrickAttemptCount> {
        val prev = map[trick.id] ?: TrickAttemptCount(trick)
        val next = if (landed) prev.copy(hits = prev.hits + 1) else prev.copy(misses = prev.misses + 1)
        return map + (trick.id to next)
    }

    companion object {
        const val SKATE_LETTERS = "SKATE"

        fun formatLetters(count: Int): String =
            if (count <= 0) "0 letras" else SKATE_LETTERS.take(count.coerceAtMost(5))
    }
}

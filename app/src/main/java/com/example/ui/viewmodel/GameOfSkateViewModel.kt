package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.catalog.TrickCatalog
import com.example.data.model.SkateTrick
import com.example.data.model.TrickCategory
import com.example.data.model.TrickLogInput
import com.example.data.repository.SessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class GameOfSkateSubMode { VS_CPU, VS_FRIEND }

enum class CpuDifficulty(
    val label: String,
    val maxLevel: Int,
    val cpuLandChance: Float
) {
    INICIAL("Inicial (Nív. 1-2)", 2, 0.58f),
    INTERMEDIARIO("Intermediário (Nív. 1-3)", 3, 0.74f),
    AVANCADO("Avançado (Nív. 1-5)", 5, 0.88f)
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
    val defenseTriesLeft: Int = 1,
    val matchHistory: List<GameOfSkateEvent> = emptyList(),
    val winnerLabel: String? = null,
    val loggedTricks: Map<String, TrickAttemptCount> = emptyMap(),
    // Vs. Friend state
    val friend1Name: String = "Jogador 1",
    val friend2Name: String = "Jogador 2",
    val friend1Letters: Int = 0,
    val friend2Letters: Int = 0,
    val friendTurn: Int = 1,
    val friendUndoStack: List<Pair<Int, Int>> = emptyList(),
    val friendSuggestedTrick: SkateTrick? = null,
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
        val firstTrick = pool.randomOrNull()
        val cpuLands = Random.nextFloat() < difficulty.cpuLandChance
        if (firstTrick != null && cpuLands) {
            _uiState.update {
                it.copy(
                    difficulty = difficulty,
                    cpuTurnPhase = CpuTurnPhase.PLAYER_DEFEND,
                    playerLetters = 0,
                    cpuLetters = 0,
                    activeTrick = firstTrick,
                    playerTrickOptions = pool.shuffled().take(4),
                    defenseTriesLeft = 1,
                    matchHistory = listOf(
                        GameOfSkateEvent("Máquina mandou: ${firstTrick.name}! Sua vez de defender.", true)
                    ),
                    winnerLabel = null,
                    loggedTricks = emptyMap()
                )
            }
        } else {
            val trickName = firstTrick?.name ?: "Ollie"
            _uiState.update {
                it.copy(
                    difficulty = difficulty,
                    cpuTurnPhase = CpuTurnPhase.PLAYER_SET_CHOOSE,
                    playerLetters = 0,
                    cpuLetters = 0,
                    activeTrick = null,
                    playerTrickOptions = pool.shuffled().take(4),
                    defenseTriesLeft = 1,
                    matchHistory = listOf(
                        GameOfSkateEvent("Máquina errou a tentativa ($trickName)! Agora você puxa a manobra.", false)
                    ),
                    winnerLabel = null,
                    loggedTricks = emptyMap()
                )
            }
        }
    }

    fun cpuRollNewSetTrick() {
        val state = _uiState.value
        val pool = TrickCatalog.tricksUpToLevel(
            state.difficulty.maxLevel,
            setOf(TrickCategory.SOLO, TrickCategory.BORDA)
        )
        val trick = pool.randomOrNull() ?: return
        val cpuLands = Random.nextFloat() < state.difficulty.cpuLandChance

        if (cpuLands) {
            val triesOnLastLetter = if (state.playerLetters == 4) 2 else 1
            _uiState.update {
                it.copy(
                    cpuTurnPhase = CpuTurnPhase.PLAYER_DEFEND,
                    activeTrick = trick,
                    defenseTriesLeft = triesOnLastLetter,
                    matchHistory = (listOf(GameOfSkateEvent("Máquina acertou ${trick.name}. Defenda!", true)) + it.matchHistory).take(12)
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    cpuTurnPhase = CpuTurnPhase.PLAYER_SET_CHOOSE,
                    activeTrick = null,
                    playerTrickOptions = pool.shuffled().take(4),
                    matchHistory = (listOf(GameOfSkateEvent("Máquina errou ${trick.name}! Sua vez de puxar.", false)) + it.matchHistory).take(12)
                )
            }
        }
    }

    fun onPlayerDefendResult(landed: Boolean) {
        val state = _uiState.value
        val trick = state.activeTrick ?: return
        val updatedLog = updateAttemptLog(state.loggedTricks, trick, landed)

        if (landed) {
            _uiState.update {
                it.copy(
                    loggedTricks = updatedLog,
                    cpuTurnPhase = CpuTurnPhase.CPU_SET_TRICK,
                    matchHistory = (listOf(GameOfSkateEvent("Você defendeu ${trick.name}! Máquina continua puxando.", true)) + it.matchHistory).take(12)
                )
            }
            cpuRollNewSetTrick()
        } else {
            val remainingTries = state.defenseTriesLeft - 1
            if (remainingTries > 0) {
                _uiState.update {
                    it.copy(
                        loggedTricks = updatedLog,
                        defenseTriesLeft = remainingTries,
                        matchHistory = (listOf(GameOfSkateEvent("Última letra (E): você tem mais 1 tentativa em ${trick.name}!", false)) + it.matchHistory).take(12)
                    )
                }
            } else {
                val nextLetters = (state.playerLetters + 1).coerceAtMost(5)
                val letterChar = SKATE_LETTERS.getOrNull(nextLetters - 1) ?: 'E'
                if (nextLetters >= 5) {
                    _uiState.update {
                        it.copy(
                            playerLetters = 5,
                            loggedTricks = updatedLog,
                            cpuTurnPhase = CpuTurnPhase.MATCH_OVER,
                            winnerLabel = "Máquina venceu (S.K.A.T.E.)",
                            matchHistory = (listOf(GameOfSkateEvent("Você levou a letra $letterChar em ${trick.name}. Fim de jogo!", false)) + it.matchHistory).take(12)
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            playerLetters = nextLetters,
                            loggedTricks = updatedLog,
                            cpuTurnPhase = CpuTurnPhase.CPU_SET_TRICK,
                            matchHistory = (listOf(GameOfSkateEvent("Você errou ${trick.name} -> Letra '$letterChar'!", false)) + it.matchHistory).take(12)
                        )
                    }
                    cpuRollNewSetTrick()
                }
            }
        }
    }

    fun rerollPlayerTrickOptions() {
        val state = _uiState.value
        val pool = TrickCatalog.tricksUpToLevel(
            state.difficulty.maxLevel,
            setOf(TrickCategory.SOLO, TrickCategory.BORDA)
        )
        _uiState.update { it.copy(playerTrickOptions = pool.shuffled().take(4)) }
    }

    fun onPlayerAttemptSetTrick(trick: SkateTrick, landed: Boolean) {
        val state = _uiState.value
        val updatedLog = updateAttemptLog(state.loggedTricks, trick, landed)

        if (!landed) {
            _uiState.update {
                it.copy(
                    loggedTricks = updatedLog,
                    cpuTurnPhase = CpuTurnPhase.CPU_SET_TRICK,
                    matchHistory = (listOf(GameOfSkateEvent("Você errou sua manobra (${trick.name}). Vez da Máquina puxar.", false)) + it.matchHistory).take(12)
                )
            }
            cpuRollNewSetTrick()
            return
        }

        // Player landed! CPU defends (2 tries if CPU is on final 'E')
        val cpuMaxTries = if (state.cpuLetters == 4) 2 else 1
        var cpuDefended = false
        for (attempt in 1..cpuMaxTries) {
            if (Random.nextFloat() < state.difficulty.cpuLandChance) {
                cpuDefended = true
                break
            }
        }

        if (cpuDefended) {
            val pool = TrickCatalog.tricksUpToLevel(
                state.difficulty.maxLevel,
                setOf(TrickCategory.SOLO, TrickCategory.BORDA)
            )
            _uiState.update {
                it.copy(
                    loggedTricks = updatedLog,
                    cpuTurnPhase = CpuTurnPhase.PLAYER_SET_CHOOSE,
                    playerTrickOptions = pool.shuffled().take(4),
                    matchHistory = (listOf(GameOfSkateEvent("Você acertou ${trick.name} e a Máquina também defendeu! Continue puxando.", true)) + it.matchHistory).take(12)
                )
            }
        } else {
            val nextCpuLetters = (state.cpuLetters + 1).coerceAtMost(5)
            val letterChar = SKATE_LETTERS.getOrNull(nextCpuLetters - 1) ?: 'E'
            if (nextCpuLetters >= 5) {
                _uiState.update {
                    it.copy(
                        cpuLetters = 5,
                        loggedTricks = updatedLog,
                        cpuTurnPhase = CpuTurnPhase.MATCH_OVER,
                        winnerLabel = "Você venceu a Máquina!",
                        matchHistory = (listOf(GameOfSkateEvent("Máquina errou ${trick.name} e fechou S.K.A.T.E.! Vitória!", true)) + it.matchHistory).take(12)
                    )
                }
            } else {
                val pool = TrickCatalog.tricksUpToLevel(
                    state.difficulty.maxLevel,
                    setOf(TrickCategory.SOLO, TrickCategory.BORDA)
                )
                _uiState.update {
                    it.copy(
                        cpuLetters = nextCpuLetters,
                        loggedTricks = updatedLog,
                        cpuTurnPhase = CpuTurnPhase.PLAYER_SET_CHOOSE,
                        playerTrickOptions = pool.shuffled().take(4),
                        matchHistory = (listOf(GameOfSkateEvent("Você acertou ${trick.name}! Máquina levou a letra '$letterChar'!", true)) + it.matchHistory).take(12)
                    )
                }
            }
        }
    }

    // === VS FRIEND MODE ===
    fun updateFriendNames(name1: String, name2: String) {
        _uiState.update {
            it.copy(
                friend1Name = name1.take(18).ifBlank { "Jogador 1" },
                friend2Name = name2.take(18).ifBlank { "Jogador 2" }
            )
        }
    }

    fun addLetterToFriend(playerIndex: Int) {
        _uiState.update { state ->
            if (state.friendWinner != null) return@update state
            val snapshot = state.friend1Letters to state.friend2Letters
            if (playerIndex == 1) {
                val next = (state.friend1Letters + 1).coerceAtMost(5)
                state.copy(
                    friend1Letters = next,
                    friendUndoStack = state.friendUndoStack + snapshot,
                    friendTurn = if (next < 5) 2 else state.friendTurn
                )
            } else {
                val next = (state.friend2Letters + 1).coerceAtMost(5)
                state.copy(
                    friend2Letters = next,
                    friendUndoStack = state.friendUndoStack + snapshot,
                    friendTurn = if (next < 5) 1 else state.friendTurn
                )
            }
        }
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
                friendUndoStack = state.friendUndoStack.dropLast(1)
            )
        }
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
                friendSuggestedTrick = null
            )
        }
    }

    fun saveCpuTricksToSession() {
        val entries = _uiState.value.loggedTricks.values
            .filter { it.hits > 0 || it.misses > 0 }
            .map { TrickLogInput(it.trick, it.hits, it.misses) }
        if (entries.isEmpty()) {
            _uiState.update { it.copy(feedbackMessage = "Jogue ao menos uma manobra para registrar.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val res = repository.recordTrickResults(
                userId = currentUserId,
                spotName = "Game of S.K.A.T.E.",
                results = entries
            )
            _uiState.update {
                if (res.isSuccess) {
                    it.copy(
                        isSaving = false,
                        loggedTricks = emptyMap(),
                        feedbackMessage = "Manobras do Game of S.K.A.T.E. salvas na sessão!"
                    )
                } else {
                    it.copy(
                        isSaving = false,
                        feedbackMessage = res.exceptionOrNull()?.localizedMessage ?: "Erro ao salvar."
                    )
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
    }
}

package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TrickCategory(
    val displayName: String,
    val shortCode: String,
    val firestoreKey: String
) {
    SOLO("Solo", "SOLO", "SOLO"),
    BORDA("Borda", "BORDA", "BORDA"),
    GRIND("Grind", "GRIND", "GRIND"),
    AEREO("Aéreo", "AÉREO", "AEREO"),
    TRANSITION("Transition", "TRANS", "TRANSITION"),
    FREESTYLE("Freestyle", "FREE", "FREESTYLE");

    companion object {
        fun fromFirestore(raw: String?): TrickCategory {
            return entries.firstOrNull { it.firestoreKey == raw } ?: SOLO
        }
    }
}

enum class SkillLevel(
    val level: Int,
    val title: String,
    val tierLabel: String
) {
    LEVEL_1(1, "Nível 1", "Inicial • Base"),
    LEVEL_2(2, "Nível 2", "Inicial • Consistência"),
    LEVEL_3(3, "Nível 3", "Intermediário"),
    LEVEL_4(4, "Nível 4", "Avançado"),
    LEVEL_5(5, "Nível 5", "Avançado • Pro");

    companion object {
        fun fromInt(value: Int): SkillLevel =
            entries.firstOrNull { it.level == value } ?: LEVEL_1
    }
}

data class SkateTrick(
    val id: String,
    val name: String,
    val category: TrickCategory,
    val level: Int,
    val points: Int,
    val tip: String,
    val base: String = "Regular",
    val direction: String = "Neutra",
    val modality: String = "Solo / Street"
)

data class TrickLogInput(
    val trick: SkateTrick,
    val hits: Int,
    val misses: Int
)

@Keep
@IgnoreExtraProperties
data class TrainingSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val spotName: String = "",
    val notes: String = "",
    val totalHits: Long = 0L,
    val totalMisses: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SessionTrickEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sessionId: String = "",
    val trickId: String = "",
    val trickName: String = "",
    val category: String = TrickCategory.SOLO.firestoreKey,
    val level: Long = 1L,
    val hits: Long = 0L,
    val misses: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun trickCategory(): TrickCategory = TrickCategory.fromFirestore(category)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

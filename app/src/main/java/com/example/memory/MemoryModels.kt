package com.example.memory

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class MemoryCategory(val label: String) {
    PREFERENCE("Preferences"),
    FACT("Facts"),
    PROJECT("Projects"),
    PERSONAL("Personal");

    companion object {
        fun fromRaw(raw: String?): MemoryCategory {
            if (raw.isNullOrBlank()) return FACT
            return entries.firstOrNull {
                it.name.equals(raw.trim(), ignoreCase = true) ||
                    it.label.equals(raw.trim(), ignoreCase = true)
            } ?: FACT
        }
    }
}

@Entity(tableName = "long_term_memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val slotKey: String,
    val encryptedContent: String,
    val encryptedKeywords: String,
    val languageHint: String = "en",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class MemoryItem(
    val id: Long,
    val category: MemoryCategory,
    val slotKey: String,
    val content: String,
    val keywords: List<String>,
    val languageHint: String,
    val createdAt: Long,
    val updatedAt: Long
)

enum class MemoryActionType {
    NONE,
    SAVE,
    UPDATE,
    DELETE
}

data class MemoryDirective(
    val action: MemoryActionType = MemoryActionType.NONE,
    val category: MemoryCategory = MemoryCategory.FACT,
    val slotKey: String = "",
    val content: String = "",
    val query: String = ""
)

sealed class MemoryMutationResult {
    data class Saved(val item: MemoryItem) : MemoryMutationResult()
    data class Updated(val item: MemoryItem) : MemoryMutationResult()
    data class Deleted(val items: List<MemoryItem>) : MemoryMutationResult()
    data class NeedsConfirmation(val candidates: List<MemoryItem>, val query: String) : MemoryMutationResult()
    data class BlockedSensitive(val reason: String) : MemoryMutationResult()
    data class NotFound(val query: String) : MemoryMutationResult()
    data object Empty : MemoryMutationResult()
}

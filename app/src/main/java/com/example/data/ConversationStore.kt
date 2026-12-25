package com.example.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

enum class ChatRole {
    USER,
    ASSISTANT,
    SYSTEM
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: ChatRole,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val badge: String? = null,
    val isError: Boolean = false
)

/**
 * Short-term in-memory conversation store.
 * Intentionally separate from the persistent encrypted long-term MemoryRepository.
 */
class ConversationStore(private val maxMessages: Int = 60) {
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    fun addMessage(
        role: ChatRole,
        content: String,
        badge: String? = null,
        isError: Boolean = false
    ): ChatMessage {
        val msg = ChatMessage(
            role = role,
            content = content,
            badge = badge,
            isError = isError
        )
        _messages.update { current ->
            (current + msg).takeLast(maxMessages)
        }
        return msg
    }

    fun recentHistory(limit: Int = 10): List<ChatMessage> {
        return _messages.value
            .filter { !it.isError && it.role != ChatRole.SYSTEM }
            .takeLast(limit)
    }

    fun clear() {
        _messages.value = emptyList()
    }
}

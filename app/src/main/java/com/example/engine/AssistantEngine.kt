package com.example.engine

import com.example.ai.DeviceActionType
import com.example.ai.GeminiClient
import com.example.ai.GeminiPrompts
import com.example.ai.GeminiResult
import com.example.ai.PlanParser
import com.example.ai.PlannedAction
import com.example.data.ChatMessage
import com.example.data.ChatRole
import com.example.data.ConversationStore
import com.example.device.ActionExecutionOutcome
import com.example.device.ActionExecutor
import com.example.device.IshaAccessibilityService
import com.example.memory.MemoryActionType
import com.example.memory.MemoryDetector
import com.example.memory.MemoryDirective
import com.example.memory.MemoryItem
import com.example.memory.MemoryMutationResult
import com.example.memory.MemoryRepository
import com.example.memory.SensitiveDataGuard
import com.example.settings.SettingsRepository
import com.example.voice.SpeechInput
import com.example.voice.SpeechOutput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AssistantMode {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR
}

sealed class PendingConfirmation {
    data class ActionConfirm(
        val action: PlannedAction,
        val reason: String
    ) : PendingConfirmation()

    data class MemoryDeleteConfirm(
        val candidates: List<MemoryItem>,
        val query: String
    ) : PendingConfirmation()
}

data class EngineUiEvent(
    val id: Long = System.nanoTime(),
    val message: String
)

class AssistantEngine(
    private val conversationStore: ConversationStore,
    private val memoryRepository: MemoryRepository,
    private val settingsRepository: SettingsRepository,
    private val geminiClient: GeminiClient,
    private val speechInput: SpeechInput,
    private val speechOutput: SpeechOutput,
    private val actionExecutor: ActionExecutor
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _isThinking = MutableStateFlow(false)
    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _pendingConfirmation = MutableStateFlow<PendingConfirmation?>(null)
    val pendingConfirmation: StateFlow<PendingConfirmation?> = _pendingConfirmation.asStateFlow()

    private val _toastEvent = MutableStateFlow<EngineUiEvent?>(null)
    val toastEvent: StateFlow<EngineUiEvent?> = _toastEvent.asStateFlow()

    val messages: StateFlow<List<ChatMessage>> = conversationStore.messages
    val audioLevel: StateFlow<Float> = speechInput.audioLevel
    val partialTranscript: StateFlow<String> = speechInput.partialText

    val mode: StateFlow<AssistantMode> = combine(
        speechInput.isListening,
        _isThinking,
        speechOutput.isSpeaking,
        _lastError
    ) { listening, thinking, speaking, error ->
        when {
            listening -> AssistantMode.LISTENING
            thinking -> AssistantMode.THINKING
            speaking -> AssistantMode.SPEAKING
            error != null -> AssistantMode.ERROR
            else -> AssistantMode.IDLE
        }
    }.stateIn(scope, SharingStarted.Eagerly, AssistantMode.IDLE)

    private var activeRequestJob: Job? = null

    fun toggleListening() {
        when (mode.value) {
            AssistantMode.LISTENING -> speechInput.stop()
            AssistantMode.SPEAKING -> {
                speechOutput.stop()
                startListening()
            }
            AssistantMode.THINKING -> cancelCurrent()
            AssistantMode.IDLE, AssistantMode.ERROR -> startListening()
        }
    }

    fun startListening() {
        _lastError.value = null
        speechOutput.stop()
        val langTag = settingsRepository.settings.value.languageMode.localeTag
        speechInput.start(
            languageTag = langTag,
            onResult = { transcript ->
                submitText(transcript)
            },
            onError = { errorMsg ->
                _lastError.value = errorMsg
                emitToast(errorMsg)
            }
        )
    }

    fun cancelCurrent() {
        activeRequestJob?.cancel()
        activeRequestJob = null
        speechInput.cancel()
        speechOutput.stop()
        _isThinking.value = false
        _lastError.value = null
    }

    fun submitText(rawInput: String) {
        val text = rawInput.trim()
        if (text.isEmpty()) return

        _lastError.value = null
        speechOutput.stop()
        conversationStore.addMessage(ChatRole.USER, text)

        activeRequestJob?.cancel()
        activeRequestJob = scope.launch {
            _isThinking.value = true
            try {
                processUserMessage(text)
            } finally {
                _isThinking.value = false
            }
        }
    }

    private suspend fun processUserMessage(userText: String) {
        val settings = settingsRepository.settings.value
        val explicitDirective = MemoryDetector.detectExplicitDirective(userText)

        // Check for sensitive secret before touching Gemini or Memory
        if (explicitDirective != null &&
            (explicitDirective.action == MemoryActionType.SAVE || explicitDirective.action == MemoryActionType.UPDATE)
        ) {
            SensitiveDataGuard.check(explicitDirective.content)?.let { reason ->
                val safeReply = "I cannot save that to memory. $reason"
                conversationStore.addMessage(ChatRole.ASSISTANT, safeReply, badge = "Blocked for privacy")
                speakIfEnabled(safeReply)
                return
            }
        }

        // Execute explicit delete/forget locally first so ambiguous matches ask confirmation
        if (explicitDirective?.action == MemoryActionType.DELETE) {
            handleMemoryDirective(explicitDirective, speakFeedback = true)
            return
        }

        // Retrieve ONLY the top relevant memories (bounded context, max 5)
        val relevantMemories = memoryRepository.retrieveRelevant(userText, maxItems = 5)
        val memoryBadgeParts = mutableListOf<String>()
        if (relevantMemories.isNotEmpty() && MemoryDetector.isLikelyRecallQuery(userText)) {
            memoryBadgeParts.add("Recalled ${relevantMemories.size}")
        }

        // Apply explicit local SAVE/UPDATE right away so it survives even without network
        var localSavedBadge: String? = null
        if (explicitDirective != null &&
            (explicitDirective.action == MemoryActionType.SAVE || explicitDirective.action == MemoryActionType.UPDATE)
        ) {
            when (val res = memoryRepository.saveOrUpdate(
                content = explicitDirective.content,
                category = explicitDirective.category,
                explicitSlotKey = explicitDirective.slotKey
            )) {
                is MemoryMutationResult.Saved -> localSavedBadge = "Saved to memory"
                is MemoryMutationResult.Updated -> localSavedBadge = "Updated memory"
                is MemoryMutationResult.BlockedSensitive -> {
                    val safeReply = "I cannot save that to memory. ${res.reason}"
                    conversationStore.addMessage(ChatRole.ASSISTANT, safeReply, badge = "Blocked for privacy")
                    speakIfEnabled(safeReply)
                    return
                }
                else -> Unit
            }
        }

        val apiKey = settingsRepository.getApiKey()
        if (apiKey.isBlank()) {
            val fallbackReply = when {
                localSavedBadge != null ->
                    "Got it! I have ${if (localSavedBadge == "Updated memory") "updated" else "saved"} that in encrypted long-term memory. Add your Gemini API key in Settings for full AI replies."
                relevantMemories.isNotEmpty() -> {
                    val summary = relevantMemories.joinToString("; ") { it.content }
                    "From your memory: $summary"
                }
                else ->
                    "Please add your Gemini API key in Settings to chat with ISHA."
            }
            val badge = listOfNotNull(localSavedBadge, memoryBadgeParts.firstOrNull()).joinToString(" • ").ifBlank { null }
            conversationStore.addMessage(ChatRole.ASSISTANT, fallbackReply, badge = badge, isError = localSavedBadge == null && relevantMemories.isEmpty())
            speakIfEnabled(fallbackReply)
            return
        }

        // Attach untrusted screen text ONLY if user explicitly asked about the screen
        val lowerText = userText.lowercase()
        val wantsScreenRead = listOf(
            "on my screen", "read screen", "read my screen", "see my screen", "what's on screen",
            "whats on screen", "screen par", "screen pe", "screen poro", "screen dekho",
            "screen-e ki", "screen e ki", "lekha pore", "lekha poro", "स्क्रीन"
        ).any { lowerText.contains(it) }
        val untrustedScreenText = if (wantsScreenRead) IshaAccessibilityService.getScreenSnapshot() else null

        if (wantsScreenRead && untrustedScreenText.isNullOrBlank()) {
            val hint = "Screen Reader is not enabled yet. Open Settings, turn on ISHA Screen Reader, and ask me again to read your screen."
            conversationStore.addMessage(ChatRole.ASSISTANT, hint, badge = "Permission needed")
            speakIfEnabled(hint)
            return
        }

        val systemInstruction = GeminiPrompts.buildSystemInstruction(settings.languageMode)
        val userPrompt = GeminiPrompts.buildUserContextPrompt(
            userMessage = userText,
            relevantMemories = relevantMemories,
            recentHistory = conversationStore.recentHistory(limit = 8),
            untrustedScreenText = untrustedScreenText
        )

        when (val result = geminiClient.generateReply(apiKey, settings.selectedModel, systemInstruction, userPrompt)) {
            is GeminiResult.Failure -> {
                if (localSavedBadge != null) {
                    val reply = "Saved to your encrypted memory. (${result.message})"
                    conversationStore.addMessage(ChatRole.ASSISTANT, reply, badge = localSavedBadge, isError = true)
                    speakIfEnabled("Saved to your memory, though I couldn't reach Gemini right now.")
                } else {
                    _lastError.value = result.message
                    conversationStore.addMessage(ChatRole.ASSISTANT, result.message, isError = true)
                    emitToast(result.message)
                }
            }
            is GeminiResult.Success -> {
                val plan = PlanParser.parse(result.rawText)

                // If explicit local directive wasn't already handled, allow Gemini's memoryAction
                // only when NOT reading untrusted screen text (prevents prompt-injection memory writes!)
                var finalMemBadge = localSavedBadge
                if (finalMemBadge == null && untrustedScreenText == null && plan.memoryDirective.action != MemoryActionType.NONE) {
                    finalMemBadge = applyModelMemoryDirective(plan.memoryDirective)
                }

                val combinedBadge = listOfNotNull(finalMemBadge, memoryBadgeParts.firstOrNull())
                    .joinToString(" • ")
                    .ifBlank { null }

                conversationStore.addMessage(
                    ChatRole.ASSISTANT,
                    plan.reply,
                    badge = combinedBadge
                )
                speakIfEnabled(plan.reply)

                // Block device actions sourced while inspecting untrusted screen text
                // so external text cannot hijack phone control.
                val allowedActions = if (untrustedScreenText != null) {
                    emptyList()
                } else {
                    plan.actions
                }

                // Execute planned device actions with confirmation gate
                for (action in allowedActions) {
                    if (action.type == DeviceActionType.NONE) continue
                    when (val outcome = actionExecutor.evaluateAndExecute(action, alreadyConfirmed = false)) {
                        is ActionExecutionOutcome.Executed -> {
                            if (outcome.message.isNotBlank()) emitToast(outcome.message)
                        }
                        is ActionExecutionOutcome.NeedsConfirmation -> {
                            _pendingConfirmation.value = PendingConfirmation.ActionConfirm(
                                action = outcome.action,
                                reason = outcome.summary
                            )
                        }
                        is ActionExecutionOutcome.ScreenRead -> {
                            val snippet = outcome.untrustedText.take(600)
                            conversationStore.addMessage(
                                ChatRole.ASSISTANT,
                                "Screen text:\n$snippet",
                                badge = "Screen read (untrusted)"
                            )
                            speakIfEnabled(snippet)
                        }
                        is ActionExecutionOutcome.Failed -> {
                            emitToast(outcome.message)
                        }
                    }
                }
            }
        }
    }

    private suspend fun handleMemoryDirective(directive: MemoryDirective, speakFeedback: Boolean) {
        when (val result = memoryRepository.deleteByQuery(directive.query)) {
            is MemoryMutationResult.Deleted -> {
                val reply = "Okay, I've forgotten: ${result.items.first().content}"
                conversationStore.addMessage(ChatRole.ASSISTANT, reply, badge = "Deleted memory")
                if (speakFeedback) speakIfEnabled(reply)
            }
            is MemoryMutationResult.NeedsConfirmation -> {
                _pendingConfirmation.value = PendingConfirmation.MemoryDeleteConfirm(
                    candidates = result.candidates,
                    query = result.query
                )
                val reply = "I found ${result.candidates.size} memories matching \"${result.query}\". Please confirm which one to remove."
                conversationStore.addMessage(ChatRole.ASSISTANT, reply, badge = "Confirmation required")
                if (speakFeedback) speakIfEnabled(reply)
            }
            is MemoryMutationResult.NotFound -> {
                val reply = "I couldn't find a saved memory matching \"${directive.query}\"."
                conversationStore.addMessage(ChatRole.ASSISTANT, reply)
                if (speakFeedback) speakIfEnabled(reply)
            }
            else -> Unit
        }
    }

    private suspend fun applyModelMemoryDirective(directive: MemoryDirective): String? {
        return when (directive.action) {
            MemoryActionType.SAVE, MemoryActionType.UPDATE -> {
                if (directive.content.isBlank()) return null
                when (memoryRepository.saveOrUpdate(
                    content = directive.content,
                    category = directive.category,
                    explicitSlotKey = directive.slotKey.ifBlank { null }
                )) {
                    is MemoryMutationResult.Saved -> "Saved to memory"
                    is MemoryMutationResult.Updated -> "Updated memory"
                    is MemoryMutationResult.BlockedSensitive -> "Blocked for privacy"
                    else -> null
                }
            }
            MemoryActionType.DELETE -> {
                val q = directive.query.ifBlank { directive.content }
                if (q.isNotBlank()) {
                    handleMemoryDirective(directive.copy(query = q), speakFeedback = false)
                }
                null
            }
            MemoryActionType.NONE -> null
        }
    }

    fun confirmPendingAction() {
        val pending = _pendingConfirmation.value ?: return
        _pendingConfirmation.value = null
        when (pending) {
            is PendingConfirmation.ActionConfirm -> {
                when (val outcome = actionExecutor.evaluateAndExecute(pending.action, alreadyConfirmed = true)) {
                    is ActionExecutionOutcome.Executed -> {
                        if (outcome.message.isNotBlank()) {
                            conversationStore.addMessage(ChatRole.SYSTEM, outcome.message)
                            emitToast(outcome.message)
                        }
                    }
                    is ActionExecutionOutcome.Failed -> emitToast(outcome.message)
                    is ActionExecutionOutcome.ScreenRead -> {
                        conversationStore.addMessage(
                            ChatRole.SYSTEM,
                            "Screen text captured (${outcome.untrustedText.length} chars, treated as untrusted)."
                        )
                    }
                    else -> Unit
                }
            }
            is PendingConfirmation.MemoryDeleteConfirm -> {
                scope.launch {
                    memoryRepository.deleteMultiple(pending.candidates.map { it.id })
                    emitToast("Deleted ${pending.candidates.size} memories.")
                }
            }
        }
    }

    fun deleteSpecificMemoryCandidates(ids: List<Long>) {
        _pendingConfirmation.value = null
        if (ids.isEmpty()) return
        scope.launch {
            memoryRepository.deleteMultiple(ids)
            emitToast(if (ids.size == 1) "Memory removed." else "Deleted ${ids.size} memories.")
        }
    }

    fun dismissConfirmation() {
        _pendingConfirmation.value = null
        emitToast("Cancelled.")
    }

    fun clearConversation() {
        conversationStore.clear()
        emitToast("Conversation cleared. Long-term memories preserved.")
    }

    fun clearToast() {
        _toastEvent.value = null
    }

    private fun speakIfEnabled(text: String) {
        val settings = settingsRepository.settings.value
        if (settings.ttsEnabled) {
            speechOutput.speak(text, settings.languageMode.localeTag)
        }
    }

    private fun emitToast(message: String) {
        _toastEvent.value = EngineUiEvent(message = message)
    }

    fun release() {
        activeRequestJob?.cancel()
        speechInput.destroy()
        speechOutput.shutdown()
    }
}

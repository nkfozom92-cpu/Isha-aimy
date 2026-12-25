package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiClient
import com.example.ai.GeminiResult
import com.example.data.ChatMessage
import com.example.data.ConversationStore
import com.example.device.ActionExecutor
import com.example.device.AppLauncher
import com.example.engine.AssistantEngine
import com.example.engine.AssistantMode
import com.example.engine.EngineUiEvent
import com.example.engine.PendingConfirmation
import com.example.memory.IshaDatabase
import com.example.memory.MemoryCategory
import com.example.memory.MemoryDetector
import com.example.memory.MemoryItem
import com.example.memory.MemoryMutationResult
import com.example.memory.MemoryRepository
import com.example.security.KeystoreCrypto
import com.example.settings.AppSettings
import com.example.settings.SettingsRepository
import com.example.settings.SpeechLanguageMode
import com.example.voice.SpeechInput
import com.example.voice.SpeechOutput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class IshaDestination {
    HOME,
    CHAT,
    MEMORY,
    SETTINGS
}

sealed class ConnectionTestState {
    data object Idle : ConnectionTestState()
    data object Testing : ConnectionTestState()
    data class Success(val message: String) : ConnectionTestState()
    data class Error(val message: String) : ConnectionTestState()
}

class IshaViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val memoryRepository = MemoryRepository(
        dao = IshaDatabase.getInstance(application).memoryDao(),
        cipher = KeystoreCrypto("isha_ai_master_key_v1")
    )
    private val conversationStore = ConversationStore()
    private val geminiClient = GeminiClient()
    private val speechInput = SpeechInput(application)
    private val speechOutput = SpeechOutput(application)
    private val actionExecutor = ActionExecutor(application, AppLauncher(application))

    val engine = AssistantEngine(
        conversationStore = conversationStore,
        memoryRepository = memoryRepository,
        settingsRepository = settingsRepository,
        geminiClient = geminiClient,
        speechInput = speechInput,
        speechOutput = speechOutput,
        actionExecutor = actionExecutor
    )

    val settings: StateFlow<AppSettings> = settingsRepository.settings
    val mode: StateFlow<AssistantMode> = engine.mode
    val audioLevel: StateFlow<Float> = engine.audioLevel
    val partialTranscript: StateFlow<String> = engine.partialTranscript
    val messages: StateFlow<List<ChatMessage>> = engine.messages
    val pendingConfirmation: StateFlow<PendingConfirmation?> = engine.pendingConfirmation
    val toastEvent: StateFlow<EngineUiEvent?> = engine.toastEvent

    private val _currentDestination = MutableStateFlow(IshaDestination.HOME)
    val currentDestination: StateFlow<IshaDestination> = _currentDestination.asStateFlow()

    private val _memorySearchQuery = MutableStateFlow("")
    val memorySearchQuery: StateFlow<String> = _memorySearchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<MemoryCategory?>(null)
    val selectedCategory: StateFlow<MemoryCategory?> = _selectedCategory.asStateFlow()

    private val _memoryFeedback = MutableStateFlow<String?>(null)
    val memoryFeedback: StateFlow<String?> = _memoryFeedback.asStateFlow()

    private val _connectionTestState = MutableStateFlow<ConnectionTestState>(ConnectionTestState.Idle)
    val connectionTestState: StateFlow<ConnectionTestState> = _connectionTestState.asStateFlow()

    val allMemories: StateFlow<List<MemoryItem>> = memoryRepository.allMemories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredMemories: StateFlow<List<MemoryItem>> = combine(
        allMemories,
        _memorySearchQuery,
        _selectedCategory
    ) { items, query, category ->
        val byCategory = if (category == null) items else items.filter { it.category == category }
        val q = query.trim()
        if (q.isEmpty()) {
            byCategory
        } else {
            val lower = q.lowercase()
            byCategory.filter { item ->
                item.content.lowercase().contains(lower) ||
                    item.slotKey.lowercase().contains(lower) ||
                    item.category.label.lowercase().contains(lower) ||
                    MemoryDetector.scoreRelevance(q, item) >= 1.5
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun navigateTo(destination: IshaDestination) {
        _currentDestination.value = destination
    }

    fun updateMemorySearch(query: String) {
        _memorySearchQuery.value = query
    }

    fun selectMemoryCategory(category: MemoryCategory?) {
        _selectedCategory.value = category
    }

    fun addManualMemory(content: String, category: MemoryCategory) {
        viewModelScope.launch {
            when (val res = memoryRepository.saveOrUpdate(content, category)) {
                is MemoryMutationResult.Saved -> _memoryFeedback.value = "Memory saved securely."
                is MemoryMutationResult.Updated -> _memoryFeedback.value = "Existing memory updated."
                is MemoryMutationResult.BlockedSensitive -> _memoryFeedback.value = res.reason
                MemoryMutationResult.Empty -> _memoryFeedback.value = "Please enter something to remember."
                else -> Unit
            }
        }
    }

    fun editMemory(id: Long, newContent: String, newCategory: MemoryCategory) {
        viewModelScope.launch {
            when (val res = memoryRepository.updateMemory(id, newContent, newCategory)) {
                is MemoryMutationResult.Updated -> _memoryFeedback.value = "Memory updated."
                is MemoryMutationResult.BlockedSensitive -> _memoryFeedback.value = res.reason
                MemoryMutationResult.Empty -> _memoryFeedback.value = "Memory cannot be empty."
                else -> _memoryFeedback.value = "Could not update memory."
            }
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch {
            memoryRepository.deleteById(id)
            _memoryFeedback.value = "Memory deleted."
        }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            memoryRepository.clearAll()
            _memoryFeedback.value = "All memories cleared."
        }
    }

    fun clearMemoryFeedback() {
        _memoryFeedback.value = null
    }

    fun saveApiKey(key: String) {
        settingsRepository.setApiKey(key)
        _connectionTestState.value = ConnectionTestState.Idle
    }

    fun clearApiKey() {
        settingsRepository.clearApiKey()
        _connectionTestState.value = ConnectionTestState.Idle
    }

    fun getApiKeyMaskedPreview(): String {
        val raw = settingsRepository.getApiKey()
        if (raw.length <= 8) return if (raw.isEmpty()) "" else "••••"
        return "${raw.take(4)}••••••••${raw.takeLast(4)}"
    }

    fun setModel(model: String) {
        settingsRepository.setModel(model)
        _connectionTestState.value = ConnectionTestState.Idle
    }

    fun setTtsEnabled(enabled: Boolean) {
        settingsRepository.setTtsEnabled(enabled)
        if (!enabled) speechOutput.stop()
    }

    fun setLanguageMode(mode: SpeechLanguageMode) {
        settingsRepository.setLanguageMode(mode)
    }

    fun testGeminiConnection(overrideKey: String? = null, overrideModel: String? = null) {
        val key = overrideKey?.trim()?.takeIf { it.isNotEmpty() } ?: settingsRepository.getApiKey()
        val model = overrideModel?.trim()?.takeIf { it.isNotEmpty() } ?: settingsRepository.settings.value.selectedModel
        if (key.isEmpty()) {
            _connectionTestState.value = ConnectionTestState.Error("Enter an API key first.")
            return
        }
        viewModelScope.launch {
            _connectionTestState.value = ConnectionTestState.Testing
            when (val res = geminiClient.testConnection(key, model)) {
                is GeminiResult.Success ->
                    _connectionTestState.value = ConnectionTestState.Success("Connected to $model!")
                is GeminiResult.Failure ->
                    _connectionTestState.value = ConnectionTestState.Error(res.message)
            }
        }
    }

    fun clearConnectionTestState() {
        _connectionTestState.value = ConnectionTestState.Idle
    }

    override fun onCleared() {
        engine.release()
        super.onCleared()
    }
}

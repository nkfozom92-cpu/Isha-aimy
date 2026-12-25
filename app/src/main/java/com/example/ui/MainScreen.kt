package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ChatRole
import com.example.ui.components.IshaConfirmationDialog
import com.example.ui.components.IshaCosmicBackground
import com.example.ui.components.IshaFloatingBottomBar
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.OrbHomeScreen
import com.example.ui.screens.SettingsScreen

import com.example.FloatingLaunchAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Composable
fun MainScreen(
    vm: IshaViewModel = viewModel(),
    floatingLaunchActionFlow: StateFlow<FloatingLaunchAction?> = remember { MutableStateFlow(null) },
    onConsumeFloatingLaunchAction: () -> Unit = {}
) {
    val context = LocalContext.current
    val currentDestination by vm.currentDestination.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val mode by vm.mode.collectAsStateWithLifecycle()
    val audioLevel by vm.audioLevel.collectAsStateWithLifecycle()
    val partialTranscript by vm.partialTranscript.collectAsStateWithLifecycle()
    val messages by vm.messages.collectAsStateWithLifecycle()
    val allMemories by vm.allMemories.collectAsStateWithLifecycle()
    val filteredMemories by vm.filteredMemories.collectAsStateWithLifecycle()
    val memorySearch by vm.memorySearchQuery.collectAsStateWithLifecycle()
    val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
    val memoryFeedback by vm.memoryFeedback.collectAsStateWithLifecycle()
    val pendingConfirmation by vm.pendingConfirmation.collectAsStateWithLifecycle()
    val toastEvent by vm.toastEvent.collectAsStateWithLifecycle()
    val connectionTestState by vm.connectionTestState.collectAsStateWithLifecycle()
    val floatingAction by floatingLaunchActionFlow.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            vm.engine.startListening()
        }
    }

    val handleMicTrigger = {
        if (hasMicPermission) {
            vm.engine.toggleListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Back handler returns secondary screens cleanly to the Orb Home screen
    BackHandler(enabled = currentDestination != IshaDestination.HOME) {
        vm.navigateTo(IshaDestination.HOME)
    }

    LaunchedEffect(floatingAction) {
        when (floatingAction) {
            FloatingLaunchAction.START_VOICE -> {
                vm.navigateTo(IshaDestination.HOME)
                if (hasMicPermission) {
                    vm.engine.startListening()
                } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
                onConsumeFloatingLaunchAction()
            }
            FloatingLaunchAction.OPEN_CHAT -> {
                vm.navigateTo(IshaDestination.CHAT)
                onConsumeFloatingLaunchAction()
            }
            FloatingLaunchAction.READ_SCREEN -> {
                vm.navigateTo(IshaDestination.CHAT)
                vm.engine.submitText("Read my screen")
                onConsumeFloatingLaunchAction()
            }
            null -> Unit
        }
    }

    LaunchedEffect(toastEvent?.id) {
        toastEvent?.let {
            snackbarHostState.showSnackbar(it.message)
            vm.engine.clearToast()
        }
    }

    LaunchedEffect(memoryFeedback) {
        memoryFeedback?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearMemoryFeedback()
        }
    }

    val lastAssistantReply = remember(messages) {
        messages.lastOrNull { it.role == ChatRole.ASSISTANT }?.content
    }

    IshaCosmicBackground {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { _ ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    Crossfade(
                        targetState = currentDestination,
                        animationSpec = tween(220),
                        label = "isha_screen_transition"
                    ) { destination ->
                        when (destination) {
                            IshaDestination.HOME -> OrbHomeScreen(
                                mode = mode,
                                audioLevel = audioLevel,
                                partialTranscript = partialTranscript,
                                lastAssistantReply = lastAssistantReply,
                                hasApiKey = settings.hasApiKey,
                                activeModel = settings.selectedModel,
                                memoryCount = allMemories.size,
                                onOrbClick = handleMicTrigger,
                                onCancelClick = { vm.engine.cancelCurrent() },
                                onOpenSettings = { vm.navigateTo(IshaDestination.SETTINGS) },
                                onOpenMemory = { vm.navigateTo(IshaDestination.MEMORY) },
                                onOpenChat = { vm.navigateTo(IshaDestination.CHAT) }
                            )
                            IshaDestination.CHAT -> ChatScreen(
                                messages = messages,
                                mode = mode,
                                onSendMessage = { vm.engine.submitText(it) },
                                onClearConversation = { vm.engine.clearConversation() }
                            )
                            IshaDestination.MEMORY -> MemoryScreen(
                                memories = filteredMemories,
                                totalCount = allMemories.size,
                                searchQuery = memorySearch,
                                selectedCategory = selectedCategory,
                                onSearchChange = { vm.updateMemorySearch(it) },
                                onCategorySelect = { vm.selectMemoryCategory(it) },
                                onAddMemory = { content, category -> vm.addManualMemory(content, category) },
                                onEditMemory = { id, content, category -> vm.editMemory(id, content, category) },
                                onDeleteMemory = { vm.deleteMemory(it) },
                                onClearAll = { vm.clearAllMemories() }
                            )
                            IshaDestination.SETTINGS -> SettingsScreen(
                                settings = settings,
                                maskedKeyPreview = vm.getApiKeyMaskedPreview(),
                                hasMicPermission = hasMicPermission,
                                connectionTestState = connectionTestState,
                                onSaveApiKey = { vm.saveApiKey(it) },
                                onClearApiKey = { vm.clearApiKey() },
                                onSelectModel = { vm.setModel(it) },
                                onToggleTts = { vm.setTtsEnabled(it) },
                                onSelectLanguage = { vm.setLanguageMode(it) },
                                onRequestMicPermission = {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                onTestConnection = { key, model ->
                                    vm.testGeminiConnection(key, model)
                                }
                            )
                        }
                    }
                }

                // Compact floating bottom bar alongside the large Chat and Mic orbs
                IshaFloatingBottomBar(
                    currentDestination = currentDestination,
                    mode = mode,
                    onNavigate = { vm.navigateTo(it) },
                    onMicClick = handleMicTrigger
                )
            }
        }
    }

    pendingConfirmation?.let { pending ->
        IshaConfirmationDialog(
            pending = pending,
            onConfirm = { vm.engine.confirmPendingAction() },
            onDeleteSelected = { ids -> vm.engine.deleteSpecificMemoryCandidates(ids) },
            onDismiss = { vm.engine.dismissConfirmation() }
        )
    }
}

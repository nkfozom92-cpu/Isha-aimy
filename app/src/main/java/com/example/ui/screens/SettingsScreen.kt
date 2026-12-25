package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.BubbleChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.device.FloatingOrbService
import com.example.device.IshaAccessibilityService
import com.example.settings.AppSettings
import com.example.settings.SettingsRepository
import com.example.settings.SpeechLanguageMode
import com.example.ui.ConnectionTestState
import com.example.ui.components.IshaTopHeader
import com.example.ui.theme.IshaCyan
import com.example.ui.theme.IshaError
import com.example.ui.theme.IshaGlassBorder
import com.example.ui.theme.IshaGlassCard
import com.example.ui.theme.IshaGlassSurface
import com.example.ui.theme.IshaPurple
import com.example.ui.theme.IshaSuccess
import com.example.ui.theme.IshaTextMuted
import com.example.ui.theme.IshaTextPrimary
import com.example.ui.theme.IshaTextSecondary
import com.example.ui.theme.IshaVoid

@Composable
fun SettingsScreen(
    settings: AppSettings,
    maskedKeyPreview: String,
    hasMicPermission: Boolean,
    connectionTestState: ConnectionTestState,
    onSaveApiKey: (String) -> Unit,
    onClearApiKey: () -> Unit,
    onSelectModel: (String) -> Unit,
    onToggleTts: (Boolean) -> Unit,
    onSelectLanguage: (SpeechLanguageMode) -> Unit,
    onRequestMicPermission: () -> Unit,
    onTestConnection: (String?, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var apiKeyDraft by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var customModelDraft by remember(settings.selectedModel) { mutableStateOf(settings.selectedModel) }
    var accessibilityEnabled by remember { mutableStateOf(IshaAccessibilityService.isServiceEnabled(context)) }
    var canDrawOverlay by remember { mutableStateOf(FloatingOrbService.canDrawOverlay(context)) }
    val floatingRunning by FloatingOrbService.isRunning.collectAsStateWithLifecycle()

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        if (FloatingOrbService.canDrawOverlay(context)) {
            FloatingOrbService.start(context)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                accessibilityEnabled = IshaAccessibilityService.isServiceEnabled(context)
                canDrawOverlay = FloatingOrbService.canDrawOverlay(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IshaTopHeader()

        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = IshaTextPrimary
            )
            Text(
                text = stringResource(R.string.settings_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = IshaTextSecondary
            )

            // Gemini REST API Key & Model Section
            SettingsCard(title = stringResource(R.string.settings_api_section)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (settings.hasApiKey) Icons.Filled.CheckCircle else Icons.Filled.Key,
                        contentDescription = null,
                        tint = if (settings.hasApiKey) IshaSuccess else IshaCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (settings.hasApiKey) {
                            "${stringResource(R.string.settings_api_key_saved)} ($maskedKeyPreview)"
                        } else {
                            stringResource(R.string.settings_api_key_missing)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (settings.hasApiKey) IshaSuccess else IshaTextSecondary
                    )
                }

                OutlinedTextField(
                    value = apiKeyDraft,
                    onValueChange = { apiKeyDraft = it },
                    label = { Text(stringResource(R.string.settings_api_key_label)) },
                    placeholder = { Text(stringResource(R.string.settings_api_key_placeholder), color = IshaTextMuted) },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                imageVector = if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showKey) "Hide key" else "Show key",
                                tint = IshaTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IshaCyan,
                        unfocusedBorderColor = IshaGlassBorder,
                        focusedTextColor = IshaTextPrimary,
                        unfocusedTextColor = IshaTextPrimary,
                        focusedLabelColor = IshaCyan,
                        unfocusedLabelColor = IshaTextSecondary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_api_key_input")
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            if (apiKeyDraft.isNotBlank()) {
                                onSaveApiKey(apiKeyDraft)
                                apiKeyDraft = ""
                            }
                        },
                        enabled = apiKeyDraft.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = IshaCyan, contentColor = IshaVoid),
                        modifier = Modifier.testTag("settings_save_key_button")
                    ) {
                        Text(stringResource(R.string.action_save))
                    }

                    OutlinedButton(
                        onClick = {
                            onTestConnection(
                                apiKeyDraft.takeIf { it.isNotBlank() },
                                customModelDraft.takeIf { it.isNotBlank() }
                            )
                        },
                        border = BorderStroke(1.dp, IshaPurple.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("settings_test_connection_button")
                    ) {
                        if (connectionTestState is ConnectionTestState.Testing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = IshaCyan
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.settings_test_connection),
                                color = IshaTextPrimary
                            )
                        }
                    }

                    if (settings.hasApiKey) {
                        TextButton(onClick = onClearApiKey) {
                            Text(stringResource(R.string.settings_clear_key), color = IshaError)
                        }
                    }
                }

                when (connectionTestState) {
                    is ConnectionTestState.Success -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, null, tint = IshaSuccess, modifier = Modifier.size(16.dp))
                            Text(connectionTestState.message, style = MaterialTheme.typography.bodyMedium, color = IshaSuccess)
                        }
                    }
                    is ConnectionTestState.Error -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.ErrorOutline, null, tint = IshaError, modifier = Modifier.size(16.dp))
                            Text(connectionTestState.message, style = MaterialTheme.typography.bodyMedium, color = IshaError)
                        }
                    }
                    else -> Unit
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_model_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = IshaTextSecondary
                )
                Text(
                    text = if (com.example.ai.GeminiClient.isLiveModel(settings.selectedModel)) {
                        "Using Gemini Live API (WebSocket BidiGenerateContent)"
                    } else {
                        "Using Gemini REST API (generateContent)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = IshaCyan
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsRepository.PRESET_MODELS.forEach { preset ->
                        FilterChip(
                            selected = settings.selectedModel == preset,
                            onClick = {
                                customModelDraft = preset
                                onSelectModel(preset)
                            },
                            label = { Text(preset) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = IshaGlassCard,
                                labelColor = IshaTextSecondary,
                                selectedContainerColor = IshaCyan.copy(alpha = 0.2f),
                                selectedLabelColor = IshaCyan
                            )
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customModelDraft,
                        onValueChange = { customModelDraft = it },
                        label = { Text(stringResource(R.string.settings_model_custom_label)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IshaCyan,
                            unfocusedBorderColor = IshaGlassBorder,
                            focusedTextColor = IshaTextPrimary,
                            unfocusedTextColor = IshaTextPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onSelectModel(customModelDraft) },
                        enabled = customModelDraft.isNotBlank() && customModelDraft != settings.selectedModel,
                        colors = ButtonDefaults.buttonColors(containerColor = IshaPurple, contentColor = IshaTextPrimary)
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            }

            // Voice & Language Section
            SettingsCard(title = stringResource(R.string.settings_voice_section)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_tts_enabled),
                        style = MaterialTheme.typography.bodyLarge,
                        color = IshaTextPrimary
                    )
                    Switch(
                        checked = settings.ttsEnabled,
                        onCheckedChange = onToggleTts,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = IshaVoid,
                            checkedTrackColor = IshaCyan
                        ),
                        modifier = Modifier.testTag("settings_tts_switch")
                    )
                }

                Text(
                    text = stringResource(R.string.settings_language_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = IshaTextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpeechLanguageMode.entries.forEach { lang ->
                        FilterChip(
                            selected = settings.languageMode == lang,
                            onClick = { onSelectLanguage(lang) },
                            label = { Text(lang.displayLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = IshaGlassCard,
                                labelColor = IshaTextSecondary,
                                selectedContainerColor = IshaPurple.copy(alpha = 0.25f),
                                selectedLabelColor = IshaTextPrimary
                            )
                        )
                    }
                }
            }

            // Permissions & Screen Reading Section
            SettingsCard(title = stringResource(R.string.settings_permissions_section)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = null,
                            tint = if (hasMicPermission) IshaSuccess else IshaCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.settings_mic_permission),
                                style = MaterialTheme.typography.bodyLarge,
                                color = IshaTextPrimary
                            )
                            Text(
                                text = if (hasMicPermission) {
                                    stringResource(R.string.settings_permission_granted)
                                } else {
                                    stringResource(R.string.settings_permission_denied)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (hasMicPermission) IshaSuccess else IshaTextMuted
                            )
                        }
                    }
                    if (!hasMicPermission) {
                        OutlinedButton(onClick = onRequestMicPermission) {
                            Text(stringResource(R.string.settings_grant_permission), color = IshaCyan)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccessibilityNew,
                            contentDescription = null,
                            tint = if (accessibilityEnabled) IshaSuccess else IshaPurple,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.settings_accessibility_title),
                                style = MaterialTheme.typography.bodyLarge,
                                color = IshaTextPrimary
                            )
                            Text(
                                text = if (accessibilityEnabled) {
                                    stringResource(R.string.settings_accessibility_enabled)
                                } else {
                                    stringResource(R.string.settings_accessibility_disabled)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (accessibilityEnabled) IshaSuccess else IshaTextMuted
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    ) {
                        Text(stringResource(R.string.settings_accessibility_open), color = IshaCyan)
                    }
                }

                // Floating Quick Button Overlay toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BubbleChart,
                            contentDescription = null,
                            tint = if (floatingRunning) IshaSuccess else IshaCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.settings_floating_title),
                                style = MaterialTheme.typography.bodyLarge,
                                color = IshaTextPrimary
                            )
                            Text(
                                text = when {
                                    floatingRunning -> stringResource(R.string.settings_floating_active)
                                    !canDrawOverlay -> stringResource(R.string.settings_floating_permission)
                                    else -> stringResource(R.string.settings_floating_off)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (floatingRunning) IshaSuccess else IshaTextMuted
                            )
                        }
                    }

                    if (!canDrawOverlay) {
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                Uri.parse("package:${context.packageName}")
                                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.testTag("settings_floating_permission_button")
                        ) {
                            Text(stringResource(R.string.settings_grant_permission), color = IshaCyan)
                        }
                    } else {
                        Switch(
                            checked = floatingRunning,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    val needsNotif = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) != PackageManager.PERMISSION_GRANTED
                                    if (needsNotif) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        FloatingOrbService.start(context)
                                    }
                                } else {
                                    FloatingOrbService.stop(context)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = IshaVoid,
                                checkedTrackColor = IshaCyan
                            ),
                            modifier = Modifier.testTag("settings_floating_switch")
                        )
                    }
                }
            }

            // Security & Privacy disclosure
            SettingsCard(title = stringResource(R.string.settings_privacy_section)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = null,
                        tint = IshaCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.settings_privacy_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = IshaTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = IshaGlassSurface,
        border = BorderStroke(1.dp, IshaGlassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = IshaCyan
            )
            content()
        }
    }
}

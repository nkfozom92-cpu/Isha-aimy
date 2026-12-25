package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.GeminiClient
import com.example.engine.AssistantMode
import com.example.ui.components.IshaTopHeader
import com.example.ui.components.VoiceVisualizer
import com.example.ui.theme.IshaBlue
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
import com.example.ui.theme.IshaVioletBright
import java.util.Calendar

@Composable
fun OrbHomeScreen(
    mode: AssistantMode,
    audioLevel: Float,
    partialTranscript: String,
    lastAssistantReply: String?,
    hasApiKey: Boolean,
    activeModel: String,
    memoryCount: Int,
    onOrbClick: () -> Unit,
    onCancelClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Late night mode"
        }
    }
    val isLive = GeminiClient.isLiveModel(activeModel)
    val shortModelLabel = remember(activeModel) {
        activeModel.removePrefix("gemini-").uppercase().take(12)
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header with compact clickable active-model pill on the right
        IshaTopHeader(
            trailingContent = {
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = IshaGlassSurface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (hasApiKey) IshaCyan.copy(alpha = 0.48f) else IshaError.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50.dp))
                        .clickable(onClick = onOpenSettings)
                        .testTag("home_model_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (hasApiKey) IshaSuccess else IshaError)
                        )
                        Text(
                            text = if (hasApiKey) shortModelLabel else "API KEY",
                            style = MaterialTheme.typography.labelSmall,
                            color = IshaTextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val orbSize = min(maxWidth * 0.62f, maxHeight * 0.40f).coerceIn(170.dp, 260.dp)

            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Editorial left-aligned greeting
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = IshaTextPrimary
                    )
                    Text(
                        text = if (isLive) {
                            "Gemini Live connected • Speak or type anytime"
                        } else {
                            "ISHA voice & memory assistant is ready"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = IshaTextSecondary
                    )
                }

                // Hero Orb Chamber Card
                val (statusLabel, statusColor) = when (mode) {
                    AssistantMode.IDLE -> stringResource(R.string.status_idle) to IshaCyan
                    AssistantMode.LISTENING -> stringResource(R.string.status_listening) to IshaCyan
                    AssistantMode.THINKING -> stringResource(R.string.status_thinking) to IshaVioletBright
                    AssistantMode.SPEAKING -> stringResource(R.string.status_speaking) to IshaCyan
                    AssistantMode.ERROR -> stringResource(R.string.status_error) to IshaError
                }

                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = Color(0xB80A1127),
                    border = BorderStroke(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                IshaCyan.copy(alpha = if (mode == AssistantMode.IDLE) 0.34f else 0.72f),
                                IshaBlue.copy(alpha = 0.2f),
                                IshaPurple.copy(alpha = 0.44f)
                            )
                        )
                    ),
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Top bar inside chamber
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(statusColor)
                                )
                                Text(
                                    text = statusLabel.uppercase(),
                                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.8.sp),
                                    color = statusColor
                                )
                            }

                            Text(
                                text = if (mode == AssistantMode.LISTENING) "TAP TO STOP" else "TAP ORB TO SPEAK",
                                style = MaterialTheme.typography.labelSmall,
                                color = IshaTextMuted
                            )
                        }

                        // Live animated Canvas orb
                        Box(
                            modifier = Modifier
                                .size(orbSize)
                                .clip(CircleShape)
                                .clickable(onClick = onOrbClick)
                                .testTag("ai_energy_orb"),
                            contentAlignment = Alignment.Center
                        ) {
                            VoiceVisualizer(
                                mode = mode,
                                audioLevel = audioLevel,
                                contentDescriptionText = stringResource(R.string.home_orb_content_desc),
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        if (mode == AssistantMode.LISTENING) {
                            LinearProgressIndicator(
                                progress = { audioLevel.coerceIn(0.08f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(50.dp)),
                                color = IshaCyan,
                                trackColor = IshaGlassBorder
                            )
                        }

                        val displayText = when {
                            mode == AssistantMode.LISTENING && partialTranscript.isNotBlank() -> partialTranscript
                            mode == AssistantMode.LISTENING -> stringResource(R.string.home_stop_listening)
                            !lastAssistantReply.isNullOrBlank() -> lastAssistantReply
                            else -> stringResource(R.string.home_tap_mic_hint)
                        }

                        Text(
                            text = displayText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (mode == AssistantMode.LISTENING || !lastAssistantReply.isNullOrBlank()) {
                                IshaTextPrimary
                            } else {
                                IshaTextSecondary
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )

                        AnimatedVisibility(
                            visible = mode == AssistantMode.LISTENING || mode == AssistantMode.THINKING || mode == AssistantMode.SPEAKING,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            TextButton(
                                onClick = onCancelClick,
                                modifier = Modifier.testTag("home_cancel_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.home_cancel_action),
                                    color = IshaTextSecondary
                                )
                            }
                        }
                    }
                }

                // 2-Column Bento Quick Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeBentoTile(
                        title = "Memory",
                        subtitle = if (memoryCount == 0) "Encrypted vault" else "$memoryCount saved facts",
                        icon = Icons.Filled.Psychology,
                        accent = IshaPurple,
                        onClick = onOpenMemory,
                        testTag = "home_memory_tile",
                        modifier = Modifier.weight(1f)
                    )

                    if (!hasApiKey) {
                        HomeBentoTile(
                            title = "API Key",
                            subtitle = "Tap to configure",
                            icon = Icons.Filled.Key,
                            accent = IshaError,
                            onClick = onOpenSettings,
                            testTag = "home_setup_key_banner",
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        HomeBentoTile(
                            title = "Text Chat",
                            subtitle = "Open messages",
                            icon = Icons.AutoMirrored.Filled.Chat,
                            accent = IshaCyan,
                            onClick = onOpenChat,
                            testTag = "home_chat_tile",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Bottom sleek single-row voice/model summary bar
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = IshaGlassCard,
                    border = BorderStroke(1.dp, IshaGlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOrbClick)
                        .testTag("home_voice_hint_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isLive) Icons.Filled.Bolt else Icons.Filled.Mic,
                                contentDescription = null,
                                tint = IshaCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Try: “Remember my favourite colour”",
                                style = MaterialTheme.typography.bodyMedium,
                                color = IshaTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (isLive) "LIVE" else "VOICE",
                            style = MaterialTheme.typography.labelSmall,
                            color = IshaVioletBright
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeBentoTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = IshaGlassSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.36f)),
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = IshaTextPrimary,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = IshaTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

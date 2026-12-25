package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.AssistantMode
import com.example.engine.PendingConfirmation
import com.example.ui.IshaDestination
import com.example.ui.theme.IshaBlue
import com.example.ui.theme.IshaCyan
import com.example.ui.theme.IshaError
import com.example.ui.theme.IshaGlassBorder
import com.example.ui.theme.IshaGlassCard
import com.example.ui.theme.IshaGlassSurface
import com.example.ui.theme.IshaNavyDeep
import com.example.ui.theme.IshaPurple
import com.example.ui.theme.IshaTextMuted
import com.example.ui.theme.IshaTextPrimary
import com.example.ui.theme.IshaTextSecondary
import com.example.ui.theme.IshaVoid
import com.example.ui.theme.IshaWarning

@Composable
fun IshaCosmicBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(IshaVoid)
            .drawBehind {
                // Top-left soft sapphire glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(IshaBlue.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.1f),
                        radius = size.maxDimension * 0.45f
                    ),
                    radius = size.maxDimension * 0.45f,
                    center = Offset(size.width * 0.18f, size.height * 0.1f)
                )
                // Center-bottom subtle violet nebula
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(IshaPurple.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.78f, size.height * 0.76f),
                        radius = size.maxDimension * 0.5f
                    ),
                    radius = size.maxDimension * 0.5f,
                    center = Offset(size.width * 0.78f, size.height * 0.76f)
                )
                // Soft cyan edge depth
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(IshaCyan.copy(alpha = 0.1f), Color.Transparent),
                        center = Offset(size.width * 0.22f, size.height * 0.78f),
                        radius = size.maxDimension * 0.42f
                    ),
                    radius = size.maxDimension * 0.42f,
                    center = Offset(size.width * 0.22f, size.height * 0.78f)
                )
            }
    ) {
        content()
    }
}

/**
 * Top-left rounded futuristic capsule with three glowing blue, cyan, and purple dots
 * and the ISHA label beside it.
 */
@Composable
fun IshaTopHeader(
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val pulseTransition = rememberInfiniteTransition(label = "header_dots")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_pulse"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Futuristic capsule with 3 glowing dots
            Surface(
                shape = RoundedCornerShape(50.dp),
                color = IshaGlassSurface,
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            IshaBlue.copy(alpha = 0.75f),
                            IshaCyan.copy(alpha = 0.85f),
                            IshaPurple.copy(alpha = 0.8f)
                        )
                    )
                ),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlowingDot(color = IshaBlue, alpha = pulse)
                    GlowingDot(color = IshaCyan, alpha = 0.75f + (1f - pulse) * 0.25f)
                    GlowingDot(color = IshaPurple, alpha = pulse)
                }
            }

            Text(
                text = stringResource(R.string.brand_isha),
                style = MaterialTheme.typography.titleLarge.copy(
                    letterSpacing = 3.2.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = IshaTextPrimary
            )
        }

        if (trailingContent != null) {
            trailingContent()
        }
    }
}

@Composable
private fun GlowingDot(color: Color, alpha: Float) {
    Box(
        modifier = Modifier
            .size(8.dp)
            .shadow(elevation = 6.dp, shape = CircleShape, ambientColor = color, spotColor = color)
            .clip(CircleShape)
            .background(color.copy(alpha = alpha.coerceIn(0.4f, 1f)))
    )
}

/**
 * Compact floating bottom bar integrating the prominent circular glowing Chat and Microphone
 * buttons alongside sleek navigation icons for Orb Home, Memory, and Settings.
 */
@Composable
fun IshaFloatingBottomBar(
    currentDestination: IshaDestination,
    mode: AssistantMode,
    onNavigate: (IshaDestination) -> Unit,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(36.dp),
            color = IshaGlassSurface,
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        IshaCyan.copy(alpha = 0.4f),
                        IshaBlue.copy(alpha = 0.28f),
                        IshaPurple.copy(alpha = 0.42f)
                    )
                )
            ),
            shadowElevation = 12.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Prominent circular glowing CHAT button (Left anchor)
                GlowingActionCircle(
                    icon = if (currentDestination == IshaDestination.CHAT) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline,
                    contentDesc = stringResource(R.string.nav_chat),
                    isActive = currentDestination == IshaDestination.CHAT,
                    accentStart = IshaCyan,
                    accentEnd = IshaBlue,
                    sizeDp = 58,
                    testTag = "bottom_chat_button",
                    onClick = { onNavigate(IshaDestination.CHAT) }
                )

                // Compact nav triggers in the middle capsule
                CompactNavTab(
                    icon = if (currentDestination == IshaDestination.HOME) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome,
                    label = stringResource(R.string.nav_home),
                    selected = currentDestination == IshaDestination.HOME,
                    testTag = "bottom_home_tab",
                    onClick = { onNavigate(IshaDestination.HOME) }
                )
                CompactNavTab(
                    icon = if (currentDestination == IshaDestination.MEMORY) Icons.Filled.Psychology else Icons.Outlined.Psychology,
                    label = stringResource(R.string.nav_memory),
                    selected = currentDestination == IshaDestination.MEMORY,
                    testTag = "bottom_memory_tab",
                    onClick = { onNavigate(IshaDestination.MEMORY) }
                )
                CompactNavTab(
                    icon = if (currentDestination == IshaDestination.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                    label = stringResource(R.string.nav_settings),
                    selected = currentDestination == IshaDestination.SETTINGS,
                    testTag = "bottom_settings_tab",
                    onClick = { onNavigate(IshaDestination.SETTINGS) }
                )

                // Prominent circular glowing MICROPHONE button (Right anchor)
                val micActive = mode == AssistantMode.LISTENING || mode == AssistantMode.THINKING || mode == AssistantMode.SPEAKING
                val micIcon = when (mode) {
                    AssistantMode.LISTENING -> Icons.Filled.GraphicEq
                    AssistantMode.THINKING -> Icons.Filled.Stop
                    AssistantMode.SPEAKING -> Icons.Filled.Stop
                    else -> Icons.Filled.Mic
                }
                val micStart = when (mode) {
                    AssistantMode.LISTENING -> IshaCyan
                    AssistantMode.THINKING -> IshaPurple
                    AssistantMode.SPEAKING -> IshaPurple
                    else -> IshaPurple
                }
                GlowingActionCircle(
                    icon = micIcon,
                    contentDesc = stringResource(R.string.nav_mic),
                    isActive = micActive,
                    accentStart = micStart,
                    accentEnd = IshaCyan,
                    sizeDp = 58,
                    testTag = "bottom_mic_button",
                    onClick = onMicClick
                )
            }
        }
    }
}

@Composable
private fun GlowingActionCircle(
    icon: ImageVector,
    contentDesc: String,
    isActive: Boolean,
    accentStart: Color,
    accentEnd: Color,
    sizeDp: Int,
    testTag: String,
    onClick: () -> Unit
) {
    val fillBrush = if (isActive) {
        Brush.linearGradient(colors = listOf(accentStart.copy(alpha = 0.4f), accentEnd.copy(alpha = 0.3f)))
    } else {
        Brush.linearGradient(colors = listOf(IshaNavyDeep, Color(0xFF0E1630)))
    }
    val iconTint by animateColorAsState(
        targetValue = if (isActive) Color.White else IshaTextPrimary,
        label = "glow_icon_tint"
    )

    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .shadow(
                elevation = if (isActive) 14.dp else 6.dp,
                shape = CircleShape,
                ambientColor = accentStart,
                spotColor = accentEnd
            )
            .clip(CircleShape)
            .background(fillBrush)
            .border(
                width = if (isActive) 2.dp else 1.5.dp,
                brush = Brush.sweepGradient(colors = listOf(accentStart, accentEnd, accentStart)),
                shape = CircleShape
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = accentStart),
                onClick = onClick
            )
            .semantics { contentDescription = contentDesc }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = iconTint,
            modifier = Modifier.size(25.dp)
        )
    }
}

@Composable
private fun CompactNavTab(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val tint by animateColorAsState(
        targetValue = if (selected) IshaCyan else IshaTextMuted,
        label = "nav_tab_tint"
    )

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = IshaCyan),
                onClick = onClick
            )
            .size(width = 52.dp, height = 48.dp)
            .semantics { contentDescription = label }
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
fun IshaConfirmationDialog(
    pending: PendingConfirmation,
    onConfirm: () -> Unit,
    onDeleteSelected: (List<Long>) -> Unit,
    onDismiss: () -> Unit
) {
    when (pending) {
        is PendingConfirmation.ActionConfirm -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = IshaNavyDeep,
                titleContentColor = IshaTextPrimary,
                textContentColor = IshaTextSecondary,
                shape = RoundedCornerShape(24.dp),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = IshaWarning,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.confirm_action_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = pending.reason,
                            style = MaterialTheme.typography.bodyLarge,
                            color = IshaTextPrimary
                        )
                        if (pending.action.recipient.isNotBlank() || pending.action.message.isNotBlank() || pending.action.target.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = IshaGlassCard,
                                border = BorderStroke(1.dp, IshaGlassBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (pending.action.channel.isNotBlank()) {
                                        Text(
                                            text = "App: ${pending.action.channel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IshaTextSecondary
                                        )
                                    }
                                    if (pending.action.recipient.isNotBlank()) {
                                        Text(
                                            text = "To: ${pending.action.recipient}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = IshaCyan
                                        )
                                    }
                                    if (pending.action.message.isNotBlank()) {
                                        Text(
                                            text = pending.action.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = IshaTextPrimary
                                        )
                                    } else if (pending.action.target.isNotBlank()) {
                                        Text(
                                            text = "Target: ${pending.action.target}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = IshaCyan
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(containerColor = IshaCyan, contentColor = IshaVoid),
                        modifier = Modifier.testTag("confirm_action_allow")
                    ) {
                        Text(stringResource(R.string.action_confirm))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("confirm_action_cancel")
                    ) {
                        Text(stringResource(R.string.action_cancel), color = IshaTextSecondary)
                    }
                }
            )
        }
        is PendingConfirmation.MemoryDeleteConfirm -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = IshaNavyDeep,
                titleContentColor = IshaTextPrimary,
                textContentColor = IshaTextSecondary,
                shape = RoundedCornerShape(24.dp),
                title = {
                    Text(
                        text = stringResource(R.string.confirm_memory_delete_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Multiple memories match \"${pending.query}\". Tap one to delete it or remove all matches:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IshaTextSecondary
                        )
                        pending.candidates.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = IshaGlassCard,
                                border = BorderStroke(1.dp, IshaGlassBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onDeleteSelected(listOf(item.id)) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = item.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = IshaTextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.action_delete),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = IshaError
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(containerColor = IshaError, contentColor = Color.White),
                        modifier = Modifier.testTag("confirm_delete_all_matches")
                    ) {
                        Text("Delete All")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel), color = IshaTextSecondary)
                    }
                }
            )
        }
    }
}

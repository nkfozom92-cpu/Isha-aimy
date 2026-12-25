package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChatMessage
import com.example.data.ChatRole
import com.example.engine.AssistantMode
import com.example.ui.components.IshaTopHeader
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
import com.example.ui.theme.IshaVioletBright
import com.example.ui.theme.IshaVoid
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatScreen(
    messages: List<ChatMessage>,
    mode: AssistantMode,
    onSendMessage: (String) -> Unit,
    onClearConversation: () -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val submit = {
        val text = draft.trim()
        if (text.isNotEmpty()) {
            onSendMessage(text)
            draft = ""
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        IshaTopHeader(
            trailingContent = {
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier.testTag("chat_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = stringResource(R.string.chat_clear_desc),
                            tint = IshaTextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        )

        if (mode == AssistantMode.THINKING) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = IshaCyan,
                trackColor = Color.Transparent
            )
        }

        // Message list or empty starter suggestions
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            if (messages.isEmpty()) {
                ChatEmptyState(
                    onPickSuggestion = { suggestion ->
                        onSendMessage(suggestion)
                    }
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        ChatBubble(message = msg)
                    }
                }
            }
        }

        // Text input composer
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.chat_input_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = IshaTextMuted,
                            maxLines = 1
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submit() }),
                    shape = RoundedCornerShape(26.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = IshaGlassSurface,
                        unfocusedContainerColor = IshaGlassCard,
                        focusedBorderColor = IshaCyan.copy(alpha = 0.75f),
                        unfocusedBorderColor = IshaGlassBorder,
                        focusedTextColor = IshaTextPrimary,
                        unfocusedTextColor = IshaTextPrimary,
                        cursorColor = IshaCyan
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )

                val canSend = draft.isNotBlank()
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(
                            if (canSend) {
                                Brush.linearGradient(listOf(IshaCyan, IshaPurple))
                            } else {
                                Brush.linearGradient(listOf(IshaGlassCard, IshaGlassCard))
                            }
                        )
                        .clickable(enabled = canSend, onClick = submit)
                        .testTag("chat_send_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.chat_send_desc),
                        tint = if (canSend) IshaVoid else IshaTextMuted,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = IshaNavyDeep,
            titleContentColor = IshaTextPrimary,
            textContentColor = IshaTextSecondary,
            title = { Text(stringResource(R.string.chat_clear_title)) },
            text = { Text(stringResource(R.string.chat_clear_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        onClearConversation()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IshaError, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_clear_chat")
                ) {
                    Text(stringResource(R.string.action_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = IshaTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ChatEmptyState(onPickSuggestion: (String) -> Unit) {
    val suggestions = listOf(
        "Remember that my favourite colour is blue.",
        "Remember that I am building a YouTube channel about AI.",
        "Mera favourite colour kya hai?",
        "Maine tujhe pehle kya bataya tha?"
    )

    Column(
        modifier = Modifier
            .widthIn(max = 460.dp)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = null,
            tint = IshaCyan,
            modifier = Modifier.size(34.dp)
        )
        Text(
            text = stringResource(R.string.chat_empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = IshaTextPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.chat_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = IshaTextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        suggestions.forEach { prompt ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = IshaGlassCard,
                border = BorderStroke(1.dp, IshaGlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPickSuggestion(prompt) }
            ) {
                Text(
                    text = prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = IshaTextPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val isUser = message.role == ChatRole.USER
    val isSystem = message.role == ChatRole.SYSTEM
    val timeText = remember(message.timestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestamp))
    }

    if (isSystem) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Surface(
                shape = RoundedCornerShape(50.dp),
                color = IshaGlassCard,
                border = BorderStroke(1.dp, IshaGlassBorder)
            ) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.labelMedium,
                    color = IshaTextSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        if (!message.badge.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(bottom = 4.dp, start = 4.dp, end = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Psychology,
                    contentDescription = null,
                    tint = if (message.isError) IshaError else IshaCyan,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = message.badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (message.isError) IshaError else IshaVioletBright
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isUser) 20.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 20.dp
            ),
            color = when {
                isUser -> Color(0xFF15284E)
                message.isError -> Color(0xFF2B1424)
                else -> IshaGlassSurface
            },
            border = BorderStroke(
                width = 1.dp,
                color = when {
                    isUser -> IshaBlue.copy(alpha = 0.5f)
                    message.isError -> IshaError.copy(alpha = 0.55f)
                    else -> IshaPurple.copy(alpha = 0.36f)
                }
            ),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = IshaTextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = IshaTextMuted,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

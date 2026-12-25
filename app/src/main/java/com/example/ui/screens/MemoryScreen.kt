package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.memory.MemoryCategory
import com.example.memory.MemoryItem
import com.example.ui.components.IshaTopHeader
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
fun MemoryScreen(
    memories: List<MemoryItem>,
    totalCount: Int,
    searchQuery: String,
    selectedCategory: MemoryCategory?,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (MemoryCategory?) -> Unit,
    onAddMemory: (String, MemoryCategory) -> Unit,
    onEditMemory: (Long, String, MemoryCategory) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<MemoryItem?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IshaTopHeader(
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("memory_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.memory_add_desc),
                            tint = IshaCyan,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    if (totalCount > 0) {
                        IconButton(
                            onClick = { showClearAllDialog = true },
                            modifier = Modifier.testTag("memory_clear_all_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = stringResource(R.string.memory_clear_all_desc),
                                tint = IshaError,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.memory_title),
                style = MaterialTheme.typography.headlineMedium,
                color = IshaTextPrimary
            )
            Text(
                text = stringResource(R.string.memory_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = IshaTextSecondary
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Privacy disclosure pill
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = IshaGlassCard,
                border = BorderStroke(1.dp, IshaPurple.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = IshaCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.memory_privacy_notice),
                        style = MaterialTheme.typography.bodyMedium,
                        color = IshaTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.memory_search_placeholder),
                        color = IshaTextMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = IshaCyan,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = stringResource(R.string.action_clear),
                                tint = IshaTextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = IshaGlassSurface,
                    unfocusedContainerColor = IshaGlassCard,
                    focusedBorderColor = IshaCyan.copy(alpha = 0.7f),
                    unfocusedBorderColor = IshaGlassBorder,
                    focusedTextColor = IshaTextPrimary,
                    unfocusedTextColor = IshaTextPrimary,
                    cursorColor = IshaCyan
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("memory_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Category filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { onCategorySelect(null) },
                    label = { Text("All ($totalCount)") },
                    colors = memoryChipColors(),
                    modifier = Modifier.testTag("memory_chip_all")
                )
                MemoryCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { onCategorySelect(cat) },
                        label = { Text(cat.label) },
                        colors = memoryChipColors(),
                        modifier = Modifier.testTag("memory_chip_${cat.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (memories.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Psychology,
                            contentDescription = null,
                            tint = IshaPurple.copy(alpha = 0.8f),
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = if (totalCount == 0) {
                                stringResource(R.string.memory_empty_title)
                            } else {
                                stringResource(R.string.memory_no_matches)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = IshaTextPrimary,
                            textAlign = TextAlign.Center
                        )
                        if (totalCount == 0) {
                            Text(
                                text = stringResource(R.string.memory_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = IshaTextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(memories, key = { it.id }) { item ->
                        MemoryCard(
                            item = item,
                            onEdit = { editingItem = item },
                            onDelete = { onDeleteMemory(item.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        MemoryEditorDialog(
            title = stringResource(R.string.memory_add_title),
            initialContent = "",
            initialCategory = selectedCategory ?: MemoryCategory.FACT,
            onSave = { content, category ->
                showAddDialog = false
                onAddMemory(content, category)
            },
            onDismiss = { showAddDialog = false }
        )
    }

    editingItem?.let { item ->
        MemoryEditorDialog(
            title = stringResource(R.string.memory_edit_title),
            initialContent = item.content,
            initialCategory = item.category,
            onSave = { content, category ->
                editingItem = null
                onEditMemory(item.id, content, category)
            },
            onDismiss = { editingItem = null }
        )
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            containerColor = IshaNavyDeep,
            titleContentColor = IshaTextPrimary,
            textContentColor = IshaTextSecondary,
            title = { Text(stringResource(R.string.memory_clear_all_title)) },
            text = { Text(stringResource(R.string.memory_clear_all_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearAllDialog = false
                        onClearAll()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IshaError, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_clear_all_memories")
                ) {
                    Text(stringResource(R.string.action_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = IshaTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun memoryChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = IshaGlassCard,
    labelColor = IshaTextSecondary,
    selectedContainerColor = IshaCyan.copy(alpha = 0.2f),
    selectedLabelColor = IshaCyan
)

@Composable
private fun MemoryCard(
    item: MemoryItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val dateLabel = remember(item.updatedAt) {
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(item.updatedAt))
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = IshaGlassSurface,
        border = BorderStroke(1.dp, IshaGlassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("memory_item_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 8.dp, end = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = IshaPurple.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, IshaPurple.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = item.category.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = IshaVioletBright,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = IshaTextMuted,
                    modifier = Modifier.padding(end = 10.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = item.content,
                style = MaterialTheme.typography.bodyLarge,
                color = IshaTextPrimary,
                modifier = Modifier.padding(end = 10.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.slotKey.replace('_', ' '),
                    style = MaterialTheme.typography.labelSmall,
                    color = IshaTextMuted
                )
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.action_edit),
                            tint = IshaCyan,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = IshaError,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryEditorDialog(
    title: String,
    initialContent: String,
    initialCategory: MemoryCategory,
    onSave: (String, MemoryCategory) -> Unit,
    onDismiss: () -> Unit
) {
    var content by remember { mutableStateOf(initialContent) }
    var category by remember { mutableStateOf(initialCategory) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = IshaNavyDeep,
        titleContentColor = IshaTextPrimary,
        textContentColor = IshaTextSecondary,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text(stringResource(R.string.memory_field_content)) },
                    minLines = 2,
                    maxLines = 4,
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
                        .testTag("memory_editor_input")
                )

                Text(
                    text = stringResource(R.string.memory_field_category),
                    style = MaterialTheme.typography.labelLarge,
                    color = IshaTextSecondary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MemoryCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                            colors = memoryChipColors()
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(content, category) },
                enabled = content.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = IshaCyan, contentColor = IshaVoid),
                modifier = Modifier.testTag("memory_editor_save")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = IshaTextSecondary)
            }
        }
    )
}

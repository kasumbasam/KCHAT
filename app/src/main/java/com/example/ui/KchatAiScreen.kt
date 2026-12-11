package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AiConversation
import com.example.data.AiMemory
import com.example.data.AiMessage
import com.example.ui.theme.LocalKchatPalette

@Composable
fun KchatAiScreen(
    conversations: List<AiConversation>,
    activeConversationId: String?,
    messages: List<AiMessage>,
    streamingText: String,
    isBusy: Boolean,
    memories: List<AiMemory>,
    onBack: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onSelectConversation: (String?) -> Unit,
    onNewChat: () -> Unit,
    onDeleteConversation: (String) -> Unit,
    onAddMemory: (String) -> Unit,
    onDeleteMemory: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val palette = LocalKchatPalette.current
    var prompt by remember { mutableStateOf("") }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showMemoriesDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamingText) {
        val total = messages.size + if (streamingText.isNotBlank()) 1 else 0
        if (total > 0) listState.animateScrollToItem(total - 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.panel)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("ai_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.text)
            }
            KchatAiOrb(size = 28.dp)
            Spacer(modifier = Modifier.size(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "KCHAT AI",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.accent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (memories.isEmpty()) "Assistant" else "${memories.size} saved memories",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.muted
                )
            }
            IconButton(onClick = { showMemoriesDialog = true }, modifier = Modifier.testTag("ai_memories_button")) {
                Icon(Icons.Default.Bookmark, contentDescription = "AI Memories", tint = palette.accent)
            }
            IconButton(onClick = { showHistoryDialog = true }, modifier = Modifier.testTag("ai_history_button")) {
                Icon(Icons.Default.History, contentDescription = "Conversation History", tint = palette.text)
            }
            IconButton(onClick = onNewChat, modifier = Modifier.testTag("ai_new_chat_button")) {
                Icon(Icons.Default.Add, contentDescription = "New AI Chat", tint = palette.text)
            }
        }

        HorizontalDivider(color = palette.border)

        if (messages.isEmpty() && streamingText.isBlank()) {
            val suggestions = listOf(
                "Draft a warm check-in message for an old friend",
                "Plan a relaxed 3-day weekend itinerary",
                "Summarize top productivity habits in 5 bullets",
                "Give me 5 creative status quote ideas",
                "Explain how end-to-end messaging privacy works"
            )
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    KchatAiOrb(size = 76.dp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "How can I help today?",
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.text,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Your conversations and personal AI memories stay synced privately.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                items(suggestions) { suggestion ->
                    Surface(
                        onClick = { onSendPrompt(suggestion) },
                        shape = RoundedCornerShape(14.dp),
                        color = palette.panel,
                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.text,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    val isUser = msg.role == "user"
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 320.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isUser) Color(0xFF063B46) else palette.panel2)
                                .border(
                                    1.dp,
                                    if (isUser) palette.accent.copy(alpha = 0.4f) else palette.border,
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(12.dp)
                        ) {
                            if (!isUser) {
                                Text(
                                    text = "KCHAT AI",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                            Text(
                                text = msg.content,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isUser) Color.White else palette.text
                            )
                        }
                    }
                }

                if (streamingText.isNotBlank() || isBusy) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 320.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(palette.panel2)
                                    .border(1.dp, palette.accent.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = "KCHAT AI",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                if (streamingText.isBlank()) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = palette.accent
                                    )
                                } else {
                                    Text(
                                        text = streamingText,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.text
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Input Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.panel)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = { Text("Ask KCHAT AI...", color = palette.muted) },
                maxLines = 4,
                shape = RoundedCornerShape(22.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedContainerColor = palette.panel2,
                    unfocusedContainerColor = palette.panel2,
                    focusedTextColor = palette.text,
                    unfocusedTextColor = palette.text
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_prompt_input")
            )
            IconButton(
                onClick = {
                    val p = prompt.trim()
                    if (p.isNotEmpty() && !isBusy) {
                        prompt = ""
                        onSendPrompt(p)
                    }
                },
                enabled = !isBusy && prompt.isNotBlank(),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
                    .testTag("ai_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send prompt", tint = Color(0xFF001419))
            }
        }
    }

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text("Past Conversations") },
            text = {
                if (conversations.isEmpty()) {
                    Text("No saved AI conversations yet.", color = palette.muted)
                } else {
                    LazyColumn(
                        modifier = Modifier.height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(conversations, key = { it.id }) { convo ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (convo.id == activeConversationId) palette.accent.copy(alpha = 0.18f)
                                        else palette.panel2
                                    )
                                    .clickable {
                                        onSelectConversation(convo.id)
                                        showHistoryDialog = false
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = convo.title,
                                    color = palette.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onDeleteConversation(convo.id) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete conversation", tint = palette.danger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) { Text("Close") }
            }
        )
    }

    if (showMemoriesDialog) {
        var newMem by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showMemoriesDialog = false },
            title = { Text("Saved AI Memories") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Facts you save here personalize all future KCHAT AI replies.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                    OutlinedTextField(
                        value = newMem,
                        onValueChange = { newMem = it },
                        placeholder = { Text("e.g. I prefer concise bullet points") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (newMem.isNotBlank()) {
                                onAddMemory(newMem)
                                newMem = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF001419)),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Memory") }

                    LazyColumn(
                        modifier = Modifier.height(170.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(memories, key = { it.id }) { mem ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.panel2)
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(mem.memory, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onDeleteMemory(mem.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete memory", tint = palette.danger, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMemoriesDialog = false }) { Text("Done") }
            }
        )
    }
}

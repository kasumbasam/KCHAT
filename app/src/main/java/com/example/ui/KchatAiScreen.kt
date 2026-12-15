package com.example.ui

import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AiConversation
import com.example.data.AiMemory
import com.example.data.AiMessage
import com.example.data.UiState
import com.example.ui.theme.LocalKchatPalette

@Composable
fun KchatAiScreen(
    conversations: List<AiConversation>,
    activeConversationId: String?,
    messages: List<AiMessage>,
    streamingText: String,
    isBusy: Boolean,
    aiImageState: UiState<Bitmap>?,
    memories: List<AiMemory>,
    onBack: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onGenerateImage: (String) -> Unit,
    onClearAiImage: () -> Unit,
    onSelectConversation: (String?) -> Unit,
    onNewChat: () -> Unit,
    onDeleteConversation: (String) -> Unit,
    onAddMemory: (String) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onOpenUrl: (String) -> Unit = {},
    showFirebaseNotice: Boolean = false
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val palette = LocalKchatPalette.current
    var prompt by remember { mutableStateOf("") }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showMemoriesDialog by remember { mutableStateOf(false) }
    var showImagePromptDialog by remember { mutableStateOf(false) }
    var imagePromptText by remember { mutableStateOf("Futuristic glowing cyberpunk city reflected in calm water") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamingText, aiImageState) {
        val total = messages.size + if (streamingText.isNotBlank()) 1 else 0
        if (total > 0) listState.animateScrollToItem(total - 1)
    }

    KchatTechAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
        ) {
            // Header matching screenshot 5
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.panel.copy(alpha = 0.80f))
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("ai_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.text)
            }
            Image(
                painter = painterResource(id = R.drawable.img_kchat_ai_robot),
                contentDescription = "KCHAT AI Mascot",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .border(1.dp, palette.accent.copy(alpha = 0.5f), CircleShape)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "KCHAT AI",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.text,
                    fontWeight = FontWeight.Bold
                )
                if (memories.isNotEmpty()) {
                    Text(
                        text = "${memories.size} saved memories",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent
                    )
                }
            }
            IconButton(onClick = { showImagePromptDialog = true }, modifier = Modifier.testTag("ai_image_gen_button")) {
                Icon(Icons.Default.Image, contentDescription = "Generate Image", tint = palette.accent)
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

        if (showFirebaseNotice) {
            Surface(
                color = palette.panel2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_firebase_notice")
            ) {
                Text(
                    text = "Sample AI mode — live Gemini AI features require Firebase.",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
            HorizontalDivider(color = palette.border)
        }

        if (messages.isEmpty() && streamingText.isBlank() && aiImageState == null) {
            // Welcome state matching screenshot 5
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(168.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    palette.primaryBlue.copy(alpha = 0.32f),
                                    palette.accent.copy(alpha = 0.12f),
                                    Color.Transparent
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_kchat_ai_robot),
                        contentDescription = "KCHAT AI Robot",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(134.dp)
                            .clip(CircleShape)
                            .border(2.dp, palette.accent.copy(alpha = 0.45f), CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Welcome to KCHAT AI",
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.text,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Let me solve the problem for u!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(26.dp))

                // 2x2 Quick Prompt Cards matching screenshot 5
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AiQuickPromptCard(
                            label = "Explain a topic",
                            onClick = { onSendPrompt("Explain an interesting technology topic clearly with practical examples.") },
                            modifier = Modifier.weight(1f)
                        )
                        AiQuickPromptCard(
                            label = "Write a message",
                            onClick = { onSendPrompt("Help me write a warm, polite message to a friend.") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AiQuickPromptCard(
                            label = "Generate an image",
                            onClick = { showImagePromptDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                        AiQuickPromptCard(
                            label = "Answer a question",
                            onClick = {
                                prompt = "Help me answer: "
                            },
                            modifier = Modifier.weight(1f)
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
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 18.dp,
                                        topEnd = 18.dp,
                                        bottomStart = if (isUser) 18.dp else 4.dp,
                                        bottomEnd = if (isUser) 4.dp else 18.dp
                                    )
                                )
                                .background(if (isUser) palette.primaryBlue else palette.panel2)
                                .border(
                                    1.dp,
                                    if (isUser) palette.primaryBlue else palette.border,
                                    RoundedCornerShape(18.dp)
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
                            if (isUser) {
                                Text(
                                    text = msg.content,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White
                                )
                            } else {
                                KchatMarkdownText(
                                    markdown = msg.content,
                                    textColor = palette.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    onOpenUrl = onOpenUrl,
                                    modifier = Modifier.testTag("ai_markdown_message")
                                )
                            }
                        }
                    }
                }

                if (streamingText.isNotBlank() || isBusy) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 320.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(palette.panel2)
                                    .border(1.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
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
                                    KchatMarkdownText(
                                        markdown = streamingText,
                                        textColor = palette.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        onOpenUrl = onOpenUrl,
                                        modifier = Modifier.testTag("ai_markdown_streaming")
                                    )
                                }
                            }
                        }
                    }
                }

                if (aiImageState != null) {
                    item {
                        Surface(
                            color = palette.panel2,
                            shape = RoundedCornerShape(18.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, palette.primaryBlue.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "KCHAT AI Image Studio",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(onClick = onClearAiImage, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = "Dismiss image", tint = palette.muted, modifier = Modifier.size(16.dp))
                                    }
                                }
                                when (aiImageState) {
                                    is UiState.Loading -> Box(
                                        modifier = Modifier.fillMaxWidth().height(160.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            CircularProgressIndicator(color = palette.accent)
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text("Creating image...", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                        }
                                    }
                                    is UiState.Success -> {
                                        Image(
                                            bitmap = aiImageState.data.asImageBitmap(),
                                            contentDescription = "Generated AI image",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(220.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                        )
                                        OutlinedButton(
                                            onClick = { showImagePromptDialog = true },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Generate Another Image", color = palette.accent)
                                        }
                                    }
                                    is UiState.Error -> {
                                        Text(
                                            text = aiImageState.message,
                                            color = palette.danger,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        OutlinedButton(onClick = { showImagePromptDialog = true }) {
                                            Text("Try Again", color = palette.accent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Input Bar matching screenshot 5
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.panel.copy(alpha = 0.84f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = { Text("Ask me anything...", color = palette.muted) },
                leadingIcon = {
                    IconButton(onClick = { showImagePromptDialog = true }) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "AI Image Prompt", tint = palette.accent, modifier = Modifier.size(20.dp))
                    }
                },
                maxLines = 4,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.primaryBlue,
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
                    .background(palette.primaryBlue)
                    .testTag("ai_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send prompt", tint = Color.White)
            }
        }
        }
    }

    if (showImagePromptDialog) {
        AlertDialog(
            onDismissRequest = { showImagePromptDialog = false },
            title = { Text("Generate Image with KCHAT AI") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Describe the scene, style, or illustration you want KCHAT AI to generate.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                    OutlinedTextField(
                        value = imagePromptText,
                        onValueChange = { imagePromptText = it },
                        label = { Text("Image prompt") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = imagePromptText.trim()
                        if (p.isNotEmpty()) {
                            showImagePromptDialog = false
                            onGenerateImage(p)
                        }
                    },
                    enabled = imagePromptText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White)
                ) { Text("Generate") }
            },
            dismissButton = {
                TextButton(onClick = { showImagePromptDialog = false }) { Text("Cancel") }
            }
        )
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
                                        if (convo.id == activeConversationId) palette.primaryBlue.copy(alpha = 0.22f)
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
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White),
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

@Composable
private fun AiQuickPromptCard(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalKchatPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = palette.panel.copy(alpha = 0.78f),
        border = androidx.compose.foundation.BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
        modifier = modifier.height(54.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = Color(0xFFFACC15),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = palette.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

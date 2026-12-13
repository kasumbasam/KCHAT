package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.CallRecord
import com.example.data.ChannelItem
import com.example.data.ChatGroup
import com.example.data.PublicProfile
import com.example.data.StoryItem
import com.example.data.StoryReply
import com.example.ui.theme.LocalKchatPalette

@Composable
fun StoriesAndChannelsTab(
    currentUserId: String,
    myProfile: PublicProfile?,
    stories: List<StoryItem>,
    channels: List<ChannelItem>,
    searchQuery: String,
    onOpenTextStoryComposer: () -> Unit,
    onOpenPhotoStoryComposer: () -> Unit,
    onOpenMyStatus: () -> Unit,
    onOpenStoryPrivacy: () -> Unit,
    onOpenStoryViewer: (StoryItem) -> Unit,
    onOpenCreateChannel: () -> Unit,
    onToggleFollowChannel: (ChannelItem) -> Unit
) {
    val palette = LocalKchatPalette.current
    var showStoryMenu by remember { mutableStateOf(false) }

    val myStories = remember(stories, currentUserId) { stories.filter { it.authorId == currentUserId } }
    val othersStories = remember(stories, currentUserId, searchQuery) {
        stories.filter {
            it.authorId != currentUserId &&
                (searchQuery.isBlank() || it.authorName.contains(searchQuery, ignoreCase = true) ||
                    it.text.contains(searchQuery, ignoreCase = true))
        }
    }
    val featuredPhotoStory = remember(stories) {
        stories.firstOrNull { it.storyType == "image" && !it.mediaData.isNullOrBlank() }
    }
    val distinctAuthors = remember(othersStories) {
        othersStories.distinctBy { it.authorId }
    }
    val filteredChannels = remember(channels, searchQuery) {
        channels.filter {
            searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Mockup Stories Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.panel.copy(alpha = 0.78f))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Stories",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.text,
                fontWeight = FontWeight.Bold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenPhotoStoryComposer,
                    modifier = Modifier.testTag("photo_story_button")
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = "New Photo Story", tint = palette.accent)
                }
                IconButton(
                    onClick = onOpenTextStoryComposer,
                    modifier = Modifier.testTag("text_story_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "New Text Story", tint = palette.text)
                }
                Box {
                    IconButton(
                        onClick = { showStoryMenu = true },
                        modifier = Modifier.testTag("story_privacy_button")
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Story Options", tint = palette.text)
                    }
                    DropdownMenu(expanded = showStoryMenu, onDismissRequest = { showStoryMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("My Status (${myStories.size})") },
                            onClick = { showStoryMenu = false; onOpenMyStatus() }
                        )
                        DropdownMenuItem(
                            text = { Text("Status Privacy") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                            onClick = { showStoryMenu = false; onOpenStoryPrivacy() }
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Horizontal Story Rings Carousel
            item {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.panel.copy(alpha = 0.60f))
                        .padding(bottom = 14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable {
                                    if (myStories.isNotEmpty()) onOpenMyStatus() else onOpenPhotoStoryComposer()
                                }
                                .testTag("add_story_ring")
                        ) {
                            Box(modifier = Modifier.size(64.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .border(
                                            width = 2.dp,
                                            color = if (myStories.isNotEmpty()) palette.onlineGreen else palette.border,
                                            shape = CircleShape
                                        )
                                        .padding(3.dp)
                                ) {
                                    KchatAvatar(
                                        name = myProfile?.username ?: "Me",
                                        photoData = myProfile?.photoData,
                                        size = 58.dp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .align(Alignment.BottomEnd)
                                        .offset(x = 1.dp, y = 1.dp)
                                        .clip(CircleShape)
                                        .background(palette.primaryBlue)
                                        .border(2.dp, palette.panel, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add Story",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Add Story",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.text,
                                maxLines = 1
                            )
                        }
                    }

                    items(distinctAuthors, key = { it.id }) { story ->
                        val viewed = story.viewedBy.contains(currentUserId)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(66.dp)
                                .clickable { onOpenStoryViewer(story) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .border(
                                        width = 2.5.dp,
                                        brush = if (viewed) {
                                            Brush.linearGradient(listOf(palette.muted, palette.border))
                                        } else {
                                            Brush.linearGradient(listOf(palette.onlineGreen, palette.accent))
                                        },
                                        shape = CircleShape
                                    )
                                    .padding(3.dp)
                            ) {
                                KchatAvatar(
                                    name = story.authorName,
                                    photoData = story.authorPhotoData,
                                    size = 58.dp
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = story.authorName.substringBefore(" "),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Featured Visual Story Card
            item {
                val bmp = remember(featuredPhotoStory?.mediaData) {
                    decodeDataUriBitmap(featuredPhotoStory?.mediaData)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(310.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, palette.border, RoundedCornerShape(20.dp))
                        .clickable {
                            if (featuredPhotoStory != null) {
                                onOpenStoryViewer(featuredPhotoStory)
                            } else {
                                onOpenPhotoStoryComposer()
                            }
                        }
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = featuredPhotoStory?.caption ?: "Featured story",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_story_skyline),
                            contentDescription = "KCHAT Stories Showcase",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Gradient scrim for legibility
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xBB070B14),
                                        Color.Transparent,
                                        Color(0xDD070B14)
                                    )
                                )
                            )
                    )

                    // Top Author Header inside Story Card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                            .align(Alignment.TopStart),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (featuredPhotoStory != null) {
                            KchatAvatar(
                                name = featuredPhotoStory.authorName,
                                photoData = featuredPhotoStory.authorPhotoData,
                                size = 38.dp
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(palette.panel)
                                    .border(1.dp, palette.accent, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                KchatLogoMark(size = 22.dp)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = featuredPhotoStory?.authorName ?: "KCHAT Team",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = "Verified",
                                    tint = palette.primaryBlue,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = featuredPhotoStory?.let { formatShortTime(it.createdAt) } ?: "Share a 24h status",
                                color = Color.White.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    // Bottom Caption + View Count + Progress Bar
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomStart)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (featuredPhotoStory != null) {
                                featuredPhotoStory.caption?.ifBlank { featuredPhotoStory.text } ?: featuredPhotoStory.text
                            } else {
                                "Welcome to KCHAT"
                            },
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (featuredPhotoStory != null) {
                                "Tap to view full story or send a private reply"
                            } else {
                                "Tap to post your own photo or text status!"
                            },
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Visibility,
                                    contentDescription = "Views",
                                    tint = Color.White.copy(alpha = 0.88f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${featuredPhotoStory?.viewedBy?.size ?: stories.size}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            LinearProgressIndicator(
                                progress = { if (featuredPhotoStory != null) 0.7f else 0.45f },
                                color = palette.accent,
                                trackColor = Color.White.copy(alpha = 0.25f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }

            // Recent Status Updates List
            if (othersStories.isNotEmpty()) {
                item {
                    Text(
                        text = "Recent updates",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.muted,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
                items(othersStories, key = { it.id }) { story ->
                    val viewed = story.viewedBy.contains(currentUserId)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.panel.copy(alpha = 0.78f))
                            .border(1.dp, palette.border.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                            .clickable { onOpenStoryViewer(story) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .border(
                                    width = 2.dp,
                                    color = if (viewed) palette.muted else palette.accent,
                                    shape = CircleShape
                                )
                                .padding(3.dp)
                        ) {
                            KchatAvatar(name = story.authorName, photoData = story.authorPhotoData, size = 44.dp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(story.authorName, style = MaterialTheme.typography.titleMedium, color = palette.text)
                            Text(
                                text = if (story.storyType == "image") (story.caption ?: "Photo status") else story.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = formatShortTime(story.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                    }
                }
            }

            // Public Channels Section
            item {
                HorizontalDivider(color = palette.border, modifier = Modifier.padding(top = 4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Channels", style = MaterialTheme.typography.titleMedium, color = palette.text)
                    TextButton(onClick = onOpenCreateChannel, modifier = Modifier.testTag("create_channel_button")) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = palette.accent)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Create", color = palette.accent)
                    }
                }
            }

            if (filteredChannels.isEmpty()) {
                item {
                    Text(
                        text = "No channels yet. Create one to share updates with followers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                items(filteredChannels, key = { it.id }) { channel ->
                    val following = channel.followerUids.contains(currentUserId)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.panel.copy(alpha = 0.78f))
                            .border(1.dp, palette.border.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KchatAvatar(name = channel.name, photoData = null, size = 46.dp, isGroup = true)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(channel.name, style = MaterialTheme.typography.titleMedium, color = palette.text)
                            Text(
                                text = channel.lastUpdateText.ifBlank { channel.description },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${channel.followerCount} followers",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent
                            )
                        }
                        OutlinedButton(onClick = { onToggleFollowChannel(channel) }) {
                            Text(if (following) "Following" else "Follow", color = if (following) palette.muted else palette.accent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StoryViewerDialog(
    story: StoryItem,
    currentUserId: String,
    replies: List<StoryReply>,
    onDismiss: () -> Unit,
    onToggleLike: () -> Unit,
    onSendReply: (String) -> Unit
) {
    val palette = LocalKchatPalette.current
    var replyText by remember { mutableStateOf("") }
    val liked = story.likedBy.contains(currentUserId)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (story.storyType == "image") Color.Black else Color(story.backgroundColor))
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                LinearProgressIndicator(
                    progress = { 1f },
                    color = palette.accent,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KchatAvatar(name = story.authorName, photoData = story.authorPhotoData, size = 40.dp)
                        Column {
                            Text(story.authorName, color = Color.White, style = MaterialTheme.typography.titleMedium)
                            Text(formatShortTime(story.createdAt), color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Visibility, contentDescription = null, tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${story.viewedBy.size}", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelMedium)
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close story", tint = Color.White)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (story.storyType == "image") {
                        val bmp = remember(story.mediaData) { decodeDataUriBitmap(story.mediaData) }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Story photo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(380.dp)
                                )
                            }
                            if (!story.caption.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(story.caption, color = Color.White, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    } else {
                        val align = when (story.textAlign) {
                            "left" -> TextAlign.Start
                            "right" -> TextAlign.End
                            else -> TextAlign.Center
                        }
                        val family = when (story.fontStyle) {
                            "serif" -> FontFamily.Serif
                            "cursive" -> FontFamily.Cursive
                            "mono" -> FontFamily.Monospace
                            else -> MaterialTheme.typography.headlineMedium.fontFamily
                        }
                        Text(
                            text = story.text,
                            color = Color.White,
                            textAlign = align,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = family,
                                fontWeight = if (story.bold) FontWeight.Bold else FontWeight.Normal,
                                fontStyle = if (story.italic) FontStyle.Italic else FontStyle.Normal
                            ),
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }

                if (replies.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        replies.takeLast(3).forEach { r ->
                            Text(
                                text = "${r.authorName}: ${r.text}",
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onToggleLike) {
                        Icon(
                            imageVector = if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Like story",
                            tint = if (liked) palette.accent else Color.White
                        )
                    }
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        placeholder = { Text("Reply privately...", color = Color.White.copy(alpha = 0.6f)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (replyText.isNotBlank()) {
                                onSendReply(replyText)
                                replyText = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White)
                    ) { Text("Send") }
                }
            }
        }
    }
}

@Composable
fun TextStoryComposerDialog(
    initialAudience: String,
    onDismiss: () -> Unit,
    onPublish: (
        text: String,
        bgColor: Long,
        fontStyle: String,
        textAlign: String,
        bold: Boolean,
        italic: Boolean,
        audience: String,
        allowSharing: Boolean
    ) -> Unit
) {
    val palette = LocalKchatPalette.current
    val bgPalette = listOf(0xFF0B6CF5L, 0xFF1E1B4BL, 0xFF581C87L, 0xFF7C2D12L, 0xFF14532DL, 0xFF0C1322L)
    var text by remember { mutableStateOf("") }
    var bgColor by remember { mutableLongStateOf(bgPalette.first()) }
    var fontStyle by remember { mutableStateOf("sans") }
    var textAlign by remember { mutableStateOf("center") }
    var bold by remember { mutableStateOf(false) }
    var italic by remember { mutableStateOf(false) }
    var audience by remember { mutableStateOf(initialAudience) }
    var allowSharing by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Text Status") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(bgColor))
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = text.ifBlank { "Type your status..." },
                        color = Color.White.copy(alpha = if (text.isBlank()) 0.5f else 1f),
                        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
                        textAlign = when (textAlign) {
                            "left" -> TextAlign.Start
                            "right" -> TextAlign.End
                            else -> TextAlign.Center
                        }
                    )
                }

                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 700) text = it },
                    placeholder = { Text("Share a thought (max 700 chars)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("text_story_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    bgPalette.forEach { col ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(col))
                                .border(2.dp, if (bgColor == col) palette.accent else Color.Transparent, CircleShape)
                                .clickable { bgColor = col }
                        )
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("sans", "serif", "cursive", "mono").forEach { f ->
                        FilterChip(selected = fontStyle == f, onClick = { fontStyle = f }, label = { Text(f) })
                    }
                    FilterChip(selected = bold, onClick = { bold = !bold }, label = { Text("B") })
                    FilterChip(selected = italic, onClick = { italic = !italic }, label = { Text("I") })
                    FilterChip(
                        selected = true,
                        onClick = {
                            textAlign = when (textAlign) {
                                "center" -> "left"
                                "left" -> "right"
                                else -> "center"
                            }
                        },
                        label = { Text("Align: $textAlign") }
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Allow sharing", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = allowSharing, onCheckedChange = { allowSharing = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (text.isNotBlank()) {
                        onPublish(text.trim(), bgColor, fontStyle, textAlign, bold, italic, audience, allowSharing)
                        onDismiss()
                    }
                },
                enabled = text.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White)
            ) { Text("Publish") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun PhotoStoryComposerDialog(
    initialAudience: String,
    onDismiss: () -> Unit,
    onPublish: (mediaData: String, caption: String, audience: String, allowSharing: Boolean) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalKchatPalette.current
    var encodedPhoto by remember { mutableStateOf<String?>(null) }
    var caption by remember { mutableStateOf("") }
    var allowSharing by remember { mutableStateOf(true) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            encodedPhoto = MediaCodecHelper.compressImageUriToDataUri(context, uri)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Photo Status") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val bmp = remember(encodedPhoto) { decodeDataUriBitmap(encodedPhoto) }
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Selected status photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(12.dp))
                    )
                }
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (encodedPhoto == null) "Choose Photo" else "Change Photo")
                }
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    placeholder = { Text("Add caption...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Allow sharing", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = allowSharing, onCheckedChange = { allowSharing = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val data = encodedPhoto ?: return@Button
                    onPublish(data, caption, initialAudience, allowSharing)
                    onDismiss()
                },
                enabled = encodedPhoto != null,
                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White)
            ) { Text("Publish") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun MyStatusDialog(
    myStories: List<StoryItem>,
    onDismiss: () -> Unit,
    onViewStory: (StoryItem) -> Unit,
    onDeleteStory: (String) -> Unit
) {
    val palette = LocalKchatPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("My Active Statuses") },
        text = {
            if (myStories.isEmpty()) {
                Text("No active status updates.", color = palette.muted)
            } else {
                LazyColumn(modifier = Modifier.height(240.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(myStories, key = { it.id }) { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.panel2)
                                .clickable { onViewStory(s) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.caption ?: s.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${s.viewedBy.size} views · ${s.likedBy.size} likes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accent
                                )
                            }
                            IconButton(onClick = { onDeleteStory(s.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete status", tint = palette.danger)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun StatusPrivacyDialog(
    selectedAudience: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        "all_contacts" to "My Contacts & Community",
        "close_friends" to "Favorite Contacts Only",
        "only_me" to "Only Me (Private Draft)",
        "everyone" to "Everyone on KCHAT"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Status Privacy") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedAudience == key,
                        onClick = { onSelect(key); onDismiss() },
                        label = { Text(label) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
fun CreateChannelDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit
) {
    val palette = LocalKchatPalette.current
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Public Channel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Channel Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().length >= 2) {
                        onCreate(name, desc)
                        onDismiss()
                    }
                },
                enabled = name.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White)
            ) { Text("Launch") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun CallOverlayDialog(
    call: CallRecord,
    currentUserId: String,
    elapsedSeconds: Long,
    onEndCall: () -> Unit
) {
    val palette = LocalKchatPalette.current
    var muted by remember { mutableStateOf(false) }
    var speaker by remember { mutableStateOf(false) }
    val peerName = if (call.callerId == currentUserId) call.calleeName else call.callerName

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070B14))
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (call.callType == "video") "KCHAT Video Call" else "KCHAT Voice Call",
                    color = palette.accent,
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(peerName, color = Color.White, style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(6.dp))
                val mm = elapsedSeconds / 60
                val ss = elapsedSeconds % 60
                Text(
                    text = if (call.status == "ringing") "Ringing..." else String.format("%02d:%02d", mm, ss),
                    color = palette.muted,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            KchatAvatar(name = peerName, photoData = null, size = 128.dp)

            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { muted = !muted },
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(if (muted) palette.primaryBlue else Color(0xFF131E33))
                ) {
                    Icon(
                        imageVector = if (muted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "Mute microphone",
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = onEndCall,
                    modifier = Modifier.size(68.dp).clip(CircleShape).background(palette.danger).testTag("end_call_button")
                ) {
                    Icon(Icons.Default.CallEnd, contentDescription = "End Call", tint = Color.White)
                }
                IconButton(
                    onClick = { speaker = !speaker },
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(if (speaker) palette.primaryBlue else Color(0xFF131E33))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Toggle speaker",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun GroupVoiceChatOverlayDialog(
    group: ChatGroup,
    currentUserId: String,
    elapsedSeconds: Long,
    onLeaveVoiceChat: () -> Unit
) {
    val palette = LocalKchatPalette.current
    var muted by remember { mutableStateOf(false) }
    var speaker by remember { mutableStateOf(true) }
    val activeParticipants = group.voiceChatParticipantUids.ifEmpty { listOf(currentUserId) }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070B14))
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.primaryBlue.copy(alpha = 0.25f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Text("KCHAT GROUP VOICE CHAT", color = Color(0xFF93C5FD), style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(group.name, color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${group.memberUids.size} members · ${activeParticipants.size} active in voice room",
                    color = Color(0xFF93C5FD),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                val mm = elapsedSeconds / 60
                val ss = elapsedSeconds % 60
                Text(
                    text = String.format("%02d:%02d", mm, ss),
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(132.dp)
                        .clip(CircleShape)
                        .background(palette.primaryBlue.copy(alpha = 0.22f))
                        .border(3.dp, palette.primaryBlue, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = "Group Voice Chat",
                        tint = palette.accent,
                        modifier = Modifier.size(64.dp)
                    )
                }
                if (group.voiceChatStartedBy.isNotBlank()) {
                    Text(
                        text = "Started by ${group.voiceChatStartedBy}",
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { muted = !muted },
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(if (muted) palette.primaryBlue else Color(0xFF131E33))
                ) {
                    Icon(
                        imageVector = if (muted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "Mute microphone",
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = onLeaveVoiceChat,
                    modifier = Modifier.size(68.dp).clip(CircleShape).background(palette.danger).testTag("leave_group_voice_button")
                ) {
                    Icon(Icons.Default.CallEnd, contentDescription = "Leave Voice Chat", tint = Color.White)
                }
                IconButton(
                    onClick = { speaker = !speaker },
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(if (speaker) palette.primaryBlue else Color(0xFF131E33))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Toggle speaker",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

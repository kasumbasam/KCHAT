package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VoiceChat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.auth.LocalAuthSession
import com.example.auth.PhoneSignInSection
import com.example.auth.isFirebaseConfigured
import com.example.ui.theme.LocalKchatPalette
import com.example.util.AppPreferencesStore
import com.example.util.SavedAccountSummary

@Composable
fun WelcomeOnboardingScreen(
    onContinueToSignIn: () -> Unit
) {
    val palette = LocalKchatPalette.current
    KchatTechAmbientBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            colors = listOf(palette.accent.copy(alpha = 0.55f), palette.primaryBlue.copy(alpha = 0.35f))
                        ),
                        RoundedCornerShape(24.dp)
                    ),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = palette.panel.copy(alpha = 0.84f))
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KchatLogoMark(size = 36.dp)
                    Text(
                        text = stringResource(id = R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = palette.text
                    )
                }

                Image(
                    painter = painterResource(id = R.drawable.img_kchat_hero),
                    contentDescription = "Welcome to KCHAT",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(155.dp)
                        .clip(RoundedCornerShape(16.dp))
                )

                Text(
                    text = "Fast, private & intelligent messaging",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.text,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Connect instantly with your phone contacts, 5,000-member groups, HD calls, Stories, and KCHAT AI.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted,
                    textAlign = TextAlign.Center
                )

                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WelcomeFeatureRow(Icons.Default.Sms, "Real-time cloud chats, folders & voice notes")
                    WelcomeFeatureRow(Icons.Default.Contacts, "Auto-detect phone contacts using KCHAT securely")
                    WelcomeFeatureRow(Icons.Default.VoiceChat, "KCHAT AI Assistant, Image Gen & Group Voice")
                    WelcomeFeatureRow(Icons.Default.Security, "App Lock PIN, Screen Security & Cloud Sync")
                }

                Button(
                    onClick = onContinueToSignIn,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primaryBlue,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("welcome_continue_button")
                ) {
                    Text("Get Started", fontWeight = FontWeight.Bold)
                }
            }
            }
        }
    }
}

@Composable
private fun WelcomeFeatureRow(icon: ImageVector, label: String) {
    val palette = LocalKchatPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.panel2)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.text)
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    rememberedAccount: SavedAccountSummary? = null,
    deviceDisplayName: String = "",
    rememberAccountAndDevice: Boolean = true,
    onRememberAccountAndDeviceChange: (Boolean) -> Unit = {},
    onForgetRememberedAccount: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val firebaseReady = remember(context) { isFirebaseConfigured(context) }
    val palette = LocalKchatPalette.current
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    KchatTechAmbientBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            colors = listOf(palette.accent.copy(alpha = 0.55f), palette.primaryBlue.copy(alpha = 0.35f))
                        ),
                        RoundedCornerShape(24.dp)
                    ),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = palette.panel.copy(alpha = 0.84f))
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KchatLogoMark(size = 40.dp)
                    Text(
                        text = stringResource(id = R.string.app_name),
                        style = MaterialTheme.typography.displaySmall.copy(
                            letterSpacing = 3.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = palette.text,
                        textAlign = TextAlign.Center
                    )
                }

                Image(
                    painter = painterResource(id = R.drawable.img_kchat_hero),
                    contentDescription = "KCHAT Hero Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(16.dp))
                )

                if (rememberedAccount != null) {
                    TechGlassCard(
                        highlighted = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                KchatAvatar(
                                    name = rememberedAccount.username,
                                    photoData = null,
                                    size = 42.dp,
                                    showOnlineDot = false
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rememberedAccount.username,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.text,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (rememberedAccount.phoneNumber.isNotBlank() &&
                                        rememberedAccount.phoneNumber != rememberedAccount.username
                                    ) {
                                        Text(
                                            text = rememberedAccount.phoneNumber,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.muted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = "Remembered account",
                                    tint = palette.onlineGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            if (deviceDisplayName.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Devices,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Remembered device · $deviceDisplayName",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Sign in with your phone number — KCHAT keeps your account and device remembered automatically.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted,
                        textAlign = TextAlign.Center
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.panel2.copy(alpha = 0.72f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Remember account & device",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.text,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Stay signed in without repeated logins",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                    }
                    Switch(
                        checked = rememberAccountAndDevice,
                        onCheckedChange = onRememberAccountAndDeviceChange,
                        modifier = Modifier.testTag("remember_account_device_auth_switch")
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage!!,
                        color = palette.danger,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                } else if (!infoMessage.isNullOrBlank()) {
                    Text(
                        text = infoMessage!!,
                        color = palette.accent,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }

                if (!firebaseReady && rememberedAccount != null && rememberedAccount.phoneNumber.isNotBlank()) {
                    Button(
                        onClick = {
                            errorMessage = null
                            infoMessage = null
                            AppPreferencesStore(context.applicationContext).apply {
                                isSessionActive = true
                                hasSeenWelcome = true
                            }
                            LocalAuthSession.signInWithSavedAccount(rememberedAccount)
                            onAuthSuccess()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = Color(0xFF001419)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("continue_remembered_phone_button")
                    ) {
                        Text(
                            text = "Continue as ${rememberedAccount.phoneNumber}",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                PhoneSignInSection(
                    onAuthSuccess = {
                        errorMessage = null
                        infoMessage = null
                        onAuthSuccess()
                    },
                    onAuthError = { msg ->
                        infoMessage = null
                        errorMessage = msg
                    },
                    onInfoMessage = { msg ->
                        errorMessage = null
                        infoMessage = msg.takeIf { it.isNotBlank() }
                    },
                    initialPhoneNumber = rememberedAccount?.phoneNumber.orEmpty()
                )

                if (rememberedAccount != null) {
                    TextButton(
                        onClick = onForgetRememberedAccount,
                        modifier = Modifier.testTag("forget_remembered_account_button")
                    ) {
                        Text(
                            text = "Forget saved account on this device",
                            color = palette.muted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (firebaseReady) {
                            "Protected by Firebase Authentication & App Check"
                        } else {
                            "Local preview mode — enable Firebase for cloud sync & live AI"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                        textAlign = TextAlign.Center
                    )
                }
            }
            }
        }
    }
}

@Composable
fun AppLockScreen(
    expectedPin: String,
    onUnlocked: () -> Unit
) {
    val palette = LocalKchatPalette.current
    var entered by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    KchatTechAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(palette.primaryBlue.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Lock, contentDescription = "KCHAT Locked", tint = palette.accent, modifier = Modifier.size(36.dp))
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text("KCHAT App Lock", style = MaterialTheme.typography.headlineMedium, color = palette.text, fontWeight = FontWeight.Bold)
        Text("Enter your 4-digit PIN to unlock", style = MaterialTheme.typography.bodyMedium, color = palette.muted)
        Spacer(modifier = Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(4) { idx ->
                val filled = idx < entered.length
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (filled) palette.primaryBlue else palette.panel2)
                        .border(1.5.dp, if (filled) palette.accent else palette.border, CircleShape)
                )
            }
        }

        if (error != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(error!!, color = palette.danger, style = MaterialTheme.typography.bodySmall)
        }

        Spacer(modifier = Modifier.height(26.dp))

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("", "0", "DEL")
        )
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    row.forEach { key ->
                        if (key.isEmpty()) {
                            Spacer(modifier = Modifier.size(68.dp))
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = palette.panel,
                                border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (key == "DEL") {
                                            if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                            error = null
                                        } else if (entered.length < 4) {
                                            entered += key
                                            error = null
                                            if (entered.length == 4) {
                                                if (entered == expectedPin) {
                                                    onUnlocked()
                                                } else {
                                                    error = "Incorrect PIN. Try again."
                                                    entered = ""
                                                }
                                            }
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (key == "DEL") {
                                        Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace", tint = palette.text)
                                    } else {
                                        Text(key, style = MaterialTheme.typography.headlineSmall, color = palette.text)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

package com.example.ui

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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag

private val WelcomeNavy = Color(0xFF020817)
private val WelcomePanel = Color(0xFF07172B)
private val WelcomeCyan = Color(0xFF00D9FF)
private val WelcomeBlue = Color(0xFF087BFF)
private val WelcomeMuted = Color(0xFFB8D1EA)

@Composable
fun NeonWelcomeScreen(
    onContinueToSignIn: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF01040C), WelcomeNavy, Color(0xFF03152D), Color(0xFF01040C))
                )
            )
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Subtle electric-blue light ribbons behind the content.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(330.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0x55218CFF), Color.Transparent),
                        radius = 620f
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 26.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .size(178.dp)
                    .shadow(28.dp, CircleShape, ambientColor = WelcomeBlue, spotColor = WelcomeCyan)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF082A55), Color(0xFF020817), Color.Black)
                        ),
                        CircleShape
                    )
                    .border(
                        width = 3.dp,
                        brush = Brush.linearGradient(listOf(WelcomeCyan, WelcomeBlue, WelcomeCyan)),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "K",
                    color = WelcomeCyan,
                    fontSize = 116.sp,
                    lineHeight = 120.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Spacer(Modifier.height(20.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("K", color = Color.White, fontSize = 43.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Text("CHAT", color = WelcomeCyan, fontSize = 43.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            }

            Text(
                text = "Chat Smarter, Live Better",
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))
            Text(
                text = "Connect • Chat • Share • More",
                color = WelcomeCyan,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(30.dp))

            WelcomeFeature(
                icon = { Icon(Icons.Default.Lock, contentDescription = null, tint = WelcomeCyan, modifier = Modifier.size(25.dp)) },
                title = "End-to-End Encryption",
                subtitle = "Your privacy, our priority"
            )
            WelcomeFeature(
                icon = { Icon(Icons.Default.SmartToy, contentDescription = null, tint = WelcomeCyan, modifier = Modifier.size(25.dp)) },
                title = "KCHAT AI Assistant",
                subtitle = "Get instant help"
            )
            WelcomeFeature(
                icon = { Icon(Icons.Default.Groups, contentDescription = null, tint = WelcomeCyan, modifier = Modifier.size(25.dp)) },
                title = "Large Groups",
                subtitle = "Up to 5,000 members"
            )

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = onContinueToSignIn,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("welcome_create_account_button"),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WelcomeCyan,
                    contentColor = Color(0xFF00111F)
                )
            ) {
                Text("Create Account", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = onContinueToSignIn,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("welcome_log_in_button"),
                shape = RoundedCornerShape(30.dp),
                border = androidx.compose.foundation.BorderStroke(2.dp, WelcomeCyan),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
            ) {
                Text("Log In", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun WelcomeFeature(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp)
            .background(WelcomePanel.copy(alpha = 0.68f), RoundedCornerShape(18.dp))
            .border(1.dp, Color(0x3321BFFF), RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(Color(0x3321BFFF), CircleShape)
                .border(1.dp, Color(0x8821D8FF), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = WelcomeMuted, fontSize = 13.sp)
        }
    }
}

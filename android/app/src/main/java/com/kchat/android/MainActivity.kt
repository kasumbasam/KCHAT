package com.kchat.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val KchatCyan = Color(0xFF00E5FF)
private val KchatBlack = Color(0xFF080B12)
private val KchatPanel = Color(0xFF151B26)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = SessionStore(applicationContext)
        val api = KchatApiFactory.create()

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = KchatCyan,
                    onPrimary = Color.Black,
                    background = KchatBlack,
                    surface = KchatPanel,
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                var token by remember { mutableStateOf(store.token()) }
                var username by remember { mutableStateOf("") }
                var phone by remember { mutableStateOf("") }
                var identifier by remember { mutableStateOf("") }
                var password by remember { mutableStateOf("") }
                var contacts by remember { mutableStateOf<List<String>>(emptyList()) }
                var error by remember { mutableStateOf("") }
                var loading by remember { mutableStateOf(false) }
                var ready by remember { mutableStateOf(false) }
                val scope = rememberCoroutineScope()

                suspend fun loadAccount(savedToken: String) {
                    val bearer = "Bearer $savedToken"
                    val current = api.session(bearer)
                    if (!current.success) {
                        store.clear()
                        token = null
                        ready = true
                        error = current.error ?: "Please sign in again."
                        return
                    }
                    username = current.username.orEmpty()
                    phone = current.phone_number.orEmpty()
                    contacts = api.contacts(bearer).contacts
                    ready = true
                }

                LaunchedEffect(Unit) {
                    val saved = token
                    if (saved.isNullOrBlank()) {
                        ready = true
                    } else {
                        loading = true
                        try {
                            loadAccount(saved)
                        } catch (_: Exception) {
                            error = "Could not connect. Check your internet and try again."
                            ready = true
                        } finally {
                            loading = false
                        }
                    }
                }

                Surface(modifier = Modifier.fillMaxSize(), color = KchatBlack) {
                    if (loading && !ready) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = KchatCyan)
                            Spacer(Modifier.height(12.dp))
                            Text("Connecting to KCHAT…", color = Color.White)
                        }
                    } else if (token.isNullOrBlank()) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text("KCHAT", color = KchatCyan, fontSize = 38.sp)
                            Text("Your conversations, connected.", color = Color.LightGray)
                            Spacer(Modifier.height(28.dp))
                            OutlinedTextField(
                                value = identifier,
                                onValueChange = { identifier = it; error = "" },
                                label = { Text("Phone number or username") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it; error = "" },
                                label = { Text("Password") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (error.isNotBlank()) {
                                Text(error, color = Color(0xFFFF6B78))
                                Spacer(Modifier.height(8.dp))
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        loading = true
                                        error = ""
                                        try {
                                            val result = api.login(LoginRequest(identifier.trim(), password))
                                            val newToken = result.token
                                            if (result.success && !newToken.isNullOrBlank()) {
                                                store.save(newToken)
                                                token = newToken
                                                password = ""
                                                loadAccount(newToken)
                                            } else {
                                                error = result.error ?: "Sign in failed."
                                            }
                                        } catch (_: Exception) {
                                            error = "Could not connect to KCHAT. Check your internet."
                                        } finally {
                                            loading = false
                                        }
                                    }
                                },
                                enabled = identifier.isNotBlank() && password.isNotBlank() && !loading,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = KchatCyan, contentColor = Color.Black)
                            ) {
                                Text(if (loading) "Signing in…" else "Sign in")
                            }
                            Spacer(Modifier.height(12.dp))
                            Text("Use your existing KCHAT account. New accounts are not created separately in this app.", color = Color.Gray, fontSize = 13.sp)
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("KCHAT", color = KchatCyan, fontSize = 30.sp)
                                    Text("Signed in as @$username", color = Color.LightGray, fontSize = 14.sp)
                                }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            loading = true
                                            try { api.logout("Bearer ${token.orEmpty()}") } catch (_: Exception) { }
                                            store.clear()
                                            token = null
                                            contacts = emptyList()
                                            username = ""
                                            phone = ""
                                            ready = true
                                            loading = false
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = KchatPanel, contentColor = KchatCyan)
                                ) { Text("Log out") }
                            }
                            Spacer(Modifier.height(20.dp))
                            Text("CONTACTS", color = KchatCyan, fontSize = 14.sp)
                            Spacer(Modifier.height(8.dp))
                            if (contacts.isEmpty()) {
                                Text("Your KCHAT contacts will appear here.", color = Color.Gray)
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(contacts) { contact ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth()
                                                .background(KchatPanel, RoundedCornerShape(12.dp))
                                                .padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(contact, color = Color.White, fontSize = 17.sp)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text("Native Android foundation connected to your existing KCHAT account and server.", color = Color.Gray, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

package com.kchat.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import retrofit2.HttpException
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import org.json.JSONArray
import java.net.URLEncoder

private val Cyan = Color(0xFF00E5FF)
private val Black = Color(0xFF080B12)
private val Panel = Color(0xFF151B26)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = SessionStore(applicationContext)
        val api = KchatApiFactory.create()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Cyan, onPrimary = Color.Black, background = Black, surface = Panel, onBackground = Color.White, onSurface = Color.White)) {
                var token by remember { mutableStateOf(store.token()) }
                var username by remember { mutableStateOf("") }
                var identifier by remember { mutableStateOf("") }
                var password by remember { mutableStateOf("") }
                var contacts by remember { mutableStateOf<List<String>>(emptyList()) }
                var groups by remember { mutableStateOf<List<KchatGroup>>(emptyList()) }
                var selectedPeer by remember { mutableStateOf<String?>(null) }
                var selectedGroup by remember { mutableStateOf<KchatGroup?>(null) }
                var messages by remember { mutableStateOf<List<KchatMessage>>(emptyList()) }
                var draft by remember { mutableStateOf("") }
                var error by remember { mutableStateOf("") }
                var loading by remember { mutableStateOf(false) }
                var tab by remember { mutableStateOf("CHATS") }
                var groupSocket by remember { mutableStateOf<WebSocket?>(null) }
                var personalSocket by remember { mutableStateOf<WebSocket?>(null) }
                val scope = rememberCoroutineScope()
                val bearer = "Bearer ${token.orEmpty()}"

                fun closeGroupSocket() {
                    groupSocket?.close(1000, "Leaving group")
                    groupSocket = null
                }

                fun connectPersonalSocket(savedToken: String, currentUsername: String) {
                    personalSocket?.close(1000, "Reconnect")
                    val encoded = URLEncoder.encode(savedToken, "UTF-8")
                    val wsUrl = BuildConfig.KCHAT_BASE_URL.replaceFirst("https://", "wss://").replaceFirst("http://", "ws://").trimEnd('/') + "/ws/$currentUsername?token=$encoded"
                    personalSocket = KchatApiFactory.httpClient.newWebSocket(Request.Builder().url(wsUrl).build(), object : WebSocketListener() {
                        override fun onMessage(webSocket: WebSocket, text: String) {
                            try {
                                val obj = JSONObject(text)
                                if (obj.optString("type") == "private") {
                                    val incoming = KchatMessage(id = obj.optString("id"), username = obj.optString("username"), text = obj.optString("text"), status = obj.optString("status"), created_at = obj.optString("created_at"))
                                    runOnUiThread { if (selectedPeer.equals(incoming.username, true)) messages = messages + incoming }
                                }
                            } catch (_: Exception) { }
                        }
                    })
                }

                suspend fun refreshHome(savedToken: String) {
                    val auth = "Bearer $savedToken"
                    val session = try { api.session(auth) } catch (failure: HttpException) {
                        if (failure.code() == 401) {
                            store.clear(); token = null
                            error = "Your saved session expired. Please sign in again."
                            return
                        }
                        throw failure
                    }
                    if (!session.success) {
                        store.clear(); token = null
                        error = session.error ?: "Your session expired. Please sign in again."
                        return
                    }
                    username = session.username.orEmpty()
                    connectPersonalSocket(savedToken, username)
                    contacts = api.contacts(auth).contacts
                    groups = api.groups(auth).groups
                }

                fun openPrivate(peer: String) {
                    closeGroupSocket()
                    selectedGroup = null
                    selectedPeer = peer
                    messages = emptyList()
                    error = ""
                    scope.launch {
                        loading = true
                        try { messages = api.messages(bearer, peer).messages }
                        catch (_: Exception) { error = "Could not load this conversation. Check your connection." }
                        finally { loading = false }
                    }
                }

                fun openGroup(group: KchatGroup) {
                    closeGroupSocket()
                    selectedPeer = null
                    selectedGroup = group
                    messages = emptyList()
                    error = ""
                    val currentToken = token.orEmpty()
                    val encoded = URLEncoder.encode(currentToken, "UTF-8")
                    val wsUrl = BuildConfig.KCHAT_BASE_URL
                        .replaceFirst("https://", "wss://")
                        .replaceFirst("http://", "ws://")
                        .trimEnd('/') + "/ws/group_${group.id}?token=$encoded"
                    val request = Request.Builder().url(wsUrl).build()
                    groupSocket = KchatApiFactory.httpClient.newWebSocket(request, object : WebSocketListener() {
                        override fun onMessage(webSocket: WebSocket, text: String) {
                            try {
                                val obj = JSONObject(text)
                                val history = obj.optJSONArray("history")
                                val incoming = mutableListOf<KchatMessage>()
                                if (history != null) {
                                    for (i in 0 until history.length()) {
                                        val item = history.optJSONObject(i) ?: continue
                                        incoming.add(KchatMessage(
                                            id = item.optString("id"),
                                            username = item.optString("username"),
                                            text = item.optString("text"),
                                            status = item.optString("status"),
                                            created_at = item.optString("created_at")
                                        ))
                                    }
                                } else if (obj.optString("type") == "chat") {
                                    incoming.add(KchatMessage(
                                        id = obj.optString("id"),
                                        username = obj.optString("username"),
                                        text = obj.optString("text"),
                                        status = obj.optString("status"),
                                        created_at = obj.optString("created_at")
                                    ))
                                } else if (obj.optString("type") == "system") {
                                    incoming.add(KchatMessage(username = "KCHAT", text = obj.optString("text")))
                                }
                                if (incoming.isNotEmpty()) runOnUiThread {
                                    messages = if (history != null) incoming else messages + incoming
                                }
                            } catch (_: Exception) { }
                        }
                        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                            runOnUiThread { error = "Group connection lost. Reopen the group to reconnect." }
                        }
                    })
                }

                LaunchedEffect(Unit) {
                    val saved = token
                    if (!saved.isNullOrBlank()) {
                        loading = true
                        try { refreshHome(saved) }
                        catch (_: Exception) { error = "Could not connect to KCHAT. Check your internet." }
                        finally { loading = false }
                    }
                }

                Surface(Modifier.fillMaxSize(), color = Black) {
                    if (token.isNullOrBlank()) {
                        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
                            Text("KCHAT", color = Cyan, fontSize = 40.sp)
                            Text("Your conversations, connected.", color = Color.LightGray)
                            Spacer(Modifier.height(26.dp))
                            OutlinedTextField(value = identifier, onValueChange = { identifier = it; error = "" }, label = { Text("Phone number or username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = password, onValueChange = { password = it; error = "" }, label = { Text("Password") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
                            if (error.isNotBlank()) Text(error, color = Color(0xFFFF7180))
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { scope.launch {
                                    loading = true; error = ""
                                    try {
                                        val result = api.login(LoginRequest(identifier.trim(), password))
                                        if (result.success && !result.token.isNullOrBlank()) {
                                            store.save(result.token); token = result.token; password = ""
                                            refreshHome(result.token)
                                        } else error = result.error ?: "Sign in failed."
                                    } catch (failure: HttpException) {
                                        error = if (failure.code() == 401) "Incorrect phone number or password." else "KCHAT could not sign you in (HTTP ${failure.code()})."
                                    } catch (_: Exception) { error = "Could not sign in. Check your internet connection." }
                                    finally { loading = false }
                                } },
                                enabled = identifier.isNotBlank() && password.isNotBlank() && !loading,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Color.Black)
                            ) { Text(if (loading) "Connecting…" else "Sign in") }
                            Spacer(Modifier.height(10.dp))
                            Text("Use the same account as KCHAT on the website.", color = Color.Gray, fontSize = 13.sp)
                        }
                    } else if (selectedPeer != null || selectedGroup != null) {
                        Column(Modifier.fillMaxSize().padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                TextButton(onClick = { closeGroupSocket(); selectedPeer = null; selectedGroup = null; messages = emptyList(); error = "" }) { Text("‹ Back", color = Cyan) }
                                Text(selectedPeer ?: selectedGroup?.name.orEmpty(), color = Color.White, fontSize = 19.sp)
                                Spacer(Modifier.width(42.dp))
                            }
                            if (error.isNotBlank()) Text(error, color = Color(0xFFFF7180), fontSize = 13.sp)
                            LazyColumn(Modifier.weight(1f).fillMaxWidth(), reverseLayout = false, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(messages) { msg ->
                                    val mine = msg.username.equals(username, true)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                                        Column(Modifier.widthIn(max = 300.dp).background(if (mine) Color(0xFF073B48) else Panel, RoundedCornerShape(14.dp)).padding(12.dp)) {
                                            if (selectedGroup != null && !mine) Text(msg.username, color = Cyan, fontSize = 11.sp)
                                            Text(msg.text, color = Color.White)
                                            if (mine && msg.status.isNotBlank()) Text(msg.status, color = Color.LightGray, fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(value = draft, onValueChange = { draft = it }, placeholder = { Text("Message") }, modifier = Modifier.weight(1f), maxLines = 4)
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        val text = draft.trim()
                                        if (text.isNotEmpty()) {
                                            if (selectedPeer != null) {
                                                val peer = selectedPeer!!
                                                scope.launch {
                                                    try {
                                                        val sent = api.sendMessage(bearer, SendMessageRequest(peer, text))
                                                        if (sent.success && sent.message != null) messages = messages + sent.message
                                                        else error = sent.error ?: "Message not sent."
                                                    } catch (_: Exception) { error = "Message not sent. Check your connection." }
                                                }
                                            } else {
                                                groupSocket?.send(JSONObject().put("type", "chat").put("text", text).toString())
                                            }
                                            draft = ""
                                        }
                                    },
                                    enabled = draft.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Color.Black)
                                ) { Text("Send") }
                            }
                        }
                    } else {
                        Column(Modifier.fillMaxSize().padding(18.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("KCHAT", color = Cyan, fontSize = 32.sp)
                                    Text("Welcome, @$username", color = Color.LightGray, fontSize = 13.sp)
                                }
                                TextButton(onClick = { scope.launch {
                                    loading = true
                                    try { api.logout(bearer) } catch (_: Exception) { }
                                    closeGroupSocket(); personalSocket?.close(1000, "Logout"); personalSocket = null; store.clear(); token = null; contacts = emptyList(); groups = emptyList(); username = ""; loading = false
                                } }) { Text("Log out", color = Cyan) }
                            }
                            Spacer(Modifier.height(18.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                listOf("CHATS", "GROUPS").forEach { label ->
                                    FilterChip(selected = tab == label, onClick = { tab = label }, label = { Text(label) })
                                }
                                Spacer(Modifier.weight(1f))
                                TextButton(onClick = { scope.launch {
                                    try { contacts = api.contacts(bearer).contacts; groups = api.groups(bearer).groups }
                                    catch (_: Exception) { error = "Refresh failed." }
                                } }) { Text("Refresh", color = Cyan) }
                            }
                            if (error.isNotBlank()) Text(error, color = Color(0xFFFF7180), fontSize = 13.sp)
                            if (tab == "CHATS") {
                                Text("CONTACTS", color = Cyan, fontSize = 12.sp)
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(contacts) { contact ->
                                        Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(12.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(contact, color = Color.White, fontSize = 17.sp)
                                            TextButton(onClick = { openPrivate(contact) }) { Text("Message", color = Cyan) }
                                        }
                                    }
                                }
                                if (contacts.isEmpty()) Text("Your saved KCHAT contacts will appear here.", color = Color.Gray)
                            } else {
                                Text("GROUP CONVERSATIONS", color = Cyan, fontSize = 12.sp)
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(groups) { group ->
                                        Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(12.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column(Modifier.weight(1f)) {
                                                Text(group.name, color = Color.White, fontSize = 17.sp)
                                                Text("${group.member_count} members", color = Color.Gray, fontSize = 12.sp)
                                            }
                                            TextButton(onClick = { openGroup(group) }) { Text("Open", color = Cyan) }
                                        }
                                    }
                                }
                                if (groups.isEmpty()) Text("Your groups will appear here.", color = Color.Gray)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("Connected to the same KCHAT account and database as the website.", color = Color.Gray, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

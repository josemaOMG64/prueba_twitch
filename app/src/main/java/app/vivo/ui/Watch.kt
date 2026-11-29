package app.vivo.ui

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.vivo.data.Auth
import app.vivo.data.Chat
import app.vivo.data.ChatConnection
import app.vivo.data.ChatMessage

private const val MAX_MESSAGES = 200

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchScreen(login: String, onBack: () -> Unit) {
    val messages = remember(login) { mutableStateListOf<ChatMessage>() }
    var connected by remember(login) { mutableStateOf(false) }
    val conn = remember(login) { ChatConnection() }
    var draft by remember(login) { mutableStateOf("") }
    LaunchedEffect(login) {
        Chat.messages(login, conn).collect { e ->
            when (e) {
                is Chat.Event.Status -> connected = e.connected
                is Chat.Event.Message -> { messages.add(e.msg); if (messages.size > MAX_MESSAGES) messages.removeAt(0) }
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(login) }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Atrás") } })
        Player(login, Modifier.fillMaxWidth().aspectRatio(16 / 9f))
        Text(if (connected) "Chat en vivo" else "Chat desconectado", Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium)
        val list = rememberLazyListState()
        LaunchedEffect(messages.size) { if (messages.isNotEmpty()) list.scrollToItem(messages.lastIndex) }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), list, contentPadding = PaddingValues(horizontal = 12.dp)) {
            items(messages, key = { it.id }) { m ->
                val color = runCatching { Color(android.graphics.Color.parseColor(m.color ?: "#9AA0A6")) }.getOrDefault(Color.Gray)
                Text(buildAnnotatedString {
                    withStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold)) { append(m.user) }
                    append(": "); append(m.text)
                }, Modifier.padding(vertical = 2.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            OutlinedTextField(draft, { draft = it }, Modifier.weight(1f), singleLine = true, enabled = connected, placeholder = { Text("Escribe un mensaje") })
            IconButton(enabled = connected && draft.isNotBlank(), onClick = {
                val t = draft.trim()
                if (conn.send(login, t)) {
                    // Twitch no devuelve tus propios mensajes por IRC: los añadimos a mano.
                    messages.add(ChatMessage(-System.nanoTime(), Auth.login.orEmpty(), null, t)); draft = ""
                }
            }) { Icon(Icons.AutoMirrored.Filled.Send, "Enviar") }
        }
    }
}

/** Reproductor oficial embebido. El parámetro parent debe coincidir con el dominio base. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun Player(login: String, modifier: Modifier) {
    val safe = login.filter { it.isLetterOrDigit() || it == '_' }
    AndroidView(modifier = modifier, factory = { ctx ->
        WebView(ctx).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            settings.javaScriptEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            setBackgroundColor(android.graphics.Color.BLACK)
            val html = """<html><body style="margin:0;background:#000"><iframe src="https://player.twitch.tv/?channel=$safe&parent=localhost&autoplay=true" height="100%" width="100%" allowfullscreen style="border:0"></iframe></body></html>"""
            loadDataWithBaseURL("https://localhost", html, "text/html", "utf-8", null)
        }
    }, onRelease = { it.destroy() })
}

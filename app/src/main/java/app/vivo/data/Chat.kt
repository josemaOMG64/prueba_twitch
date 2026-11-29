package app.vivo.data

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

/** Conexión de chat compartida entre la lectura (Flow) y el envío. */
class ChatConnection {
    @Volatile var ws: WebSocket? = null
    fun send(channel: String, text: String): Boolean =
        ws?.send("PRIVMSG #${channel.lowercase()} :${text.replace('\n', ' ').take(500)}") ?: false
}

/** Chat IRC autenticado con el token del usuario (scopes chat:read y chat:edit). */
object Chat {
    sealed interface Event {
        data class Message(val msg: ChatMessage) : Event
        data class Status(val connected: Boolean) : Event
    }

    fun parse(line: String, id: Long): ChatMessage? {
        if (!line.contains(" PRIVMSG #")) return null
        var rest = line
        var tags = emptyMap<String, String>()
        if (rest.startsWith("@")) {
            val sp = rest.indexOf(' ')
            tags = rest.substring(1, sp).split(';').mapNotNull {
                val i = it.indexOf('='); if (i < 0) null else it.substring(0, i) to it.substring(i + 1)
            }.toMap()
            rest = rest.substring(sp + 1)
        }
        val text = rest.substringAfter(" PRIVMSG #").substringAfter(" :", "")
        val nick = rest.removePrefix(":").substringBefore('!')
        val name = tags["display-name"]?.takeIf { it.isNotBlank() } ?: nick
        return ChatMessage(id, name, tags["color"]?.takeIf { it.isNotBlank() }, text)
    }

    fun messages(channel: String, conn: ChatConnection): Flow<Event> = callbackFlow {
        var n = 0L
        val ws = Api.http.newWebSocket(
            Request.Builder().url("wss://irc-ws.chat.twitch.tv:443").build(),
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    conn.ws = webSocket
                    webSocket.send("CAP REQ :twitch.tv/tags")
                    webSocket.send("PASS oauth:${Auth.token}")
                    webSocket.send("NICK ${Auth.login}")
                    webSocket.send("JOIN #${channel.lowercase()}")
                    trySend(Event.Status(true))
                }
                override fun onMessage(webSocket: WebSocket, text: String) {
                    text.split("\r\n").filter { it.isNotBlank() }.forEach { line ->
                        when {
                            line.startsWith("PING") -> webSocket.send("PONG :tmi.twitch.tv")
                            line.contains("authentication failed") -> trySend(Event.Status(false))
                            else -> parse(line, n++)?.let { trySend(Event.Message(it)) }
                        }
                    }
                }
                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) { trySend(Event.Status(false)) }
                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) { trySend(Event.Status(false)) }
            },
        )
        awaitClose { conn.ws = null; ws.close(1000, null) }
    }
}

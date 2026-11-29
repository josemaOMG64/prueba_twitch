package app.vivo.data

import app.vivo.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.dnsoverhttps.DnsOverHttps
import java.net.InetAddress
import java.net.UnknownHostException

/** Cliente de la API oficial Helix usando el token del usuario. */
object Api {
    /** DNS del sistema y, si falla, DNS sobre HTTPS (Cloudflare) como respaldo. */
    private val bootstrap = OkHttpClient()
    private val doh = DnsOverHttps.Builder().client(bootstrap)
        .url("https://cloudflare-dns.com/dns-query".toHttpUrl())
        .bootstrapDnsHosts(InetAddress.getByName("1.1.1.1"), InetAddress.getByName("1.0.0.1"))
        .build()
    private val fallbackDns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> =
            try { Dns.SYSTEM.lookup(hostname) } catch (e: UnknownHostException) { doh.lookup(hostname) }
    }
    val http = OkHttpClient.Builder().dns(fallbackDns).build()
    val json = Json { ignoreUnknownKeys = true }

    val configured get() = BuildConfig.API_CLIENT_ID.isNotBlank()

    private suspend fun get(path: String, vararg q: Pair<String, String>, retry: Boolean = true): String {
        val url = "https://api.twitch.tv/helix/$path".toHttpUrl().newBuilder()
            .apply { q.forEach { addQueryParameter(it.first, it.second) } }.build()
        val req = Request.Builder().url(url)
            .header("Client-Id", BuildConfig.API_CLIENT_ID)
            .header("Authorization", "Bearer ${Auth.token}").build()
        val (code, text) = withContext(Dispatchers.IO) {
            http.newCall(req).execute().use { it.code to it.body!!.string() }
        }
        if (code == 401) {
            if (retry && Auth.refresh()) return get(path, *q, retry = false)
            error("Sesión caducada, inicia sesión de nuevo")
        }
        check(code in 200..299) { "HTTP $code" }
        return text
    }

    suspend fun topStreams(gameId: String? = null): List<Stream> {
        val q = buildList { add("first" to "30"); if (gameId != null) add("game_id" to gameId) }
        return json.decodeFromString<Page<Stream>>(get("streams", *q.toTypedArray())).data
    }

    suspend fun followed(): List<Stream> =
        json.decodeFromString<Page<Stream>>(get("streams/followed", "user_id" to Auth.userId.orEmpty(), "first" to "50")).data

    suspend fun topGames(): List<Game> =
        json.decodeFromString<Page<Game>>(get("games/top", "first" to "30")).data

    suspend fun search(query: String): List<Channel> =
        json.decodeFromString<Page<Channel>>(get("search/channels", "query" to query, "first" to "25")).data
}

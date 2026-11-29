package app.vivo.data

import android.content.Context
import android.content.SharedPreferences
import app.vivo.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.FormBody
import okhttp3.Request

@Serializable data class DeviceCode(
    @SerialName("device_code") val deviceCode: String,
    @SerialName("user_code") val userCode: String,
    @SerialName("verification_uri") val verificationUri: String,
    @SerialName("expires_in") val expiresIn: Int = 300,
    val interval: Int = 5,
)
@Serializable private data class TokenResp(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String? = null,
)
@Serializable private data class UserResp(val id: String, val login: String)

/** Login con "Device Code Grant Flow": cliente público, sin secreto ni redirect. */
object Auth {
    const val SCOPES = "user:read:follows chat:read chat:edit"
    private lateinit var prefs: SharedPreferences
    val signedIn = MutableStateFlow(false)

    fun init(ctx: Context) {
        prefs = ctx.getSharedPreferences("auth", Context.MODE_PRIVATE)
        signedIn.value = token != null && userId != null
    }

    val token get() = prefs.getString("token", null)
    val login get() = prefs.getString("login", null)
    val userId get() = prefs.getString("userId", null)

    private suspend fun post(url: String, form: FormBody): Pair<Int, String> = withContext(Dispatchers.IO) {
        Api.http.newCall(Request.Builder().url(url).post(form).build()).execute().use { it.code to it.body!!.string() }
    }

    suspend fun startDevice(): DeviceCode {
        val (code, body) = post("https://id.twitch.tv/oauth2/device",
            FormBody.Builder().add("client_id", BuildConfig.API_CLIENT_ID).add("scopes", SCOPES).build())
        check(code == 200) { "No se pudo iniciar el login (HTTP $code). ¿La app es de tipo Public?" }
        return Api.json.decodeFromString(body)
    }

    /** Espera a que el usuario autorice en el navegador. Lanza si caduca o se rechaza. */
    suspend fun awaitAuthorization(d: DeviceCode) {
        var wait = d.interval.coerceAtLeast(2) * 1000L
        val deadline = System.currentTimeMillis() + d.expiresIn * 1000L
        while (System.currentTimeMillis() < deadline) {
            delay(wait)
            val (code, body) = post("https://id.twitch.tv/oauth2/token", FormBody.Builder()
                .add("client_id", BuildConfig.API_CLIENT_ID).add("scopes", SCOPES)
                .add("device_code", d.deviceCode)
                .add("grant_type", "urn:ietf:params:oauth:grant-type:device_code").build())
            when {
                code == 200 -> { save(Api.json.decodeFromString(body)); loadUser(); signedIn.value = true; return }
                body.contains("authorization_pending") -> continue
                body.contains("slow_down") -> wait += 5000
                else -> error("Login rechazado o caducado")
            }
        }
        error("El código caducó, vuelve a intentarlo")
    }

    private fun save(t: TokenResp) {
        prefs.edit().putString("token", t.accessToken).apply { t.refreshToken?.let { putString("refresh", it) } }.apply()
    }

    private suspend fun loadUser() {
        val req = Request.Builder().url("https://api.twitch.tv/helix/users")
            .header("Client-Id", BuildConfig.API_CLIENT_ID).header("Authorization", "Bearer $token").build()
        val body = withContext(Dispatchers.IO) {
            Api.http.newCall(req).execute().use { check(it.isSuccessful) { "users HTTP ${it.code}" }; it.body!!.string() }
        }
        val u = Api.json.decodeFromString<Page<UserResp>>(body).data.first()
        prefs.edit().putString("userId", u.id).putString("login", u.login).apply()
    }

    /** Renueva el token. Devuelve false (y cierra sesión) si ya no es válido. */
    suspend fun refresh(): Boolean {
        val r = prefs.getString("refresh", null) ?: run { logout(); return false }
        val (code, body) = post("https://id.twitch.tv/oauth2/token", FormBody.Builder()
            .add("client_id", BuildConfig.API_CLIENT_ID).add("grant_type", "refresh_token").add("refresh_token", r).build())
        if (code != 200) { logout(); return false }
        save(Api.json.decodeFromString(body)); return true
    }

    fun logout() { prefs.edit().clear().apply(); signedIn.value = false }
}

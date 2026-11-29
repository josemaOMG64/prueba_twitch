package app.vivo.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.vivo.data.Api
import app.vivo.data.Auth
import app.vivo.data.DeviceCode
import kotlinx.coroutines.launch

@Composable
fun LoginScreen() {
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    var device by remember { mutableStateOf<DeviceCode?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Text("Vivo", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text("Inicia sesión con tu cuenta para ver directos, tu lista de seguidos y escribir en el chat.", textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        val d = device
        if (!Api.configured) Text("Falta twitch.clientId en local.properties", color = MaterialTheme.colorScheme.error)
        else if (d == null) Button(onClick = {
            error = null
            scope.launch {
                try {
                    val dc = Auth.startDevice(); device = dc
                    uri.openUri(dc.verificationUri)
                    Auth.awaitAuthorization(dc)
                } catch (e: Exception) { error = e.message; device = null }
            }
        }) { Text("Iniciar sesión") }
        else {
            Text("Autoriza la app en el navegador. Si te pide un código, es:", textAlign = TextAlign.Center)
            Text(d.userCode, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = { uri.openUri(d.verificationUri) }) { Text("Abrir de nuevo") }
        }
        error?.let { Spacer(Modifier.height(12.dp)); Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }
    }
}

package app.vivo.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.vivo.data.Api

sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ok<T>(val value: T) : Load<T>
    data class Fail(val msg: String) : Load<Nothing>
}

@Composable
fun <T> rememberLoad(key: Any?, block: suspend () -> T): Pair<Load<T>, () -> Unit> {
    var attempt by remember { mutableIntStateOf(0) }
    val state by produceState<Load<T>>(Load.Loading, key, attempt) {
        value = Load.Loading
        value = try {
            check(Api.configured) { "Faltan twitch.clientId y twitch.clientSecret en local.properties" }
            Load.Ok(block())
        } catch (e: Exception) { Load.Fail(e.message ?: "Error") }
    }
    return state to { attempt++ }
}

@Composable
fun <T> LoadView(state: Load<T>, retry: () -> Unit, content: @Composable (T) -> Unit) {
    when (state) {
        Load.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        is Load.Fail -> Column(Modifier.fillMaxSize().padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            Text(state.msg); Spacer(Modifier.height(12.dp)); Button(onClick = retry) { Text("Reintentar") }
        }
        is Load.Ok -> content(state.value)
    }
}

fun compact(n: Int) = when { n >= 1_000_000 -> "%.1fM".format(n / 1e6); n >= 1000 -> "%.1fK".format(n / 1e3); else -> "$n" }

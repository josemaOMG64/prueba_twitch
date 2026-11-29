package app.vivo.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.vivo.data.*
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreamsScreen(
    title: String, gameId: String?, onWatch: (String) -> Unit, onBack: (() -> Unit)? = null,
    followed: Boolean = false, actions: @Composable RowScope.() -> Unit = {},
) {
    val (state, retry) = rememberLoad(gameId to followed) { if (followed) Api.followed() else Api.topStreams(gameId) }
    Column {
        TopAppBar(title = { Text(title) }, navigationIcon = {
            if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Atrás") }
        }, actions = actions)
        LoadView(state, retry) { list ->
            if (list.isEmpty()) Box(Modifier.fillMaxSize(), Alignment.Center) { Text(if (followed) "Ninguno de tus canales seguidos está en directo" else "No hay directos ahora mismo") }
            else LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                items(list, key = { it.id }) { StreamCard(it) { onWatch(it.login) } }
            }
        }
    }
}

@Composable
fun StreamCard(s: Stream, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Box {
            AsyncImage(s.thumbnail.sized(640, 360), s.title, Modifier.fillMaxWidth().aspectRatio(16 / 9f).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
            Surface(Modifier.padding(8.dp), shape = RoundedCornerShape(4.dp), color = MaterialTheme.colorScheme.error) {
                Text("EN VIVO", Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall)
            }
            Surface(Modifier.align(Alignment.BottomStart).padding(8.dp), shape = RoundedCornerShape(4.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = .85f)) {
                Text("${compact(s.viewers)} espectadores", Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(s.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
        Text("${s.name} · ${s.game}", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun BrowseScreen(onGame: (Game) -> Unit) {
    val (state, retry) = rememberLoad(Unit) { Api.topGames() }
    LoadView(state, retry) { games ->
        LazyVerticalGrid(GridCells.Fixed(3), contentPadding = PaddingValues(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(games, key = { it.id }) { g ->
                Column(Modifier.clickable { onGame(g) }) {
                    AsyncImage(g.art.sized(285, 380), g.name, Modifier.fillMaxWidth().aspectRatio(3 / 4f).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                    Text(g.name, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

@Composable
fun SearchScreen(onWatch: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().padding(12.dp), singleLine = true, placeholder = { Text("Buscar canales") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { query = text.trim() }))
        if (query.isBlank()) Box(Modifier.fillMaxSize(), Alignment.Center) { Text("Escribe un nombre de canal") }
        else {
            val (state, retry) = rememberLoad(query) { Api.search(query) }
            LoadView(state, retry) { list ->
                if (list.isEmpty()) Box(Modifier.fillMaxSize(), Alignment.Center) { Text("Sin resultados") }
                else LazyColumn {
                    items(list, key = { it.login }) { c ->
                        ListItem(
                            headlineContent = { Text(c.name) },
                            supportingContent = { Text(if (c.live) "En vivo · ${c.game}" else "Desconectado") },
                            leadingContent = { AsyncImage(c.avatar, c.name, Modifier.size(48.dp).clip(RoundedCornerShape(50)), contentScale = ContentScale.Crop) },
                            modifier = Modifier.clickable { onWatch(c.login) },
                        )
                    }
                }
            }
        }
    }
}

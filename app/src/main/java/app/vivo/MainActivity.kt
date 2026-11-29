package app.vivo

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import app.vivo.data.Auth
import app.vivo.ui.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Auth.init(this)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF2EE6A6), background = Color(0xFF0E0F13), surface = Color(0xFF17181D))) {
                Surface {
                    val signedIn by Auth.signedIn.collectAsState()
                    if (signedIn) VivoApp() else LoginScreen()
                }
            }
        }
    }
}

@Composable
fun VivoApp() {
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    val tabs = listOf(
        Triple("home", "Inicio", Icons.Filled.Home), Triple("following", "Siguiendo", Icons.Filled.Favorite),
        Triple("browse", "Explorar", Icons.Filled.Explore), Triple("search", "Buscar", Icons.Filled.Search),
    )
    Scaffold(bottomBar = {
        if (route in tabs.map { it.first }) NavigationBar {
            tabs.forEach { (r, label, icon) ->
                NavigationBarItem(selected = route == r, label = { Text(label) }, icon = { Icon(icon, label) },
                    onClick = { nav.navigate(r) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } })
            }
        }
    }) { pad ->
        val watch = { login: String -> nav.navigate("watch/$login") }
        NavHost(nav, "home", Modifier.padding(pad)) {
            composable("home") { StreamsScreen("Directos en vivo", null, watch) }
            composable("following") {
                StreamsScreen("Siguiendo (@${Auth.login})", null, watch, followed = true, actions = {
                    IconButton(onClick = { Auth.logout() }) { Icon(Icons.AutoMirrored.Filled.Logout, "Cerrar sesión") }
                })
            }
            composable("browse") { BrowseScreen { g -> nav.navigate("category/${g.id}/${Uri.encode(g.name)}") } }
            composable("category/{id}/{name}") { e ->
                StreamsScreen(e.arguments?.getString("name").orEmpty(), e.arguments?.getString("id"), watch, onBack = { nav.popBackStack() })
            }
            composable("search") { SearchScreen(watch) }
            composable("watch/{login}") { e -> WatchScreen(e.arguments?.getString("login").orEmpty()) { nav.popBackStack() } }
        }
    }
}

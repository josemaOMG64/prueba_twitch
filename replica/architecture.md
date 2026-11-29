# Arquitectura: Vivo (Android)
- Kotlin + Jetpack Compose + Navigation Compose, minSdk 26.
- Red: OkHttp + kotlinx.serialization. Imágenes: Coil.
- Datos: API oficial Helix (Client-ID + app token por client credentials).
- Vídeo: reproductor embebido oficial (player.twitch.tv) en WebView. No se extrae HLS ni se usa la API privada.
- Chat: IRC anónimo por WebSocket (wss://irc-ws.chat.twitch.tv), solo lectura.
- Marca: "Vivo", sin logos, colores ni textos del original.

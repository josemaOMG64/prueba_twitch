# Recon: Twitch (Android) — slice: descubrir, ver directo, chat

Fuentes públicas: dev.twitch.tv/docs (API Helix, Embed, Chat/IRC), ficha de Google Play, centro de ayuda. Sin código ni red privada del original.

## Pantallas
| ID | Pantalla | Propósito | Componentes | Estados |
|----|----------|-----------|-------------|---------|
| S01 | Inicio | Directos más vistos | tarjeta de directo (miniatura, viewers, título, canal, categoría) | cargando, lista, error, vacío |
| S02 | Explorar | Categorías populares | rejilla de carátulas con nombre | cargando, lista, error |
| S03 | Categoría | Directos de una categoría | tarjeta de directo | cargando, lista, vacío, error |
| S04 | Buscar | Buscar canales | campo de búsqueda, fila de canal (en vivo/offline) | inicial, cargando, resultados, sin resultados, error |
| S05 | Directo | Ver stream + chat | reproductor, cabecera de canal, lista de chat | conectando, en directo, canal offline, chat desconectado |

## Flujos
- F01 Ver un directo: S01 -> S05
- F02 Descubrir por categoría: S02 -> S03 -> S05
- F03 Buscar un canal: S04 -> S05

## Modelo de datos (API Helix)
Stream(id, user_login, user_name, game_name, title, viewer_count, thumbnail_url) · Game(id, name, box_art_url) · Channel(login, display_name, is_live, game_name, title) · ChatMessage(user, color, text)

## Fuera de alcance (ahora)
Login/Seguir, suscripciones y bits, clips, VODs, modo creador, whispers, emotes de terceros, PiP/pantalla completa nativa.
## No clonable
La red de streamers y espectadores, el catálogo de contenido, la infraestructura de vídeo: se consumen vía API/embed oficiales.

## Tamaño: M (núcleo). Lo difícil: reproducción (se usa el embed oficial), chat en tiempo real, auth de API.

package app.vivo.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable data class Page<T>(val data: List<T> = emptyList())

@Serializable data class Stream(
    val id: String,
    @SerialName("user_login") val login: String,
    @SerialName("user_name") val name: String,
    @SerialName("game_name") val game: String = "",
    val title: String = "",
    @SerialName("viewer_count") val viewers: Int = 0,
    @SerialName("thumbnail_url") val thumbnail: String = "",
)

@Serializable data class Game(
    val id: String,
    val name: String,
    @SerialName("box_art_url") val art: String = "",
)

@Serializable data class Channel(
    @SerialName("broadcaster_login") val login: String,
    @SerialName("display_name") val name: String,
    @SerialName("is_live") val live: Boolean = false,
    @SerialName("game_name") val game: String = "",
    val title: String = "",
    @SerialName("thumbnail_url") val avatar: String = "",
)

data class ChatMessage(val id: Long, val user: String, val color: String?, val text: String)

fun String.sized(w: Int, h: Int) = replace("{width}", "$w").replace("{height}", "$h")

package app.anpda.ui

import androidx.compose.runtime.compositionLocalOf

/** Lets post text route links to 4pda.to pages inside the app instead of an external browser. */
val LocalLinkHandler = compositionLocalOf<(String) -> Unit> { {} }

sealed interface LinkTarget {
    data class Topic(val id: Int, val st: Int?, val postId: Long?, val view: String?) : LinkTarget
    data class Forum(val id: Int) : LinkTarget
    data class Article(val url: String) : LinkTarget
    data class DevDb(val url: String) : LinkTarget
    data class User(val id: Long) : LinkTarget
    data class PostSearch(val url: String) : LinkTarget
    data class Web(val url: String) : LinkTarget
    data class External(val url: String) : LinkTarget
}

object LinkRouter {
    private fun param(url: String, name: String): String? =
        Regex("[?&;]" + Regex.escape(name) + "=([^&#]*)").find(url)?.groupValues?.get(1)

    fun route(url: String): LinkTarget {
        val u = url.trim()
        val host = Regex("^https?://([^/?#:]+)", RegexOption.IGNORE_CASE).find(u)?.groupValues?.get(1)?.lowercase()
        if (host == null || !(host == "4pda.to" || host.endsWith(".4pda.to"))) return LinkTarget.External(u)
        if (!u.startsWith("https://")) return LinkTarget.Web(u.replaceFirst("http://", "https://"))
        if (Regex("^https://[^/]*4pda\\.to/\\d{4}/\\d{2}/\\d{2}/\\d+/").containsMatchIn(u)) return LinkTarget.Article(u.substringBefore('#').substringBefore('?'))
        if (Regex("^https://[^/]*4pda\\.to/devdb(/|$)").containsMatchIn(u)) return LinkTarget.DevDb(u.substringBefore('#'))
        if (param(u, "act") == "search" && param(u, "source") == "pst" && (param(u, "username") != null || param(u, "username-id") != null)) return LinkTarget.PostSearch(u)
        val topic = param(u, "showtopic")?.toIntOrNull()
        if (topic != null) {
            val st = param(u, "st")?.toIntOrNull()
            val p = (param(u, "p") ?: param(u, "pid"))?.toLongOrNull()
            val view = param(u, "view")
            return when {
                p != null -> LinkTarget.Topic(topic, null, p, null)
                view == "getnewpost" || view == "getlastpost" -> LinkTarget.Topic(topic, null, null, view)
                else -> LinkTarget.Topic(topic, st ?: 0, null, null)
            }
        }
        if (param(u, "act") == "findpost") {
            param(u, "pid")?.toLongOrNull()?.let { return LinkTarget.Topic(0, null, it, null) }
        }
        param(u, "showforum")?.toIntOrNull()?.let { return LinkTarget.Forum(it) }
        if (param(u, "act") == null && param(u, "action") == null) param(u, "showuser")?.toLongOrNull()?.let { return LinkTarget.User(it) }
        return LinkTarget.Web(u)
    }
}

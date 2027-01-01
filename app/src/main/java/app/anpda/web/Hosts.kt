package app.anpda.web

import android.net.Uri

/** Which hosts the in-app page may talk to. Everything else is blocked unless the user relaxes it. */
object Hosts {
    const val HOME = "https://4pda.to/forum/"
    const val LOGIN = "https://4pda.to/forum/index.php?act=auth"
    const val QMS = "https://4pda.to/forum/index.php?act=qms"
    const val COOKIE_URL = "https://4pda.to"

    fun isAllowed(host: String?): Boolean {
        val h = host?.lowercase() ?: return false
        return h == "4pda.to" || h.endsWith(".4pda.to")
    }

    /** File downloads may also be served from 4PDA's own file servers (*.4pda.ws). Only the download client uses this. */
    fun isDownloadHost(host: String?): Boolean {
        val h = host?.lowercase() ?: return false
        return isAllowed(h) || h == "4pda.ws" || h.endsWith(".4pda.ws")
    }

    fun isAllowed(uri: Uri): Boolean = uri.scheme == "https" && isAllowed(uri.host)
}

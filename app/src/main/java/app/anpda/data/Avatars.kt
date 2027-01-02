package app.anpda.data

import app.anpda.AnPdaApp
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * Forum posts only carry an avatar file fragment, but every profile page has the real picture address, so it is looked up
 * once per user (a request to 4pda.to like any other) and remembered in the app's private storage.
 */
object Avatars {
    private val prefs by lazy { AnPdaApp.instance.getSharedPreferences("anpda-avatars", 0) }
    private val gate = Semaphore(3)
    private val misses = HashSet<Long>()

    suspend fun url(id: Long): String? {
        prefs.getString(id.toString(), null)?.let { return it }
        if (synchronized(misses) { id in misses }) return null
        return gate.withPermit {
            prefs.getString(id.toString(), null) ?: runCatching {
                Parsers.userProfile(Http.document("https://4pda.to/forum/index.php?showuser=$id", track = false))?.avatar
            }.getOrNull().also { u ->
                if (u != null) prefs.edit().putString(id.toString(), u).apply() else synchronized(misses) { misses += id }
            }
        }
    }

    fun clear() { prefs.edit().clear().apply() }
}

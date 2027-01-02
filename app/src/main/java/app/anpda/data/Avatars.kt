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

    fun remember(id: Long, url: String?) {
        if (url != null) prefs.edit().putString(id.toString(), url).apply()
    }

    /** Only "the profile really has no photo" is remembered as a miss; network errors are retried (also later). */
    suspend fun url(id: Long): String? {
        prefs.getString(id.toString(), null)?.let { return it }
        if (synchronized(misses) { id in misses }) return null
        return gate.withPermit {
            prefs.getString(id.toString(), null)?.let { return@withPermit it }
            repeat(3) { attempt ->
                val r = runCatching { Parsers.userProfile(Http.document("https://4pda.to/forum/index.php?showuser=$id", track = false)) }
                val profile = r.getOrNull()
                if (profile != null) {
                    remember(id, profile.avatar)
                    if (profile.avatar == null) synchronized(misses) { misses += id }
                    return@withPermit profile.avatar
                }
                kotlinx.coroutines.delay(800L * (attempt + 1))
            }
            null
        }
    }

    fun clear() { prefs.edit().clear().apply() }
}

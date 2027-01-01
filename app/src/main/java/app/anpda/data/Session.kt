package app.anpda.data

import app.anpda.AnPdaApp

/**
 * The app's own cookie jar for 4pda.to (no WebView involved). Stored in the app's private preferences,
 * excluded from backups, wiped on sign-out.
 */
object Session {
    private val prefs by lazy { AnPdaApp.instance.getSharedPreferences("anpda-session", 0) }
    private val jar: MutableMap<String, String> by lazy {
        LinkedHashMap<String, String>().apply { prefs.all.forEach { (k, v) -> if (v is String) put(k, v) } }
    }

    @Synchronized fun header(): String? = jar.entries.joinToString("; ") { "${it.key}=${it.value}" }.ifEmpty { null }

    @Synchronized fun store(setCookies: List<String>) {
        if (setCookies.isEmpty()) return
        for (h in setCookies) {
            val first = h.substringBefore(';')
            val name = first.substringBefore('=').trim()
            if (name.isEmpty()) continue
            val value = first.substringAfter('=', "").trim()
            val maxAge = Regex("max-age=(-?\\d+)", RegexOption.IGNORE_CASE).find(h)?.groupValues?.get(1)?.toLongOrNull()
            if (value.isEmpty() || value == "deleted" || (maxAge != null && maxAge <= 0)) jar.remove(name) else jar[name] = value
        }
        save()
    }

    /** The numeric member id from the sign-in cookie; the session secret itself is never read. */
    @Synchronized fun memberId(): Long? = jar["member_id"]?.toLongOrNull()?.takeIf { it > 0 }

    @Synchronized fun clear() { jar.clear(); save() }

    private fun save() { prefs.edit().clear().apply { jar.forEach { (k, v) -> putString(k, v) } }.apply() }
}

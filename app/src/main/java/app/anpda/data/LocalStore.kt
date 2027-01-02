package app.anpda.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Bookmarks and reading history, kept only on this device (plain app-private preferences). */
class LocalStore(ctx: Context) {
    private val prefs = ctx.applicationContext.getSharedPreferences("anpda-data", Context.MODE_PRIVATE)

    private fun read(key: String): List<BookmarkEntry> = runCatching {
        val arr = JSONArray(prefs.getString(key, "[]"))
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            BookmarkEntry(o.getString("t"), o.getString("u"), o.optLong("ts"))
        }
    }.getOrDefault(emptyList())

    private fun write(key: String, list: List<BookmarkEntry>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("t", it.title).put("u", it.url).put("ts", it.time)) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    fun bookmarks(): List<BookmarkEntry> = read("bookmarks")
    fun isBookmarked(url: String) = bookmarks().any { it.url == url }

    /** Returns true if the url is bookmarked afterwards. */
    fun toggleBookmark(title: String, url: String): Boolean {
        val cur = bookmarks()
        return if (cur.any { it.url == url }) {
            write("bookmarks", cur.filterNot { it.url == url }); false
        } else {
            write("bookmarks", listOf(BookmarkEntry(title, url, System.currentTimeMillis())) + cur); true
        }
    }

    fun removeBookmark(url: String) = write("bookmarks", bookmarks().filterNot { it.url == url })

    fun history(): List<BookmarkEntry> = read("history")
    fun addHistory(title: String, url: String) {
        write("history", (listOf(BookmarkEntry(title, url, System.currentTimeMillis())) + history().filterNot { it.url == url }).take(200))
    }
    fun clearHistory() = write("history", emptyList())

    // appearance
    var themeMode: String
        get() = prefs.getString("theme_mode", "system") ?: "system"
        set(v) = prefs.edit().putString("theme_mode", v).apply()
    var amoled: Boolean
        get() = prefs.getBoolean("amoled", true)
        set(v) = prefs.edit().putBoolean("amoled", v).apply()
    var dynamicColor: Boolean
        get() = prefs.getBoolean("dynamic", true)
        set(v) = prefs.edit().putBoolean("dynamic", v).apply()

    var style: String
        get() = prefs.getString("style", "material") ?: "material"
        set(v) = prefs.edit().putString("style", v).apply()

    var saveOffline: Boolean
        get() = prefs.getBoolean("save_offline", true)
        set(v) = prefs.edit().putBoolean("save_offline", v).apply()
    var offlineMode: Boolean
        get() = prefs.getBoolean("offline_mode", false)
        set(v) = prefs.edit().putBoolean("offline_mode", v).apply()
}

package app.anpda.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.anpda.AnPdaApp
import org.json.JSONArray

/** Which news articles were opened, kept only on this device (newest last, capped). */
object ReadNews {
    private val prefs by lazy { AnPdaApp.instance.getSharedPreferences("anpda-read", 0) }
    private const val KEY = "urls"
    private const val CAP = 3000

    var urls by mutableStateOf<Set<String>>(runCatching {
        val a = JSONArray(AnPdaApp.instance.getSharedPreferences("anpda-read", 0).getString(KEY, "[]"))
        LinkedHashSet<String>().apply { for (i in 0 until a.length()) add(a.getString(i)) }
    }.getOrDefault(emptySet()))
        private set

    fun isRead(url: String) = url in urls

    fun mark(url: String) {
        if (url in urls) return
        val next = LinkedHashSet(urls).apply { add(url) }
        while (next.size > CAP) next.remove(next.first())
        urls = next
        prefs.edit().putString(KEY, JSONArray(next.toList()).toString()).apply()
    }

    fun clear() { urls = emptySet(); prefs.edit().remove(KEY).apply() }
}

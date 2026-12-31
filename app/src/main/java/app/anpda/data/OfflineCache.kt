package app.anpda.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * Pages you open are kept in the app's private storage (files/offline) so they can be read without a network.
 * Nothing leaves the device. The oldest pages are dropped once the cache passes its size limit.
 */
class OfflineCache(ctx: Context) {
    private val dir = File(ctx.applicationContext.filesDir, "offline").apply { mkdirs() }
    private val index = File(dir, "index.json")
    private val lock = Any()

    private fun key(url: String) = MessageDigest.getInstance("SHA-1").digest(url.toByteArray()).joinToString("") { "%02x".format(it) }
    private fun file(url: String) = File(dir, key(url) + ".html")

    private fun readIndex(): MutableList<OfflineEntry> = runCatching {
        val arr = JSONArray(index.readText())
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            OfflineEntry(o.getString("u"), o.getString("t"), o.getLong("ts"), o.getLong("s"), o.optString("c", "windows-1251"))
        }.toMutableList()
    }.getOrDefault(mutableListOf())

    private fun writeIndex(list: List<OfflineEntry>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("u", it.url).put("t", it.title).put("ts", it.time).put("s", it.size).put("c", it.charset)) }
        index.writeText(arr.toString())
    }

    fun put(url: String, title: String, bytes: ByteArray, charset: String) = synchronized(lock) {
        runCatching {
            file(url).writeBytes(bytes)
            val list = readIndex().filterNot { it.url == url }.toMutableList()
            list.add(0, OfflineEntry(url, title.ifBlank { url }, System.currentTimeMillis(), bytes.size.toLong(), charset))
            var total = list.sumOf { it.size }
            while (total > MAX_BYTES && list.size > 1) {
                val old = list.removeAt(list.lastIndex)
                file(old.url).delete(); total -= old.size
            }
            writeIndex(list)
        }
        Unit
    }

    fun get(url: String): Pair<ByteArray, String>? = synchronized(lock) {
        val e = readIndex().firstOrNull { it.url == url } ?: return null
        val f = file(url)
        if (!f.exists()) return null
        f.readBytes() to e.charset
    }

    fun list(): List<OfflineEntry> = synchronized(lock) { readIndex() }
    fun totalBytes(): Long = list().sumOf { it.size }

    fun remove(url: String) = synchronized(lock) {
        file(url).delete()
        writeIndex(readIndex().filterNot { it.url == url })
    }

    fun clear() = synchronized(lock) {
        dir.listFiles()?.forEach { it.delete() }
    }

    companion object {
        const val MAX_BYTES = 150L * 1024 * 1024
    }
}

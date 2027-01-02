package app.anpda.data

import android.content.Context
import app.anpda.AnPdaApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException

enum class DlState { Running, Done, Failed, Cancelled }

data class DownloadItem(val id: Long, val url: String, val name: String, val state: DlState, val bytes: Long, val total: Long, val error: String? = null)

/**
 * Built-in download manager. Files go to the app's own folder (no storage permission), through the same
 * 4pda.to-only client as everything else. Downloads run while the app process is alive.
 */
object Downloads {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = HashMap<Long, Job>()
    private val ctx: Context get() = AnPdaApp.instance
    val dir: File by lazy { File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "downloads").apply { mkdirs() } }
    private val index by lazy { File(ctx.filesDir, "downloads.json") }

    private val _items = MutableStateFlow(load())
    val items: StateFlow<List<DownloadItem>> = _items

    private fun load(): List<DownloadItem> = runCatching {
        val a = JSONArray(index.readText())
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            val st = DlState.valueOf(o.getString("state")).let { if (it == DlState.Running) DlState.Failed else it }
            DownloadItem(o.getLong("id"), o.getString("url"), o.getString("name"), st, o.getLong("bytes"), o.getLong("total"), if (st == DlState.Failed) "Interrupted" else null)
        }
    }.getOrDefault(emptyList())

    private fun save() {
        val a = JSONArray()
        _items.value.forEach { a.put(JSONObject().put("id", it.id).put("url", it.url).put("name", it.name).put("state", it.state.name).put("bytes", it.bytes).put("total", it.total)) }
        runCatching { index.writeText(a.toString()) }
    }

    private fun update(id: Long, f: (DownloadItem) -> DownloadItem) {
        _items.value = _items.value.map { if (it.id == id) f(it) else it }
    }

    /** Own client: no shared cookie interceptor, redirects followed by hand so the session cookie only goes to 4pda.to. */
    private val dlClient by lazy {
        okhttp3.OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
            .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS).readTimeout(30, java.util.concurrent.TimeUnit.SECONDS).build()
    }

    private fun open(start: String): okhttp3.Response {
        var url = start
        repeat(6) {
            val u = url.toHttpUrl()
            if (u.scheme != "https" || !app.anpda.web.Hosts.isDownloadHost(u.host)) throw IOException("Blocked host: ${u.host}")
            val b = Request.Builder().url(u).header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AnPDA")
            if (app.anpda.web.Hosts.isAllowed(u.host)) {
                Session.header()?.let { b.header("Cookie", it) }
            }
            val resp = dlClient.newCall(b.build()).execute()
            if (resp.isRedirect) {
                val loc = resp.header("Location") ?: throw IOException("Bad redirect")
                resp.close()
                url = u.resolve(loc)?.toString() ?: throw IOException("Bad redirect")
            } else return resp
        }
        throw IOException("Too many redirects")
    }

    fun file(item: DownloadItem) = File(dir, "${item.id}-${safe(item.name)}")
    private fun safe(n: String) = n.replace(Regex("[^\\p{L}\\p{N} ._-]"), "_").take(120).ifEmpty { "file" }

    /** One event per new download (file name), so the UI can tell the user it began and link to the list. */
    val started = MutableSharedFlow<String>(extraBufferCapacity = 4, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    fun enqueue(url: String, name: String) {
        val id = System.currentTimeMillis()
        _items.value = listOf(DownloadItem(id, url, name.ifBlank { url.substringAfterLast('/').substringBefore('?') }, DlState.Running, 0, -1)) + _items.value
        started.tryEmit(_items.value.first { it.id == id }.name)
        start(id)
    }

    fun retry(id: Long) { update(id) { it.copy(state = DlState.Running, bytes = 0, total = -1, error = null) }; start(id) }

    private fun start(id: Long) {
        val item = _items.value.first { it.id == id }
        jobs[id] = scope.launch {
            try {
                open(item.url).use { resp ->
                    if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                    val body = resp.body ?: throw IOException("Empty body")
                    update(id) { it.copy(total = body.contentLength()) }
                    val out = file(item)
                    var done = 0L
                    var last = 0L
                    body.byteStream().use { input ->
                        out.outputStream().use { o ->
                            val buf = ByteArray(32 * 1024)
                            while (isActive) {
                                val n = input.read(buf)
                                if (n < 0) break
                                o.write(buf, 0, n); done += n
                                if (done - last > 128 * 1024) { last = done; update(id) { it.copy(bytes = done) } }
                            }
                        }
                    }
                    if (!isActive) { out.delete(); return@use }
                    update(id) { it.copy(state = DlState.Done, bytes = done, total = done) }
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) update(id) { it.copy(state = DlState.Cancelled) }
                else update(id) { it.copy(state = DlState.Failed, error = e.message ?: "Error") }
            } finally { save() }
        }
    }

    fun cancel(id: Long) { jobs[id]?.cancel(); update(id) { it.copy(state = DlState.Cancelled) }; save() }

    fun remove(id: Long) {
        jobs[id]?.cancel()
        _items.value.firstOrNull { it.id == id }?.let { file(it).delete() }
        _items.value = _items.value.filterNot { it.id == id }
        save()
    }

    fun clearFinished() {
        _items.value.filter { it.state != DlState.Running }.forEach { remove(it.id) }
    }
}

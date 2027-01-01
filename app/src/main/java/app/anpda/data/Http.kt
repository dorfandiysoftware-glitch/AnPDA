package app.anpda.data

import android.webkit.CookieManager
import app.anpda.web.Hosts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.io.IOException
import java.nio.charset.Charset
import java.util.concurrent.TimeUnit

/**
 * The only network client in the app. It refuses any host except 4pda.to (on every redirect hop), shares the
 * session cookie with the sign-in WebView, and sends nothing but the request itself.
 */
object Http {
    private val hostGuard = Interceptor { chain ->
        val u = chain.request().url
        if (u.scheme != "https" || !Hosts.isAllowed(u.host)) throw IOException("Blocked host: ${u.host}")
        chain.proceed(chain.request())
    }

    private val cookies = Interceptor { chain ->
        val cm = CookieManager.getInstance()
        val req = chain.request()
        val cookie = cm.getCookie(Hosts.COOKIE_URL)
        val withCookie = if (cookie.isNullOrEmpty()) req else req.newBuilder().header("Cookie", cookie).build()
        val resp = chain.proceed(withCookie)
        resp.headers("Set-Cookie").forEach { cm.setCookie(Hosts.COOKIE_URL, it) }
        resp
    }

    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(cookies)
            .addNetworkInterceptor(hostGuard)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private const val UA = "Mozilla/5.0 (Linux; Android 14) AnPDA/0.2"

    private val settings by lazy { LocalStore(app.anpda.AnPdaApp.instance) }
    val cache by lazy { OfflineCache(app.anpda.AnPdaApp.instance) }

    /** Only public reading pages are stored; messages, account and sign-in pages never are. */
    private fun cacheable(url: String): Boolean =
        "showtopic=" in url || "showforum=" in url || "act=idx" in url || "4pda.to/devdb" in url || url == "https://4pda.to/" ||
            Regex("^https://4pda\\.to/(page/\\d+/|\\d{4}/\\d{2}/\\d{2}/\\d+/)").containsMatchIn(url)

    /** The page most recently received, kept only in memory so a failed screen can offer a sanitized sample. */
    @Volatile var lastDoc: Document? = null

    private fun parse(bytes: ByteArray, charset: String, url: String): Document = Jsoup.parse(bytes.inputStream(), charset, url).also { lastDoc = it }

    /** Fetches a page. Offline mode reads only saved copies; otherwise a failed request falls back to a saved copy. */
    suspend fun document(url: String): Document = withContext(Dispatchers.IO) {
        if (settings.offlineMode) {
            val hit = cache.get(url) ?: throw IOException("Offline mode: this page is not saved")
            return@withContext parse(hit.first, hit.second, url)
        }
        try {
            val req = Request.Builder().url(url).header("User-Agent", UA).build()
            client.newCall(req).execute().use { resp: Response ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                val bytes = resp.body?.bytes() ?: throw IOException("Empty body")
                val cs = resp.body?.contentType()?.charset() ?: Charset.forName("windows-1251")
                val doc = parse(bytes, cs.name(), resp.request.url.toString())
                if (settings.saveOffline && cacheable(url)) cache.put(url, doc.title(), bytes, cs.name())
                doc
            }
        } catch (e: IOException) {
            val hit = cache.get(url) ?: throw e
            parse(hit.first, hit.second, url)
        }
    }

    /** Submits a form the way the site's own pages do (windows-1251 body). Returns after the server answered. */
    suspend fun post(url: String, fields: Map<String, String>): Unit = withContext(Dispatchers.IO) {
        val body = FormBody.Builder(Charset.forName("windows-1251")).apply { fields.forEach { (k, v) -> add(k, v) } }.build()
        val req = Request.Builder().url(url).header("User-Agent", UA).header("Referer", url).post(body).build()
        client.newCall(req).execute().use { if (!it.isSuccessful) throw IOException("HTTP ${it.code}") }
    }

    /** Raw bytes of an image on 4pda.to (captcha, avatars) using the shared session. */
    suspend fun bytes(url: String): ByteArray = withContext(Dispatchers.IO) {
        val req = Request.Builder().url(url).header("User-Agent", UA).build()
        client.newCall(req).execute().use { if (!it.isSuccessful) throw IOException("HTTP ${it.code}"); it.body!!.bytes() }
    }

    /**
     * Submits the sign-in form. Redirects are not followed so the cookie set by the answer itself is stored;
     * success means the session now carries a non-zero member id. The password is sent once and never kept.
     */
    suspend fun login(fields: Map<String, String>): Boolean = withContext(Dispatchers.IO) {
        val url = "https://4pda.to/forum/index.php?act=auth"
        val body = FormBody.Builder(Charset.forName("windows-1251")).apply { fields.forEach { (k, v) -> add(k, v) } }.build()
        val req = Request.Builder().url(url).header("User-Agent", UA).header("Referer", url).post(body).build()
        client.newBuilder().followRedirects(false).build().newCall(req).execute().close()
        CookieManager.getInstance().flush()
        signedInMemberId() != null
    }

    fun signedInMemberId(): Long? =
        CookieManager.getInstance().getCookie(Hosts.COOKIE_URL)
            ?.split(';')?.map { it.trim() }?.firstOrNull { it.startsWith("member_id=") }
            ?.substringAfter('=')?.toLongOrNull()?.takeIf { it > 0 }
}

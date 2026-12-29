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

    suspend fun document(url: String): Document = withContext(Dispatchers.IO) {
        val req = Request.Builder().url(url).header("User-Agent", UA).build()
        client.newCall(req).execute().use { resp: Response ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            val bytes = resp.body?.bytes() ?: throw IOException("Empty body")
            val cs = resp.body?.contentType()?.charset() ?: Charset.forName("windows-1251")
            Jsoup.parse(bytes.inputStream(), cs.name(), resp.request.url.toString())
        }
    }

    /** Submits a form the way the site's own pages do (windows-1251 body). Returns after the server answered. */
    suspend fun post(url: String, fields: Map<String, String>): Unit = withContext(Dispatchers.IO) {
        val body = FormBody.Builder(Charset.forName("windows-1251")).apply { fields.forEach { (k, v) -> add(k, v) } }.build()
        val req = Request.Builder().url(url).header("User-Agent", UA).header("Referer", url).post(body).build()
        client.newCall(req).execute().use { if (!it.isSuccessful) throw IOException("HTTP ${it.code}") }
    }
}

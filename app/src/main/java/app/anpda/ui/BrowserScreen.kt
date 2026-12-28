package app.anpda.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import app.anpda.R
import app.anpda.web.Export
import app.anpda.web.Hosts
import org.json.JSONTokener
import java.io.ByteArrayInputStream

private const val PREFS = "anpda"
private const val KEY_EXTERNAL = "allow_external"

/**
 * Stage 0: the real 4pda.to site in a locked-down WebView. The user signs in on the site's own page, so the
 * password never passes through our code. Requests to any other host are blocked unless the user allows them
 * (a captcha might need it). A "page sample" button lets the user send us pages to write native parsers against.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(startUrl: String = Hosts.HOME, onClose: (() -> Unit)? = null) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var allowExternal by remember { mutableStateOf(prefs.getBoolean(KEY_EXTERNAL, false)) }
    var progress by remember { mutableIntStateOf(100) }
    var signedIn by remember { mutableStateOf(isSignedIn()) }
    var menu by remember { mutableStateOf(false) }
    var web by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = web?.canGoBack() == true || onClose != null) { if (web?.canGoBack() == true) web?.goBack() else onClose?.invoke() }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(if (signedIn) R.string.signed_in else R.string.signed_out)) },
            actions = {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, null) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.menu_forum)) }, onClick = { menu = false; web?.loadUrl(Hosts.HOME) })
                    DropdownMenuItem(text = { Text(stringResource(R.string.menu_login)) }, onClick = { menu = false; web?.loadUrl(Hosts.LOGIN) })
                    DropdownMenuItem(text = { Text(stringResource(R.string.menu_qms)) }, onClick = { menu = false; web?.loadUrl(Hosts.QMS) })
                    DropdownMenuItem(text = { Text(stringResource(R.string.menu_reload)) }, onClick = { menu = false; web?.reload() })
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_save)) },
                        onClick = {
                            menu = false
                            val w = web ?: return@DropdownMenuItem
                            Toast.makeText(ctx, ctx.getString(R.string.sample_hint), Toast.LENGTH_LONG).show()
                            w.evaluateJavascript("document.documentElement.outerHTML") { raw ->
                                val html = runCatching { JSONTokener(raw).nextValue() as? String }.getOrNull()
                                if (html.isNullOrEmpty()) {
                                    Toast.makeText(ctx, ctx.getString(R.string.save_failed), Toast.LENGTH_SHORT).show()
                                } else {
                                    Export.share(ctx, w.url, html, ctx.getString(R.string.share_sample))
                                }
                            }
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_external)) },
                        trailingIcon = { Checkbox(checked = allowExternal, onCheckedChange = null) },
                        onClick = {
                            allowExternal = !allowExternal
                            prefs.edit().putBoolean(KEY_EXTERNAL, allowExternal).apply()
                            web?.reload()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.sign_out)) },
                        onClick = {
                            menu = false
                            CookieManager.getInstance().removeAllCookies { signedIn = isSignedIn() }
                            WebStorage.getInstance().deleteAllData()
                            web?.clearCache(true)
                            web?.loadUrl(Hosts.HOME)
                        },
                    )
                }
            },
        )
        if (progress < 100) LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { c ->
                WebView(c).also { wv ->
                    web = wv
                    wv.settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        allowFileAccess = false
                        allowContentAccess = false
                        setSupportMultipleWindows(false)
                        @Suppress("DEPRECATION") saveFormData = false
                        mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    }
                    CookieManager.getInstance().apply {
                        setAcceptCookie(true)
                        setAcceptThirdPartyCookies(wv, false)
                    }
                    wv.webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            if (Hosts.isAllowed(request.url)) return false
                            // Leaving 4pda.to: hand the link to the user's browser instead of loading it here.
                            if (request.url.scheme == "https" || request.url.scheme == "http") {
                                runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, request.url).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            }
                            return true
                        }

                        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                            if (allowExternal || Hosts.isAllowed(request.url)) return null
                            return WebResourceResponse("text/plain", "utf-8", 403, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                        }

                        override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) { currentUrl = url }
                        override fun onPageFinished(view: WebView, url: String?) {
                            CookieManager.getInstance().flush()
                            signedIn = isSignedIn()
                        }
                    }
                    wv.webChromeClient = object : android.webkit.WebChromeClient() {
                        override fun onProgressChanged(view: WebView, newProgress: Int) { progress = newProgress }
                    }
                    wv.loadUrl(startUrl)
                }
            },
            onRelease = { it.destroy(); web = null },
        )
    }
}

/** Looks only at whether a member cookie exists, never at its value. */
private fun isSignedIn(): Boolean =
    CookieManager.getInstance().getCookie(Hosts.COOKIE_URL)?.contains("member_id=") == true

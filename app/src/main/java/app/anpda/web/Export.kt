package app.anpda.web

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Export {
    /** Writes a sanitized sample to the cache and opens the share sheet. The user decides where it goes. */
    fun share(ctx: Context, url: String?, rawHtml: String, title: String) {
        val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val file = File(dir, "anpda-sample-$stamp.html")
        val header = "<!-- AnPDA sample; page: ${Sanitizer.pathOnly(url)} -->\n"
        file.writeText(header + Sanitizer.clean(rawHtml))
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.exports", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/html"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(send, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

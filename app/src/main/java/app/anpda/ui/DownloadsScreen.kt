package app.anpda.ui

import android.content.Intent
import android.webkit.MimeTypeMap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import app.anpda.R
import app.anpda.data.DlState
import app.anpda.data.DownloadItem
import app.anpda.data.Downloads

private fun fmt(b: Long) = if (b >= 1 shl 20) "%.1f MB".format(b / 1048576.0) else "${b / 1024} KB"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(onBack: () -> Unit) {
    val list by Downloads.items.collectAsState()
    val ctx = LocalContext.current
    fun uriFor(i: DownloadItem) = FileProvider.getUriForFile(ctx, "${ctx.packageName}.exports", Downloads.file(i))
    fun mime(i: DownloadItem) = MimeTypeMap.getSingleton().getMimeTypeFromExtension(i.name.substringAfterLast('.', "").lowercase()) ?: "*/*"
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
            title = { Text(stringResource(R.string.profile_downloads)) },
            actions = { TextButton(onClick = { Downloads.clearFinished() }) { Text(stringResource(R.string.clear)) } },
        )
        if (list.isEmpty()) Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) { Text(stringResource(R.string.downloads_empty)) }
        else LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list, key = { it.id }) { i ->
                Surface(Modifier.fillMaxWidth(), shape = app.anpda.ui.Look.shape(20), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(i.name, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                        when (i.state) {
                            DlState.Running -> {
                                if (i.total > 0) LinearProgressIndicator(progress = { i.bytes.toFloat() / i.total }, Modifier.fillMaxWidth()) else LinearProgressIndicator(Modifier.fillMaxWidth())
                                Text(if (i.total > 0) "${fmt(i.bytes)} / ${fmt(i.total)}" else fmt(i.bytes), style = MaterialTheme.typography.labelSmall)
                            }
                            DlState.Done -> Text(fmt(i.total), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            DlState.Failed -> Text(i.error ?: "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            DlState.Cancelled -> Text(stringResource(R.string.download_cancelled), style = MaterialTheme.typography.labelSmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            when (i.state) {
                                DlState.Done -> {
                                    TextButton(onClick = {
                                        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uriFor(i), mime(i)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
                                    }) { Text(stringResource(R.string.download_open)) }
                                    IconButton(onClick = {
                                        val send = Intent(Intent.ACTION_SEND).setType(mime(i)).putExtra(Intent.EXTRA_STREAM, uriFor(i)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        runCatching { ctx.startActivity(Intent.createChooser(send, null)) }
                                    }) { Icon(Icons.Filled.Share, null) }
                                }
                                DlState.Running -> IconButton(onClick = { Downloads.cancel(i.id) }) { Icon(Icons.Filled.Close, null) }
                                else -> IconButton(onClick = { Downloads.retry(i.id) }) { Icon(Icons.Filled.Refresh, null) }
                            }
                            IconButton(onClick = { Downloads.remove(i.id) }) { Icon(Icons.Filled.Delete, null) }
                        }
                    }
                }
            }
        }
    }
}

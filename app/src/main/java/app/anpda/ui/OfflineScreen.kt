package app.anpda.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.anpda.R
import app.anpda.data.Http
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineScreen(onBack: () -> Unit, onOpenLink: (String) -> Unit) {
    var version by remember { mutableIntStateOf(0) }
    val list = remember(version) { Http.cache.list() }
    val fmt = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
            title = { Text(stringResource(R.string.profile_offline)) },
            actions = { TextButton(onClick = { Http.cache.clear(); version++ }) { Text(stringResource(R.string.clear)) } },
        )
        Text(
            stringResource(R.string.offline_size, list.size, Http.cache.totalBytes() / 1024 / 1024),
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        if (list.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) { Text(stringResource(R.string.offline_empty)) }
        } else LazyColumn(Modifier.fillMaxSize()) {
            items(list, key = { it.url }) { e ->
                ListItem(
                    headlineContent = { Text(e.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                    supportingContent = { Text(fmt.format(Date(e.time)), style = MaterialTheme.typography.labelSmall) },
                    trailingContent = { IconButton(onClick = { Http.cache.remove(e.url); version++ }) { Icon(Icons.Filled.Close, stringResource(R.string.remove)) } },
                    modifier = Modifier.clickable { onOpenLink(e.url) },
                )
            }
        }
    }
}

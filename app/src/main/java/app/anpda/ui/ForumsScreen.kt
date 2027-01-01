package app.anpda.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.anpda.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForumsScreen(onBack: () -> Unit, onOpenForum: (Int) -> Unit, onOpenTopic: (Int) -> Unit, onOpenSearch: () -> Unit, onOpenWeb: (String) -> Unit, vm: ForumsViewModel = viewModel()) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
            title = { Text(stringResource(R.string.menu_forum)) },
            actions = {
                IconButton(onClick = onOpenSearch) { Icon(Icons.Filled.Search, stringResource(R.string.search)) }
                IconButton(onClick = vm::load) { Icon(Icons.Filled.Refresh, stringResource(R.string.menu_reload)) }
                IconButton(onClick = { onOpenWeb(app.anpda.web.Hosts.HOME) }) { Icon(Icons.Filled.Language, stringResource(R.string.open_web)) }
            },
        )
        when (val s = vm.state) {
            Load.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator() }
            is Load.Error -> ErrorBox(s.message, vm::load)
            is Load.Data -> LazyColumn(Modifier.fillMaxSize()) {
                s.value.forEach { cat ->
                    item(key = "c${cat.id}") {
                        Text(
                            cat.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp),
                        )
                    }
                    items(cat.forums, key = { "f${cat.id}_${it.id}" }) { f ->
                        ListItem(
                            headlineContent = { Text(f.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                            supportingContent = f.lastTopicTitle?.let { t ->
                                {
                                    Text(
                                        listOfNotNull(t, f.lastUser).joinToString(" · "),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.clickable(enabled = f.lastTopicId != null) { f.lastTopicId?.let(onOpenTopic) },
                                    )
                                }
                            },
                            trailingContent = f.lastDate?.let { d -> { Text(d, style = MaterialTheme.typography.labelSmall) } },
                            modifier = Modifier.clickable {
                                onOpenForum(f.id)
                            },
                        )
                    }
                    item(key = "d${cat.id}") { HorizontalDivider() }
                }
            }
        }
    }
}

@Composable
fun ErrorBox(message: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, style = MaterialTheme.typography.bodyMedium)
        Button(onClick = onRetry, modifier = Modifier.padding(top = 12.dp)) { Text(stringResource(R.string.retry)) }
        val ctx = androidx.compose.ui.platform.LocalContext.current
        if (app.anpda.data.Http.lastDoc != null) androidx.compose.material3.TextButton(onClick = {
            app.anpda.data.Http.lastDoc?.let { d -> app.anpda.web.Export.share(ctx, d.location(), d.outerHtml(), ctx.getString(R.string.share_sample)) }
        }) { Text(stringResource(R.string.share_sample)) }
    }
}

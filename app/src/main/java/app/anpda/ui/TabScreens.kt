package app.anpda.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.anpda.R
import app.anpda.data.BookmarkEntry
import app.anpda.data.Http
import app.anpda.data.LocalStore
import coil.ImageLoader
import coil.compose.AsyncImage

@Composable
fun rememberImageLoader(): ImageLoader {
    val ctx = LocalContext.current
    return remember { ImageLoader.Builder(ctx).okHttpClient(Http.client).respectCacheHeaders(false).build() }
}

// ---------- News ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsScreen(onOpenArticle: (String) -> Unit, onOpenWeb: (String) -> Unit, vm: NewsViewModel = viewModel()) {
    val loader = rememberImageLoader()
    val listState = rememberLazyListState()
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.tab_news)) },
            actions = {
                IconButton(onClick = vm::refresh) { Icon(Icons.Filled.Refresh, stringResource(R.string.menu_reload)) }
                IconButton(onClick = { onOpenWeb("https://4pda.to/") }) { Icon(Icons.Filled.Language, stringResource(R.string.open_web)) }
            },
        )
        androidx.compose.foundation.lazy.LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(NewsSection.entries) { sec ->
                androidx.compose.material3.FilterChip(vm.section == sec, { vm.pick(sec) }, label = {
                    Text(stringResource(when (sec) {
                        NewsSection.Front -> R.string.news_sec_front
                        NewsSection.Reviews -> R.string.news_sec_reviews
                        NewsSection.Games -> R.string.news_sec_games
                        NewsSection.Articles -> R.string.news_sec_articles
                        NewsSection.Software -> R.string.news_sec_software
                    }))
                })
            }
        }
        androidx.compose.foundation.lazy.LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(NewsFilter.entries) { f ->
                androidx.compose.material3.FilterChip(vm.filter == f, { vm.filter = f }, label = {
                    Text(stringResource(when (f) { NewsFilter.All -> R.string.news_filter_all; NewsFilter.Unread -> R.string.news_filter_unread; NewsFilter.Read -> R.string.news_filter_read }))
                })
            }
        }
        when (val s = vm.state) {
            Load.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator() }
            is Load.Error -> ErrorBox(s.message, vm::refresh)
            is Load.Data -> {
                val read = app.anpda.data.ReadNews.urls
                val shown = when (vm.filter) {
                    NewsFilter.All -> vm.items
                    NewsFilter.Unread -> vm.items.filter { it.url !in read }
                    NewsFilter.Read -> vm.items.filter { it.url in read }
                }
                LazyColumn(Modifier.fillMaxSize(), state = listState, verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp)) {
                    items(shown, key = { it.url }) { n ->
                        Card(
                            Modifier.fillMaxWidth().alpha(if (n.url in read && vm.filter == NewsFilter.All) 0.6f else 1f).clickable { onOpenArticle(n.url) },
                            shape = app.anpda.ui.Look.shape(24),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        ) {
                            Column {
                                n.image?.let {
                                    AsyncImage(it, null, imageLoader = loader, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                                }
                                Column(Modifier.padding(14.dp)) {
                                    Text(n.title, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                    if (n.summary.isNotEmpty()) Text(
                                        n.summary, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp),
                                    )
                                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(listOf(n.date, n.author).filter { it.isNotEmpty() }.joinToString(" · "), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                                        n.comments?.let { Text("💬 $it", style = MaterialTheme.typography.labelSmall) }
                                    }
                                }
                            }
                        }
                    }
                    item(key = "more") {
                        LaunchedEffect(vm.items.size, vm.filter) { vm.loadNext() }
                        Box(Modifier.fillMaxWidth().padding(12.dp), Alignment.Center) { if (vm.loadingMore) LoadingIndicator() }
                    }
                }
            }
        }
    }
}

// ---------- Saved (favorites) ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(onOpenTopic: (Int) -> Unit, onOpenWeb: (String) -> Unit, vm: FavoritesViewModel = viewModel()) {
    LaunchedEffect(Unit) { vm.load() }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.tab_saved)) },
            actions = {
                IconButton(onClick = vm::load) { Icon(Icons.Filled.Refresh, stringResource(R.string.menu_reload)) }
                IconButton(onClick = { onOpenWeb("https://4pda.to/forum/index.php?act=fav") }) { Icon(Icons.Filled.Language, stringResource(R.string.open_web)) }
            },
        )
        when (val s = vm.state) {
            Load.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator() }
            is Load.Error -> ErrorBox(s.message, vm::load)
            is Load.Data -> {
                val f = s.value
                when {
                    f.topics.isNotEmpty() -> LazyColumn(Modifier.fillMaxSize()) {
                        items(f.topics, key = { it.id }) { t ->
                            ListItem(
                                headlineContent = { Text(t.title, maxLines = 3, overflow = TextOverflow.Ellipsis) },
                                supportingContent = {
                                    Text(listOfNotNull(t.lastUser, t.lastDate).joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                },
                                modifier = Modifier.clickable { onOpenTopic(t.id) },
                            )
                        }
                    }
                    f.empty -> ErrorBox(stringResource(R.string.saved_empty), vm::load)
                    else -> ErrorBox(stringResource(R.string.saved_unreadable)) { onOpenWeb("https://4pda.to/forum/index.php?act=fav") }
                }
            }
        }
    }
}

// ---------- Bookmarks and history (local) ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksScreen(onOpenLink: (String) -> Unit) {
    val ctx = LocalContext.current
    val store = remember { LocalStore(ctx) }
    var version by remember { mutableIntStateOf(0) }
    val list = remember(version) { store.bookmarks() }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(stringResource(R.string.tab_bookmarks)) })
        EntryList(list, stringResource(R.string.bookmarks_empty), onOpenLink) { store.removeBookmark(it.url); version++ }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(onBack: () -> Unit, onOpenLink: (String) -> Unit) {
    val ctx = LocalContext.current
    val store = remember { LocalStore(ctx) }
    var version by remember { mutableIntStateOf(0) }
    val list = remember(version) { store.history() }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
            title = { Text(stringResource(R.string.profile_history)) },
            actions = { TextButton(onClick = { store.clearHistory(); version++ }) { Text(stringResource(R.string.clear)) } },
        )
        EntryList(list, stringResource(R.string.history_empty), onOpenLink, null)
    }
}

@Composable
private fun EntryList(list: List<BookmarkEntry>, empty: String, onOpen: (String) -> Unit, onRemove: ((BookmarkEntry) -> Unit)?) {
    if (list.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) { Text(empty, style = MaterialTheme.typography.bodyMedium) }
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(list, key = { it.url }) { e ->
            ListItem(
                headlineContent = { Text(e.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                trailingContent = onRemove?.let { rm -> { IconButton(onClick = { rm(e) }) { Icon(Icons.Filled.Close, stringResource(R.string.remove)) } } },
                modifier = Modifier.clickable { onOpen(e.url) },
            )
        }
    }
}

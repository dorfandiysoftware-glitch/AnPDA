package app.anpda.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.anpda.R
import app.anpda.data.LocalStore
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleScreen(url: String, onBack: () -> Unit, onOpenWeb: (String) -> Unit) {
    val vm: ArticleViewModel = viewModel(key = "a$url", factory = viewModelFactory { initializer { ArticleViewModel(url) } })
    val ctx = LocalContext.current
    val store = remember { LocalStore(ctx) }
    var marked by remember { mutableStateOf(store.isBookmarked(url)) }
    val loader = rememberImageLoader()
    val s = vm.state
    LaunchedEffect(s) { if (s is Load.Data) { store.addHistory(s.value.title, url); app.anpda.data.ReadNews.mark(url) } }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
            title = { Text(stringResource(R.string.tab_news), maxLines = 1) },
            actions = {
                if (s is Load.Data) IconButton(onClick = { marked = store.toggleBookmark(s.value.title, url) }) {
                    Icon(if (marked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, stringResource(R.string.menu_bookmarks))
                }
                IconButton(onClick = { onOpenWeb(url) }) { Icon(Icons.Filled.Language, stringResource(R.string.open_web)) }
            },
        )
        when (s) {
            Load.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator() }
            is Load.Error -> ErrorBox(s.message, vm::load)
            is Load.Data -> {
                val a = s.value
                LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(a.title, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                listOfNotNull(a.date.ifEmpty { null }, a.commentCount?.let { "💬 $it" }).joinToString(" · "),
                                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (a.lead.isNotEmpty()) Text(a.lead, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    item { Blocks(a.body) }
                    a.source?.let { src -> item { Text(src, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
                    if (a.comments.isNotEmpty()) {
                        item { Text(stringResource(R.string.comments), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
                        items(a.comments, key = { it.id }) { c ->
                            Card(
                                Modifier.fillMaxWidth().padding(start = (minOf(c.level, 4) * 14).dp),
                                shape = app.anpda.ui.Look.shape(20),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        c.avatar?.let { AsyncImage(it, null, imageLoader = loader, modifier = Modifier.size(28.dp).clip(CircleShape)) }
                                        Text(c.author, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 8.dp).weight(1f))
                                        c.karma?.let { Text("▲ $it", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(end = 8.dp)) }
                                        Text(c.date, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Blocks(c.body, Modifier.padding(top = 6.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

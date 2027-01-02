package app.anpda.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.anpda.R
import app.anpda.data.DevDevice
import coil.compose.AsyncImage

/** Native DevDB browser: categories, brands and model lists. Single device pages are not parsed yet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevDbScreen(url: String, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val vm: DevDbViewModel = viewModel(key = "d$url", factory = viewModelFactory { initializer { DevDbViewModel(url) } })
    val loader = rememberImageLoader()
    val uri = LocalUriHandler.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val s = vm.state
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
            title = { Text((s as? Load.Data)?.value?.title ?: stringResource(R.string.profile_devdb), maxLines = 1) },
            actions = {
                IconButton(onClick = {
                    vm.raw?.let { d ->
                        val hints = d.select("script").joinToString("\n") { it.data() }.lines().filter { "/s/" in it }.take(20).joinToString("\n") { it.take(400) }
                        app.anpda.web.Export.share(ctx, url, d.outerHtml() + "\n<!-- image hints\n" + hints.replace("--", "- -") + "\n-->", ctx.getString(R.string.share_sample))
                    }
                }) { Icon(Icons.Filled.Share, stringResource(R.string.share_sample)) }
                IconButton(onClick = { runCatching { uri.openUri(url) } }) { Icon(Icons.AutoMirrored.Filled.OpenInNew, stringResource(R.string.open_web)) }
            },
        )
        when (s) {
            Load.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator() }
            is Load.Error -> if (s.message == "unsupported") Column(Modifier.fillMaxSize().padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                Text(stringResource(R.string.devdb_unsupported), style = MaterialTheme.typography.bodyLarge)
                TextButton(onClick = { runCatching { uri.openUri(url) } }) { Text(stringResource(R.string.open_web)) }
            } else ErrorBox(s.message, vm::load)
            is Load.Data -> {
                val p = s.value
                p.detail?.let { DetailView(it, loader, onOpen, url); return@Column }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (p.actual != null && p.total != null) item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            p.crumbs.lastOrNull()
                            TextButton(onClick = { onOpen(url.substringBefore('?').trimEnd('/')) }) { Text(stringResource(R.string.devdb_actual, p.actual)) }
                            p.allUrl?.let { all -> TextButton(onClick = { onOpen(all) }) { Text(stringResource(R.string.devdb_all, p.total)) } }
                        }
                    }
                    items(p.categories, key = { it.url }) { c ->
                        Tile(onClick = { onOpen(c.url) }) {
                            ListItem(
                                headlineContent = { Text(c.title) },
                                supportingContent = { Text(listOf(c.subtitle, c.count).filter { it.isNotBlank() }.joinToString(" · ")) },
                                leadingContent = { c.image?.let { AsyncImage(it, null, imageLoader = loader, modifier = Modifier.size(48.dp), contentScale = ContentScale.Fit) } },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            )
                        }
                    }
                    items(p.brands, key = { it.url }) { b ->
                        Tile(onClick = { onOpen(b.url) }) {
                            ListItem(
                                headlineContent = { Text(b.name) },
                                trailingContent = { Text(b.count, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            )
                        }
                    }
                    items(p.devices, key = { it.url }) { d -> DeviceCard(d, loader) { onOpen(d.url) } }
                }
            }
        }
    }
}

@Composable
private fun Tile(onClick: () -> Unit, content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = app.anpda.ui.Look.shape(20), color = MaterialTheme.colorScheme.surfaceContainer) { content() }
}

@Composable
private fun DeviceCard(d: DevDevice, loader: coil.ImageLoader, onClick: () -> Unit) {
    Tile(onClick) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            d.image?.let { AsyncImage(it, d.name, imageLoader = loader, modifier = Modifier.size(84.dp), contentScale = ContentScale.Fit) }
            Column(Modifier.weight(1f)) {
                Text(d.name, style = MaterialTheme.typography.titleMedium)
                d.specs.forEach { (k, v) ->
                    Text("$k: $v", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun DetailView(d: app.anpda.data.DevDetail, loader: coil.ImageLoader, onOpen: (String) -> Unit, pageUrl: String) {
    val uri = LocalUriHandler.current
    var tab by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf("specification") }
    val tabs = listOf("specification" to stringResource(R.string.devdb_specs)) + d.tabs.map { it.id to it.label }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(listOf(d.brand, d.model).filter { it.isNotBlank() }.joinToString(" "), style = MaterialTheme.typography.headlineSmall)
                if (d.images.isNotEmpty()) {
                    val pager = androidx.compose.foundation.pager.rememberPagerState { d.images.size }
                    androidx.compose.foundation.pager.HorizontalPager(pager, Modifier.fillMaxWidth().size(300.dp)) { i ->
                        AsyncImage(d.images[i], null, imageLoader = loader, modifier = Modifier.fillMaxWidth().size(300.dp), contentScale = ContentScale.Fit)
                    }
                    if (d.images.size > 1) Text("${pager.currentPage + 1} / ${d.images.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }
        }
        item {
            androidx.compose.material3.SecondaryScrollableTabRow(selectedTabIndex = tabs.indexOfFirst { it.first == tab }.coerceAtLeast(0), edgePadding = 0.dp) {
                tabs.forEach { (id, label) -> androidx.compose.material3.Tab(selected = tab == id, onClick = { tab = id }, text = { Text(label, maxLines = 1) }) }
            }
        }
        if (tab == "specification") {
            items(d.groups, key = { it.title }) { g ->
                Surface(Modifier.fillMaxWidth(), shape = app.anpda.ui.Look.shape(24), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(g.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        g.rows.forEach { (k, v) ->
                            Column {
                                Text(k, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(v, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        } else {
            val cur = d.tabs.firstOrNull { it.id == tab }
            val rv = cur?.reviews
            if (rv != null) {
                item {
                    Surface(Modifier.fillMaxWidth(), shape = app.anpda.ui.Look.shape(24), color = MaterialTheme.colorScheme.surfaceContainer) {
                        Column(Modifier.padding(16.dp)) {
                            Text(listOf(rv.score, rv.verdict).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.titleLarge)
                            Text(rv.total, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                items(rv.items, key = { it.date + it.author + it.text.hashCode() }) { r ->
                    Surface(Modifier.fillMaxWidth(), shape = app.anpda.ui.Look.shape(20), color = MaterialTheme.colorScheme.surfaceContainer) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(r.author, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f).then(if (r.authorUrl != null) Modifier.clickable { onOpen(r.authorUrl) } else Modifier))
                                if (r.score.isNotEmpty()) Text("★ ${r.score}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(end = 8.dp))
                                Text(r.date, style = MaterialTheme.typography.labelSmall)
                            }
                            if (r.text.isNotEmpty()) Text(r.text, style = MaterialTheme.typography.bodyMedium)
                            Text(r.ratings.joinToString(" · ") { (k, v) -> "$k: $v" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (r.likes.isNotEmpty() || r.dislikes.isNotEmpty()) Text("👍 ${r.likes}  👎 ${r.dislikes}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            } else if (cur == null || cur.items.isEmpty()) item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.devdb_tab_site), style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { runCatching { uri.openUri("$pageUrl#$tab") } }) { Text(stringResource(R.string.open_web)) }
                }
            } else items(cur.items, key = { it.url }) { l ->
                Tile({ onOpen(l.url) }) {
                    ListItem(
                        headlineContent = { Text(l.title) },
                        supportingContent = { Text(listOf(l.date, l.desc).filter { it.isNotBlank() }.joinToString(" · ")) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }
            }
        }
    }
}

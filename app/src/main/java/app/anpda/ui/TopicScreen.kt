package app.anpda.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.anpda.R
import app.anpda.data.Block
import app.anpda.data.Post
import app.anpda.data.Span
import coil.ImageLoader
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicScreen(topicId: Int, startOffset: Int?, postId: Long?, view: String?, onBack: () -> Unit, onOpenWeb: (String) -> Unit) {
    val vm: TopicViewModel = viewModel(key = "t$topicId-$postId-$startOffset-$view", factory = TopicVmFactory(topicId, startOffset, postId, view))
    val listState = rememberLazyListState()
    val s = vm.state
    val ctx = LocalContext.current
    val store = remember { app.anpda.data.LocalStore(ctx) }
    val topicUrl = "https://4pda.to/forum/index.php?showtopic=$topicId"
    var marked by remember { mutableStateOf(store.isBookmarked(topicUrl)) }
    LaunchedEffect(s) { if (s is Load.Data && topicId != 0 && s.value.title.isNotEmpty()) store.addHistory(s.value.title, topicUrl) }
    // Jump to the requested post (link target) or to the post the site redirected to; later page changes start at the top.
    var pendingPost by remember { mutableStateOf(postId) }
    LaunchedEffect(s) {
        if (s is Load.Data) {
            val target = pendingPost ?: s.value.anchorPostId
            val idx = if (target != null) s.value.posts.indexOfFirst { it.id == target }.coerceAtLeast(0) else 0
            listState.scrollToItem(idx)
            pendingPost = null
        }
    }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
            title = { Text((s as? Load.Data)?.value?.title ?: "", maxLines = 1) },
            actions = {
                if (topicId != 0 && s is Load.Data) IconButton(onClick = { marked = store.toggleBookmark(s.value.title, topicUrl) }) {
                    Icon(if (marked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, stringResource(R.string.menu_bookmarks))
                }
                IconButton(onClick = { onOpenWeb(if (topicId == 0) "https://4pda.to/forum/index.php?act=findpost&pid=$postId" else "https://4pda.to/forum/index.php?showtopic=$topicId") }) {
                    Icon(Icons.Filled.Language, stringResource(R.string.open_web))
                }
            },
        )
        when (s) {
            Load.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator() }
            is Load.Error -> ErrorBox(s.message) { vm.open(startOffset) }
            is Load.Data -> {
                val t = s.value
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(t.posts, key = { it.id }) { PostCard(it) }
                }
                Surface(tonalElevation = 3.dp) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { vm.openPage(t.page - 1) }, enabled = t.page > 1) {
                            Icon(Icons.AutoMirrored.Filled.NavigateBefore, stringResource(R.string.prev))
                        }
                        Text(
                            stringResource(R.string.page_of, t.page, t.pages),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                        IconButton(onClick = { vm.openPage(t.page + 1) }, enabled = t.page < t.pages) {
                            Icon(Icons.AutoMirrored.Filled.NavigateNext, stringResource(R.string.next))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PostCard(p: Post, onClick: (() -> Unit)? = null) {
    Card(
        if (onClick != null) Modifier.fillMaxWidth().padding(horizontal = 8.dp).clickable(onClick = onClick) else Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val openLink = LocalLinkHandler.current
                val avatar by androidx.compose.runtime.produceState<String?>(null, p.authorId) { value = p.authorId?.let { app.anpda.data.Avatars.url(it) } }
                Box(Modifier.padding(end = 10.dp).size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(MaterialTheme.colorScheme.primaryContainer), Alignment.Center) {
                    val a = avatar
                    if (a != null) AsyncImage(a, null, imageLoader = rememberImageLoader(), contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    else Text(p.author.firstOrNull()?.uppercase().orEmpty(), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        p.author, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
                        modifier = if (p.authorId != null) Modifier.clickable { openLink("https://4pda.to/forum/index.php?showuser=${p.authorId}") } else Modifier,
                    )
                    Text(
                        listOfNotNull(p.group.ifEmpty { null }, p.rep?.let { "★ $it" }).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    if (p.number.isNotEmpty()) Text(p.number, style = MaterialTheme.typography.labelMedium)
                    Text(p.date, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Blocks(p.body, Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
internal fun Blocks(blocks: List<Block>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEach { b ->
            when (b) {
                is Block.Paragraph -> Text(rememberAnnotated(b.spans), style = MaterialTheme.typography.bodyMedium)
                is Block.Image -> PostImage(b)
                is Block.File -> FileChip(b)
                is Block.Quote -> Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (b.title.isNotEmpty()) Text(b.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Blocks(b.body)
                }
                is Block.Spoiler -> {
                    var open by remember { mutableStateOf(false) }
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh).animateContentSize(),
                    ) {
                        Text(
                            (if (open) "▾ " else "▸ ") + b.title.ifEmpty { "Spoiler" },
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.fillMaxWidth().clickable { open = !open }.padding(10.dp),
                        )
                        if (open) Blocks(b.body, Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp))
                    }
                }
                is Block.Code -> Text(
                    b.text,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest).padding(10.dp),
                )
            }
        }
    }
}

@Composable
private fun rememberAnnotated(spans: List<Span>): AnnotatedString {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val linkColor = MaterialTheme.colorScheme.primary
    val onLink = LocalLinkHandler.current
    return remember(spans, dark, linkColor, onLink) {
        buildAnnotatedString {
            spans.forEach { sp ->
                val c = sp.color?.let { Color(it) }?.takeIf { if (dark) it.luminance() > 0.12f else it.luminance() < 0.7f }
                val style = SpanStyle(
                    fontWeight = if (sp.bold) FontWeight.Bold else null,
                    fontStyle = if (sp.italic) FontStyle.Italic else null,
                    textDecoration = when {
                        sp.strike -> TextDecoration.LineThrough
                        sp.underline && sp.link == null -> TextDecoration.Underline
                        else -> null
                    },
                    color = c ?: Color.Unspecified,
                )
                val link = sp.link?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                if (link != null) {
                    withLink(LinkAnnotation.Url(link, TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline))) { onLink(link) }) {
                        withStyle(style) { append(sp.text) }
                    }
                } else withStyle(style) { append(sp.text) }
            }
        }
    }
}

@Composable
private fun PostImage(b: Block.Image) {
    val loader = rememberImageLoader()
    val uri = LocalUriHandler.current
    var failed by remember { mutableStateOf(false) }
    val imageExt = Regex("\\.(jpe?g|png|gif|webp)(\\?.*)?$", RegexOption.IGNORE_CASE)
    // The full-size picture is used only when it is a direct image on 4pda.to; otherwise (or if it fails) the inline one.
    val full = b.fullUrl?.takeIf { u ->
        !failed && imageExt.containsMatchIn(u) && app.anpda.web.Hosts.isAllowed(okhttp3.HttpUrl.Companion.run { u.toHttpUrlOrNull() }?.host)
    }
    AsyncImage(
        model = full ?: b.url,
        imageLoader = loader,
        contentDescription = null,
        contentScale = ContentScale.FillWidth,
        onError = { if (full != null) failed = true },
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { (b.fullUrl ?: b.url).let { runCatching { uri.openUri(it) } } },
    )
}

@Composable
private fun FileChip(b: Block.File) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.clickable { app.anpda.data.Downloads.enqueue(b.url, b.name); android.widget.Toast.makeText(ctx, ctx.getString(R.string.download_started), android.widget.Toast.LENGTH_SHORT).show() },
    ) {
        Text("⬇ ${b.name}", modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge)
    }
}

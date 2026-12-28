package app.anpda.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.lazy.rememberLazyListState
import app.anpda.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForumScreen(
    forumId: Int,
    onBack: () -> Unit,
    onOpenForum: (Int) -> Unit,
    onOpenTopic: (Int) -> Unit,
    onOpenWeb: (String) -> Unit,
) {
    val vm: ForumViewModel = viewModel(key = "f$forumId", factory = ForumVmFactory(forumId))
    val listState = rememberLazyListState()
    val s = vm.state
    LaunchedEffect(s) { if (s is Load.Data) listState.scrollToItem(0) }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
            title = { Text((s as? Load.Data)?.value?.title.orEmpty(), maxLines = 1) },
            actions = {
                IconButton(onClick = { onOpenWeb("https://4pda.to/forum/index.php?showforum=$forumId") }) {
                    Icon(Icons.Filled.Language, stringResource(R.string.open_web))
                }
            },
        )
        when (s) {
            Load.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator() }
            is Load.Error -> ErrorBox(s.message, vm::reload)
            is Load.Data -> {
                val f = s.value
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState) {
                    if (f.page == 1) {
                        items(f.subforums, key = { "s${it.id}" }) { r ->
                            ListItem(
                                headlineContent = { Text(r.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                                supportingContent = r.lastTopicTitle?.let { t -> { Text(t, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                                trailingContent = r.lastDate?.let { d -> { Text(d, style = MaterialTheme.typography.labelSmall) } },
                                modifier = Modifier.clickable { onOpenForum(r.id) },
                            )
                        }
                        if (f.subforums.isNotEmpty()) item { HorizontalDivider() }
                    }
                    items(f.topics, key = { "t${it.id}" }) { t ->
                        ListItem(
                            headlineContent = { Text(t.title, maxLines = 3, overflow = TextOverflow.Ellipsis) },
                            supportingContent = {
                                Column {
                                    t.description?.let { Text(it, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                                    Text(
                                        listOfNotNull(t.lastUser, t.lastDate).joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            },
                            modifier = Modifier.clickable { onOpenTopic(t.id) },
                        )
                    }
                }
                Surface(tonalElevation = 3.dp) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { vm.open(f.page - 1) }, enabled = f.page > 1) {
                            Icon(Icons.AutoMirrored.Filled.NavigateBefore, stringResource(R.string.prev))
                        }
                        Text(
                            stringResource(R.string.page_of, f.page, f.pages),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Center,
                        )
                        IconButton(onClick = { vm.open(f.page + 1) }, enabled = f.page < f.pages) {
                            Icon(Icons.AutoMirrored.Filled.NavigateNext, stringResource(R.string.next))
                        }
                    }
                }
            }
        }
    }
}

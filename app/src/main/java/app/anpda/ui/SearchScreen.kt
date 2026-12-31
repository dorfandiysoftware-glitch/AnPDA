package app.anpda.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.anpda.R
import app.anpda.data.SearchHit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onBack: (() -> Unit)?,
    onOpenHit: (SearchHit) -> Unit,
    fixedUrl: String? = null,
    title: String? = null,
    vm: SearchViewModel = viewModel(key = fixedUrl ?: "search"),
) {
    val focus = FocusRequester()
    val listState = rememberLazyListState()
    val s = vm.state
    LaunchedEffect(fixedUrl) { if (fixedUrl != null) vm.openFixed(fixedUrl) else if (s == null) runCatching { focus.requestFocus() } }
    LaunchedEffect(s) { if (s is Load.Data) listState.scrollToItem(0) }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = { if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
            title = {
                if (fixedUrl != null) Text(title.orEmpty()) else OutlinedTextField(
                    value = vm.query, onValueChange = { vm.query = it }, singleLine = true,
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { vm.submit() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
            },
        )
        when (s) {
            null -> Unit
            Load.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator() }
            is Load.Error -> ErrorBox(s.message) { if (fixedUrl != null) vm.open(1) else vm.submit() }
            is Load.Data -> {
                val r = s.value
                if (r.hits.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { Text(stringResource(R.string.search_none)) }
                else LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(r.hits, key = { it.post.id }) { hit ->
                        Column {
                            Text(
                                hit.topicTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 2,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                            )
                            PostCard(hit.post, onClick = if (hit.topicId != null) ({ onOpenHit(hit) }) else null)
                        }
                    }
                }
                if (r.hits.isNotEmpty()) Surface(tonalElevation = 3.dp) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { vm.open(r.page - 1) }, enabled = r.page > 1) {
                            Icon(Icons.AutoMirrored.Filled.NavigateBefore, stringResource(R.string.prev))
                        }
                        Text(stringResource(R.string.page_of, r.page, r.pages), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                        IconButton(onClick = { vm.open(r.page + 1) }, enabled = r.page < r.pages) {
                            Icon(Icons.AutoMirrored.Filled.NavigateNext, stringResource(R.string.next))
                        }
                    }
                }
            }
        }
    }
}

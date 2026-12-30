package app.anpda.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.anpda.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QmsThreadsScreen(mid: Long, name: String, onBack: () -> Unit, onOpenThread: (Long, String) -> Unit, onOpenWeb: (String) -> Unit) {
    val vm: QmsThreadsViewModel = viewModel(key = "qt$mid", factory = viewModelFactory { initializer { QmsThreadsViewModel(mid) } })
    var creating by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                title = { Text(name, maxLines = 1) },
                actions = {
                    IconButton(onClick = vm::load) { Icon(Icons.Filled.Refresh, stringResource(R.string.menu_reload)) }
                    IconButton(onClick = { onOpenWeb("https://4pda.to/forum/index.php?act=qms&mid=$mid") }) {
                        Icon(Icons.Filled.Language, stringResource(R.string.open_web))
                    }
                },
            )
            when (val s = vm.state) {
                Load.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator() }
                is Load.Error -> ErrorBox(s.message, vm::load)
                is Load.Data -> LazyColumn(Modifier.fillMaxSize()) {
                    items(s.value, key = { it.id }) { t ->
                        ListItem(
                            headlineContent = { Text(t.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                            trailingContent = t.date?.let { d -> { Text(d, style = MaterialTheme.typography.labelSmall) } },
                            modifier = Modifier.clickable { onOpenThread(t.id, t.title) },
                        )
                    }
                }
            }
        }
        FloatingActionButton(onClick = { creating = true }, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).navigationBarsPadding()) {
            Icon(Icons.Filled.Add, stringResource(R.string.qms_new))
        }
    }
    if (creating) {
        var title by remember { mutableStateOf("") }
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { if (!vm.sending) creating = false },
            title = { Text(stringResource(R.string.qms_new)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text(stringResource(R.string.qms_subject)) }, singleLine = true)
                    OutlinedTextField(text, { text = it }, label = { Text(stringResource(R.string.qms_message)) }, minLines = 3)
                    vm.sendError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(enabled = !vm.sending && title.isNotBlank() && text.isNotBlank(), onClick = { vm.create(title, text) { creating = false } }) {
                    Text(stringResource(R.string.qms_send))
                }
            },
            dismissButton = { TextButton(enabled = !vm.sending, onClick = { creating = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QmsChatScreen(mid: Long, tid: Long, title: String, onBack: () -> Unit, onOpenWeb: (String) -> Unit) {
    val vm: QmsChatViewModel = viewModel(key = "qc$mid-$tid", factory = viewModelFactory { initializer { QmsChatViewModel(mid, tid) } })
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val s = vm.state
    LaunchedEffect((s as? Load.Data)?.value?.size) {
        val n = (s as? Load.Data)?.value?.size ?: 0
        if (n > 0) listState.scrollToItem(n - 1)
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
            title = { Text(title, maxLines = 1) },
            actions = {
                IconButton(onClick = vm::load) { Icon(Icons.Filled.Refresh, stringResource(R.string.menu_reload)) }
                IconButton(onClick = { onOpenWeb("https://4pda.to/forum/index.php?act=qms&mid=$mid&t=$tid") }) {
                    Icon(Icons.Filled.Language, stringResource(R.string.open_web))
                }
            },
        )
        when (s) {
            Load.Loading -> Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { LoadingIndicator() }
            is Load.Error -> Box(Modifier.weight(1f)) { ErrorBox(s.message, vm::load) }
            is Load.Data -> LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                var lastDay: String? = null
                items(s.value, key = { it.id }) { m ->
                    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                        if (m.day != null && m.day != lastDay) {
                            Text(m.day, modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 4.dp), style = MaterialTheme.typography.labelSmall)
                        }
                        lastDay = m.day
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.mine) Arrangement.End else Arrangement.Start) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(0.85f),
                                shape = RoundedCornerShape(18.dp),
                                color = if (m.mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (m.mine) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            ) {
                              Column(Modifier.padding(10.dp)) {
                                Row {
                                    Text(m.author, style = MaterialTheme.typography.labelMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Text(m.time, style = MaterialTheme.typography.labelSmall)
                                }
                                Blocks(m.body, Modifier.padding(top = 4.dp))
                              }
                            }
                        }
                    }
                }
            }
        }
        vm.sendError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp)) }
        Surface(tonalElevation = 3.dp) {
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(8.dp), verticalAlignment = Alignment.Bottom) {
                OutlinedTextField(
                    draft, { draft = it }, modifier = Modifier.weight(1f), maxLines = 5,
                    placeholder = { Text(stringResource(R.string.qms_message)) },
                    shape = RoundedCornerShape(24.dp),
                )
                IconButton(enabled = !vm.sending && draft.isNotBlank(), onClick = { vm.send(draft) { draft = "" } }) {
                    Icon(Icons.AutoMirrored.Filled.Send, stringResource(R.string.qms_send))
                }
            }
        }
    }
}

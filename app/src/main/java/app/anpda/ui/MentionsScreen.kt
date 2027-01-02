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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
fun MentionsScreen(onBack: () -> Unit, onOpenLink: (String) -> Unit, vm: MentionsViewModel = viewModel()) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
            title = { Text(stringResource(R.string.profile_mentions)) },
            actions = { IconButton(onClick = vm::load) { Icon(Icons.Filled.Refresh, stringResource(R.string.menu_reload)) } },
        )
        when (val s = vm.state) {
            Load.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator() }
            is Load.Error -> ErrorBox(s.message, vm::load)
            is Load.Data -> if (s.value.items.isEmpty()) Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) {
                Text(stringResource(R.string.mentions_empty), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(s.value.items, key = { it.url }) { m ->
                    Surface(Modifier.fillMaxWidth().clickable { onOpenLink(m.url) }, shape = app.anpda.ui.Look.shape(20), color = MaterialTheme.colorScheme.surfaceContainer) {
                        Column(Modifier.padding(14.dp)) {
                            Text(m.title, style = MaterialTheme.typography.titleSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            if (m.note.isNotEmpty()) Text(m.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

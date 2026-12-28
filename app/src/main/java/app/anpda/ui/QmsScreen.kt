package app.anpda.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.anpda.R
import coil.ImageLoader
import coil.compose.AsyncImage

/** Contacts only for now: a contact opens the real QMS page until the dialog and send flow are built natively. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QmsScreen(onBack: () -> Unit, onOpenWeb: (String) -> Unit, vm: QmsViewModel = viewModel()) {
    val ctx = LocalContext.current
    val loader = remember { ImageLoader.Builder(ctx).okHttpClient(app.anpda.data.Http.client).build() }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
            title = { Text(stringResource(R.string.menu_qms)) },
            actions = {
                IconButton(onClick = vm::load) { Icon(Icons.Filled.Refresh, stringResource(R.string.menu_reload)) }
                IconButton(onClick = { onOpenWeb("https://4pda.to/forum/index.php?act=qms") }) {
                    Icon(Icons.Filled.Language, stringResource(R.string.open_web))
                }
            },
        )
        when (val s = vm.state) {
            Load.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator() }
            is Load.Error -> ErrorBox(s.message, vm::load)
            is Load.Data -> if (s.value.isEmpty()) {
                ErrorBox(stringResource(R.string.qms_empty), vm::load)
            } else LazyColumn(Modifier.fillMaxSize()) {
                items(s.value, key = { it.id }) { c ->
                    ListItem(
                        headlineContent = { Text(c.name) },
                        leadingContent = {
                            AsyncImage(c.avatar, null, imageLoader = loader, modifier = Modifier.size(40.dp).clip(CircleShape))
                        },
                        modifier = Modifier.clickable { onOpenWeb("https://4pda.to/forum/index.php?act=qms&mid=${c.id}") },
                    )
                }
            }
        }
    }
}

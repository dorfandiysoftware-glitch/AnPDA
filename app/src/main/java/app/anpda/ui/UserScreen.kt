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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.anpda.data.UserItem
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserScreen(id: Long, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val vm: UserViewModel = viewModel(key = "u$id", factory = viewModelFactory { initializer { UserViewModel(id) } })
    val loader = rememberImageLoader()
    val s = vm.state
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
            title = { Text((s as? Load.Data)?.value?.name ?: "", maxLines = 1) },
        )
        when (s) {
            Load.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator() }
            is Load.Error -> ErrorBox(s.message, vm::load)
            is Load.Data -> {
                val u = s.value
                LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            u.avatar?.let { AsyncImage(it, null, imageLoader = loader, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.size(104.dp).clip(CircleShape)) }
                            Text(u.name, style = MaterialTheme.typography.headlineSmall)
                            if (u.group.isNotEmpty()) Text(u.group, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            if (u.status.isNotEmpty()) Text(u.status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    items(u.sections) { sec ->
                        Surface(Modifier.fillMaxWidth(), shape = app.anpda.ui.Look.shape(24), color = MaterialTheme.colorScheme.surfaceContainer) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (sec.title.isNotEmpty()) Text(sec.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                sec.items.forEach { it ->
                                    when (it) {
                                        is UserItem.Head -> Text(it.text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
                                        is UserItem.Text -> Text(it.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth())
                                        is UserItem.Link -> Text(it.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth().clickable { onOpen(it.url) }.padding(vertical = 4.dp))
                                        is UserItem.Row -> Column(Modifier.fillMaxWidth().then(if (it.url != null) Modifier.clickable { onOpen(it.url) } else Modifier)) {
                                            Text(it.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (it.value.isNotEmpty()) Text(it.value, style = MaterialTheme.typography.bodyMedium, color = if (it.url != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                                        }
                                        is UserItem.Reward -> Row(Modifier.fillMaxWidth().then(if (it.url != null) Modifier.clickable { onOpen(it.url) } else Modifier).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                            it.image?.let { img -> AsyncImage(img, null, imageLoader = loader, modifier = Modifier.size(56.dp)) }
                                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                                Text(it.title + if (it.count.isNotEmpty()) " ×${it.count}" else "", style = MaterialTheme.typography.titleSmall)
                                                if (it.desc.isNotEmpty()) Text(it.desc, style = MaterialTheme.typography.bodySmall)
                                                if (it.date.isNotEmpty()) Text(it.date, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

package app.anpda.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.anpda.R

private const val F = "https://4pda.to/forum/index.php"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onOpenForums: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenActivity: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenOffline: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenMembers: () -> Unit,
    onOpenForumSettings: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenMentions: () -> Unit,
    onOpenFiles: () -> Unit,
    onOpenLink: (String) -> Unit,
    onSignIn: () -> Unit,
    vm: ProfileViewModel = viewModel(),
) {
    LaunchedEffect(Unit) { vm.load() }
    val s = vm.state
    val info = (s as? Load.Data)?.value
    val uid = info?.uid
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(stringResource(R.string.tab_profile)) })
        when (s) {
            Load.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator() }
            is Load.Error -> ErrorBox(s.message, vm::load)
            is Load.Data -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Surface(shape = app.anpda.ui.Look.shape(28), color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                        Row2(uid, info?.nick, onSignIn = onSignIn)
                    }
                }
                if (uid != null) item {
                    Group {
                        MenuRow(Icons.Filled.Edit, R.string.profile_edit, onEditProfile)
                        MenuRow(Icons.Filled.Edit, R.string.profile_forum_settings, onOpenForumSettings)
                        MenuRow(Icons.Filled.AccountCircle, R.string.profile_view) { onOpenLink("$F?showuser=$uid") }
                    }
                }
                item {
                    Group {
                        MenuRow(Icons.Filled.AlternateEmail, R.string.profile_mentions, onOpenMentions)
                        MenuRow(Icons.Filled.Forum, R.string.menu_forum, onOpenForums)
                        MenuRow(Icons.Filled.Search, R.string.search, onOpenSearch)
                        MenuRow(Icons.Filled.People, R.string.profile_users, onOpenMembers)
                    }
                }
                if (uid != null) item {
                    Group {
                        MenuRow(Icons.Filled.Timeline, R.string.profile_activity) { onOpenActivity(uid) }
                        MenuRow(Icons.Filled.Download, R.string.profile_files, onOpenFiles)
                    }
                }
                item {
                    Group {
                        MenuRow(Icons.Filled.History, R.string.profile_history, onOpenHistory)
                        MenuRow(Icons.Filled.Download, R.string.profile_downloads, onOpenDownloads)
                        MenuRow(Icons.Filled.CloudOff, R.string.profile_offline, onOpenOffline)
                        MenuRow(Icons.Filled.PhoneAndroid, R.string.profile_devdb) { onOpenLink("https://4pda.to/devdb/") }
                    }
                }
                item {
                    Group {
                        MenuRow(Icons.Filled.Settings, R.string.profile_settings, onOpenSettings)
                        if (uid != null) MenuRow(Icons.AutoMirrored.Filled.Logout, R.string.profile_logout) { vm.logout { vm.load() } }
                    }
                }
            }
        }
    }
}

@Composable
private fun Row2(uid: Long?, nick: String?, onSignIn: () -> Unit) {
    Column(Modifier.fillMaxWidth().then(if (uid == null) Modifier.clickable(onClick = onSignIn) else Modifier).padding(20.dp)) {
        Icon(Icons.Filled.AccountCircle, null, Modifier.size(56.dp))
        Text(nick ?: stringResource(if (uid == null) R.string.signed_out else R.string.signed_in), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 8.dp))
        Text(
            if (uid == null) stringResource(R.string.profile_sign_in_hint) else "ID $uid",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun Group(content: @Composable () -> Unit) {
    Surface(shape = app.anpda.ui.Look.shape(24), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column { content() }
    }
}

@Composable
private fun MenuRow(icon: ImageVector, label: Int, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(label)) },
        leadingContent = { Icon(icon, null) },
        colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

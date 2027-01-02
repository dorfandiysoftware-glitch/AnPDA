package app.anpda

import kotlinx.coroutines.launch
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import app.anpda.data.LocalStore
import app.anpda.ui.AnPdaTheme
import app.anpda.ui.ArticleScreen
import app.anpda.ui.AttachmentsScreen
import app.anpda.ui.DevDbScreen
import app.anpda.ui.EditProfileScreen
import app.anpda.ui.glassBackdrop
import app.anpda.ui.MentionsScreen
import app.anpda.ui.ForumSettingsScreen
import app.anpda.ui.MembersScreen
import app.anpda.ui.UserScreen
import app.anpda.ui.DownloadsScreen
import app.anpda.ui.LoginScreen
import app.anpda.ui.OfflineScreen
import app.anpda.ui.BookmarksScreen
import app.anpda.ui.FavoritesScreen
import app.anpda.ui.ForumScreen
import app.anpda.ui.ForumsScreen
import app.anpda.ui.HistoryScreen
import app.anpda.ui.LinkRouter
import app.anpda.ui.LinkTarget
import app.anpda.ui.LocalLinkHandler
import app.anpda.ui.NewsScreen
import app.anpda.ui.ProfileScreen
import app.anpda.ui.QmsChatScreen
import app.anpda.ui.QmsScreen
import app.anpda.ui.QmsThreadsScreen
import app.anpda.ui.SearchScreen
import app.anpda.ui.SettingsScreen
import app.anpda.ui.TopicScreen

enum class Tab(val label: Int, val icon: ImageVector) {
    News(R.string.tab_news, Icons.AutoMirrored.Filled.Article),
    Saved(R.string.tab_saved, Icons.Filled.Star),
    Qms(R.string.tab_qms, Icons.Filled.Mail),
    Bookmarks(R.string.tab_bookmarks, Icons.Filled.Bookmark),
    Replies(R.string.tab_replies, Icons.AutoMirrored.Filled.Reply),
    Profile(R.string.tab_profile, Icons.Filled.Person),
}

sealed interface Screen {
    data object Forums : Screen
    data object Settings : Screen
    data object History : Screen
    data class Activity(val uid: Long) : Screen
    data class Forum(val id: Int) : Screen
    data class Topic(val id: Int, val st: Int? = null, val postId: Long? = null, val view: String? = null) : Screen
    data class QmsThreads(val mid: Long, val name: String) : Screen
    data class QmsChat(val mid: Long, val tid: Long, val title: String) : Screen
    data object Search : Screen
    data class Article(val url: String) : Screen
    data object Offline : Screen
    data object Login : Screen
    data class PostSearch(val url: String) : Screen
    data object Members : Screen
    data object ForumSettings : Screen
    data object EditProfile : Screen
    data object Mentions : Screen
    data object Files : Screen
    data class User(val id: Long) : Screen
    data object Downloads : Screen
    data class DevDb(val url: String) : Screen
}

private const val F = "https://4pda.to/forum/index.php"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val store = remember { LocalStore(applicationContext) }
            var mode by remember { mutableStateOf(store.themeMode) }
            var amoled by remember { mutableStateOf(store.amoled) }
            var dynamic by remember { mutableStateOf(store.dynamicColor) }
            var style by remember { mutableStateOf(store.style) }
            var tab by rememberSaveable { mutableStateOf(Tab.News) }
            val stack = remember { mutableStateListOf<Screen>() }
            // The whole tree is rebuilt when the style changes (shapes are read while composing); navigation state lives outside.
            androidx.compose.runtime.key(style) {
            AnPdaTheme(mode, amoled, dynamic, style) {
                val pop = { stack.removeAt(stack.lastIndex); Unit }
                val top = stack.lastOrNull()

                BackHandler(enabled = top != null) { pop() }
                BackHandler(enabled = top == null && tab != Tab.News) { tab = Tab.News }

                val uriHandler = LocalUriHandler.current
                val route: (String) -> Unit = { url ->
                    when (val t = LinkRouter.route(url)) {
                        is LinkTarget.Topic -> stack += Screen.Topic(t.id, t.st, t.postId, t.view)
                        is LinkTarget.Forum -> stack += Screen.Forum(t.id)
                        is LinkTarget.Article -> stack += Screen.Article(t.url)
                        is LinkTarget.PostSearch -> stack += Screen.PostSearch(t.url)
                        is LinkTarget.User -> stack += Screen.User(t.id)
                        is LinkTarget.DevDb -> stack += Screen.DevDb(t.url)
                        is LinkTarget.Web -> runCatching { uriHandler.openUri(t.url) }
                        is LinkTarget.External -> { if (t.url.startsWith("http")) runCatching { uriHandler.openUri(t.url) } }
                    }
                }
                // Pages the app cannot show natively go to the system browser, and only when the user asks for it.
                val web: (String) -> Unit = { runCatching { uriHandler.openUri(it) } }

                val snackbar = androidx.compose.runtime.remember { androidx.compose.material3.SnackbarHostState() }
                val startedMsg = stringResource(R.string.download_started)
                val openDownloads = stringResource(R.string.download_open_list)
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    app.anpda.data.Downloads.started.collect { name ->
                        snackbar.currentSnackbarData?.dismiss()
                        launch {
                            val r = snackbar.showSnackbar("$startedMsg: $name", actionLabel = openDownloads, withDismissAction = true, duration = androidx.compose.material3.SnackbarDuration.Long)
                            if (r == androidx.compose.material3.SnackbarResult.ActionPerformed && stack.lastOrNull() != Screen.Downloads) stack += Screen.Downloads
                        }
                    }
                }
                val glassRoot = if (style == app.anpda.ui.Style.GLASS) Modifier.glassBackdrop(app.anpda.ui.Look.dark) else Modifier
                Box(Modifier.fillMaxSize().then(glassRoot)) {
                CompositionLocalProvider(LocalLinkHandler provides route) {
                    Scaffold(
                        snackbarHost = { androidx.compose.material3.SnackbarHost(snackbar) },
                        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
                        containerColor = MaterialTheme.colorScheme.background,
                        bottomBar = {
                            if (top == null) NavigationBar {
                                Tab.entries.forEach { t ->
                                    NavigationBarItem(
                                        selected = tab == t,
                                        onClick = { tab = t },
                                        icon = { Icon(t.icon, null) },
                                        label = { Text(stringResource(t.label), maxLines = 1, overflow = TextOverflow.Clip) },
                                        alwaysShowLabel = true,
                                    )
                                }
                            }
                        },
                    ) { inner ->
                        Box(Modifier.fillMaxSize().padding(inner).then(if (top != null) Modifier.navigationBarsPadding() else Modifier).background(MaterialTheme.colorScheme.background)) {
                            when (top) {
                                null -> when (tab) {
                                    Tab.News -> NewsScreen(onOpenArticle = { stack += Screen.Article(it) }, onOpenWeb = web)
                                    Tab.Saved -> FavoritesScreen(onOpenTopic = { stack += Screen.Topic(it) }, onOpenWeb = web)
                                    Tab.Qms -> QmsScreen(onBack = null, onOpenContact = { id, name -> stack += Screen.QmsThreads(id, name) }, onOpenWeb = web)
                                    Tab.Bookmarks -> BookmarksScreen(onOpenLink = route)
                                    Tab.Replies -> SearchScreen(
                                        onBack = null,
                                        onOpenHit = { h -> h.topicId?.let { stack += Screen.Topic(it, postId = h.post.id) } },
                                        fixedUrl = "$F?act=mentions",
                                        title = stringResource(R.string.tab_replies),
                                    )
                                    Tab.Profile -> ProfileScreen(
                                        onOpenForums = { stack += Screen.Forums },
                                        onOpenSearch = { stack += Screen.Search },
                                        onOpenHistory = { stack += Screen.History },
                                        onOpenActivity = { stack += Screen.Activity(it) },
                                                onOpenSettings = { stack += Screen.Settings },
                                        onOpenOffline = { stack += Screen.Offline },
                                        onOpenDownloads = { stack += Screen.Downloads },
                                        onOpenMembers = { stack += Screen.Members },
                                        onOpenForumSettings = { stack += Screen.ForumSettings },
                                        onEditProfile = { stack += Screen.EditProfile },
                                        onOpenMentions = { stack += Screen.Mentions },
                                        onOpenFiles = { stack += Screen.Files },
                                        onOpenLink = route,
                                        onSignIn = { stack += Screen.Login },
                                    )
                                }
                                Screen.Forums -> ForumsScreen(
                                    onBack = pop,
                                    onOpenForum = { stack += Screen.Forum(it) },
                                    onOpenTopic = { stack += Screen.Topic(it) },
                                    onOpenSearch = { stack += Screen.Search },
                                    onOpenWeb = web,
                                )
                                is Screen.Forum -> ForumScreen(
                                    forumId = top.id,
                                    onBack = pop,
                                    onOpenForum = { stack += Screen.Forum(it) },
                                    onOpenTopic = { stack += Screen.Topic(it) },
                                    onOpenWeb = web,
                                )
                                is Screen.Topic -> TopicScreen(
                                    topicId = top.id, startOffset = top.st, postId = top.postId, view = top.view,
                                    onBack = pop, onOpenWeb = web,
                                )
                                is Screen.QmsThreads -> QmsThreadsScreen(
                                    mid = top.mid, name = top.name, onBack = pop,
                                    onOpenThread = { tid, title -> stack += Screen.QmsChat(top.mid, tid, title) },
                                    onOpenWeb = web,
                                )
                                is Screen.QmsChat -> QmsChatScreen(mid = top.mid, tid = top.tid, title = top.title, onBack = pop, onOpenWeb = web)
                                Screen.Search -> SearchScreen(
                                    onBack = pop,
                                    onOpenHit = { h -> h.topicId?.let { stack += Screen.Topic(it, postId = h.post.id) } },
                                )
                                is Screen.Activity -> SearchScreen(
                                    onBack = pop,
                                    onOpenHit = { h -> h.topicId?.let { stack += Screen.Topic(it, postId = h.post.id) } },
                                    fixedUrl = "$F?act=search&username-id=${top.uid}&source=pst&sort=dd&noform=1",
                                    title = stringResource(R.string.profile_activity),
                                )
                                Screen.History -> HistoryScreen(onBack = pop, onOpenLink = route)
                                Screen.Settings -> SettingsScreen(
                                    mode = mode, amoled = amoled, dynamic = dynamic, style = style, store = store,
                                    onStyle = { style = it; store.style = it },
                                    onMode = { mode = it; store.themeMode = it },
                                    onAmoled = { amoled = it; store.amoled = it },
                                    onDynamic = { dynamic = it; store.dynamicColor = it },
                                    onBack = pop,
                                )
                                Screen.Downloads -> DownloadsScreen(onBack = pop)
                                is Screen.User -> UserScreen(id = top.id, onBack = pop, onOpen = route)
                                Screen.Members -> MembersScreen(onBack = pop, onOpenUser = { stack += Screen.User(it) })
                                Screen.ForumSettings -> ForumSettingsScreen(onBack = pop)
                                Screen.EditProfile -> EditProfileScreen(onBack = pop)
                                Screen.Mentions -> MentionsScreen(onBack = pop, onOpenLink = route)
                                Screen.Files -> AttachmentsScreen(onBack = pop, onOpenLink = route)
                                is Screen.PostSearch -> SearchScreen(
                                    onBack = pop,
                                    onOpenHit = { h -> h.topicId?.let { stack += Screen.Topic(it, postId = h.post.id) } },
                                    fixedUrl = top.url,
                                    title = stringResource(R.string.profile_activity),
                                )
                                Screen.Login -> LoginScreen(onBack = pop, onSignedIn = { pop() })
                                is Screen.DevDb -> DevDbScreen(url = top.url, onBack = pop, onOpen = route)
                                is Screen.Article -> ArticleScreen(url = top.url, onBack = pop, onOpenWeb = web)
                                Screen.Offline -> OfflineScreen(onBack = pop, onOpenLink = route)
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

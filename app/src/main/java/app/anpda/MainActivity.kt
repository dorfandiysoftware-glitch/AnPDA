package app.anpda

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.anpda.ui.AnPdaTheme
import app.anpda.ui.BrowserScreen
import app.anpda.ui.ForumScreen
import app.anpda.ui.ForumsScreen
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import app.anpda.ui.LinkRouter
import app.anpda.ui.LinkTarget
import app.anpda.ui.LocalLinkHandler
import app.anpda.ui.QmsChatScreen
import app.anpda.ui.QmsScreen
import app.anpda.ui.QmsThreadsScreen
import app.anpda.ui.SearchScreen
import app.anpda.ui.TopicScreen

sealed interface Screen {
    data object Forums : Screen
    data class Topic(val id: Int, val st: Int? = null, val postId: Long? = null, val view: String? = null) : Screen
    data class QmsThreads(val mid: Long, val name: String) : Screen
    data class QmsChat(val mid: Long, val tid: Long, val title: String) : Screen
    data object Search : Screen
    data class Forum(val id: Int) : Screen
    data object Qms : Screen
    data class Web(val url: String) : Screen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AnPdaTheme {
                val stack = remember { mutableStateListOf<Screen>(Screen.Forums) }
                val top = stack.last()
                BackHandler(enabled = stack.size > 1 && top !is Screen.Web) { stack.removeAt(stack.lastIndex) }
                val uriHandler = LocalUriHandler.current
                val route: (String) -> Unit = { url ->
                    when (val t = LinkRouter.route(url)) {
                        is LinkTarget.Topic -> stack += Screen.Topic(t.id, t.st, t.postId, t.view)
                        is LinkTarget.Forum -> stack += Screen.Forum(t.id)
                        is LinkTarget.Web -> stack += Screen.Web(t.url)
                        is LinkTarget.External -> { if (t.url.startsWith("http")) runCatching { uriHandler.openUri(t.url) } }
                    }
                }
                CompositionLocalProvider(LocalLinkHandler provides route) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
                    when (top) {
                        Screen.Forums -> ForumsScreen(
                            onOpenForum = { stack += Screen.Forum(it) },
                            onOpenTopic = { stack += Screen.Topic(it) },
                            onOpenQms = { stack += Screen.Qms },
                            onOpenSearch = { stack += Screen.Search },
                            onOpenWeb = { stack += Screen.Web(it) },
                        )
                        is Screen.Forum -> ForumScreen(
                            forumId = top.id,
                            onBack = { stack.removeAt(stack.lastIndex) },
                            onOpenForum = { stack += Screen.Forum(it) },
                            onOpenTopic = { stack += Screen.Topic(it) },
                            onOpenWeb = { stack += Screen.Web(it) },
                        )
                        Screen.Qms -> QmsScreen(
                            onBack = { stack.removeAt(stack.lastIndex) },
                            onOpenContact = { id, name -> stack += Screen.QmsThreads(id, name) },
                            onOpenWeb = { stack += Screen.Web(it) },
                        )
                        is Screen.QmsThreads -> QmsThreadsScreen(
                            mid = top.mid, name = top.name,
                            onBack = { stack.removeAt(stack.lastIndex) },
                            onOpenThread = { tid, title -> stack += Screen.QmsChat(top.mid, tid, title) },
                            onOpenWeb = { stack += Screen.Web(it) },
                        )
                        is Screen.QmsChat -> QmsChatScreen(
                            mid = top.mid, tid = top.tid, title = top.title,
                            onBack = { stack.removeAt(stack.lastIndex) },
                            onOpenWeb = { stack += Screen.Web(it) },
                        )
                        Screen.Search -> SearchScreen(
                            onBack = { stack.removeAt(stack.lastIndex) },
                            onOpenHit = { h -> h.topicId?.let { stack += Screen.Topic(it, postId = h.post.id) } },
                        )
                        is Screen.Topic -> TopicScreen(
                            topicId = top.id,
                            startOffset = top.st,
                            postId = top.postId,
                            view = top.view,
                            onBack = { stack.removeAt(stack.lastIndex) },
                            onOpenWeb = { stack += Screen.Web(it) },
                        )
                        is Screen.Web -> BrowserScreen(top.url, onClose = { stack.removeAt(stack.lastIndex) })
                    }
                }
                }
            }
        }
    }
}

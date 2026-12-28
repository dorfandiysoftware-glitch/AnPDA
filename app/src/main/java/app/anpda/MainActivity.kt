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
import app.anpda.ui.ForumsScreen
import app.anpda.ui.TopicScreen

sealed interface Screen {
    data object Forums : Screen
    data class Topic(val id: Int, val st: Int? = null) : Screen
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
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
                    when (top) {
                        Screen.Forums -> ForumsScreen(
                            onOpenTopic = { stack += Screen.Topic(it) },
                            onOpenWeb = { stack += Screen.Web(it) },
                        )
                        is Screen.Topic -> TopicScreen(
                            topicId = top.id,
                            startOffset = top.st,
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

package app.anpda.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.anpda.data.ForumCategory
import app.anpda.data.ForumPage
import app.anpda.data.QmsContact
import app.anpda.data.QmsMessage
import app.anpda.data.QmsThreadRow
import app.anpda.data.SEARCH_PER_PAGE
import app.anpda.data.SearchPage
import app.anpda.data.TOPICS_PER_PAGE
import app.anpda.data.Http
import app.anpda.data.POSTS_PER_PAGE
import app.anpda.data.Parsers
import app.anpda.data.Topic
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Error(val message: String) : Load<Nothing>
    data class Data<T>(val value: T) : Load<T>
}

private const val BASE = "https://4pda.to/forum/index.php"

class ForumsViewModel : ViewModel() {
    var state by mutableStateOf<Load<List<ForumCategory>>>(Load.Loading)
        private set

    init { load() }

    fun load() {
        state = Load.Loading
        viewModelScope.launch {
            state = runCatching { Parsers.forumIndex(Http.document("$BASE?act=idx")) }
                .fold({ if (it.isEmpty()) Load.Error("No forums found on the page") else Load.Data(it) }, { Load.Error(it.message ?: "Error") })
        }
    }
}

class TopicViewModel(private val topicId: Int, private val startOffset: Int?, private val postId: Long? = null, private val view: String? = null) : ViewModel() {
    var state by mutableStateOf<Load<Topic>>(Load.Loading)
        private set
    private var job: Job? = null
    private var postRedirectDone = false

    init { open(startOffset) }

    /** offset = value of `st` (0, 20, 40 ...); null = first unread post (the site picks the page). */
    fun open(offset: Int?) {
        job?.cancel()
        state = Load.Loading
        val url = when {
            offset != null -> "$BASE?showtopic=$topicId&st=$offset"
            postId != null && !postRedirectDone ->
                if (topicId == 0) "$BASE?act=findpost&pid=$postId" else "$BASE?showtopic=$topicId&view=findpost&p=$postId"
            view != null && !postRedirectDone -> "$BASE?showtopic=$topicId&view=$view"
            else -> "$BASE?showtopic=$topicId&view=getnewpost"
        }
        postRedirectDone = true
        job = viewModelScope.launch {
            state = runCatching { Parsers.topic(Http.document(url), topicId) }
                .fold({ Load.Data(it) }, { Load.Error(it.message ?: "Error") })
        }
    }

    fun openPage(page: Int) = open((page - 1) * POSTS_PER_PAGE)
}

class TopicVmFactory(private val id: Int, private val st: Int?, private val postId: Long? = null, private val view: String? = null) : androidx.lifecycle.ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = TopicViewModel(id, st, postId, view) as T
}

class ForumViewModel(private val forumId: Int, startPage: Int) : ViewModel() {
    var state by mutableStateOf<Load<ForumPage>>(Load.Loading)
        private set
    private var job: Job? = null

    init { open(startPage) }

    fun open(page: Int) {
        job?.cancel()
        state = Load.Loading
        val url = "$BASE?showforum=$forumId" + if (page > 1) "&st=${(page - 1) * TOPICS_PER_PAGE}" else ""
        job = viewModelScope.launch {
            state = runCatching { Parsers.forumPage(Http.document(url), forumId) }
                .fold({ Load.Data(it) }, { Load.Error(it.message ?: "Error") })
        }
    }

    fun reload() = open((state as? Load.Data)?.value?.page ?: 1)
}

class ForumVmFactory(private val id: Int) : androidx.lifecycle.ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = ForumViewModel(id, 1) as T
}

class QmsViewModel : ViewModel() {
    var state by mutableStateOf<Load<List<QmsContact>>>(Load.Loading)
        private set

    init { load() }

    fun load() {
        state = Load.Loading
        viewModelScope.launch {
            state = runCatching { Parsers.qmsContacts(Http.document("$BASE?act=qms")) }
                .fold({ Load.Data(it) }, { Load.Error(it.message ?: "Error") })
        }
    }
}

class QmsThreadsViewModel(private val mid: Long) : ViewModel() {
    var state by mutableStateOf<Load<List<QmsThreadRow>>>(Load.Loading)
        private set
    var sending by mutableStateOf(false)
        private set
    var sendError by mutableStateOf<String?>(null)
        private set

    init { load() }

    fun load() {
        state = Load.Loading
        viewModelScope.launch {
            state = runCatching { Parsers.qmsThreads(Http.document("$BASE?act=qms&mid=$mid")) }
                .fold({ Load.Data(it) }, { Load.Error(it.message ?: "Error") })
        }
    }

    fun create(title: String, message: String, done: () -> Unit) {
        if (sending || title.isBlank() || message.isBlank()) return
        sending = true; sendError = null
        viewModelScope.launch {
            runCatching {
                Http.post("$BASE?act=qms&mid=$mid", mapOf("action" to "create-thread", "title" to title.trim(), "message" to message.trim(), "attaches" to ""))
            }.onSuccess { done(); load() }.onFailure { sendError = it.message ?: "Error" }
            sending = false
        }
    }
}

class QmsChatViewModel(private val mid: Long, private val tid: Long) : ViewModel() {
    var state by mutableStateOf<Load<List<QmsMessage>>>(Load.Loading)
        private set
    var sending by mutableStateOf(false)
        private set
    var sendError by mutableStateOf<String?>(null)
        private set

    init { load() }

    fun load() {
        if (state !is Load.Data) state = Load.Loading
        viewModelScope.launch {
            state = runCatching { Parsers.qmsMessages(Http.document("$BASE?act=qms&mid=$mid&t=$tid")) }
                .fold({ Load.Data(it) }, { Load.Error(it.message ?: "Error") })
        }
    }

    fun send(text: String, done: () -> Unit) {
        if (sending || text.isBlank()) return
        sending = true; sendError = null
        viewModelScope.launch {
            runCatching {
                Http.post("$BASE?act=qms&mid=$mid&t=$tid", mapOf("action" to "send-message", "mid" to mid.toString(), "t" to tid.toString(), "message" to text.trim(), "attaches" to ""))
            }.onSuccess { done(); load() }.onFailure { sendError = it.message ?: "Error" }
            sending = false
        }
    }
}

class SearchViewModel : ViewModel() {
    var query by mutableStateOf("")
    var state by mutableStateOf<Load<SearchPage>?>(null)
        private set
    private var job: Job? = null
    private var lastQuery = ""

    fun submit() {
        val q = query.trim()
        if (q.isEmpty()) return
        lastQuery = q
        open(1)
    }

    fun open(page: Int) {
        job?.cancel()
        state = Load.Loading
        val q = java.net.URLEncoder.encode(lastQuery, "windows-1251")
        val url = "$BASE?act=search&source=all&result=posts&sort=rel&subforums=1&query=$q" + if (page > 1) "&st=${(page - 1) * SEARCH_PER_PAGE}" else ""
        job = viewModelScope.launch {
            state = runCatching { Parsers.search(Http.document(url)) }
                .fold({ Load.Data(it) }, { Load.Error(it.message ?: "Error") })
        }
    }
}

package app.anpda.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.anpda.data.ForumCategory
import app.anpda.data.ForumPage
import app.anpda.data.QmsContact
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

class TopicViewModel(private val topicId: Int, private val startOffset: Int?) : ViewModel() {
    var state by mutableStateOf<Load<Topic>>(Load.Loading)
        private set
    private var job: Job? = null

    init { open(startOffset) }

    /** offset = value of `st` (0, 20, 40 ...); null = first unread post (the site picks the page). */
    fun open(offset: Int?) {
        job?.cancel()
        state = Load.Loading
        val url = if (offset == null) "$BASE?showtopic=$topicId&view=getnewpost" else "$BASE?showtopic=$topicId&st=$offset"
        job = viewModelScope.launch {
            state = runCatching { Parsers.topic(Http.document(url), topicId) }
                .fold({ Load.Data(it) }, { Load.Error(it.message ?: "Error") })
        }
    }

    fun openPage(page: Int) = open((page - 1) * POSTS_PER_PAGE)
}

class TopicVmFactory(private val id: Int, private val st: Int?) : androidx.lifecycle.ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = TopicViewModel(id, st) as T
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

package app.anpda.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.anpda.data.ForumCategory
import app.anpda.data.FavoritesPage
import app.anpda.data.ForumPage
import app.anpda.data.NewsItem
import app.anpda.data.QmsContact
import app.anpda.data.QmsMessage
import app.anpda.data.QmsThreadRow
import app.anpda.data.SEARCH_PER_PAGE
import app.anpda.data.SearchPage
import app.anpda.data.TOPICS_PER_PAGE
import app.anpda.data.Http
import app.anpda.data.Session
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
            state = runCatching { Parsers.topic(Http.document(url), topicId).also { if (it.posts.isEmpty()) error("No posts found on this page") } }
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
    private var fixedUrl: String? = null

    /** For list pages that are not a text search (mentions, my replies). */
    fun openFixed(url: String) {
        if (fixedUrl == url && state is Load.Data) return
        fixedUrl = url
        open(1)
    }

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
        val paging = if (page > 1) "&st=${(page - 1) * SEARCH_PER_PAGE}" else ""
        val url = fixedUrl?.let { it + paging } ?: ("$BASE?act=search&source=all&result=posts&sort=rel&subforums=1&query=$q" + paging)
        job = viewModelScope.launch {
            state = runCatching { Parsers.search(Http.document(url)) }
                .fold({ Load.Data(it) }, { Load.Error(it.message ?: "Error") })
        }
    }
}

enum class NewsFilter { All, Unread, Read }

/** Site sections that list articles in the same way as the front page ("" is the front page). */
enum class NewsSection(val path: String) { Front(""), Reviews("reviews"), Games("games"), Articles("articles"), Software("software") }

class NewsViewModel : ViewModel() {
    var filter by mutableStateOf(NewsFilter.All)
    var section by mutableStateOf(NewsSection.Front)
        private set

    fun pick(s: NewsSection) { if (s != section) { section = s; refresh() } }

    private fun pageUrl(n: Int) = when {
        section.path.isEmpty() -> if (n == 1) "https://4pda.to/" else "https://4pda.to/page/$n/"
        else -> if (n == 1) "https://4pda.to/${section.path}/" else "https://4pda.to/${section.path}/page/$n/"
    }

    var items by mutableStateOf<List<NewsItem>>(emptyList())
        private set
    var state by mutableStateOf<Load<Unit>>(Load.Loading)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    private var page = 0
    private var pages = 1

    init { refresh() }

    fun refresh() {
        page = 0; pages = 1; items = emptyList(); state = Load.Loading
        loadNext()
    }

    fun loadNext() {
        if (loadingMore || (page >= pages && page != 0)) return
        loadingMore = true
        val next = page + 1
        viewModelScope.launch {
            runCatching { Parsers.news(Http.document(pageUrl(next))) }
                .onSuccess { r ->
                    page = next; pages = r.pages
                    items = (items + r.items).distinctBy { it.url }
                    state = if (items.isEmpty()) Load.Error("No news found on the page") else Load.Data(Unit)
                }
                .onFailure { if (items.isEmpty()) state = Load.Error(it.message ?: "Error") }
            loadingMore = false
        }
    }
}

class FavoritesViewModel : ViewModel() {
    var state by mutableStateOf<Load<FavoritesPage>>(Load.Loading)
        private set

    init { load() }

    fun load() {
        state = Load.Loading
        viewModelScope.launch {
            state = runCatching { Parsers.favorites(Http.document("$BASE?act=fav")) }
                .fold({ Load.Data(it) }, { Load.Error(it.message ?: "Error") })
        }
    }
}

/** The sign-in cookie carries the numeric member id; only that id is read, never the session value. */
private fun memberIdFromCookie(): Long? = Session.memberId()

data class ProfileInfo(val uid: Long?, val nick: String?, val logoutUrl: String?)

class ProfileViewModel : ViewModel() {
    var state by mutableStateOf<Load<ProfileInfo>>(Load.Loading)
        private set

    init { load() }

    fun load() {
        state = Load.Loading
        viewModelScope.launch {
            state = runCatching {
                val idx = Http.document("$BASE?act=idx")
                val uid = Parsers.currentUserId(idx) ?: memberIdFromCookie()
                val nick = uid?.let { runCatching { Http.document("$BASE?showuser=$it").title().removeSuffix(" - 4PDA").trim() }.getOrNull() }
                ProfileInfo(uid, nick, Parsers.logoutUrl(idx))
            }.fold({ Load.Data(it) }, { Load.Error(it.message ?: "Error") })
        }
    }

    /** Ends the server session when the logout link is known, then always clears local cookies and site data. */
    fun logout(done: () -> Unit) {
        val url = (state as? Load.Data)?.value?.logoutUrl
        viewModelScope.launch {
            if (url != null) runCatching { Http.document(url) }
            Session.clear()
            done()
        }
    }
}

class ArticleViewModel(private val url: String) : ViewModel() {
    var state by mutableStateOf<Load<app.anpda.data.Article>>(Load.Loading)
        private set

    init { load() }

    fun load() {
        state = Load.Loading
        viewModelScope.launch {
            state = runCatching { Parsers.article(Http.document(url)) ?: error("Could not read the article") }
                .fold({ Load.Data(it) }, { Load.Error(it.message ?: "Error") })
        }
    }
}

class DevDbViewModel(private val url: String) : ViewModel() {
    var state by mutableStateOf<Load<app.anpda.data.DevPage>>(Load.Loading)
        private set
    /** The page as the app received it (before any script runs), for the "save sample" diagnostic. */
    var raw: org.jsoup.nodes.Document? = null
        private set

    init { load() }

    fun load() {
        state = Load.Loading
        viewModelScope.launch {
            state = runCatching { Http.document(url).also { raw = it }.let { Parsers.devdb(it) ?: error("unsupported") } }
                .fold({ Load.Data(it) }, { Load.Error(it.message ?: "Error") })
        }
    }
}

class LoginViewModel : ViewModel() {
    var form by mutableStateOf<Load<app.anpda.data.LoginForm>>(Load.Loading)
        private set
    var captcha by mutableStateOf<android.graphics.Bitmap?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set

    init { reload() }

    fun reload() {
        form = Load.Loading
        captcha = null
        viewModelScope.launch {
            form = runCatching {
                val f = Parsers.loginForm(Http.document("https://4pda.to/forum/index.php?act=auth")) ?: error("Sign-in form not found")
                f.captchaUrl?.let { u ->
                    val b = Http.bytes(u)
                    captcha = android.graphics.BitmapFactory.decodeByteArray(b, 0, b.size)
                }
                f
            }.fold({ Load.Data(it) }, { Load.Error(it.message ?: "Error") })
        }
    }

    fun submit(login: String, password: String, answer: String, remember: Boolean, hidden: Boolean, done: () -> Unit) {
        val f = (form as? Load.Data)?.value ?: return
        busy = true; failed = false
        viewModelScope.launch {
            val ok = runCatching {
                val fields = LinkedHashMap<String, String>(f.hidden)
                fields["login"] = login; fields["password"] = password; fields["captcha"] = answer
                if (remember) fields["remember"] = "1"
                if (hidden) fields["hidden"] = "1"
                Http.login(fields)
            }.getOrDefault(false)
            busy = false
            if (ok) done() else { failed = true; reload() }
        }
    }
}

class UserViewModel(private val id: Long) : ViewModel() {
    var state by mutableStateOf<Load<app.anpda.data.UserProfile>>(Load.Loading)
        private set

    init { load() }

    fun load() {
        state = Load.Loading
        viewModelScope.launch {
            state = runCatching { (Parsers.userProfile(Http.document("$BASE?showuser=$id")) ?: error("Profile not found")).also { app.anpda.data.Avatars.remember(id, it.avatar) } }
                .fold({ Load.Data(it) }, { Load.Error(it.message ?: "Error") })
        }
    }
}

class MembersViewModel : ViewModel() {
    var query by mutableStateOf("")
    var state by mutableStateOf<Load<app.anpda.data.MembersPage>>(Load.Loading)
        private set
    private var last = ""

    init { open(1) }

    fun submit() { last = query.trim(); open(1) }

    fun open(page: Int) {
        state = Load.Loading
        val name = java.net.URLEncoder.encode(last, "windows-1251")
        val url = "$BASE?act=members&sort_key=name&sort_order=asc&max_results=20&name_box=begins&name=$name" + if (page > 1) "&st=${(page - 1) * 20}" else ""
        viewModelScope.launch {
            state = runCatching { Parsers.members(Http.document(url)) }.fold({ Load.Data(it) }, { Load.Error(it.message ?: "Error") })
        }
    }
}

class ForumSettingsViewModel : ViewModel() {
    var state by mutableStateOf<Load<app.anpda.data.SettingsForm>>(Load.Loading)
        private set
    val values = mutableStateMapOf<String, String>()
    var saving by mutableStateOf(false)
        private set
    var result by mutableStateOf<Boolean?>(null)

    init { load() }

    fun load() {
        state = Load.Loading
        viewModelScope.launch {
            state = runCatching {
                Parsers.settingsForm(Http.document("$BASE?act=usercp&action=forum-settings"))?.also { f -> f.fields.forEach { values[it.name] = it.value } } ?: error("Settings form not found (sign in first)")
            }.fold({ Load.Data(it) }, { Load.Error(it.message ?: "Error") })
        }
    }

    fun save() {
        val f = (state as? Load.Data)?.value ?: return
        saving = true
        viewModelScope.launch {
            val body = LinkedHashMap<String, String>()
            f.fields.forEach { fld ->
                val v = values[fld.name] ?: fld.value
                if (fld.check) { if (v == "1") body[fld.name] = fld.submit } else body[fld.name] = v
            }
            result = runCatching { Http.post(f.action, body) }.isSuccess
            saving = false
        }
    }
}

class EditProfileViewModel : ViewModel() {
    var state by mutableStateOf<Load<app.anpda.data.SettingsForm>>(Load.Loading)
        private set
    val values = mutableStateMapOf<String, String>()
    var saving by mutableStateOf(false)
        private set
    var result by mutableStateOf<Boolean?>(null)

    init { load() }

    fun load() {
        state = Load.Loading
        viewModelScope.launch {
            state = runCatching {
                val id = app.anpda.data.Session.memberId() ?: error("Sign in first")
                Parsers.profileEditForm(Http.document("$BASE?showuser=$id&action=edit"))?.also { f -> f.fields.forEach { values[it.name] = it.value } } ?: error("Profile form not found (sign in first)")
            }.fold({ Load.Data(it) }, { Load.Error(it.message ?: "Error") })
        }
    }

    fun save() {
        val f = (state as? Load.Data)?.value ?: return
        saving = true
        viewModelScope.launch {
            val body = LinkedHashMap<String, String>()
            f.fields.forEach { body[it.name] = values[it.name] ?: it.value }
            result = runCatching { Http.post(f.action, body) }.isSuccess
            saving = false
        }
    }
}

class MentionsViewModel : ViewModel() {
    var state by mutableStateOf<Load<app.anpda.data.MentionsPage>>(Load.Loading)
        private set

    init { load() }

    fun load() {
        state = Load.Loading
        viewModelScope.launch {
            state = runCatching { Parsers.mentions(Http.document("$BASE?act=mentions")) }.fold({ Load.Data(it) }, { Load.Error(it.message ?: "Error") })
        }
    }
}

class AttachmentsViewModel : ViewModel() {
    var state by mutableStateOf<Load<List<app.anpda.data.AttachRow>>>(Load.Loading)
        private set

    init { load() }

    fun load() {
        state = Load.Loading
        viewModelScope.launch {
            state = runCatching { Parsers.attachments(Http.document("$BASE?act=attach&code=showuser")) }.fold({ Load.Data(it) }, { Load.Error(it.message ?: "Error") })
        }
    }
}

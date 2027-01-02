package app.anpda.data

data class ForumRow(
    val id: Int,
    val title: String,
    val lastTopicId: Int?,
    val lastTopicTitle: String?,
    val lastDate: String?,
    val lastUser: String?,
)

data class ForumCategory(val id: Int, val title: String, val forums: List<ForumRow>)

data class Span(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false,
    val color: Long? = null, // 0xAARRGGBB
    val link: String? = null,
)

sealed interface Block {
    data class Paragraph(val spans: List<Span>) : Block
    data class Image(val url: String, val fullUrl: String? = null) : Block
    data class File(val name: String, val url: String) : Block
    data class Quote(val title: String, val body: List<Block>) : Block
    data class Spoiler(val title: String, val body: List<Block>) : Block
    data class Code(val text: String) : Block
}

data class Post(
    val id: Long,
    val number: String,
    val date: String,
    val author: String,
    val authorId: Long?,
    val group: String,
    val rep: String?,
    val body: List<Block>,
)

data class Topic(
    val id: Int,
    val title: String,
    val page: Int,
    val pages: Int,
    val posts: List<Post>,
    /** Post the site redirected to (…#entryNNN), if any. */
    val anchorPostId: Long? = null,
)

const val POSTS_PER_PAGE = 20

data class TopicRow(
    val id: Int,
    val title: String,
    val description: String?,
    val author: String?,
    val lastUser: String?,
    val lastDate: String?,
)

data class ForumPage(
    val id: Int,
    val title: String,
    val subforums: List<ForumRow>,
    val topics: List<TopicRow>,
    val page: Int,
    val pages: Int,
)

data class QmsContact(val id: Long, val name: String, val avatar: String?)

const val TOPICS_PER_PAGE = 30

data class QmsThreadRow(val id: Long, val title: String, val date: String?)

data class QmsMessage(
    val id: Long,
    val mine: Boolean,
    val author: String,
    val time: String,
    val day: String?,
    val unread: Boolean,
    val body: List<Block>,
)

data class SearchHit(val topicId: Int?, val topicTitle: String, val post: Post)

data class SearchPage(val hits: List<SearchHit>, val page: Int, val pages: Int)

const val SEARCH_PER_PAGE = 20

data class NewsItem(
    val title: String,
    val url: String,
    val summary: String,
    val image: String?,
    val date: String,
    val author: String,
    val comments: String?,
)

data class NewsPage(val items: List<NewsItem>, val page: Int, val pages: Int)

data class FavoritesPage(val topics: List<TopicRow>, val empty: Boolean)

data class BookmarkEntry(val title: String, val url: String, val time: Long)

data class NewsComment(
    val id: Long,
    val level: Int,
    val author: String,
    val date: String,
    val karma: String?,
    val avatar: String?,
    val body: List<Block>,
)

data class Article(
    val title: String,
    val date: String,
    val commentCount: String?,
    val lead: String,
    val body: List<Block>,
    val source: String?,
    val comments: List<NewsComment>,
)

data class OfflineEntry(val url: String, val title: String, val time: Long, val size: Long, val charset: String)

data class DevCategory(val title: String, val subtitle: String, val count: String, val url: String, val image: String?)
data class DevBrand(val name: String, val count: String, val url: String)
data class DevDevice(val name: String, val url: String, val image: String?, val specs: List<Pair<String, String>>)
data class DevPage(
    val title: String,
    val crumbs: List<Pair<String, String>>,
    val categories: List<DevCategory>,
    val brands: List<DevBrand>,
    val devices: List<DevDevice>,
    val actual: String?,
    val total: String?,
    val allUrl: String?,
    val detail: DevDetail? = null,
)

data class LoginForm(val hidden: Map<String, String>, val captchaUrl: String?)
data class DevSpecGroup(val title: String, val rows: List<Pair<String, String>>)
data class DevLink(val title: String, val url: String, val date: String, val desc: String)
data class DevTab(val id: String, val label: String, val items: List<DevLink>, val reviews: DevReviews? = null)
data class DevDetail(val brand: String, val model: String, val images: List<String>, val groups: List<DevSpecGroup>, val tabs: List<DevTab>)

data class DevReview(val author: String, val authorUrl: String?, val date: String, val score: String, val text: String, val likes: String, val dislikes: String, val ratings: List<Pair<String, String>>)
data class DevReviews(val score: String, val verdict: String, val total: String, val items: List<DevReview>)
sealed interface UserItem {
    data class Row(val label: String, val value: String, val url: String?) : UserItem
    data class Head(val text: String) : UserItem
    data class Link(val text: String, val url: String) : UserItem
    data class Text(val text: String) : UserItem
    data class Reward(val title: String, val desc: String, val date: String, val count: String, val image: String?, val url: String?) : UserItem
}
data class UserSection(val title: String, val items: List<UserItem>)
data class UserProfile(val name: String, val avatar: String?, val group: String, val status: String, val sections: List<UserSection>)

data class MemberRow(val id: Long, val name: String, val lines: List<String>)
data class MembersPage(val rows: List<MemberRow>, val page: Int, val pages: Int)
data class FormOption(val value: String, val label: String)
data class FormField(val name: String, val check: Boolean, val label: String, val desc: String, val options: List<FormOption>, val value: String, val submit: String)
data class SettingsForm(val action: String, val fields: List<FormField>)
data class AttachRow(val name: String, val url: String, val size: String, val place: String, val placeUrl: String?)

data class MentionRow(val title: String, val url: String, val note: String)
data class MentionsPage(val items: List<MentionRow>, val emptyText: String?)

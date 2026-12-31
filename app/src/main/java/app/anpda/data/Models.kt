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

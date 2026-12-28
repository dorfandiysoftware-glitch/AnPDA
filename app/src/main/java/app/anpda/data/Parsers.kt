package app.anpda.data

import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

/** Parsers for 4pda.to forum pages. Written against real page samples; see app/src/test. */
object Parsers {
    private val forumId = Regex("showforum=(\\d+)")
    private val topicId = Regex("showtopic=(\\d+)")
    private val userId = Regex("showuser=(\\d+)")
    private val pagesRe = Regex("(\\d+)\\s")

    fun forumIndex(doc: Document): List<ForumCategory> {
        val out = mutableListOf<ForumCategory>()
        // Each category appears twice: a collapsed copy (fc_) and the expanded one (fo_). Only fo_ has the rows.
        for (cat in doc.select("div[id^=fo_]")) {
            val id = cat.id().removePrefix("fo_").toIntOrNull() ?: continue
            val title = cat.selectFirst(".cat_name a[href*=showforum]")?.text()?.trim().orEmpty()
            val rows = cat.select(".board_forum_row").mapNotNull { row(it) }
            if (rows.isNotEmpty()) out += ForumCategory(id, title, rows)
        }
        return out
    }

    private fun row(r: Element): ForumRow? {
        val nameLink = r.select(".board_forum_name a[href*=showforum]").firstOrNull { !it.hasClass("forum_img_with_link") } ?: return null
        val id = forumId.find(nameLink.attr("href"))?.groupValues?.get(1)?.toIntOrNull() ?: return null
        val last = r.selectFirst(".board-forum-lastpost a[href*=getnewpost]")
        val dateEl = r.selectFirst(".board_forum_date")
        return ForumRow(
            id = id,
            title = nameLink.text().trim(),
            lastTopicId = last?.attr("href")?.let { topicId.find(it)?.groupValues?.get(1)?.toIntOrNull() },
            lastTopicTitle = last?.text()?.trim(),
            lastDate = dateEl?.ownText()?.trim()?.ifEmpty { null },
            lastUser = dateEl?.selectFirst("a")?.text()?.trim(),
        )
    }

    fun topic(doc: Document, requestedId: Int): Topic {
        val title = doc.selectFirst(".topic_title_post")?.let { t ->
            t.childNodes().firstOrNull()?.let { (it as? org.jsoup.nodes.TextNode)?.text() }
        }?.trim().orEmpty().ifEmpty { doc.title().removeSuffix(" - 4PDA") }
        val pag = doc.selectFirst(".pagination")
        val current = pag?.selectFirst(".pagecurrent")?.text()?.trim()?.toIntOrNull() ?: 1
        val total = pag?.selectFirst("a[onclick*=prompt]")?.text()?.let { pagesRe.find(it)?.groupValues?.get(1)?.toIntOrNull() }
            ?: pag?.select("a, .pagecurrent")?.mapNotNull { it.text().trim().toIntOrNull() }?.maxOrNull()
            ?: 1
        val posts = doc.select("div[data-post]").mapNotNull { post(it) }
        return Topic(requestedId, title, current, maxOf(total, current), posts)
    }

    private fun post(p: Element): Post? {
        val id = p.attr("data-post").toLongOrNull() ?: return null
        val dateEl = p.selectFirst(".post_date")
        val date = dateEl?.text()?.substringBefore('|')?.trim().orEmpty()
        val number = dateEl?.selectFirst("a")?.text()?.trim().orEmpty()
        val nick = p.selectFirst(".post_nick a[href*=showuser]")
        val body = p.selectFirst(".post_body") ?: return null
        return Post(
            id = id,
            number = number,
            date = date,
            author = nick?.ownText()?.trim().orEmpty(),
            authorId = nick?.attr("href")?.let { userId.find(it)?.groupValues?.get(1)?.toLongOrNull() },
            group = p.selectFirst(".post_user_info")?.text()?.trim().orEmpty(),
            rep = p.selectFirst("[data-member-rep]")?.text()?.trim(),
            body = BodyParser.parse(body),
        )
    }
}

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
        val (current, total) = pageInfo(doc)
        val posts = doc.select("div[data-post]").mapNotNull { post(it) }
        val anchor = Regex("#entry(\\d+)").find(doc.location())?.groupValues?.get(1)?.toLongOrNull()
        return Topic(requestedId, title, current, total, posts, anchor)
    }

    private fun post(p: Element): Post? {
        val id = p.attr("data-post").toLongOrNull() ?: return null
        val dateEl = p.selectFirst(".post_date")
        val date = dateEl?.text()?.substringBefore('|')?.trim().orEmpty()
        val number = dateEl?.selectFirst("a")?.text()?.trim().orEmpty()
        // The name link; the drop-down's own "Профиль" entry also points to showuser, so skip anything inside the menu.
        val nick = p.select(".post_nick a[href*=showuser]").firstOrNull { a -> a.parents().none { it.hasClass("dropdown-menu") } && a.text().isNotBlank() }
            ?: p.selectFirst(".post_nick a[href*=showuser]")
        val body = p.selectFirst(".post_body") ?: return null
        return Post(
            id = id,
            number = number,
            date = date,
            author = (nick?.ownText()?.trim()?.ifEmpty { null } ?: nick?.text()?.trim() ?: p.selectFirst(".post_nick")?.text()?.trim()).orEmpty(),
            authorId = nick?.attr("href")?.let { userId.find(it)?.groupValues?.get(1)?.toLongOrNull() },
            group = p.selectFirst(".post_user_info")?.text()?.trim().orEmpty(),
            rep = p.selectFirst("[data-member-rep]")?.text()?.trim(),
            body = BodyParser.parse(body),
        )
    }

    private fun pageInfo(doc: Document): Pair<Int, Int> {
        val pag = doc.selectFirst(".pagination")
        val current = pag?.selectFirst(".pagecurrent")?.text()?.trim()?.toIntOrNull() ?: 1
        val total = pag?.selectFirst("a[onclick*=prompt]")?.text()?.let { pagesRe.find(it)?.groupValues?.get(1)?.toIntOrNull() }
            ?: pag?.select("a, .pagecurrent")?.mapNotNull { it.text().trim().toIntOrNull() }?.maxOrNull()
            ?: 1
        return current to maxOf(total, current)
    }

    /** A forum section page (showforum=): sub-forums, then the topic list. */
    fun forumPage(doc: Document, requestedId: Int): ForumPage {
        val title = doc.selectFirst("div.cat_name")?.text()?.trim().orEmpty().ifEmpty { doc.title().removeSuffix(" - 4PDA") }
        val subs = doc.select(".board_forum_row").mapNotNull { row(it) }
        val topics = doc.select("div[data-topic]").mapNotNull { topicRow(it) }
        val (page, pages) = pageInfo(doc)
        return ForumPage(requestedId, title, subs, topics, page, pages)
    }

    private fun topicRow(t: Element): TopicRow? {
        val id = t.attr("data-topic").toIntOrNull() ?: return null
        val link = t.select(".topic_title a[href*=showtopic]").firstOrNull { !it.hasAttr("onclick") && !it.attr("href").contains("st=") } ?: return null
        val body = t.selectFirst(".topic_body")
        val descs = body?.select(".topic_desc").orEmpty()
        val authorSpan = descs.firstOrNull { it.text().startsWith("автор") }
        val desc = descs.firstOrNull { it !== authorSpan }?.text()?.trim()?.ifEmpty { null }
        val lastUser = body?.select("a[href*=showuser]")?.lastOrNull { a -> authorSpan == null || a.parents().none { it === authorSpan } }
        return TopicRow(
            id = id,
            title = link.text().trim(),
            description = desc,
            author = authorSpan?.selectFirst("a")?.text()?.trim(),
            lastUser = lastUser?.text()?.trim(),
            lastDate = body?.ownText()?.trim()?.ifEmpty { null },
        )
    }

    /** QMS contact list (act=qms). */
    fun qmsContacts(doc: Document): List<QmsContact> = doc.select("a.list-group-item[data-member-id]").mapNotNull { a ->
        val id = a.attr("data-member-id").toLongOrNull() ?: return@mapNotNull null
        val img = a.selectFirst("img.avatar")
        val name = img?.attr("title")?.ifBlank { null } ?: a.selectFirst("span.text-overflow")?.text()?.trim() ?: return@mapNotNull null
        QmsContact(id, name, img?.absUrl("src")?.ifEmpty { null })
    }

    /** Threads of one QMS contact (act=qms&mid=). */
    fun qmsThreads(doc: Document): List<QmsThreadRow> = doc.select("a.list-group-item[data-thread-id]").mapNotNull { a ->
        val id = a.attr("data-thread-id").toLongOrNull() ?: return@mapNotNull null
        val date = a.selectFirst(".bage")?.text()?.trim()?.ifEmpty { null }
        val c = a.clone(); c.select(".bage, label").remove()
        QmsThreadRow(id, c.text().trim(), date)
    }

    /** Messages of one QMS thread (act=qms&mid=&t=), oldest first. */
    fun qmsMessages(doc: Document): List<QmsMessage> {
        var day: String? = null
        val out = mutableListOf<QmsMessage>()
        for (el in doc.select("div.date, div.list-group-item[data-message-id]")) {
            if (el.hasClass("date")) { day = el.text().trim().ifEmpty { null }; continue }
            val id = el.attr("data-message-id").toLongOrNull() ?: continue
            val content = el.selectFirst(".msg-content") ?: continue
            out += QmsMessage(
                id = id,
                mine = el.hasClass("our-message"),
                author = el.selectFirst("strong")?.text()?.trim().orEmpty(),
                time = el.selectFirst(".time")?.text()?.trim().orEmpty(),
                day = day,
                unread = el.attr("data-unread-status") == "1",
                body = BodyParser.parse(content),
            )
        }
        return out
    }

    /** Search results (act=search&result=posts): every hit is a post preceded by its topic's title bar. */
    fun search(doc: Document): SearchPage {
        val hits = doc.select("div[data-post]").mapNotNull { p ->
            val post = post(p) ?: return@mapNotNull null
            val head = p.previousElementSibling()?.takeIf { it.hasClass("cat_name") || it.hasClass("topic_title_post") }
            val link = head?.selectFirst("a[href*=showtopic]")
            SearchHit(
                topicId = link?.attr("href")?.let { topicId.find(it)?.groupValues?.get(1)?.toIntOrNull() },
                topicTitle = head?.text()?.trim().orEmpty(),
                post = post.copy(number = ""),
            )
        }
        val (page, pages) = pageInfo(doc)
        return SearchPage(hits, page, pages)
    }

    /** News list on the 4pda.to front page (and /page/N/). Class names there are obfuscated, so only stable markers are used. */
    fun news(doc: Document): NewsPage {
        val items = doc.select("article[itemtype*=Article]").mapNotNull { a ->
            val link = a.selectFirst("h2.list-post-title a[itemprop=url]") ?: return@mapNotNull null
            val url = link.absUrl("href").ifEmpty { link.attr("href") }
            if (url.isEmpty()) return@mapNotNull null
            NewsItem(
                title = link.attr("title").ifBlank { link.text() }.trim(),
                url = url,
                summary = a.selectFirst("div[itemprop=description]")?.text()?.trim().orEmpty().take(300),
                image = a.selectFirst("img[itemprop=image]")?.let { it.absUrl("src").ifEmpty { null } },
                date = a.selectFirst("em.date")?.text()?.trim().orEmpty(),
                author = a.selectFirst("span.autor")?.text()?.trim().orEmpty(),
                comments = a.selectFirst("a.v-count")?.text()?.trim()?.ifEmpty { null },
            )
        }.distinctBy { it.url }
        val nav = doc.selectFirst("ul.page-nav")
        val current = nav?.selectFirst("li.active")?.text()?.trim()?.toIntOrNull() ?: 1
        val total = nav?.select("a")?.mapNotNull { it.text().trim().toIntOrNull() }?.maxOrNull() ?: current
        return NewsPage(items, current, maxOf(total, current))
    }

    /** Favorites / subscriptions (act=fav). Rows are assumed to use the same markup as a forum topic list. */
    fun favorites(doc: Document): FavoritesPage {
        val topics = doc.select("div[data-topic]").mapNotNull { topicRow(it) }
        val empty = doc.body().text().contains("нет избранных")
        return FavoritesPage(topics, empty)
    }

    /** Id of the signed-in user, read from the forum header's "my profile" link. */
    fun currentUserId(doc: Document): Long? =
        doc.selectFirst("a[title=Перейти в свой профиль]")?.attr("href")?.let { userId.find(it)?.groupValues?.get(1)?.toLongOrNull() }

    fun logoutUrl(doc: Document): String? =
        doc.selectFirst("a[title=Выход]")?.let { it.absUrl("href").ifEmpty { it.attr("href") } }?.ifEmpty { null }

    /** A news article page (4pda.to/YYYY/MM/DD/ID/...): text blocks and the flattened comment tree. */
    fun article(doc: Document): Article? {
        val art = doc.selectFirst("div.article") ?: return null
        val header = art.selectFirst("> .article-header")
        val title = header?.selectFirst("h1")?.text()?.trim().orEmpty().ifEmpty { doc.title().removeSuffix(" - 4PDA") }
        val wrapper = Element("div")
        var after = false
        for (c in art.children()) {
            if (c.hasClass("article-header")) { after = true; continue }
            if (!after || c.hasClass("article-footer")) continue
            wrapper.appendChild(c.clone())
        }
        val comments = mutableListOf<NewsComment>()
        fun walk(ul: Element, level: Int) {
            for (li in ul.select("> li")) {
                val box = li.selectFirst("> div[id^=comment-]")
                if (box != null) {
                    val id = box.id().removePrefix("comment-").toLongOrNull()
                    val content = box.selectFirst("> .content")
                    if (id != null && content != null) comments += NewsComment(
                        id = id,
                        level = level,
                        author = box.selectFirst("a.nickname")?.text()?.trim().orEmpty(),
                        date = box.selectFirst("a.date")?.text()?.trim().orEmpty(),
                        karma = box.selectFirst(".karma .num")?.text()?.trim()?.ifEmpty { null },
                        avatar = box.selectFirst("a.comment-avatar img")?.let { it.absUrl("src").ifEmpty { null } },
                        body = BodyParser.parse(content),
                    )
                }
                li.select("> ul.comment-list").forEach { walk(it, level + 1) }
            }
        }
        doc.selectFirst("ul.comment-list")?.let { walk(it, 0) }
        return Article(
            title = title,
            date = header?.selectFirst("time.article-meta-time")?.text()?.trim().orEmpty(),
            commentCount = header?.selectFirst(".article-meta-comment")?.text()?.trim()?.ifEmpty { null },
            lead = header?.selectFirst(".article-anons p")?.text()?.trim().orEmpty(),
            body = BodyParser.parse(wrapper),
            source = art.selectFirst("> .article-footer")?.text()?.trim()?.ifEmpty { null },
            comments = comments,
        )
    }

    /** DevDB: category list (/devdb/), brand list (/devdb/phones) or model list (/devdb/phones/google). Null when the page is none of these. */
    fun devdb(doc: Document): DevPage? {
        val cats = doc.select(".type-item-block").mapNotNull { b ->
            val link = b.selectFirst("a:has(h2.type-title)") ?: return@mapNotNull null
            val count = b.selectFirst(".type-count")?.ownText()?.trim().orEmpty()
            DevCategory(
                title = b.selectFirst("h2.type-title")!!.text().trim(),
                subtitle = link.ownText().trim(),
                count = count,
                url = link.absUrl("href"),
                image = b.selectFirst("img.title-img")?.absUrl("src")?.ifEmpty { null },
            )
        }
        val brands = doc.select(".word-list a").map { a ->
            val t = a.text().trim()
            val m = Regex("^(.*?)\\s*\\((\\d+)\\)$").find(t)
            DevBrand(m?.groupValues?.get(1) ?: t, m?.groupValues?.get(2).orEmpty(), a.absUrl("href"))
        }
        val devices = doc.select("#device-brand-items-list ul.items-list > li").mapNotNull { li ->
            val a = li.selectFirst(".name a[href]") ?: return@mapNotNull null
            DevDevice(
                name = a.text().trim(),
                url = a.absUrl("href"),
                image = li.selectFirst("img")?.absUrl("src")?.ifEmpty { null },
                specs = li.select("dl.specifications-row").mapNotNull { d ->
                    val k = d.selectFirst("dt")?.text()?.trim()?.removeSuffix(":") ?: return@mapNotNull null
                    k to d.selectFirst("dd")?.text().orEmpty().trim()
                },
            )
        }
        val detail = devdbDetail(doc)
        if (cats.isEmpty() && brands.isEmpty() && devices.isEmpty() && detail == null) return null
        val version = doc.select("div.head .version a")
        return DevPage(
            title = doc.selectFirst("h1.product-name")?.text()?.trim() ?: "DevDB",
            crumbs = doc.select("div.head ul.breadcrumbs a").map { it.text().trim() to it.absUrl("href") },
            categories = cats,
            brands = brands,
            devices = devices,
            actual = version.getOrNull(0)?.text(),
            total = version.getOrNull(1)?.text(),
            allUrl = version.getOrNull(1)?.absUrl("href"),
            detail = detail,
        )
    }

    private fun devdbDetail(doc: Document): DevDetail? {
        val spec = doc.selectFirst("#specification") ?: return null
        val groups = spec.select(".item-content .specifications-list").mapNotNull { g ->
            val title = g.selectFirst("h3.specifications-title")?.text()?.trim() ?: return@mapNotNull null
            val rows = g.select("dl.specifications-row").mapNotNull { d ->
                val k = d.selectFirst("dt")?.text()?.trim()?.removeSuffix(":") ?: return@mapNotNull null
                k to d.selectFirst("dd")?.text().orEmpty().trim()
            }
            if (rows.isEmpty()) null else DevSpecGroup(title, rows)
        }
        if (groups.isEmpty()) return null
        val h1 = doc.selectFirst("h1.product-name")
        val brand = h1?.selectFirst("a.brand")?.text()?.trim().orEmpty()
        val model = h1?.text()?.trim().orEmpty().removePrefix(brand).trim()
        // Full-size photos from lightbox links; the page's own thumbnails when there are none.
        val stem = { u: String -> u.substringBefore('?') }
        val full = LinkedHashMap<String, String>()
        spec.select(".item-visual a[data-lightbox][href], .item-visual a[href$=.jpg], .item-visual a[href*=.jpg?]").forEach { full.putIfAbsent(stem(it.absUrl("href")), it.absUrl("href")) }
        if (full.isEmpty()) spec.select(".item-visual img[src]").forEach { full.putIfAbsent(stem(it.absUrl("src")), it.absUrl("src")) }
        val defaults = mapOf("comments" to "Отзывы", "discussions" to "Обсуждения", "reviews" to "Публикации", "firmware" to "Прошивки", "prices" to "Цены")
        val labels = doc.select("ul.tab-control li[data-tab]").associate { li -> li.attr("data-tab") to li.text().trim() }
        val tabIds = (labels.keys + doc.select("div.tab[id]").map { it.id() }.filter { it in defaults }).filter { it != "specification" }.distinct()
        val tabs = tabIds.map { id ->
            val label = labels[id] ?: defaults[id] ?: id
            val items = doc.select("#$id ul.article-list > li").mapNotNull { li ->
                val a = li.select(".title a[href]").firstOrNull { it.text().isNotBlank() } ?: return@mapNotNull null
                DevLink(a.text().trim(), a.absUrl("href"), li.selectFirst(".upd")?.text().orEmpty(), li.selectFirst(".description")?.text().orEmpty())
            }
            DevTab(id, label, items, if (id == "comments") devReviews(doc) else null)
        }
        return DevDetail(brand, model, full.values.toList(), groups, tabs)
    }

    /** The sign-in form of act=auth: hidden fields (return, captcha-time, captcha-sig) and the captcha image. */
    fun loginForm(doc: Document): LoginForm? {
        val f = doc.selectFirst("form#auth") ?: return null
        val hidden = f.select("input[type=hidden][name]").associate { it.attr("name") to it.attr("value") }
        return LoginForm(hidden, f.selectFirst("img[data-captcha]")?.absUrl("src")?.ifEmpty { null })
    }

    private fun devReviews(doc: Document): DevReviews? {
        val box = doc.selectFirst("#comments") ?: return null
        val items = box.select("ul.reviews > li").mapNotNull { li ->
            val frame = li.selectFirst(".frame[id^=comment-]") ?: return@mapNotNull null
            val name = frame.selectFirst(".heading .name a")
            DevReview(
                author = name?.text()?.trim() ?: frame.selectFirst(".heading .name")?.text()?.trim().orEmpty(),
                authorUrl = name?.absUrl("href")?.ifEmpty { null },
                date = frame.selectFirst(".heading .date")?.text()?.trim().orEmpty(),
                score = li.selectFirst(".rating .num")?.text()?.trim().orEmpty(),
                text = frame.selectFirst(".text-box")?.text()?.trim().orEmpty(),
                likes = frame.selectFirst(".profit a.text-green")?.text()?.filter { it.isDigit() }.orEmpty(),
                dislikes = frame.selectFirst(".profit a.text-red")?.text()?.filter { it.isDigit() }.orEmpty(),
                ratings = frame.select(".reviews-list > li").mapNotNull { r ->
                    val n = r.selectFirst(".name")?.text()?.trim() ?: return@mapNotNull null
                    n to (r.select(".line span").map { it.text().trim() }.firstOrNull { it.isNotEmpty() }.orEmpty())
                },
            )
        }
        val rating = box.selectFirst(".item-rating")
        if (items.isEmpty() && rating == null) return null
        return DevReviews(
            score = rating?.selectFirst(".rating .num")?.text()?.trim().orEmpty(),
            verdict = rating?.selectFirst(".rating .text")?.text()?.trim().orEmpty(),
            total = rating?.selectFirst(".description")?.text()?.trim().orEmpty(),
            items = items,
        )
    }

    /** A forum user page (showuser=): avatar, name, group and every info section, in page order. */
    fun userProfile(doc: Document): UserProfile? {
        val box = doc.selectFirst(".user-box") ?: return null
        val name = box.selectFirst("h1")?.text()?.trim() ?: return null
        val top = box.parent()?.parent() ?: return null
        val skip = setOf("Блокнот", "Журнал предупреждений")

        fun textWithBreaks(el: Element): String {
            val c = el.clone()
            c.select("span[style*=fontello]").remove()
            c.select("br").append("\u0001")
            c.select("div").prepend("\u0001")
            return c.text().replace(Regex("\\s*\u0001\\s*"), "\n").trim()
        }

        fun walk(ul: Element, level: Int) {
            for (li in ul.select("> li")) {
                val box = li.selectFirst("> div[id^=comment-]")
                if (box != null) {
                    val id = box.id().removePrefix("comment-").toLongOrNull()
                    val content = box.selectFirst("> .content")
                    if (id != null && content != null) comments += NewsComment(
                        id = id,
                        level = level,
                        author = box.selectFirst("a.nickname")?.text()?.trim().orEmpty(),
                        date = box.selectFirst("a.date")?.text()?.trim().orEmpty(),
                        karma = box.selectFirst(".karma .num")?.text()?.trim()?.ifEmpty { null },
                        avatar = box.selectFirst("a.comment-avatar img")?.let { it.absUrl("src").ifEmpty { null } },
                        body = BodyParser.parse(content),
                    )
                }
                li.select("> ul.comment-list").forEach { walk(it, level + 1) }
            }
        }
        doc.selectFirst("ul.comment-list")?.let { walk(it, 0) }
        return Article(
            title = title,
            date = header?.selectFirst("time.article-meta-time")?.text()?.trim().orEmpty(),
            commentCount = header?.selectFirst(".article-meta-comment")?.text()?.trim()?.ifEmpty { null },
            lead = header?.selectFirst(".article-anons p")?.text()?.trim().orEmpty(),
            body = BodyParser.parse(wrapper),
            source = art.selectFirst("> .article-footer")?.text()?.trim()?.ifEmpty { null },
            comments = comments,
        )
    }

    /** DevDB: category list (/devdb/), brand list (/devdb/phones) or model list (/devdb/phones/google). Null when the page is none of these. */
    fun devdb(doc: Document): DevPage? {
        val cats = doc.select(".type-item-block").mapNotNull { b ->
            val link = b.selectFirst("a:has(h2.type-title)") ?: return@mapNotNull null
            val count = b.selectFirst(".type-count")?.ownText()?.trim().orEmpty()
            DevCategory(
                title = b.selectFirst("h2.type-title")!!.text().trim(),
                subtitle = link.ownText().trim(),
                count = count,
                url = link.absUrl("href"),
                image = b.selectFirst("img.title-img")?.absUrl("src")?.ifEmpty { null },
            )
        }
        val brands = doc.select(".word-list a").map { a ->
            val t = a.text().trim()
            val m = Regex("^(.*?)\\s*\\((\\d+)\\)$").find(t)
            DevBrand(m?.groupValues?.get(1) ?: t, m?.groupValues?.get(2).orEmpty(), a.absUrl("href"))
        }
        val devices = doc.select("#device-brand-items-list ul.items-list > li").mapNotNull { li ->
            val a = li.selectFirst(".name a[href]") ?: return@mapNotNull null
            DevDevice(
                name = a.text().trim(),
                url = a.absUrl("href"),
                image = li.selectFirst("img")?.absUrl("src")?.ifEmpty { null },
                specs = li.select("dl.specifications-row").mapNotNull { d ->
                    val k = d.selectFirst("dt")?.text()?.trim()?.removeSuffix(":") ?: return@mapNotNull null
                    k to d.selectFirst("dd")?.text().orEmpty().trim()
                },
            )
        }
        val detail = devdbDetail(doc)
        if (cats.isEmpty() && brands.isEmpty() && devices.isEmpty() && detail == null) return null
        val version = doc.select("div.head .version a")
        return DevPage(
            title = doc.selectFirst("h1.product-name")?.text()?.trim() ?: "DevDB",
            crumbs = doc.select("div.head ul.breadcrumbs a").map { it.text().trim() to it.absUrl("href") },
            categories = cats,
            brands = brands,
            devices = devices,
            actual = version.getOrNull(0)?.text(),
            total = version.getOrNull(1)?.text(),
            allUrl = version.getOrNull(1)?.absUrl("href"),
            detail = detail,
        )
    }

    private fun devdbDetail(doc: Document): DevDetail? {
        val spec = doc.selectFirst("#specification") ?: return null
        val groups = spec.select(".item-content .specifications-list").mapNotNull { g ->
            val title = g.selectFirst("h3.specifications-title")?.text()?.trim() ?: return@mapNotNull null
            val rows = g.select("dl.specifications-row").mapNotNull { d ->
                val k = d.selectFirst("dt")?.text()?.trim()?.removeSuffix(":") ?: return@mapNotNull null
                k to d.selectFirst("dd")?.text().orEmpty().trim()
            }
            if (rows.isEmpty()) null else DevSpecGroup(title, rows)
        }
        if (groups.isEmpty()) return null
        val h1 = doc.selectFirst("h1.product-name")
        val brand = h1?.selectFirst("a.brand")?.text()?.trim().orEmpty()
        val model = h1?.text()?.trim().orEmpty().removePrefix(brand).trim()
        // Full-size photos from lightbox links; the page's own thumbnails when there are none.
        val stem = { u: String -> u.substringBefore('?') }
        val full = LinkedHashMap<String, String>()
        spec.select(".item-visual a[data-lightbox][href], .item-visual a[href$=.jpg], .item-visual a[href*=.jpg?]").forEach { full.putIfAbsent(stem(it.absUrl("href")), it.absUrl("href")) }
        if (full.isEmpty()) spec.select(".item-visual img[src]").forEach { full.putIfAbsent(stem(it.absUrl("src")), it.absUrl("src")) }
        val defaults = mapOf("comments" to "Отзывы", "discussions" to "Обсуждения", "reviews" to "Публикации", "firmware" to "Прошивки", "prices" to "Цены")
        val labels = doc.select("ul.tab-control li[data-tab]").associate { li -> li.attr("data-tab") to li.text().trim() }
        val tabIds = (labels.keys + doc.select("div.tab[id]").map { it.id() }.filter { it in defaults }).filter { it != "specification" }.distinct()
        val tabs = tabIds.map { id ->
            val label = labels[id] ?: defaults[id] ?: id
            val items = doc.select("#$id ul.article-list > li").mapNotNull { li ->
                val a = li.select(".title a[href]").firstOrNull { it.text().isNotBlank() } ?: return@mapNotNull null
                DevLink(a.text().trim(), a.absUrl("href"), li.selectFirst(".upd")?.text().orEmpty(), li.selectFirst(".description")?.text().orEmpty())
            }
            DevTab(id, label, items, if (id == "comments") devReviews(doc) else null)
        }
        return DevDetail(brand, model, full.values.toList(), groups, tabs)
    }

    /** The sign-in form of act=auth: hidden fields (return, captcha-time, captcha-sig) and the captcha image. */
    fun loginForm(doc: Document): LoginForm? {
        val f = doc.selectFirst("form#auth") ?: return null
        val hidden = f.select("input[type=hidden][name]").associate { it.attr("name") to it.attr("value") }
        return LoginForm(hidden, f.selectFirst("img[data-captcha]")?.absUrl("src")?.ifEmpty { null })
    }

    private fun devReviews(doc: Document): DevReviews? {
        val box = doc.selectFirst("#comments") ?: return null
        val items = box.select("ul.reviews > li").mapNotNull { li ->
            val frame = li.selectFirst(".frame[id^=comment-]") ?: return@mapNotNull null
            val name = frame.selectFirst(".heading .name a")
            DevReview(
                author = name?.text()?.trim() ?: frame.selectFirst(".heading .name")?.text()?.trim().orEmpty(),
                authorUrl = name?.absUrl("href")?.ifEmpty { null },
                date = frame.selectFirst(".heading .date")?.text()?.trim().orEmpty(),
                score = li.selectFirst(".rating .num")?.text()?.trim().orEmpty(),
                text = frame.selectFirst(".text-box")?.text()?.trim().orEmpty(),
                likes = frame.selectFirst(".profit a.text-green")?.text()?.filter { it.isDigit() }.orEmpty(),
                dislikes = frame.selectFirst(".profit a.text-red")?.text()?.filter { it.isDigit() }.orEmpty(),
                ratings = frame.select(".reviews-list > li").mapNotNull { r ->
                    val n = r.selectFirst(".name")?.text()?.trim() ?: return@mapNotNull null
                    n to (r.select(".line span").map { it.text().trim() }.firstOrNull { it.isNotEmpty() }.orEmpty())
                },
            )
        }
        val rating = box.selectFirst(".item-rating")
        if (items.isEmpty() && rating == null) return null
        return DevReviews(
            score = rating?.selectFirst(".rating .num")?.text()?.trim().orEmpty(),
            verdict = rating?.selectFirst(".rating .text")?.text()?.trim().orEmpty(),
            total = rating?.selectFirst(".description")?.text()?.trim().orEmpty(),
            items = items,
        )
    }

    /** A forum user page (showuser=): avatar, name, group and every info section, in page order. */
    fun userProfile(doc: Document): UserProfile? {
        val box = doc.selectFirst(".user-box") ?: return null
        val name = box.selectFirst("h1")?.text()?.trim() ?: return null
        val top = box.parent()?.parent() ?: return null
        val skip = setOf("Блокнот", "Журнал предупреждений")

        fun textWithBreaks(el: Element): String {
            val c = el.clone()
            c.select("span[style*=fontello]").remove()
            c.select("br").append("\\n")
            c.select("div").prepend("\\n")
            return c.text().replace("\\n ", "\\n").replace(Regex("\\n{2,}"), "\n").trim()
        }

        fun walk(el: Element, out: MutableList<UserItem>) {
            for (c in el.children()) {
                when {
                    c.tagName() == "h3" -> c.text().trim().removeSuffix(":").takeIf { it.isNotEmpty() }?.let { out += UserItem.Head(it) }
                    c.tagName() == "ul" && c.hasClass("info-list") -> {
                        if (c.id().endsWith("device-list")) c.select("a[href]").forEach { a ->
                            if (a.text().isNotBlank()) out += UserItem.Link(a.text().trim(), a.absUrl("href"))
                        } else c.children().forEach { li ->
                            val label = li.selectFirst("span.title")?.text()?.trim() ?: return@forEach
                            val area = li.selectFirst(".area")
                            val link = area?.selectFirst("a[href]")?.absUrl("href")?.takeIf { it.startsWith("http") && !it.endsWith("#") }
                            out += UserItem.Row(label, area?.text()?.trim().orEmpty(), link)
                        }
                    }
                    c.hasClass("contact-social") -> c.select("a[href]").forEach { a ->
                        out += UserItem.Link(a.text().trim().ifEmpty { a.attr("title") }, a.absUrl("href"))
                    }
                    c.tagName() == "ul" && c.hasClass("cur-topics") -> c.select("a[href]").forEach { out += UserItem.Link(it.text().trim(), it.absUrl("href")) }
                    c.hasClass("div-custom-about") -> {
                        val links = c.select("a[href]")
                        if (links.isEmpty()) textWithBreaks(c).takeIf { it.isNotEmpty() }?.let { out += UserItem.Text(it) }
                        links.forEach { out += UserItem.Link(it.text().trim(), it.absUrl("href")) }
                    }
                    c.hasClass("showuser-reward") -> out += UserItem.Reward(
                        title = c.selectFirst(".reward-title")?.text()?.trim().orEmpty(),
                        desc = c.selectFirst(".reward-desc")?.text()?.trim().orEmpty(),
                        date = c.selectFirst(".reward-date")?.text()?.trim().orEmpty(),
                        count = c.selectFirst(".reward-count")?.text()?.trim().orEmpty(),
                        image = c.selectFirst("img[src]")?.absUrl("src")?.ifEmpty { null },
                        url = c.absUrl("href").ifEmpty { null },
                    )
                    c.hasClass("heading") -> c.selectFirst("h2")?.text()?.trim()?.takeIf { it.isNotEmpty() }?.let { out += UserItem.Head(it) }
                    else -> walk(c, out)
                }
            }
        }

        val sections = mutableListOf<UserSection>()
        for (li in top.children().filter { it.tagName() == "li" }) {
            val items = mutableListOf<UserItem>()
            if (li.selectFirst(".user-box") != null) {
                walk(Element("div").also { d -> li.children().filter { it.tagName() == "ul" && it.hasClass("info-list") }.forEach { d.appendChild(it.clone()) } }, items)
                li.selectFirst(".u-note")?.let { n ->
                    textWithBreaks(n).takeIf { it.isNotEmpty() }?.let { items += UserItem.Text(it) }
                    n.select("a[href]").forEach { a -> if (a.text().isNotBlank()) items += UserItem.Link(a.text().trim(), a.absUrl("href")) }
                }
                if (items.isNotEmpty()) sections += UserSection("", items)
                continue
            }
            val title = li.selectFirst(".heading h2")?.text()?.trim() ?: continue
            if (title in skip) continue
            val holder = Element("div")
            li.children().filter { !(it.hasClass("heading") && it === li.selectFirst(".heading")) }.forEach { holder.appendChild(it.clone()) }
            walk(holder, items)
            if (items.isNotEmpty()) sections += UserSection(title, items)
        }
        return UserProfile(
            name = name,
            avatar = box.selectFirst(".photo img")?.absUrl("src")?.ifEmpty { null },
            group = box.selectFirst("h2")?.text()?.trim().orEmpty(),
            status = box.selectFirst("span.title")?.text()?.trim().orEmpty(),
            sections = sections,
        )
    }

    /** Members list (act=members): one cell per user with name, last seen, group, registration and post count. */
    fun members(doc: Document): MembersPage {
        val rows = doc.select("td.pp-contentbox-entry-noheight").mapNotNull { c ->
            val a = c.selectFirst("strong a[href*=showuser]") ?: return@mapNotNull null
            val id = userId.find(a.attr("href"))?.groupValues?.get(1)?.toLongOrNull() ?: return@mapNotNull null
            val lines = c.selectFirst(".pp-tiny-text")?.html()?.split(Regex("<br\\s*/?>"))
                ?.map { org.jsoup.Jsoup.parse(it).text().trim() }?.filter { it.isNotEmpty() }.orEmpty()
            MemberRow(id, a.text().trim(), lines)
        }
        val (cur, total) = pageInfo(doc)
        return MembersPage(rows, cur, total)
    }

    /** The forum settings form (act=usercp): checkboxes and drop-downs with their labels. */
    fun settingsForm(doc: Document): SettingsForm? {
        val f = doc.selectFirst("form[action*=forum-settings]") ?: return null
        val fields = f.select("input[type=checkbox][name], select[name]").map { el ->
            val label = el.id().takeIf { it.isNotEmpty() }?.let { f.selectFirst("label[for=$it]") }
            if (el.tagName() == "select") {
                val opts = el.select("option").map { FormOption(it.attr("value"), it.text().trim()) }
                val sel = el.selectFirst("option[selected]")?.attr("value") ?: opts.firstOrNull()?.value.orEmpty()
                FormField(el.attr("name"), false, label?.text()?.trim().orEmpty(), "", opts, sel, "")
            } else {
                val strong = label?.selectFirst("strong")?.text()?.trim()
                val full = label?.text()?.trim().orEmpty()
                FormField(el.attr("name"), true, strong ?: full, if (strong != null) full.removePrefix(strong).trim() else "", emptyList(), if (el.hasAttr("checked")) "1" else "0", el.attr("value").ifEmpty { "1" })
            }
        }
        return SettingsForm(f.absUrl("action").ifEmpty { "https://4pda.to/forum/index.php?act=usercp&action=forum-settings" }, fields)
    }

    /** My attached files (act=attach&code=showuser): name, size and where each is used. */
    fun attachments(doc: Document): List<AttachRow> = doc.select("#ucpcontent table.ipbtable tr").mapNotNull { tr ->
        val tds = tr.select("> td")
        if (tds.size < 3) return@mapNotNull null
        val a = tds[1].selectFirst("a[href]") ?: return@mapNotNull null
        val place = tds.getOrNull(3)
        AttachRow(a.text().trim(), a.absUrl("href"), tds[2].text().trim(), place?.text()?.trim().orEmpty(), place?.selectFirst("a[href]")?.absUrl("href"))
    }
}

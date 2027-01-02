package app.anpda.data

import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fixtures mirror the markup of real 4pda.to pages (December 2026 samples) with invented text. */
class ParsersTest {
    private val forumHtml = """
        <div id="fc_281" style="display:none"><div class="cat_name"><a href="https://4pda.to/forum/index.php?showforum=281">Android</a></div></div>
        <div id="fo_281"><div class="cat_name"><a href="https://4pda.to/forum/index.php?showforum=281">Android</a></div>
        <div class="board_forum_row"><div class="board_forum_name"><a id="f-282" class="forum_img_with_link" href="https://4pda.to/forum/index.php?act=auth&amp;action=markforum&amp;f=282&amp;fromforum=281&amp;i=1">+</a> <a href="https://4pda.to/forum/index.php?showforum=282">Android - Первая помощь</a></div>
        <div class="board-forum-lastpost"><a href="https://4pda.to/forum/index.php?showtopic=1120280&amp;view=getlastpost">»</a> <a href="https://4pda.to/forum/index.php?showtopic=1120280&amp;view=getnewpost">Энергопотребление</a></div>
        <div class="board_forum_date">Сегодня, 10:58 <a href="https://4pda.to/forum/index.php?showuser=11675670">LAS90</a></div></div>
        <div class="board_forum_row"><div class="board_forum_name"><a id="f-283" class="forum_img_with_link" href="x">+</a> <a href="https://4pda.to/forum/index.php?showforum=283">Android - FAQ</a></div></div>
        </div>
    """.trimIndent()

    @Test fun forumIndexReadsCategoriesAndRows() {
        val cats = Parsers.forumIndex(Jsoup.parse(forumHtml, "https://4pda.to/forum/"))
        assertEquals(1, cats.size)
        assertEquals("Android", cats[0].title)
        assertEquals(2, cats[0].forums.size)
        val r = cats[0].forums[0]
        assertEquals(282, r.id)
        assertEquals("Android - Первая помощь", r.title)
        assertEquals(1120280, r.lastTopicId)
        assertEquals("Энергопотребление", r.lastTopicTitle)
        assertEquals("Сегодня, 10:58", r.lastDate)
        assertEquals("LAS90", r.lastUser)
        assertNull(cats[0].forums[1].lastTopicId)
    }

    private val topicHtml = """
        <div class="pagination"><a href="#" onclick="var pag = prompt('x','');">8 страниц</a><br><span class="pagecurrent">1</span>&nbsp;<a href="https://4pda.to/forum/index.php?showtopic=1&amp;st=20">2</a></div>
        <div class="topic_title_post">Test Launcher | short description<br><form></form></div>
        <div data-post="100" class=""><a name="entry100"></a><div class="post_header_container"><div class="post_header">
          <span class="post_date">12.11.26, 11:15&nbsp;| <a href="https://4pda.to/forum/index.php?showtopic=1&amp;view=findpost&amp;p=100">#1</a></span><br>
          <span class="post_nick"><font color="green">●</font> <div class="dropdown"><a data-toggle="dropdown" href="https://4pda.to/forum/index.php?showuser=5260130">Nick<i class="icon as-text">ᵥ</i></a><ul class="dropdown-menu"><li><a href="https://4pda.to/forum/index.php?showuser=5260130">Профиль</a></li></ul></div></span><br>
          <span class="post_user_info"><span style="color:#FF9900">Постоянный</span></span><br>Реп: (<a href="x"><span data-member-rep="5260130">967</span></a>)</div></div>
          <div class="post_body " id="post-main-100"><span style="font-size:14pt"><b><span style="color:blue">Title</span></b></span><br>
            Hello <a href="https://example.org/x">link</a> world<br>
            <img src="https://4pda.to/s/a.png" class="linked-image" alt="img">
            <div class="post-block quote"><div class="block-title">Someone @ 15.11.26 <a href="/forum/index.php?act=findpost&amp;pid=1"><img src="g.gif" alt="*"></a></div><div class="block-body">quoted text</div></div>
            after quote
            <div class="post-block spoil close"><a name="Spoil-1"> # </a><div class="block-title">Screens</div><div class="block-body">
              <table id="ipb-attach-table-1-bb"><tbody><tr><td><a href="https://4pda.to/forum/dl/post/1/s.jpg"><img src="https://4pda.to/s/t.jpg" class="attach"></a></td></tr></tbody></table></div></div>
            <a class="ipb-attach attach-file" href="https://4pda.to/forum/dl/post/2/app.apk"><img src="i.gif" alt="Прикрепленный файл">app.apk</a> ( 5 МБ )
          </div></div>
        <div data-post="101" class=""><div class="post_header_container"><div class="post_header"><span class="post_date">Вчера, 09:14&nbsp;| <a href="x">#2</a></span></div></div><div class="post_body">second</div></div>
    """.trimIndent()

    private val topic get() = Parsers.topic(Jsoup.parse(topicHtml, "https://4pda.to/forum/index.php"), 1)

    @Test fun topicHeaderAndPaging() {
        val t = topic
        assertEquals("Test Launcher | short description", t.title)
        assertEquals(1, t.page)
        assertEquals(8, t.pages)
        assertEquals(2, t.posts.size)
    }

    @Test fun postMeta() {
        val p = topic.posts[0]
        assertEquals(100L, p.id)
        assertEquals("#1", p.number)
        assertEquals("12.11.26, 11:15", p.date)
        assertEquals("Nick", p.author)
        assertEquals(5260130L, p.authorId)
        assertEquals("Постоянный", p.group)
        assertEquals("967", p.rep)
    }

    @Test fun postBodyBlocks() {
        val b = topic.posts[0].body
        val para = b[0] as Block.Paragraph
        assertEquals("Title", para.spans[0].text)
        assertTrue(para.spans[0].bold)
        assertNull(para.spans.first { it.text.contains("Hello") }.link)
        assertEquals("https://example.org/x", para.spans.first { it.text == "link" }.link)
        assertEquals("https://4pda.to/s/a.png", (b[1] as Block.Image).url)
        val q = b[2] as Block.Quote
        assertEquals("Someone @ 15.11.26", q.title)
        assertEquals("quoted text", ((q.body[0]) as Block.Paragraph).spans[0].text)
        assertEquals("after quote", ((b[3]) as Block.Paragraph).spans[0].text)
        val sp = b[4] as Block.Spoiler
        assertEquals("Screens", sp.title)
        val img = sp.body[0] as Block.Image
        assertEquals("https://4pda.to/s/t.jpg", img.url)
        assertEquals("https://4pda.to/forum/dl/post/1/s.jpg", img.fullUrl)
        val f = b[5] as Block.File
        assertEquals("app.apk", f.name)
        assertEquals("https://4pda.to/forum/dl/post/2/app.apk", f.url)
    }

    @Test fun colors() {
        assertEquals(0xFFFF9900, BodyParser.parseColor("#FF9900"))
        assertEquals(0xFF1E88E5, BodyParser.parseColor("blue"))
        assertEquals(0xFFAABBCC, BodyParser.parseColor("#abc"))
        assertNull(BodyParser.parseColor("nonsense"))
    }

    private val forumPageHtml = """
        <div class="cat_name"><a href="/forum/index.php?showforum=212">Android - Программы</a></div>
        <div class="board_forum_row"><div class="board_forum_name"><a id="f-1143" class="forum_img_with_link" href="/forum/index.php?act=auth&amp;action=markforum&amp;f=1143">+</a> <a href="/forum/index.php?showforum=1143">Важные темы</a></div>
        <div class="board-forum-lastpost"><a href="/forum/index.php?showtopic=200728&amp;view=getlastpost">»</a> <a href="/forum/index.php?showtopic=200728&amp;view=getnewpost">Каталог</a></div>
        <div class="board_forum_date">Сегодня, 11:58 <a href="/forum/index.php?showuser=471477">User1</a></div></div>
        <div class="pagination"><a href="#" onclick="var pag = prompt('x','');">13 страниц</a><br><span class="pagecurrent">1</span>&nbsp;<a href="/forum/index.php?showforum=212&amp;st=30">2</a></div>
        <div data-topic="127361"><div class="topic_title"><span class="modifier">X</span>(!)<a href="https://4pda.to/forum/index.php?showtopic=127361">Дайджест программ</a></div><div class="topic_body"><span class="topic_desc">Обзор новинок<br></span><span class="topic_desc">автор: <a href="https://4pda.to/forum/index.php?showuser=129667">Woland</a></span><br><a href="https://4pda.to/forum/index.php?showtopic=127361&amp;view=getnewpost">Новые</a> <a href="https://4pda.to/forum/index.php?showtopic=127361&amp;view=getlastpost">Послед.:</a> <a href="https://4pda.to/forum/index.php?showuser=3511604">Chudmin</a> Сегодня, 04:51</div></div>
        <div data-topic="205839"><div class="topic_title"><span class="modifier">+</span><a href="https://4pda.to/forum/index.php?showtopic=205839">Новости ПО</a> &nbsp;<a onclick="return tpg(205839,5015);" href="#">*</a>&nbsp;<a href="https://4pda.to/forum/index.php?showtopic=205839&amp;st=20">2</a></div><div class="topic_body"><span class="topic_desc">Обзор<br></span><span class="topic_desc">автор: <a href="https://4pda.to/forum/index.php?showuser=1081351">v0rtex</a></span><br><a href="x">Новые</a> <a href="x">Послед.:</a> <a href="https://4pda.to/forum/index.php?showuser=2588182">Vlad</a> 08.10.26, 17:35</div></div>
    """.trimIndent()

    @Test fun forumPageReadsSubforumsTopicsAndPaging() {
        val f = Parsers.forumPage(Jsoup.parse(forumPageHtml, "https://4pda.to/forum/index.php"), 212)
        assertEquals("Android - Программы", f.title)
        assertEquals(1, f.subforums.size)
        assertEquals(1143, f.subforums[0].id)
        assertEquals(2, f.topics.size)
        val t = f.topics[0]
        assertEquals(127361, t.id)
        assertEquals("Дайджест программ", t.title)
        assertEquals("Обзор новинок", t.description)
        assertEquals("Woland", t.author)
        assertEquals("Chudmin", t.lastUser)
        assertEquals("Сегодня, 04:51", t.lastDate)
        assertEquals("Новости ПО", f.topics[1].title)
        assertEquals("08.10.26, 17:35", f.topics[1].lastDate)
        assertEquals(13, f.pages)
        assertEquals(1, f.page)
    }

    @Test fun qmsContacts() {
        val html = """<div class="list-group"><a class="list-group-item text-overflow" data-member-id="9841375" href="https://4pda.to/forum/index.php?act=qms&amp;mid=9841375"><div class="bage"></div><span class="text-overflow"> <div class="avatar-wrap"><img class="avatar" src="https://4pda.to/s/a.png" title="Kilix" alt=""></div> Kilix</span></a></div>"""
        val c = Parsers.qmsContacts(Jsoup.parse(html, "https://4pda.to/forum/index.php"))
        assertEquals(1, c.size)
        assertEquals(9841375L, c[0].id)
        assertEquals("Kilix", c[0].name)
        assertEquals("https://4pda.to/s/a.png", c[0].avatar)
    }

    @Test fun qmsThreadsAndMessages() {
        val threads = """<a class="list-group-item text-overflow" href="https://4pda.to/forum/index.php?act=qms&amp;mid=9&amp;t=77" data-thread-id="77" id="row-thread-id-77"><label class="check-item"><input type="checkbox"></label><div class="bage fixed right">25 авг. 20:15</div>Test thread (1)</a>"""
        val t = Parsers.qmsThreads(Jsoup.parse(threads, "https://4pda.to/forum/index.php"))
        assertEquals(1, t.size)
        assertEquals(77L, t[0].id)
        assertEquals("Test thread (1)", t[0].title)
        assertEquals("25 авг. 20:15", t[0].date)

        val chat = """
            <div class="date"><div class="text">25 авг.</div></div>
            <div class="list-group-item our-message" data-message-id="1" data-unread-status="0"><div class="time"><b class="read-status"></b> 20:15 </div><strong><span style="color:green">Me</span></strong><br><div class="msg-content emoticons">Hello<br>second line</div></div>
            <div class="date"><div class="text">26 авг.</div></div>
            <div class="list-group-item" data-message-id="2" data-unread-status="1"><div class="time">09:01</div><strong>Kilix</strong><br><div class="msg-content">Reply</div></div>
        """.trimIndent()
        val m = Parsers.qmsMessages(Jsoup.parse(chat, "https://4pda.to/forum/index.php"))
        assertEquals(2, m.size)
        assertTrue(m[0].mine)
        assertEquals("Me", m[0].author)
        assertEquals("20:15", m[0].time)
        assertEquals("25 авг.", m[0].day)
        assertEquals("26 авг.", m[1].day)
        assertTrue(m[1].unread)
        assertTrue(!m[1].mine)
        assertEquals("Reply", (m[1].body[0] as Block.Paragraph).spans[0].text)
    }

    @Test fun searchHits() {
        val html = """
            <div class="pagination"><a href="#" onclick="var pag = prompt('x','');">500 страниц</a><br><span class="pagecurrent">1</span></div>
            <div class="cat_name" style="margin-bottom:0"><a href="https://4pda.to/forum/index.php?showtopic=946260&amp;view=findpost&amp;p=83613311">Magisk modules topic</a></div>
            <div data-post="83613311" class=""><div class="post_header_container"><div class="post_header"><span class="post_date">22.03.19, 09:36&nbsp;| <a href="x">открыть тему</a></span><br><span class="post_nick"><div class="dropdown"><a data-toggle="dropdown" href="https://4pda.to/forum/index.php?showuser=2246503">esleer<i class="icon as-text">ᵥ</i></a></div></span></div></div><div class="post_body ">found <span class="searchlite">Magisk</span></div></div>
        """.trimIndent()
        val r = Parsers.search(Jsoup.parse(html, "https://4pda.to/forum/index.php"))
        assertEquals(500, r.pages)
        assertEquals(1, r.hits.size)
        val h = r.hits[0]
        assertEquals(946260, h.topicId)
        assertEquals("Magisk modules topic", h.topicTitle)
        assertEquals("esleer", h.post.author)
        assertEquals(83613311L, h.post.id)
        assertEquals("", h.post.number)
    }

    @Test fun topicAnchorFromRedirectFragment() {
        val t = Parsers.topic(Jsoup.parse(topicHtml, "https://4pda.to/forum/index.php?showtopic=1&st=40#entry101"), 1)
        assertEquals(101L, t.anchorPostId)
        assertNull(topic.anchorPostId)
    }

    @Test fun newsList() {
        val html = """
            <article class="post x" itemscope="" itemtype="http://schema.org/Article" itemid="464965"><div class="a"><a class="q" href="https://4pda.to/2026/12/28/464965/honor/" title="Honor X90"><img itemprop="image" src="https://4pda.to/s/a.jpg"></a><div class="v-panel"><a href="https://4pda.to/2026/12/28/464965/honor/" class="v-count" title="c">4</a><div class="p-description"><em class="date">28.12.26</em><span class="autor"><a href="https://4pda.to/forum/index.php?showuser=1">Автор</a></span></div></div></div><div class="description"><h2 class="list-post-title" itemprop="headline"><a href="https://4pda.to/2026/12/28/464965/honor/" title="Honor X90" itemprop="url"><span itemprop="name">Honor X90</span></a></h2><div itemprop="description"><p>Описание новости</p></div></div></article>
            <article class="post"> </article>
            <ul class="page-nav"><li class="active"><a href="/page/1/">1</a></li><li><a href="/page/2/">2</a></li><li><a href="/page/9/">9</a></li></ul>
        """.trimIndent()
        val n = Parsers.news(Jsoup.parse(html, "https://4pda.to/"))
        assertEquals(1, n.items.size)
        val i = n.items[0]
        assertEquals("Honor X90", i.title)
        assertEquals("https://4pda.to/2026/12/28/464965/honor/", i.url)
        assertEquals("Описание новости", i.summary)
        assertEquals("https://4pda.to/s/a.jpg", i.image)
        assertEquals("28.12.26", i.date)
        assertEquals("Автор", i.author)
        assertEquals("4", i.comments)
        assertEquals(9, n.pages)
    }

    @Test fun favoritesEmptyAndUser() {
        val empty = Parsers.favorites(Jsoup.parse("<center><b>У вас нет избранных и подписок</b></center>", "https://4pda.to/forum/index.php"))
        assertTrue(empty.empty)
        assertTrue(empty.topics.isEmpty())
        val menu = Jsoup.parse("""<a href="https://4pda.to/forum/index.php?showuser=12330807" title="Перейти в свой профиль">Профиль</a><a href="https://4pda.to/forum/index.php?act=auth&action=logout&k=abc" title="Выход">Выход</a>""", "https://4pda.to/forum/index.php")
        assertEquals(12330807L, Parsers.currentUserId(menu))
        assertEquals("https://4pda.to/forum/index.php?act=auth&action=logout&k=abc", Parsers.logoutUrl(menu))
    }

    @Test fun loginForm() {
        val doc = org.jsoup.Jsoup.parse("""<form id="auth" method="POST" action="https://4pda.to/forum/index.php?act=auth">
            <input type="hidden" name="return" value="https://4pda.to/"><input name="login" type="text">
            <div class="captcha"><input name="captcha-time" value="111" type="hidden"><input name="captcha-sig" value="abc" type="hidden">
            <img src="/s/cap.gif" data-captcha="renew-login"></div></form>""", "https://4pda.to/forum/index.php")
        val f = Parsers.loginForm(doc)!!
        assertEquals(mapOf("return" to "https://4pda.to/", "captcha-time" to "111", "captcha-sig" to "abc"), f.hidden)
        assertEquals("https://4pda.to/s/cap.gif", f.captchaUrl)
    }

    @Test fun devdbBrandsAndDetail() {
        val brands = org.jsoup.Jsoup.parse("""<div class="word-columns"><ul class="word-list"><li><a href="/devdb/phones/acme">Acme (4)</a></li></ul></div>""", "https://4pda.to/devdb/phones")
        val b = Parsers.devdb(brands)!!.brands.single()
        assertEquals("Acme", b.name); assertEquals("4", b.count); assertEquals("https://4pda.to/devdb/phones/acme", b.url)
        val dev = org.jsoup.Jsoup.parse("""<div class="head"><h1 class="product-name"><a class="brand" href="/devdb/phones/acme">Acme</a> Phone 1</h1></div>
            <div id="specification"><div class="item-content"><div class="specifications-list"><h3 class="specifications-title">General</h3>
            <dl class="specifications-row"><dt>Year:</dt><dd>2030</dd></dl></div></div></div>
            <ul class="tab-control"><li data-tab="specification">Spec</li><li data-tab="discussions">Talks 1</li></ul>
            <div id="discussions"><ul class="article-list"><li><div class="title"><a href="/forum/index.php?showtopic=5">Acme Phone 1 - Talk</a></div><div class="upd">01.01.30</div></li></ul></div>""", "https://4pda.to/devdb/acme_phone_1")
        val d = Parsers.devdb(dev)!!.detail!!
        assertEquals("Acme", d.brand); assertEquals("Phone 1", d.model)
        assertEquals(listOf("Year" to "2030"), d.groups.single().rows)
        assertEquals("https://4pda.to/forum/index.php?showtopic=5", d.tabs.single().items.single().url)
    }

    @Test fun devdbReviewsAndPublicationTitles() {
        val doc = org.jsoup.Jsoup.parse("""<div class="head"><h1 class="product-name"><a class="brand" href="/devdb/phones/acme">Acme</a> Phone 1</h1></div>
            <div id="specification"><div class="item-content"><div class="specifications-list"><h3 class="specifications-title">G</h3><dl class="specifications-row"><dt>A:</dt><dd>b</dd></dl></div></div></div>
            <div class="tabset"><div id="reviews" class="tab"><ul class="article-list"><li><div class="title"><a class="article-img" href="/2030/01/01/1/"><img src="/s/x.jpg"></a><a href="/2030/01/01/1/">Invented review title</a></div><div class="frame"><div class="upd">01.01.30</div></div></li></ul></div>
            <div id="comments" class="tab"><div class="item-rating"><div class="rating r5"><div class="num">9</div><div class="text">Great</div></div><div class="description">total: 1</div></div>
            <ul class="reviews"><li><div class="rating r5"><span class="num">10</span></div><div class="frame" id="comment-7"><div class="heading"><div class="name"><a href="/forum/index.php?showuser=5">Anna</a></div><div class="date">02.02.30</div></div>
            <div class="text-box"> Invented text </div><ul class="reviews-list"><li><div class="row"><div class="name">Screen</div></div><div class="line r5"><span></span><span>Great</span></div></li></ul>
            <div class="profit"><a class="text-green">yes 3</a><a class="text-red">2 no</a></div></div></li></ul></div></div>""", "https://4pda.to/devdb/acme_phone_1")
        val tabs = Parsers.devdb(doc)!!.detail!!.tabs
        assertEquals("Invented review title", tabs.first { it.id == "reviews" }.items.single().title)
        val rv = tabs.first { it.id == "comments" }.reviews!!
        assertEquals("9", rv.score)
        val r = rv.items.single()
        assertEquals("Anna", r.author); assertEquals("10", r.score); assertEquals("Invented text", r.text)
        assertEquals("3", r.likes); assertEquals("2", r.dislikes); assertEquals(listOf("Screen" to "Great"), r.ratings)
    }

    @Test fun profileEditForm() {
        val doc = org.jsoup.Jsoup.parse("""<form action="https://4pda.to/forum/index.php?showuser=9" method="POST"><input type="hidden" name="action" value="save" />
            <label class="u-note"><textarea maxlength="300" name="signature" placeholder="hint"></textarea></label>
            <ul class="info-list"><li><span class="title">E-mail:</span><div class="area"><input type="text" name="email" disabled="disabled" value="x@example.org"/></div></li>
            <li><span class="title"> Sex: </span><div class="area"><select name="gender"><option value="">none</option><option value="male" selected="selected">M</option></select></div></li>
            <li><span class="title">City:</span><div class="area"><input type="text" name="city" value="Kyiv" maxlength="100"/></div></li>
            <li id="c"><label class="title" for="t"> Telegram: </label><div class="area"><input type="text" id="t" name="contact-tg" value="@me"/></div></li></ul>
            <textarea maxlength="500" name="about">line1
line2</textarea></form>""", "https://4pda.to/forum/index.php?showuser=9")
        val f = Parsers.profileEditForm(doc)!!
        assertEquals("https://4pda.to/forum/index.php?showuser=9", f.action)
        assertEquals(listOf("action", "signature", "gender", "city", "contact-tg", "about"), f.fields.map { it.name })
        assertEquals("save", f.fields[0].value); assertEquals("hidden", f.fields[0].submit)
        assertEquals("male", f.fields[2].value)
        assertEquals("Kyiv", f.fields[3].value); assertEquals("100", f.fields[3].desc)
        assertEquals("Telegram", f.fields[4].label)
        assertEquals("line1\nline2", f.fields[5].value); assertEquals("multi", f.fields[5].submit)
    }

    @Test fun userProfile() {
        val doc = org.jsoup.Jsoup.parse("""<ul><li><div class="user-box"><div class="photo"><img src="/s/a.jpg"></div><h1>Invented</h1><span class="title">Rank</span><h2><span>Member</span></h2></div>
            <ul class="info-list"><li><span class="title">Registered:</span><div class="area">01.01.30</div></li></ul>
            <div class="u-note"><sup><i>Motto</i></sup><br>Line two <span style="font-family:fontello">4 </span><br><a href="/forum/index.php?showtopic=7"><b>Club</b></a></div></li>
            <li><div class="heading"><h2>Personal</h2></div><ul class="info-list"><li><span class="title">Male</span></li></ul><h3>Contacts</h3>
              <div class="contact-social"><ul class="social-link"><li><a href="/forum/index.php?act=qms&amp;mid=9"><strong>QMS</strong></a></li></ul></div>
              <h3>Devices</h3><ul class="info-list" id="user-1-device-list"><li><a href="/devdb/"></a></li><li><a href="/devdb/acme_1">Acme 1</a></li></ul></li>
            <li><div class="heading"><h2>Stats</h2></div><div class="statistic-box"><div class="col"><h3>Forum:</h3><ul class="info-list"><li><span class="title">Posts:</span><div class="area"><a href="/forum/index.php?act=search&amp;username=x">5</a></div></li></ul></div></div>
              <div class="heading top-margin"><h2>Curated</h2></div><ul class="cur-topics"><li><a href="/forum/index.php?showtopic=8">Club topic</a></li></ul></li>
            <li><div class="heading"><h2>Awards</h2></div><a class="showuser-reward" href="/forum/index.php?showtopic=1"><span class="reward-img"><img src="/s/r.png"><div class="reward-count">2</div></span><span class="reward-text"><h3 class="reward-title">Medal</h3><div class="reward-desc">For work</div><div class="reward-date">01.01.30</div></span></a></li></ul>""", "https://4pda.to/forum/index.php?showuser=9")
        val u = Parsers.userProfile(doc)!!
        val dump = u.sections.toString()
        assertEquals("Invented", u.name); assertEquals("Member", u.group); assertEquals("Rank", u.status)
        val top = u.sections[0].items
        assertEquals(UserItem.Row("Registered:", "01.01.30", null), top[0])
        val note = (top[1] as UserItem.Text).text
        assert("Motto" in note && "Line two" in note && "4" !in note.replace("Line two", "")) { note }
        val personal = u.sections[1].items
        assertEquals(UserItem.Head("Contacts"), personal[1])
        assertEquals(dump, UserItem.Link("QMS", "https://4pda.to/forum/index.php?act=qms&mid=9"), personal[2])
        assertEquals(UserItem.Link("Acme 1", "https://4pda.to/devdb/acme_1"), personal.last())
        val stats = u.sections[2].items
        assertEquals(UserItem.Head("Forum"), stats[0])
        assertEquals(UserItem.Row("Posts:", "5", "https://4pda.to/forum/index.php?act=search&username=x"), stats[1])
        assertEquals(UserItem.Head("Curated"), stats[2])
        val reward = u.sections[3].items.single() as UserItem.Reward
        assertEquals("Medal", reward.title); assertEquals("2", reward.count); assertEquals("https://4pda.to/s/r.png", reward.image)
    }

    @Test fun postAuthorSkipsDropdownProfileEntry() {
        val doc = org.jsoup.Jsoup.parse("""<div data-post="5"><span class="post_date">01.01.30, 10:00 | <a href="#">#1</a></span>
            <span class="post_nick"><div class="dropdown"><a data-toggle="dropdown" href="https://4pda.to/forum/index.php?showuser=9">Invented Nick<i class="icon">v</i></a>
            <ul class="dropdown-menu"><li><a href="https://4pda.to/forum/index.php?showuser=9">Профиль</a></li></ul></div></span>
            <span class="post_user_info"><span>Member</span></span><div class="post_body">hi</div></div>""", "https://4pda.to/forum/index.php?showtopic=1")
        val t = Parsers.topic(doc, 1)
        assertEquals("Invented Nick", t.posts.single().author)
        assertEquals("Member", t.posts.single().group)
        assertEquals(9L, t.posts.single().authorId)
    }
}

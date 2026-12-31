package app.anpda.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class LinkRouterTest {
    @Test fun topicWithPost() {
        assertEquals(LinkTarget.Topic(946260, null, 83613311, null), LinkRouter.route("https://4pda.to/forum/index.php?showtopic=946260&view=findpost&p=83613311"))
    }

    @Test fun findpostWithoutTopic() {
        assertEquals(LinkTarget.Topic(0, null, 55, null), LinkRouter.route("https://4pda.to/forum/index.php?act=findpost&pid=55"))
    }

    @Test fun plainTopicAndPage() {
        assertEquals(LinkTarget.Topic(1, 0, null, null), LinkRouter.route("https://4pda.to/forum/index.php?showtopic=1"))
        assertEquals(LinkTarget.Topic(1, 40, null, null), LinkRouter.route("https://4pda.to/forum/index.php?showtopic=1&st=40"))
        assertEquals(LinkTarget.Topic(1, null, null, "getnewpost"), LinkRouter.route("https://4pda.to/forum/index.php?showtopic=1&view=getnewpost"))
    }

    @Test fun forumAndOthers() {
        assertEquals(LinkTarget.Forum(212), LinkRouter.route("https://4pda.to/forum/index.php?showforum=212"))
        assertEquals(LinkTarget.External("https://example.org/x"), LinkRouter.route("https://example.org/x"))
        assertEquals(LinkTarget.External("https://4pda.to.evil.com/x"), LinkRouter.route("https://4pda.to.evil.com/x"))
        assertEquals(LinkTarget.Web("https://4pda.to/forum/index.php?showuser=1"), LinkRouter.route("http://4pda.to/forum/index.php?showuser=1"))
    }

    @Test fun newsArticle() {
        assertEquals(LinkTarget.Article("https://4pda.to/2026/12/30/456789/some-news/"), LinkRouter.route("https://4pda.to/2026/12/30/456789/some-news/"))
    }
}

package app.anpda.web

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SanitizerTest {
    @Test fun removesScripts() {
        assertFalse(Sanitizer.clean("<p>a</p><script>var k='secret'</script>").contains("secret"))
    }

    @Test fun redactsUrlTokens() {
        val out = Sanitizer.clean("""<a href="/forum/index.php?act=logout&auth_key=0123456789abcdef">x</a>""")
        assertFalse(out.contains("0123456789abcdef"))
        assertTrue(out.contains("auth_key=REDACTED"))
    }

    @Test fun redactsHiddenInputsBothOrders() {
        val a = Sanitizer.clean("""<input type="hidden" name="auth_key" value="abcdef123456">""")
        val b = Sanitizer.clean("""<input value="abcdef123456" type="hidden" name="auth_key">""")
        assertFalse(a.contains("abcdef123456"))
        assertFalse(b.contains("abcdef123456"))
    }

    @Test fun pathOnlyDropsQuery() {
        assertTrue(Sanitizer.pathOnly("https://4pda.to/forum/index.php?act=qms&auth_key=1#x") == "https://4pda.to/forum/index.php")
    }

    @Test fun hostAllowlist() {
        assertTrue(Hosts.isAllowed("4pda.to"))
        assertTrue(Hosts.isAllowed("s.4pda.to"))
        assertFalse(Hosts.isAllowed("evil4pda.to"))
        assertFalse(Hosts.isAllowed("4pda.to.evil.com"))
    }
}

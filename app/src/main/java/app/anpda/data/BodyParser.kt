package app.anpda.data

import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

/** Turns the HTML of a forum post body into simple blocks the UI can draw natively (no WebView). */
object BodyParser {
    private data class Style(
        val bold: Boolean = false,
        val italic: Boolean = false,
        val underline: Boolean = false,
        val strike: Boolean = false,
        val color: Long? = null,
        val link: String? = null,
    )

    private class Ctx {
        val blocks = mutableListOf<Block>()
        val cur = mutableListOf<Span>()

        fun text(t: String, s: Style) {
            if (t.isEmpty()) return
            cur += Span(t, s.bold, s.italic, s.underline, s.strike, s.color, s.link)
        }

        fun flush() {
            // trim leading/trailing whitespace of the paragraph
            while (cur.isNotEmpty() && cur.first().text.isBlank()) cur.removeAt(0)
            while (cur.isNotEmpty() && cur.last().text.isBlank()) cur.removeAt(cur.lastIndex)
            if (cur.isNotEmpty()) {
                val first = cur.first(); cur[0] = first.copy(text = first.text.trimStart())
                val last = cur.last(); cur[cur.lastIndex] = last.copy(text = last.text.trimEnd())
                blocks += Block.Paragraph(cur.toList())
            }
            cur.clear()
        }
    }

    fun parse(body: Element): List<Block> {
        val ctx = Ctx()
        walkChildren(body, Style(), ctx)
        ctx.flush()
        return ctx.blocks
    }

    private fun walkChildren(el: Element, s: Style, ctx: Ctx) {
        for (n in el.childNodes()) walk(n, s, ctx)
    }

    private fun walk(n: Node, s: Style, ctx: Ctx) {
        when (n) {
            is TextNode -> {
                val t = n.text() // jsoup collapses whitespace like a browser
                if (t.isBlank() && ctx.cur.isEmpty()) return
                ctx.text(t, s)
            }
            is Element -> element(n, s, ctx)
        }
    }

    private fun element(e: Element, s: Style, ctx: Ctx) {
        val tag = e.tagName()
        val cls = e.classNames()
        when {
            tag == "br" -> ctx.text("\n", s)
            tag == "b" || tag == "strong" -> walkChildren(e, s.copy(bold = true), ctx)
            tag == "i" || tag == "em" -> walkChildren(e, s.copy(italic = true), ctx)
            tag == "u" -> walkChildren(e, s.copy(underline = true), ctx)
            tag == "s" || tag == "strike" || tag == "del" -> walkChildren(e, s.copy(strike = true), ctx)
            tag == "a" && "attach-file" in cls -> {
                ctx.flush()
                ctx.blocks += Block.File(e.text().trim(), e.absUrl("href").ifEmpty { e.attr("href") })
            }
            tag == "a" -> walkChildren(e, s.copy(link = e.absUrl("href").ifEmpty { e.attr("href") }, underline = true), ctx)
            tag == "img" -> {
                if ("linked-image" in cls) {
                    ctx.flush()
                    val src = e.absUrl("src").ifEmpty { e.attr("src") }
                    val full = e.parent()?.takeIf { it.tagName() == "a" }?.absUrl("href")?.takeIf { Regex("\\.(jpe?g|png|gif|webp)(\\?.*)?$", RegexOption.IGNORE_CASE).containsMatchIn(it) }
                    ctx.blocks += Block.Image(src, full)
                } else {
                    // smilies and other tiny images: show the alt text if it says something
                    val alt = e.attr("alt")
                    if (alt.isNotBlank() && alt != "*" && "attach" !in cls) ctx.text(alt, s)
                }
            }
            tag == "table" && e.id().startsWith("ipb-attach-table") -> {
                val img = e.selectFirst("img.attach")
                if (img != null) {
                    ctx.flush()
                    val thumb = img.absUrl("src").ifEmpty { img.attr("src") }
                    val full = e.selectFirst("a[href]")?.let { it.absUrl("href").ifEmpty { it.attr("href") } }
                    ctx.blocks += Block.Image(thumb, full)
                }
            }
            tag == "div" && "post-block" in cls -> block(e, cls, ctx)
            tag == "figure" -> {
                val img = e.selectFirst("img")
                val src = img?.let { it.absUrl("src").ifEmpty { it.absUrl("data-src") } }.orEmpty()
                if (src.isNotEmpty()) {
                    ctx.flush()
                    ctx.blocks += Block.Image(src)
                    e.selectFirst("figcaption")?.text()?.trim()?.takeIf { it.isNotEmpty() }?.let { ctx.text(it, s.copy(italic = true)); ctx.flush() }
                }
            }
            tag == "span" || tag == "font" -> {
                val c = colorOf(e)
                walkChildren(e, if (c != null) s.copy(color = c) else s, ctx)
            }
            tag == "li" -> {
                ctx.flush(); ctx.text("• ", s); walkChildren(e, s, ctx); ctx.flush()
            }
            tag in BLOCK_TAGS -> {
                ctx.flush(); walkChildren(e, s, ctx); ctx.flush()
            }
            tag == "script" || tag == "style" -> Unit
            else -> walkChildren(e, s, ctx)
        }
    }

    private fun block(e: Element, cls: Set<String>, ctx: Ctx) {
        ctx.flush()
        val titleEl = e.selectFirst("> .block-title")
        val title = titleEl?.let { t ->
            val c = t.clone(); c.select("img,a").remove(); c.text().trim()
        }.orEmpty()
        val bodyEl = e.selectFirst("> .block-body")
        val inner = bodyEl?.let { parse(it) }.orEmpty()
        ctx.blocks += when {
            "quote" in cls -> Block.Quote(title, inner)
            "spoil" in cls -> Block.Spoiler(title, inner)
            "code" in cls -> Block.Code(bodyEl?.wholeText()?.trim().orEmpty())
            else -> Block.Quote(title, inner)
        }
    }

    private val BLOCK_TAGS = setOf("div", "p", "ul", "ol", "table", "tbody", "tr", "td", "blockquote", "pre", "center", "hr", "h1", "h2", "h3", "h4")

    private val NAMED = mapOf(
        "red" to 0xFFE53935, "blue" to 0xFF1E88E5, "green" to 0xFF43A047, "orange" to 0xFFFB8C00,
        "gray" to 0xFF9E9E9E, "grey" to 0xFF9E9E9E, "seagreen" to 0xFF2E8B57, "purple" to 0xFF8E24AA,
        "violet" to 0xFFAB47BC, "brown" to 0xFF8D6E63, "darkblue" to 0xFF3949AB, "darkred" to 0xFFC62828,
        "olive" to 0xFF9E9D24, "indigo" to 0xFF5C6BC0, "crimson" to 0xFFDC143C, "teal" to 0xFF00897B,
    )

    internal fun colorOf(e: Element): Long? {
        val raw = Regex("color\\s*:\\s*([#\\w]+)", RegexOption.IGNORE_CASE).find(e.attr("style"))?.groupValues?.get(1)
            ?: e.attr("color").ifBlank { null } ?: return null
        return parseColor(raw)
    }

    internal fun parseColor(raw: String): Long? {
        val v = raw.trim().lowercase()
        NAMED[v]?.let { return it }
        val hex = v.removePrefix("#")
        return when (hex.length) {
            6 -> hex.toLongOrNull(16)?.let { 0xFF000000 or it }
            3 -> hex.toLongOrNull(16)?.let { c ->
                val r = (c shr 8) and 0xF; val g = (c shr 4) and 0xF; val b = c and 0xF
                0xFF000000 or (r * 17 shl 16) or (g * 17 shl 8) or (b * 17)
            }
            else -> null
        }
    }
}

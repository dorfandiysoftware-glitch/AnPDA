package app.anpda.web

/** Strips session tokens and scripts from a saved page so a sample can be shared safely. */
object Sanitizer {
    private val scripts = Regex("<script\\b[\\s\\S]*?</script>", RegexOption.IGNORE_CASE)
    private val tokenParam = Regex("(auth_key|csrf|session_id|sid|hash|k)=([A-Za-z0-9_\\-]{8,})", RegexOption.IGNORE_CASE)
    private val tokenInput = Regex(
        "(name=[\"'](?:auth_key|csrf|csrf_token|session_id|hash)[\"'][^>]*?value=[\"'])[^\"']*",
        RegexOption.IGNORE_CASE,
    )
    private val tokenInputRev = Regex(
        "(value=[\"'])[^\"']*([\"'][^>]*?name=[\"'](?:auth_key|csrf|csrf_token|session_id|hash)[\"'])",
        RegexOption.IGNORE_CASE,
    )

    fun clean(html: String): String = html
        .replace(scripts, "<!-- script removed -->")
        .replace(tokenInput) { it.groupValues[1] + "REDACTED" }
        .replace(tokenInputRev) { it.groupValues[1] + "REDACTED" + it.groupValues[2] }
        .replace(tokenParam) { it.groupValues[1] + "=REDACTED" }

    /** Keeps only the path of a URL (no query), so file names and notes never carry tokens. */
    fun pathOnly(url: String?): String {
        val u = url ?: return "unknown"
        return u.substringBefore('#').substringBefore('?')
    }
}

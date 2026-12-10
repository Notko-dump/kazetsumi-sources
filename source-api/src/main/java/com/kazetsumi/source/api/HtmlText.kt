package com.kazetsumi.source.api

/** Plain text from small HTML fragments that sites return (titles, descriptions). */
object HtmlText {
    private val TAG = Regex("""<[^>]+>""")
    private val BREAK = Regex("""<br\s*/?>|</p>\s*<p[^>]*>""", RegexOption.IGNORE_CASE)
    private val NUMERIC = Regex("""&#(x?)([0-9a-fA-F]+);""")
    private val NAMED = mapOf("&amp;" to "&", "&quot;" to "\"", "&apos;" to "'", "&lt;" to "<", "&gt;" to ">", "&nbsp;" to " ")

    fun unescape(text: String): String {
        val numeric =
            NUMERIC.replace(text) { match ->
                val code = match.groupValues[2].toIntOrNull(if (match.groupValues[1].isEmpty()) 10 else 16)
                if (code == null || !Character.isValidCodePoint(code)) match.value else String(Character.toChars(code))
            }
        return NAMED.entries.fold(numeric) { acc, (entity, char) -> acc.replace(entity, char) }
    }

    /** Tags removed, paragraphs and line breaks kept as new lines, entities decoded. */
    fun toText(html: String): String = unescape(html.replace(BREAK, "\n").replace(TAG, "")).trim()
}

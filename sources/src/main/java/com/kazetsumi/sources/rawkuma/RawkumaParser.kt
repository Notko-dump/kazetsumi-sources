package com.kazetsumi.sources.rawkuma

import com.kazetsumi.source.api.HtmlText
import com.kazetsumi.source.api.IsoDates
import com.kazetsumi.source.api.SourceChapter

/**
 * The two pieces Rawkuma only serves as HTML: the "Popular Today" slider on its home page and the
 * chapter list. Everything else comes from its REST API. Patterns live here, checked by
 * RawkumaParserTest.
 */
internal object RawkumaParser {
    const val SITE = "https://rawkuma.net"
    private const val MAX_POPULAR_SLUGS = 24

    private const val POPULAR_HEADING = "Popular Today"
    private val NEXT_HEADING = Regex("""<h[1-3]\b""", RegexOption.IGNORE_CASE)
    private val MANGA_LINK = Regex("""href=["'](?:https?://rawkuma\.(?:net|com))?/manga/([^/"']+)/?["']""")
    private val CHAPTER_LINK =
        Regex(
            """<a\b[^>]*\bhref=["']((?:https?://rawkuma\.(?:net|com))?/manga/[^/"']+/chapter-(\d+(?:\.\d+)?)\.\d+/?)["'][^>]*>(.*?)</a>""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
        )
    private val TIME_DATETIME = Regex("""<time[^>]*\bdatetime=["']([^"']+)["']""", RegexOption.IGNORE_CASE)

    /** Manga slugs of the home page's popular slider, in order. */
    fun popularSlugs(home: String): List<String> {
        val start = home.indexOf(POPULAR_HEADING)
        if (start < 0) return emptyList()
        // The slider ends where the next section heading (h1, h2 or h3) starts.
        val end = NEXT_HEADING.find(home, start + POPULAR_HEADING.length)?.range?.first ?: home.length
        return MANGA_LINK
            .findAll(home.substring(start, end))
            .map { it.groupValues[1] }
            .distinct()
            .take(MAX_POPULAR_SLUGS)
            .toList()
    }

    /** Chapters from the chapter_list answer, newest first as served. */
    fun chapters(html: String): List<SourceChapter> =
        CHAPTER_LINK
            .findAll(html)
            .map { match ->
                val rawUrl = HtmlText.unescape(match.groupValues[1])
                val fullUrl = if (rawUrl.startsWith("/")) "$SITE$rawUrl" else rawUrl
                val publishedAt = IsoDates.parseEpochMillis(TIME_DATETIME.find(match.groupValues[3])?.groupValues?.get(1))
                SourceChapter(
                    url = fullUrl,
                    volume = "",
                    number = match.groupValues[2],
                    title = "",
                    language = "ja",
                    group = "",
                    pages = 0,
                    publishedAt = publishedAt,
                )
            }.distinctBy { it.url }
            .toList()
}

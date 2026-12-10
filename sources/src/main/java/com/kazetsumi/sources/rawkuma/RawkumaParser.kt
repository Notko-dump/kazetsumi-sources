package com.kazetsumi.sources.rawkuma

import com.kazetsumi.source.api.HtmlText
import com.kazetsumi.source.api.SourceChapter

/**
 * The two pieces Rawkuma only serves as HTML: the "Popular Today" slider on its home page and the
 * chapter list. Everything else comes from its REST API. Patterns live here, checked by
 * RawkumaParserTest.
 */
internal object RawkumaParser {
    const val SITE = "https://rawkuma.net"

    private const val POPULAR_HEADING = "Popular Today"
    private val MANGA_LINK = Regex("""href="https://rawkuma\.net/manga/([^/"]+)/"""")
    private val CHAPTER_LINK = Regex("""<a href="(https://rawkuma\.net/manga/[^/"]+/chapter-(\d+(?:\.\d+)?)\.\d+/)"""")

    /** Manga slugs of the home page's popular slider, in order. */
    fun popularSlugs(home: String): List<String> {
        val start = home.indexOf(POPULAR_HEADING)
        if (start < 0) return emptyList()
        // The slider ends where the next section heading starts.
        val end = home.indexOf("<h1", start + POPULAR_HEADING.length).takeIf { it > 0 } ?: home.length
        return MANGA_LINK
            .findAll(home.substring(start, end))
            .map { it.groupValues[1] }
            .distinct()
            .toList()
    }

    /** Chapters from the chapter_list answer, newest first as served. */
    fun chapters(html: String): List<SourceChapter> =
        CHAPTER_LINK
            .findAll(html)
            .map { match ->
                SourceChapter(
                    url = HtmlText.unescape(match.groupValues[1]),
                    volume = "",
                    number = match.groupValues[2],
                    title = "",
                    language = "ja",
                    group = "",
                    pages = 0,
                )
            }.distinctBy { it.url }
            .toList()
}

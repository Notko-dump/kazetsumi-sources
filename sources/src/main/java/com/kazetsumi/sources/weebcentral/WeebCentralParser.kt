package com.kazetsumi.sources.weebcentral

import com.kazetsumi.source.api.HtmlText
import com.kazetsumi.source.api.IsoDates
import com.kazetsumi.source.api.MangaDetails
import com.kazetsumi.source.api.MangaSummary
import com.kazetsumi.source.api.SourceChapter

/**
 * Reads Weeb Central's server-rendered HTML. Every pattern is in this file, so a change in the
 * site's markup is fixed here and checked by WeebCentralParserTest.
 */
internal object WeebCentralParser {
    const val SITE = "https://weebcentral.com"

    private val SERIES_LINK = Regex("""href="(?:https://weebcentral\.com)?/series/(\w+)(?:/[^"]*)?"""")
    private val COVER_IMG = Regex("""<img[^>]*\bsrc="([^"]+)"[^>]*\balt="([^"]*?) cover"""")
    private val CHAPTER_LINK =
        Regex("""<a[^>]*\bhref="(?:https://weebcentral\.com)?/chapters/(\w+)"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL)
    private val TITLE = Regex("""<h1[^>]*>\s*([^<]+?)\s*</h1>""")
    private val DESCRIPTION = Regex("""<strong>Description</strong>\s*<p[^>]*>(.*?)</p>""", RegexOption.DOT_MATCHES_ALL)
    private val FIELD = Regex("""<strong>([^<:]+):\s*</strong>(.*?)</li>""", RegexOption.DOT_MATCHES_ALL)
    private val LINK_TEXT = Regex("""<a[^>]*>([^<]+)</a>""")
    private val SPAN_TEXT = Regex("""<span[^>]*>\s*([^<]+?)\s*</span>""")
    private val SVG = Regex("""<svg.*?</svg>""", RegexOption.DOT_MATCHES_ALL)
    private val TAG = Regex("""<[^>]+>""")
    private val TIME_DATETIME = Regex("""<time[^>]*\bdatetime=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val CHAPTER_NUMBER = Regex("""^(?:Chapter|Episode|Ch\.)\s*([\d.]+)\s*(.*)$""", RegexOption.IGNORE_CASE)

    /** Results of /search/data: one entry per series, in page order. */
    fun searchResults(html: String): List<MangaSummary> {
        // Each result links its series several times (cover, title, wide and narrow layouts);
        // the cover for a series sits between its first link and the next series' link.
        val links = SERIES_LINK.findAll(html).toList()
        val firsts = links.filterIndexed { i, link -> i == 0 || links[i - 1].groupValues[1] != link.groupValues[1] }
        val seen = LinkedHashMap<String, MangaSummary>()
        firsts.forEachIndexed { i, link ->
            val id = link.groupValues[1]
            if (id in seen) return@forEachIndexed
            val end = firsts.getOrNull(i + 1)?.range?.first ?: html.length
            val cover = COVER_IMG.find(html.substring(link.range.first, end)) ?: return@forEachIndexed
            seen[id] = summary(id, unescape(cover.groupValues[2]), cover.groupValues[1])
        }
        return seen.values.toList()
    }

    fun details(
        id: String,
        html: String,
    ): MangaDetails {
        val fields = FIELD.findAll(html).associate { it.groupValues[1].trim() to it.groupValues[2] }
        val cover = COVER_IMG.find(html)
        val title =
            TITLE
                .find(html)
                ?.groupValues
                ?.get(1)
                ?.let(::unescape) ?: cover
                ?.groupValues
                ?.get(2)
                ?.let(::unescape)
                .orEmpty()
        return MangaDetails(
            summary = summary(id, title, cover?.groupValues?.get(1)),
            description =
                DESCRIPTION
                    .find(html)
                    ?.groupValues
                    ?.get(1)
                    ?.let { unescape(it.replace(TAG, "")).trim() }
                    .orEmpty(),
            authors = fields["Author(s)"]?.let(::links).orEmpty(),
            status = fields["Status"]?.let(::links)?.firstOrNull().orEmpty(),
            year =
                fields["Released"]?.let {
                    SPAN_TEXT
                        .find(it)
                        ?.groupValues
                        ?.get(1)
                        ?.trim()
                        ?.toIntOrNull()
                },
            tags = (fields["Tags(s)"] ?: fields["Tags"])?.let(::links).orEmpty(),
        )
    }

    /** The full chapter list, newest first as the site shows it. */
    fun chapters(html: String): List<SourceChapter> =
        CHAPTER_LINK
            .findAll(html)
            .mapNotNull { match ->
                val label =
                    match.groupValues[2]
                        .replace(SVG, "")
                        .split(TAG)
                        .map { unescape(it).trim() }
                        .firstOrNull { it.isNotEmpty() } ?: return@mapNotNull null
                val number = CHAPTER_NUMBER.find(label)
                val publishedAt = IsoDates.parseEpochMillis(TIME_DATETIME.find(match.groupValues[2])?.groupValues?.get(1))
                SourceChapter(
                    url = "$SITE/chapters/${match.groupValues[1]}",
                    volume = "",
                    number = number?.groupValues?.get(1).orEmpty(),
                    // Labels that are not "Chapter N" (specials, one-shots) are kept whole as the title.
                    title = if (number != null) number.groupValues[2] else label,
                    language = "en",
                    group = "",
                    pages = 0,
                    publishedAt = publishedAt,
                )
            }.distinctBy { it.url }
            .toList()

    private fun summary(
        id: String,
        title: String,
        cover: String?,
    ) = MangaSummary(id = id, title = title, coverUrl = cover, url = "$SITE/series/$id")

    private fun links(fragment: String) =
        LINK_TEXT
            .findAll(fragment)
            .map {
                unescape(it.groupValues[1]).trim()
            }.filter { it.isNotEmpty() }
            .toList()

    private fun unescape(text: String): String = HtmlText.unescape(text)
}

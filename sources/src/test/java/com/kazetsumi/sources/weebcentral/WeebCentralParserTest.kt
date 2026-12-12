package com.kazetsumi.sources.weebcentral

import com.kazetsumi.source.api.IsoDates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Markup trimmed to the shape Weeb Central serves; names and text are made up. */
class WeebCentralParserTest {
    private val search =
        """
        <article class="bg-base-300 flex gap-4 p-4"><section>
          <a href="https://weebcentral.com/series/01AAAAAAAAAAAAAAAAAAAAAAAA/First-Title">
            <picture><img src="https://img.example/cover/fallback/01AAAAAAAAAAAAAAAAAAAAAAAA.jpg" alt="First &amp; Title cover" width="400"></picture>
            <picture><img src="https://img.example/cover/fallback/01AAAAAAAAAAAAAAAAAAAAAAAA.jpg" alt="First &amp; Title cover" width="400"></picture>
          </a></section>
          <section><a href="https://weebcentral.com/series/01AAAAAAAAAAAAAAAAAAAAAAAA/First-Title">First &amp; Title</a>
          <a href="https://weebcentral.com/search?author=Someone">Someone</a></section>
        </article>
        <article class="bg-base-300 flex gap-4 p-4"><section>
          <a href="https://weebcentral.com/series/01BBBBBBBBBBBBBBBBBBBBBBBB/Second">
            <img src="https://img.example/cover/fallback/01BBBBBBBBBBBBBBBBBBBBBBBB.jpg" alt="Second cover" decoding="async">
          </a></section>
        </article>
        <button hx-get="/search/data?limit=32&amp;offset=32">View More</button>
        """.trimIndent()

    private val series =
        """
        <h1 class="md:hidden text-2xl font-bold text-center">Some &quot;Series&quot;</h1>
        <img src="https://img.example/cover/fallback/01AAAAAAAAAAAAAAAAAAAAAAAA.jpg" alt="Some &quot;Series&quot; cover" width="400">
        <ul class="flex flex-col gap-4">
          <li><strong>Author(s): </strong> <span><a href="https://weebcentral.com/search?author=A" class="link">Author One</a></span></li>
          <li><strong>Tags(s): </strong> <span><a href="https://weebcentral.com/search?included_tag=Action">Action</a>,</span>
            <span><a href="https://weebcentral.com/search?included_tag=Comedy">Comedy</a></span></li>
          <li><strong>Status: </strong> <a href="https://weebcentral.com/search?included_status=Ongoing">Ongoing</a></li>
          <li><strong>Released: </strong> <span>2019</span></li>
        </ul>
        <ul><li><strong>Description</strong> <p class="whitespace-pre-wrap">A short <i>made-up</i> story &amp; more.</p></li></ul>
        """.trimIndent()

    private val chapters =
        """
        <div x-data="{}"><a href="/chapters/01CCCCCCCCCCCCCCCCCCCCCCCC" class="flex-1">
          <span class="me-2"><img src="/static/images/chapter-badge.svg" alt=""></span>
          <span class="grow flex items-center gap-2"><span class="">Chapter 12.5</span>
          <span x-show="false"><svg viewBox="0 0 1 1"><path d="M0"/></svg><span>Last Read</span></span></span>
          <time datetime="2026-12-04">2026-12-04</time></a></div>
        <div><a href="/chapters/01DDDDDDDDDDDDDDDDDDDDDDDD" class="flex-1"><span class="">Oneshot Special</span></a></div>
        <div><a href="/chapters/01CCCCCCCCCCCCCCCCCCCCCCCC" class="flex-1"><span class="">Chapter 12.5</span></a></div>
        """.trimIndent()

    @Test
    fun searchResultsGiveOneEntryPerSeries() {
        val items = WeebCentralParser.searchResults(search)
        assertEquals(listOf("01AAAAAAAAAAAAAAAAAAAAAAAA", "01BBBBBBBBBBBBBBBBBBBBBBBB"), items.map { it.id })
        assertEquals("First & Title", items[0].title)
        assertEquals("https://img.example/cover/fallback/01AAAAAAAAAAAAAAAAAAAAAAAA.jpg", items[0].coverUrl)
        assertEquals("https://weebcentral.com/series/01BBBBBBBBBBBBBBBBBBBBBBBB", items[1].url)
    }

    @Test
    fun detailsReadTheInfoList() {
        val details = WeebCentralParser.details("01AAAAAAAAAAAAAAAAAAAAAAAA", series)
        assertEquals("Some \"Series\"", details.summary.title)
        assertEquals(listOf("Author One"), details.authors)
        assertEquals(listOf("Action", "Comedy"), details.tags)
        assertEquals("Ongoing", details.status)
        assertEquals(2019, details.year)
        assertEquals("A short made-up story & more.", details.description)
    }

    @Test
    fun chaptersKeepNumbersAndSpecials() {
        val list = WeebCentralParser.chapters(chapters)
        assertEquals(2, list.size)
        assertEquals("https://weebcentral.com/chapters/01CCCCCCCCCCCCCCCCCCCCCCCC", list[0].url)
        assertEquals("12.5", list[0].number)
        assertEquals("", list[0].title)
        assertEquals("", list[1].number)
        assertEquals("Oneshot Special", list[1].title)
        assertEquals(IsoDates.parseEpochMillis("2026-12-04"), list[0].publishedAt)
        assertEquals(0L, list[1].publishedAt)
        assertTrue(list.all { it.language == "en" })
    }
}

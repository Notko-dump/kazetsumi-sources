package com.kazetsumi.sources.rawkuma

import com.google.gson.Gson
import com.kazetsumi.source.api.IsoDates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Markup trimmed to the shape Rawkuma serves; names are made up. */
class RawkumaParserTest {
    @Test
    fun popularSlugsComeFromTheSliderOnly() {
        val home =
            """
            <a href="https://rawkuma.net/manga/before-slider/">x</a>
            <h1 class="title">Popular Today</h1><div class="trending-slider">
              <a title="One" href="https://rawkuma.net/manga/first-title/"><img src="a.webp"></a>
              <a title="One" href="https://rawkuma.net/manga/first-title/">again</a>
              <a title="Two" href="https://rawkuma.net/manga/second-title/"><img src="b.webp"></a>
            </div>
            <h2 class="title">Project Update</h2>
            <a href="https://rawkuma.net/manga/latest-title/">y</a>
            """.trimIndent()
        assertEquals(listOf("first-title", "second-title"), RawkumaParser.popularSlugs(home))
        assertEquals(emptyList<String>(), RawkumaParser.popularSlugs("<html></html>"))
    }

    @Test
    fun chaptersReadNumbersAndDatesFromLinks() {
        val html =
            """
            <div><a href="https://rawkuma.net/manga/some-title/chapter-12.5.440294/" class="w-full"><img alt="Chapter 12.5"><time datetime="2026-12-11T09:53:00Z">1 day ago</time></a></div>
            <div><a href="https://rawkuma.net/manga/some-title/chapter-1.422922/" class="w-full"><img alt="Chapter 1"></a></div>
            <div><a href="https://rawkuma.net/manga/some-title/chapter-1.422922/" class="w-full">again</a></div>
            <a href="https://rawkuma.net/manga/some-title/">not a chapter</a>
            """.trimIndent()
        val chapters = RawkumaParser.chapters(html)
        assertEquals(listOf("12.5", "1"), chapters.map { it.number })
        assertEquals("https://rawkuma.net/manga/some-title/chapter-12.5.440294/", chapters[0].url)
        assertEquals("ja", chapters[0].language)
        assertEquals(IsoDates.parseEpochMillis("2026-12-11T09:53:00Z"), chapters[0].publishedAt)
        assertEquals(0L, chapters[1].publishedAt)
    }

    @Test
    fun mangaModelAcceptsEmptyMetaArrayFromWordPress() {
        val json = """{"id":1,"slug":"test","title":{"rendered":"Test"},"meta":[]}"""
        val manga = Gson().fromJson(json, RkManga::class.java)
        assertNull(manga.thumbnail())
        assertNull(manga.released())
    }
}

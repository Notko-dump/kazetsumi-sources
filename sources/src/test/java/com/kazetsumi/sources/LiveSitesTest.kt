package com.kazetsumi.sources

import com.kazetsumi.source.api.BrowseFilters
import com.kazetsumi.source.api.BrowseMode
import com.kazetsumi.source.api.MangaSource
import okhttp3.OkHttpClient
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.util.concurrent.TimeUnit

/**
 * Checks every source in the pack against its real site: popular titles load, and the first title
 * has chapters. Skipped unless `-Pkazetsumi.live=true`, so pull requests never depend on a site
 * being up; the weekly Site check workflow runs it and opens an issue when a site breaks.
 */
@RunWith(Parameterized::class)
class LiveSitesTest(
    private val source: MangaSource,
) {
    @Before
    fun onlyWhenAskedFor() {
        assumeTrue("live site checks are off", System.getProperty(LIVE_PROPERTY).toBoolean())
    }

    @Test
    fun popularTitlesHaveChapters() {
        val page = source.browse(BrowseMode.POPULAR, query = "", offset = 0, filters = FILTERS)
        assertTrue("${source.name}: popular list is empty", page.items.isNotEmpty())
        val first = page.items.first()
        val feed = source.chapters(first.id, FILTERS.language)
        assertTrue(
            "${source.name}: no chapters for ${first.title}",
            feed.hosted.isNotEmpty() || feed.external.isNotEmpty(),
        )
    }

    companion object {
        private const val LIVE_PROPERTY = "kazetsumi.live"
        private const val TIMEOUT_SECONDS = 30L
        private const val USER_AGENT = "Kazetsumi/live-check"
        private val FILTERS = BrowseFilters(language = "en", showAdult = false)

        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun sources(): List<MangaSource> {
            val client =
                OkHttpClient
                    .Builder()
                    .callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    // The app sends its own User-Agent on every request; some sites refuse OkHttp's.
                    .addInterceptor { chain ->
                        chain.proceed(
                            chain
                                .request()
                                .newBuilder()
                                .header("User-Agent", USER_AGENT)
                                .build(),
                        )
                    }.build()
            return Pack().sources { client }
        }
    }
}

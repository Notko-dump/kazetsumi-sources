package com.kazetsumi.sources.weebcentral

import android.util.Log
import com.kazetsumi.source.api.BrowseFilters
import com.kazetsumi.source.api.BrowseMode
import com.kazetsumi.source.api.ChapterFeed
import com.kazetsumi.source.api.Genre
import com.kazetsumi.source.api.MangaDetails
import com.kazetsumi.source.api.MangaPage
import com.kazetsumi.source.api.MangaSource
import com.kazetsumi.source.api.SeriesStatus
import com.kazetsumi.source.api.SourceFilters
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/** Weeb Central (English), read from the HTML its own search and series pages load. */
class WeebCentralSource(
    private val http: () -> OkHttpClient,
) : MangaSource {
    override val key = KEY
    override val name = "Weeb Central"

    override fun browse(
        mode: BrowseMode,
        query: String,
        offset: Int,
        filters: BrowseFilters,
    ): MangaPage =
        run {
            val url =
                "${WeebCentralParser.SITE}/search/data"
                    .toHttpUrl()
                    .newBuilder()
                    .addQueryParameter("limit", PAGE_SIZE.toString())
                    .addQueryParameter("offset", offset.toString())
                    .addQueryParameter("text", if (mode == BrowseMode.SEARCH) query else "")
                    .addQueryParameter(
                        "sort",
                        when (mode) {
                            BrowseMode.POPULAR -> "Popularity"
                            BrowseMode.LATEST -> "Latest Updates"
                            BrowseMode.SEARCH -> "Best Match"
                        },
                    ).addQueryParameter("order", "Descending")
                    .addQueryParameter("official", "Any")
                    .addQueryParameter("anime", "Any")
                    .addQueryParameter("adult", if (filters.showAdult) "Any" else "False")
                    .addQueryParameter("display_mode", "Full Display")
                    .apply {
                        filters.genres.forEach { addQueryParameter("included_tag", it) }
                        filters.status?.let { addQueryParameter("included_status", STATUS.getValue(it)) }
                    }.build()
            val items = WeebCentralParser.searchResults(get(url))
            MangaPage(items, hasMore = items.size >= PAGE_SIZE)
        }

    override fun filters(showAdult: Boolean): SourceFilters =
        SourceFilters((GENRES + if (showAdult) ADULT_GENRES else emptyList()).sorted().map { Genre(it, it) })

    override fun details(id: String): MangaDetails =
        run {
            WeebCentralParser.details(id, get("${WeebCentralParser.SITE}/series/$id".toHttpUrl()))
        }

    override fun chapters(
        id: String,
        language: String,
    ): ChapterFeed =
        run {
            val chapters = WeebCentralParser.chapters(get("${WeebCentralParser.SITE}/series/$id/full-chapter-list".toHttpUrl()))
            Log.i(TAG, "Series $id: ${chapters.size} chapters")
            ChapterFeed(hosted = chapters, external = emptyList())
        }

    private fun get(url: HttpUrl): String =
        http().newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Weeb Central answered ${response.code}")
            response.body?.string() ?: throw IOException("Empty answer from Weeb Central")
        }

    companion object {
        const val KEY = "weebcentral"
        private const val TAG = "WeebCentralSource"
        private const val PAGE_SIZE = 32

        /**
         * The tag list of weebcentral.com/search (December 2026). It changes rarely; when it does,
         * update it here. Some tags are left out on purpose and are never offered.
         */
        private val GENRES =
            listOf(
                "Action",
                "Adventure",
                "Comedy",
                "Drama",
                "Fantasy",
                "Gender Bender",
                "Harem",
                "Historical",
                "Horror",
                "Isekai",
                "Josei",
                "Martial Arts",
                "Mecha",
                "Mystery",
                "Psychological",
                "Romance",
                "School Life",
                "Sci-fi",
                "Seinen",
                "Shoujo",
                "Shoujo Ai",
                "Shounen",
                "Shounen Ai",
                "Slice of Life",
                "Sports",
                "Supernatural",
                "Tragedy",
                "Yaoi",
                "Yuri",
            )

        /** Offered only when adult titles are shown. */
        private val ADULT_GENRES = listOf("Adult", "Ecchi", "Mature", "Smut")
        private val STATUS =
            mapOf(
                SeriesStatus.ONGOING to "Ongoing",
                SeriesStatus.COMPLETED to "Complete",
                SeriesStatus.HIATUS to "Hiatus",
                SeriesStatus.CANCELLED to "Canceled",
            )
    }
}

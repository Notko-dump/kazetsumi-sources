package com.kazetsumi.sources.rawkuma

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.reflect.TypeToken
import com.kazetsumi.source.api.BrowseFilters
import com.kazetsumi.source.api.BrowseMode
import com.kazetsumi.source.api.ChapterFeed
import com.kazetsumi.source.api.Genre
import com.kazetsumi.source.api.HtmlText
import com.kazetsumi.source.api.MangaDetails
import com.kazetsumi.source.api.MangaPage
import com.kazetsumi.source.api.MangaSource
import com.kazetsumi.source.api.MangaSummary
import com.kazetsumi.source.api.SeriesStatus
import com.kazetsumi.source.api.SourceFilters
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.lang.reflect.Type

/**
 * Rawkuma (raw Japanese manga) through its WordPress REST API; only the popular list and the
 * chapter list are read from HTML (see [RawkumaParser]). Ids are manga slugs.
 */
class RawkumaSource(
    private val http: () -> OkHttpClient,
) : MangaSource {
    override val key = KEY
    override val name = "Rawkuma"
    private val gson = Gson()

    /** Genre and status terms, fetched once per app run. */
    @Volatile private var genres: List<RkGenre>? = null

    @Volatile private var statuses: Map<String, Long>? = null

    override fun browse(
        mode: BrowseMode,
        query: String,
        offset: Int,
        filters: BrowseFilters,
    ): MangaPage =
        run {
            val filtered = filters.genres.isNotEmpty() || filters.status != null
            // Popular comes from the home page and has no filters or pages; with filters on, the
            // newest matching titles are shown instead. If the home page cannot be read or its
            // slider markup shifts, fall back to the REST API rather than failing the whole tab.
            if (mode == BrowseMode.POPULAR && !filtered) {
                if (offset > 0) return@run MangaPage(emptyList(), hasMore = false)
                val slugs =
                    try {
                        RawkumaParser.popularSlugs(get(SITE.toHttpUrl(), HTML_HEADERS).body)
                    } catch (e: IOException) {
                        Log.w(TAG, "Popular slider failed, falling back to latest API", e)
                        emptyList()
                    }
                if (slugs.isNotEmpty()) {
                    val bySlug = LinkedHashMap<String, RkManga>()
                    for (chunk in slugs.chunked(POPULAR_CHUNK_SIZE)) {
                        val url =
                            mangaQuery(filters)
                                .addQueryParameter("slug", chunk.joinToString(","))
                                .addQueryParameter("per_page", chunk.size.toString())
                                .build()
                        list(url).items.forEach { bySlug[it.slug] = it }
                    }
                    val items = slugs.mapNotNull { bySlug[it]?.toSummary() }
                    if (items.isNotEmpty()) return@run MangaPage(items, hasMore = false)
                }
            }
            val page = offset / PAGE_SIZE + 1
            val url =
                mangaQuery(filters)
                    .apply {
                        addQueryParameter("per_page", PAGE_SIZE.toString())
                        addQueryParameter("page", page.toString())
                        if (mode == BrowseMode.SEARCH) {
                            addQueryParameter("search", query)
                            // Without this WordPress sorts matches by date, so exact titles sink.
                            addQueryParameter("orderby", "relevance")
                        } else {
                            addQueryParameter("orderby", "modified")
                            addQueryParameter("order", "desc")
                        }
                    }.build()
            val result = list(url)
            MangaPage(result.items.map { it.toSummary() }, hasMore = page < result.totalPages)
        }

    override fun filters(showAdult: Boolean): SourceFilters =
        run {
            SourceFilters(
                genreTerms()
                    .filterNot { it.name in BLOCKED_GENRES || (!showAdult && it.name in ADULT_GENRES) }
                    .map { Genre(it.id.toString(), it.name.replaceFirstChar { c -> c.uppercase() }) }
                    .sortedBy { it.name },
            )
        }

    override fun details(id: String): MangaDetails =
        run {
            val url = api("manga").addQueryParameter("slug", id).addQueryParameter("_embed", "wp:term").build()
            val manga = list(url).items.firstOrNull() ?: throw IOException("Manga not found on Rawkuma")
            val terms =
                manga.embedded
                    ?.terms
                    .orEmpty()
                    .flatten()

            fun names(taxonomy: String) = terms.filter { it.taxonomy == taxonomy }.map { HtmlText.unescape(it.name) }
            MangaDetails(
                summary = manga.toSummary(),
                description = HtmlText.toText(manga.content?.rendered.orEmpty()),
                authors = (names("series-author") + names("artist")).distinct(),
                status = names("status").firstOrNull().orEmpty(),
                year =
                    manga
                        .released()
                        ?.trim()
                        ?.toIntOrNull(),
                tags = names("genre").filterNot { it in BLOCKED_GENRES },
            )
        }

    override fun chapters(
        id: String,
        language: String,
    ): ChapterFeed =
        run {
            val idUrl = api("manga").addQueryParameter("slug", id).addQueryParameter("_fields", "id,slug").build()
            val mangaId = list(idUrl).items.firstOrNull()?.id ?: throw IOException("Manga not found on Rawkuma")
            val url =
                "$SITE/wp-admin/admin-ajax.php"
                    .toHttpUrl()
                    .newBuilder()
                    .addQueryParameter("manga_id", mangaId.toString())
                    .addQueryParameter("page", "1")
                    .addQueryParameter("action", "chapter_list")
                    .build()
            // The site's own page asks for the list through htmx, with this header; one answer holds every chapter.
            val chapters = RawkumaParser.chapters(get(url, mapOf("HX-Request" to "true")).body)
            Log.i(TAG, "Manga $id: ${chapters.size} chapters")
            ChapterFeed(hosted = chapters, external = emptyList())
        }

    /** The manga list endpoint with the adult exclusions and the filter sheet's choices. */
    private fun mangaQuery(filters: BrowseFilters): HttpUrl.Builder {
        val excluded = genreTerms().filter { it.name in BLOCKED_GENRES || (!filters.showAdult && it.name in ADULT_GENRES) }
        return api("manga").apply {
            addQueryParameter("_fields", "id,slug,title,meta")
            if (excluded.isNotEmpty()) addQueryParameter("genre_exclude", excluded.joinToString(",") { it.id.toString() })
            if (filters.genres.isNotEmpty()) {
                // A title must have every chosen genre, as on the other sources.
                addQueryParameter("genre[terms]", filters.genres.joinToString(","))
                addQueryParameter("genre[operator]", "AND")
            }
            filters.status?.let { status ->
                statusIds()[STATUS_SLUGS.getValue(status)]?.let { addQueryParameter("manga-status", it.toString()) }
            }
        }
    }

    private fun genreTerms(): List<RkGenre> =
        genres ?: run {
            val url = api("genre").addQueryParameter("per_page", "100").addQueryParameter("_fields", "id,name,count").build()
            // The site has a few duplicate names; the most used one is kept.
            parse<List<RkGenre>>(get(url).body, object : TypeToken<List<RkGenre>>() {}.type)
                .groupBy { it.name.lowercase() }
                .map { (_, same) -> same.maxBy { it.count } }
                .also { genres = it }
        }

    private fun statusIds(): Map<String, Long> =
        statuses ?: run {
            val url = api("manga-status").addQueryParameter("_fields", "id,slug").build()
            parse<List<RkTerm>>(get(url).body, object : TypeToken<List<RkTerm>>() {}.type)
                .associate { it.slug to it.id }
                .also { statuses = it }
        }

    private class ListResult(
        val items: List<RkManga>,
        val totalPages: Int,
    )

    private fun list(url: HttpUrl): ListResult {
        val answer = get(url)
        val items = parse<List<RkManga>>(answer.body, object : TypeToken<List<RkManga>>() {}.type)
        return ListResult(items, answer.totalPages)
    }

    private fun RkManga.toSummary() =
        MangaSummary(
            id = slug,
            title = HtmlText.unescape(title?.rendered.orEmpty()),
            coverUrl = thumbnail()?.takeIf { it.startsWith("http") },
            url = "$SITE/manga/$slug/",
        )

    private class Answer(
        val body: String,
        val totalPages: Int,
    )

    private fun get(
        url: HttpUrl,
        headers: Map<String, String> = JSON_HEADERS,
    ): Answer {
        val request =
            Request
                .Builder()
                .url(url)
                .apply { headers.forEach { (name, value) -> header(name, value) } }
                .build()
        return http().newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Rawkuma answered ${response.code}")
            val body = response.body?.string() ?: throw IOException("Empty answer from Rawkuma")
            Answer(body, response.header("X-WP-TotalPages")?.toIntOrNull() ?: 1)
        }
    }

    private fun <T> parse(
        body: String,
        type: Type,
    ): T =
        try {
            gson.fromJson<T>(body, type) ?: throw IOException("Empty answer from Rawkuma")
        } catch (e: JsonParseException) {
            throw IOException("Unexpected answer from Rawkuma", e)
        }

    private fun api(path: String): HttpUrl.Builder = "$SITE/wp-json/wp/v2/$path".toHttpUrl().newBuilder()

    companion object {
        const val KEY = "rawkuma"
        private const val TAG = "RawkumaSource"
        private const val SITE = RawkumaParser.SITE
        private const val PAGE_SIZE = 24
        private const val POPULAR_CHUNK_SIZE = 16
        private val JSON_HEADERS = mapOf("Accept" to "application/json")
        private val HTML_HEADERS = mapOf("Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")

        /** Never offered or shown, adult setting or not. */
        private val BLOCKED_GENRES = setOf("Lolicon", "Shotacon")

        /** Offered, and their titles shown, only when adult titles are on. */
        private val ADULT_GENRES = setOf("Adult", "Ecchi", "Hentai", "Mature", "Smut")
        private val STATUS_SLUGS =
            mapOf(
                SeriesStatus.ONGOING to "ongoing",
                SeriesStatus.COMPLETED to "completed",
                SeriesStatus.HIATUS to "on-hiatus",
                SeriesStatus.CANCELLED to "cancelled",
            )
    }
}

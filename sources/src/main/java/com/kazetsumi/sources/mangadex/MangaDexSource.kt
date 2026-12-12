package com.kazetsumi.sources.mangadex

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.reflect.TypeToken
import com.kazetsumi.source.api.BrowseFilters
import com.kazetsumi.source.api.BrowseMode
import com.kazetsumi.source.api.ChapterFeed
import com.kazetsumi.source.api.Genre
import com.kazetsumi.source.api.IsoDates
import com.kazetsumi.source.api.MangaDetails
import com.kazetsumi.source.api.MangaPage
import com.kazetsumi.source.api.MangaSource
import com.kazetsumi.source.api.MangaSummary
import com.kazetsumi.source.api.SeriesStatus
import com.kazetsumi.source.api.SourceChapter
import com.kazetsumi.source.api.SourceFilters
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.lang.reflect.Type

/**
 * MangaDex through its official API v5 (no login). Requests are made one at a time,
 * well under the API's rate limit, with an honest User-Agent.
 */
class MangaDexSource(
    private val http: () -> OkHttpClient,
) : MangaSource {
    private val gson = Gson()
    override val key = KEY
    override val name = "MangaDex"
    override val checksAvailability = true

    override fun browse(
        mode: BrowseMode,
        query: String,
        offset: Int,
        filters: BrowseFilters,
    ): MangaPage =
        run {
            val url =
                api("manga")
                    .apply {
                        addQueryParameter("limit", PAGE_SIZE.toString())
                        addQueryParameter("offset", offset.toString())
                        addQueryParameter("includes[]", "cover_art")
                        addQueryParameter("hasAvailableChapters", "true")
                        when (mode) {
                            BrowseMode.POPULAR -> addQueryParameter("order[followedCount]", "desc")
                            BrowseMode.LATEST -> addQueryParameter("order[latestUploadedChapter]", "desc")
                            BrowseMode.SEARCH -> {
                                addQueryParameter("title", query)
                                addQueryParameter("order[relevance]", "desc")
                            }
                        }
                        if (filters.language.isNotEmpty()) addQueryParameter("availableTranslatedLanguage[]", filters.language)
                        filters.genres.forEach { addQueryParameter("includedTags[]", it) }
                        filters.status?.let { addQueryParameter("status[]", STATUS.getValue(it)) }
                        contentRatings(filters.showAdult).forEach { addQueryParameter("contentRating[]", it) }
                    }.build()
            val list: MdList<MdManga> = get(url, typeOf<MdList<MdManga>>())
            val items = list.data.orEmpty().map { it.toSummary() }
            MangaPage(items, offset + items.size < (list.total ?: 0))
        }

    /** Genre and theme tags from the API, fetched once per app run. */
    @Volatile private var tags: List<MdTag>? = null

    override fun filters(showAdult: Boolean): SourceFilters =
        run {
            val all = tags ?: get<MdList<MdTag>>(api("manga/tag").build(), typeOf<MdList<MdTag>>()).data.orEmpty().also { tags = it }
            val genres =
                all
                    .filter { it.attributes?.group in TAG_GROUPS }
                    .mapNotNull { tag ->
                        tag.attributes
                            ?.name
                            ?.let(::localized)
                            ?.let { Genre(tag.id, it) }
                    }.filterNot { it.name in BLOCKED_TAGS }
                    .sortedBy { it.name }
            SourceFilters(genres)
        }

    override fun details(id: String): MangaDetails =
        run {
            val url =
                api("manga/$id")
                    .apply {
                        addQueryParameter("includes[]", "cover_art")
                        addQueryParameter("includes[]", "author")
                    }.build()
            val manga = get<MdSingle<MdManga>>(url, typeOf<MdSingle<MdManga>>()).data ?: throw IOException("Manga not found")
            val attributes = manga.attributes
            MangaDetails(
                summary = manga.toSummary(),
                description = localized(attributes?.description),
                authors =
                    manga.relationships
                        .orEmpty()
                        .filter { it.type == "author" }
                        .mapNotNull { it.attributes?.name },
                status = attributes?.status.orEmpty(),
                year = attributes?.year,
                tags = attributes?.tags.orEmpty().mapNotNull { it.attributes?.name?.let(::localized) },
                lastChapter = attributes?.lastChapter.orEmpty(),
            )
        }

    /**
     * Every chapter in [language], newest first, split into chapters MangaDex hosts itself and
     * chapters that only link to a publisher's site (licensed titles).
     */
    override fun chapters(
        id: String,
        language: String,
    ): ChapterFeed =
        run {
            val hosted = mutableListOf<SourceChapter>()
            val external = mutableListOf<SourceChapter>()
            var offset = 0
            while (true) {
                val url =
                    feedUrl(id, language)
                        .apply {
                            addQueryParameter("limit", FEED_PAGE_SIZE.toString())
                            addQueryParameter("offset", offset.toString())
                            addQueryParameter("includes[]", "scanlation_group")
                            addQueryParameter("order[volume]", "desc")
                            addQueryParameter("order[chapter]", "desc")
                        }.build()
                val page: MdList<MdChapter> = get(url, typeOf<MdList<MdChapter>>())
                val items = page.data.orEmpty()
                for (chapter in items) {
                    val link = chapter.attributes?.externalUrl
                    when {
                        link != null -> external += chapter.toChapter(link)
                        chapter.attributes?.isUnavailable != true -> hosted += chapter.toChapter("$SITE/chapter/${chapter.id}")
                    }
                }
                offset += items.size
                if (items.isEmpty() || offset >= (page.total ?: 0)) break
            }
            Log.i(TAG, "Feed $id ($language): ${hosted.size} hosted, ${external.size} external")
            ChapterFeed(hosted, external)
        }

    /** True when MangaDex itself hosts at least one chapter of [id] in [language]. */
    override fun hasHostedChapters(
        id: String,
        language: String,
    ): Boolean =
        run {
            val url =
                feedUrl(id, language)
                    .apply {
                        addQueryParameter("limit", "1")
                        addQueryParameter("includeExternalUrl", "0")
                    }.build()
            val page: MdList<MdChapter> = get(url, typeOf<MdList<MdChapter>>())
            (page.total ?: 0) > 0
        }

    private fun feedUrl(
        id: String,
        language: String,
    ): HttpUrl.Builder =
        api("manga/$id/feed").apply {
            if (language.isNotEmpty()) addQueryParameter("translatedLanguage[]", language)
            contentRatings(showAdult = true).forEach { addQueryParameter("contentRating[]", it) }
        }

    private fun MdManga.toSummary(): MangaSummary {
        val cover =
            relationships
                .orEmpty()
                .firstOrNull { it.type == "cover_art" }
                ?.attributes
                ?.fileName
        return MangaSummary(
            id = id,
            title = title(attributes),
            coverUrl = cover?.let { "$COVER_BASE/$id/$it.$COVER_SIZE.jpg" },
            url = "$SITE/title/$id",
        )
    }

    private fun MdChapter.toChapter(url: String) =
        SourceChapter(
            url = url,
            volume = attributes?.volume.orEmpty(),
            number = attributes?.chapter.orEmpty(),
            title = attributes?.title.orEmpty(),
            language = attributes?.translatedLanguage.orEmpty(),
            group =
                relationships
                    .orEmpty()
                    .firstOrNull { it.type == "scanlation_group" }
                    ?.attributes
                    ?.name
                    .orEmpty(),
            pages = attributes?.pages ?: 0,
            publishedAt = IsoDates.parseEpochMillis(attributes?.publishAt),
        )

    private fun title(attributes: MdMangaAttributes?): String {
        val main = attributes?.title.orEmpty()
        val english = attributes?.altTitles.orEmpty().firstNotNullOfOrNull { it["en"] }
        return main["en"] ?: english ?: main.values.firstOrNull().orEmpty()
    }

    private fun localized(values: Map<String, String>?): String = values?.get("en") ?: values?.values?.firstOrNull().orEmpty()

    private fun contentRatings(showAdult: Boolean) = if (showAdult) RATINGS_ALL else RATINGS_SAFE

    private fun api(path: String): HttpUrl.Builder = "$API/$path".toHttpUrl().newBuilder()

    private fun <T> get(
        url: HttpUrl,
        type: Type,
    ): T {
        val body =
            http().newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) throw IOException("MangaDex answered ${response.code}")
                response.body?.string() ?: throw IOException("Empty answer from MangaDex")
            }
        return try {
            gson.fromJson<T>(body, type) ?: throw IOException("Empty answer from MangaDex")
        } catch (e: JsonParseException) {
            throw IOException("Unexpected answer from MangaDex", e)
        }
    }

    private inline fun <reified T> typeOf(): Type = object : TypeToken<T>() {}.type

    companion object {
        const val KEY = "mangadex"
        private const val TAG = "MangaDexSource"
        private const val API = "https://api.mangadex.org"
        private const val SITE = "https://mangadex.org"
        private const val COVER_BASE = "https://uploads.mangadex.org/covers"
        private const val COVER_SIZE = 256
        private const val PAGE_SIZE = 30
        private const val FEED_PAGE_SIZE = 500
        private val TAG_GROUPS = setOf("genre", "theme")

        /** Never offered, adult setting or not. */
        private val BLOCKED_TAGS = setOf("Loli", "Shota", "Incest")
        private val STATUS =
            mapOf(
                SeriesStatus.ONGOING to "ongoing",
                SeriesStatus.COMPLETED to "completed",
                SeriesStatus.HIATUS to "hiatus",
                SeriesStatus.CANCELLED to "cancelled",
            )
        private val RATINGS_SAFE = listOf("safe", "suggestive")
        private val RATINGS_ALL = listOf("safe", "suggestive", "erotica", "pornographic")
    }
}

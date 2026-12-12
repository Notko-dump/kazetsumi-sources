package com.kazetsumi.source.api

/** A manga as Browse lists it. */
data class MangaSummary(
    val id: String,
    val title: String,
    val coverUrl: String?,
    val url: String,
)

data class MangaDetails(
    val summary: MangaSummary,
    val description: String,
    val authors: List<String>,
    val status: String,
    val year: Int?,
    val tags: List<String>,
    /** Number of the final chapter when the source knows it (finished series), else empty. */
    val lastChapter: String = "",
)

/** A chapter offered by a source; [url] is what gallery-dl downloads. */
data class SourceChapter(
    val url: String,
    val volume: String,
    val number: String,
    val title: String,
    val language: String,
    val group: String,
    val pages: Int,
    /** UTC epoch milliseconds when the chapter was published, or 0 when the source gives no date. */
    val publishedAt: Long = 0L,
)

data class MangaPage(
    val items: List<MangaSummary>,
    val hasMore: Boolean,
)

enum class BrowseMode { POPULAR, LATEST, SEARCH }

/** A title's chapters: [hosted] ones download from the source, [external] ones link to a publisher. */
data class ChapterFeed(
    val hosted: List<SourceChapter>,
    val external: List<SourceChapter>,
)

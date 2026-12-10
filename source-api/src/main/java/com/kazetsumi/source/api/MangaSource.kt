package com.kazetsumi.source.api

/** Filters from settings ([language], [showAdult]) and from the Browse filter sheet. */
data class BrowseFilters(
    /** ISO code such as "en" or "ja"; empty means every language. Sources with one language ignore it. */
    val language: String,
    val showAdult: Boolean,
    /** Genre ids from [SourceFilters.genres]; a title must have all of them. */
    val genres: Set<String> = emptySet(),
    /** Null means any status. */
    val status: SeriesStatus? = null,
)

/** Publication status, the same for every source; each source maps it to its own value. */
enum class SeriesStatus { ONGOING, COMPLETED, HIATUS, CANCELLED }

/** A genre a source can filter by; [id] is what the source's search takes. */
data class Genre(
    val id: String,
    val name: String,
)

/** What the filter sheet offers for a source. */
data class SourceFilters(
    val genres: List<Genre>,
)

/**
 * A site Browse can list, search and open natively. Downloads still go through gallery-dl, so
 * every [SourceChapter.url] a source returns must be one gallery-dl supports.
 *
 * Sources live in the separately released source pack (module `:sources`). Every call blocks on
 * the network; the app calls them off the main thread. Keep the parsing in a separate object with
 * unit tests on saved markup.
 */
interface MangaSource {
    /** Stable id, stored in settings and in Library entries (for example "mangadex"). */
    val key: String

    /** Name shown in the source picker. */
    val name: String

    fun browse(
        mode: BrowseMode,
        query: String,
        offset: Int,
        filters: BrowseFilters,
    ): MangaPage

    /** Genres to offer; [showAdult] adds adult ones where the source has them. */
    fun filters(showAdult: Boolean): SourceFilters

    fun details(id: String): MangaDetails

    /** Every chapter, newest first. */
    fun chapters(
        id: String,
        language: String,
    ): ChapterFeed

    /** False when the source lists the title but hosts none of its chapters (licensed); checked after a page shows. */
    fun hasHostedChapters(
        id: String,
        language: String,
    ): Boolean = true

    /** Whether [hasHostedChapters] is worth asking; skips needless requests for sources that always host. */
    val checksAvailability: Boolean get() = false
}

package com.kazetsumi.sources.mangadex

import com.google.gson.annotations.SerializedName

// Raw MangaDex API v5 responses, read with Gson; only the fields the app uses.

internal data class MdList<T>(
    val data: List<T>? = null,
    val total: Int? = null,
)

internal data class MdSingle<T>(
    val data: T? = null,
)

internal data class MdManga(
    val id: String = "",
    val attributes: MdMangaAttributes? = null,
    val relationships: List<MdRelationship>? = null,
)

internal data class MdMangaAttributes(
    val title: Map<String, String>? = null,
    val altTitles: List<Map<String, String>>? = null,
    val description: Map<String, String>? = null,
    val status: String? = null,
    val year: Int? = null,
    val lastChapter: String? = null,
    val contentRating: String? = null,
    val tags: List<MdTag>? = null,
)

internal data class MdTag(
    val id: String = "",
    val attributes: MdTagAttributes? = null,
)

internal data class MdTagAttributes(
    val name: Map<String, String>? = null,
    /** "genre", "theme", "format" or "content". */
    val group: String? = null,
)

internal data class MdRelationship(
    val id: String = "",
    val type: String = "",
    val attributes: MdRelationshipAttributes? = null,
)

internal data class MdRelationshipAttributes(
    val fileName: String? = null,
    val name: String? = null,
)

internal data class MdChapter(
    val id: String = "",
    val attributes: MdChapterAttributes? = null,
    val relationships: List<MdRelationship>? = null,
)

internal data class MdChapterAttributes(
    val volume: String? = null,
    val chapter: String? = null,
    val title: String? = null,
    val translatedLanguage: String? = null,
    val pages: Int? = null,
    val externalUrl: String? = null,
    val isUnavailable: Boolean? = null,
    @SerializedName("publishAt") val publishAt: String? = null,
)

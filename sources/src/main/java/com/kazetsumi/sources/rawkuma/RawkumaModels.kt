package com.kazetsumi.sources.rawkuma

import com.google.gson.annotations.SerializedName

/** The parts of Rawkuma's WordPress REST answers Kazetsumi reads. */
internal data class RkManga(
    val id: Long = 0,
    val slug: String = "",
    val title: RkRendered? = null,
    val content: RkRendered? = null,
    val meta: RkMetaWrapper? = null,
    @SerializedName("_embedded") val embedded: RkEmbedded? = null,
)

internal data class RkRendered(
    val rendered: String = "",
)

internal data class RkMetaWrapper(
    val meta: RkMeta? = null,
)

internal data class RkMeta(
    val thumbnail: String? = null,
    val released: String? = null,
)

internal data class RkEmbedded(
    @SerializedName("wp:term") val terms: List<List<RkTerm>>? = null,
)

internal data class RkTerm(
    val id: Long = 0,
    val name: String = "",
    val slug: String = "",
    val taxonomy: String = "",
)

internal data class RkGenre(
    val id: Long = 0,
    val name: String = "",
    val count: Int = 0,
)

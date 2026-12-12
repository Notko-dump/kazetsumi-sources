package com.kazetsumi.sources.rawkuma

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName

/** The parts of Rawkuma's WordPress REST answers Kazetsumi reads. */
internal data class RkManga(
    val id: Long = 0,
    val slug: String = "",
    val title: RkRendered? = null,
    val content: RkRendered? = null,
    /** WordPress sometimes serialises an empty meta map as [] instead of {}. */
    val meta: JsonElement? = null,
    @SerializedName("_embedded") val embedded: RkEmbedded? = null,
) {
    fun thumbnail(): String? = innerMeta()?.stringOrNull("thumbnail")

    fun released(): String? = innerMeta()?.stringOrNull("released")

    private fun innerMeta(): JsonObject? {
        val outer = meta?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        return outer.get("meta")?.takeIf { it.isJsonObject }?.asJsonObject ?: outer
    }

    private fun JsonObject.stringOrNull(name: String): String? = get(name)?.takeIf { it.isJsonPrimitive }?.asString
}

internal data class RkRendered(
    val rendered: String = "",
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

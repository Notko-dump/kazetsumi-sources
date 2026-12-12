package com.kazetsumi.source.api

import okhttp3.OkHttpClient

/**
 * Version of this API. Raise [SOURCE_API_VERSION] whenever a type or member is added or changed.
 * Keep [MIN_SOURCE_API_VERSION] at the oldest API version that remains binary-compatible so
 * existing installed packs keep working after an app update.
 */
const val MIN_SOURCE_API_VERSION = 1
const val SOURCE_API_VERSION = 2

/**
 * Entry point of a source pack. The pack names its implementing class in its manifest; the app
 * creates it through a public no-argument constructor.
 */
interface SourcePack {
    /** Native sources, in picker order. */
    fun sources(http: () -> OkHttpClient): List<MangaSource>

    /** Sites on the browser's start page. */
    val startSites: List<SiteLink>

    /** Sites offered by "Search other sites" on a title. */
    val searchSites: List<OtherSite>
}

/** A site the browser can open. */
data class SiteLink(
    val name: String,
    val url: String,
)

/** A manga site gallery-dl downloads from, with its title search page. */
data class OtherSite(
    val name: String,
    val host: String,
    private val searchPrefix: String,
    private val searchSuffix: String = "",
) {
    fun searchUrl(title: String): String =
        searchPrefix +
            java.net.URLEncoder
                .encode(title.trim(), "UTF-8")
                .replace("+", "%20") + searchSuffix
}

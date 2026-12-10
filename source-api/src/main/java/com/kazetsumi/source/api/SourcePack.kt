package com.kazetsumi.source.api

import okhttp3.OkHttpClient

/**
 * Version of this API. A source pack built against another version is refused with a clear
 * message instead of crashing; raise it whenever a type or member here changes.
 */
const val SOURCE_API_VERSION = 1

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

package com.kazetsumi.sources

import com.kazetsumi.source.api.OtherSite

/**
 * Sites offered by "Search other sites", in order. Each one opened without DNS-over-HTTPS and
 * downloaded through gallery-dl when checked in December 2026 (MangaKakalot, Fanfox and
 * MangaTaro failed then and were left out).
 */
object OtherSites {
    val ALL =
        listOf(
            OtherSite("Weeb Central", "weebcentral.com", "https://weebcentral.com/search?text="),
            OtherSite("MangaHere", "mangahere.cc", "https://www.mangahere.cc/search?title="),
            OtherSite("MangaTown", "mangatown.com", "https://www.mangatown.com/search?name="),
            OtherSite("MangaRead", "mangaread.org", "https://www.mangaread.org/?s=", searchSuffix = "&post_type=wp-manga"),
        )
}

package com.kazetsumi.sources

import com.kazetsumi.source.api.MangaSource
import com.kazetsumi.source.api.OtherSite
import com.kazetsumi.source.api.SiteLink
import com.kazetsumi.source.api.SourcePack
import com.kazetsumi.sources.mangadex.MangaDexSource
import com.kazetsumi.sources.rawkuma.RawkumaSource
import com.kazetsumi.sources.weebcentral.WeebCentralSource
import okhttp3.OkHttpClient

/** The source pack's entry point, named in its manifest (see tools/build-source-pack.sh). */
class Pack : SourcePack {
    override fun sources(http: () -> OkHttpClient): List<MangaSource> =
        listOf(MangaDexSource(http), WeebCentralSource(http), RawkumaSource(http))

    /**
     * Sites that opened without DNS-over-HTTPS and downloaded through gallery-dl when checked in
     * December 2026. MangaDex is left out (blocked by some ISPs, and native in Browse), as are
     * MangaKakalot (Cloudflare check) and Fanfox (blocked). Check again before adding one.
     */
    override val startSites =
        listOf(
            SiteLink("Weeb Central", "https://weebcentral.com"),
            SiteLink("Webtoons", "https://www.webtoons.com/en/"),
            SiteLink("MangaHere", "https://www.mangahere.cc"),
            SiteLink("MangaTown", "https://www.mangatown.com"),
            SiteLink("MangaRead", "https://www.mangaread.org"),
            SiteLink("Rawkuma (raw)", "https://rawkuma.net"),
        )

    override val searchSites: List<OtherSite> = OtherSites.ALL
}

package com.nuvio.tv.core.tmdb

import com.nuvio.tv.BuildConfig
import com.nuvio.tv.domain.model.Addon
import com.nuvio.tv.domain.model.AddonResource
import com.nuvio.tv.domain.model.CatalogDescriptor
import com.nuvio.tv.domain.model.CatalogExtra
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.TmdbCollectionFilters
import com.nuvio.tv.domain.model.TmdbCollectionMediaType
import com.nuvio.tv.domain.model.TmdbCollectionSort
import com.nuvio.tv.domain.model.TmdbCollectionSource
import com.nuvio.tv.domain.model.TmdbCollectionSourceType
import java.time.LocalDate

/**
 * The Indian rows of the Home screen, served from TMDB discover. They are exposed as a built-in
 * addon so lazy loading, the hero, "See all" and the catalog order settings work as for any addon.
 */
object IndianHomeCatalogs {
    const val BASE_URL = "cinemaos-india://home"
    private const val ADDON_ID = "cinemaos.india"

    /** TMDB returns 20 results per discover page. */
    const val PAGE_SIZE = 20

    private const val NEW_RELEASE_DAYS = 180L
    private const val TOP_RATED_MIN_VOTES = 200

    // News, reality, soap and talk shows would otherwise fill the popular series row.
    private const val NON_FICTION_TV_GENRES = "10763,10764,10766,10767"

    private class Row(
        val id: String,
        val name: String,
        val media: TmdbCollectionMediaType = TmdbCollectionMediaType.MOVIE,
        val language: String? = null,
        val sort: TmdbCollectionSort = TmdbCollectionSort.POPULAR_DESC,
        val newOnly: Boolean = false,
        val minVotes: Int? = null
    )

    // Home shows the rows in this order.
    private val rows = listOf(
        Row("new", "New in India", newOnly = true),
        Row("hindi", "Hindi", language = "hi"),
        Row("series", "Popular Indian", media = TmdbCollectionMediaType.TV),
        Row("tamil", "Tamil", language = "ta"),
        Row("telugu", "Telugu", language = "te"),
        Row("malayalam", "Malayalam", language = "ml"),
        Row("kannada", "Kannada", language = "kn"),
        Row("toprated", "Top Rated Indian", sort = TmdbCollectionSort.VOTE_AVERAGE_DESC, minVotes = TOP_RATED_MIN_VOTES),
        Row("punjabi", "Punjabi", language = "pa"),
        Row("bengali", "Bengali", language = "bn"),
        Row("marathi", "Marathi", language = "mr")
    )

    private val addon = Addon(
        id = ADDON_ID,
        name = "CinemaOS India",
        version = "1",
        description = null,
        logo = null,
        baseUrl = BASE_URL,
        catalogs = rows.map { row ->
            CatalogDescriptor(
                type = if (row.media == TmdbCollectionMediaType.TV) ContentType.SERIES else ContentType.MOVIE,
                id = row.id,
                name = row.name,
                extra = listOf(CatalogExtra(name = "skip")),
                pageSize = PAGE_SIZE,
                showInHome = true,
                hasExplicitShowInHome = true
            )
        },
        types = listOf(ContentType.MOVIE, ContentType.SERIES),
        resources = listOf(AddonResource(name = "catalog", types = emptyList(), idPrefixes = null))
    )

    /**
     * Puts the Indian rows first and leaves out Cinemeta's worldwide rows. Addons the user added
     * stay. Without a TMDB key the Indian rows cannot load, so the list is returned unchanged.
     */
    fun applyTo(addons: List<Addon>): List<Addon> {
        if (BuildConfig.TMDB_API_KEY.isBlank()) return addons
        return listOf(addon) + addons.filterNot { it.baseUrl.contains("cinemeta", ignoreCase = true) }
    }

    fun source(catalogId: String, today: LocalDate = LocalDate.now()): TmdbCollectionSource? {
        val row = rows.firstOrNull { it.id == catalogId } ?: return null
        val isSeries = row.media == TmdbCollectionMediaType.TV
        return TmdbCollectionSource(
            sourceType = TmdbCollectionSourceType.DISCOVER,
            title = row.name,
            mediaType = row.media,
            sortBy = row.sort.value,
            filters = TmdbCollectionFilters(
                withOriginCountry = "IN",
                withOriginalLanguage = row.language,
                withoutGenres = if (isSeries) NON_FICTION_TV_GENRES else null,
                releaseDateGte = if (row.newOnly) today.minusDays(NEW_RELEASE_DAYS).toString() else null,
                releaseDateLte = today.toString(),
                voteCountGte = row.minVotes
            )
        )
    }
}

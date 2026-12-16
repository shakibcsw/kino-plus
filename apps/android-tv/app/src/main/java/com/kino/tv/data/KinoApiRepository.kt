package com.kino.tv.data

import com.kino.tv.util.getUnsafeOkHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/**
 * Repository that routes all media data requests through our Kino Plus backend API (`apps/api`),
 * avoiding any direct TMDB API calls or TMDB API keys on the Android device.
 */
class KinoApiRepository {
    private val apiBaseUrl = "http://10.0.2.2:5000/movies"
    private val client = getUnsafeOkHttpClient()

    private val sampleVideoUrls = listOf(
        "https://cdn.plyr.io/static/demo/View_From_A_Blue_Moon_Trailer-720p.mp4",
        "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
        "http://vjs.zencdn.net/v/oceans.mp4",
        "https://devstreaming-cdn.apple.com/videos/streaming/examples/bipbop_4x3/bipbop_4x3_variant.m3u8"
    )

    suspend fun getTrendingMovies(): List<MediaItem> = withContext(Dispatchers.IO) {
        fetchMediaList("trending?timeWindow=day")
    }

    suspend fun getTrendingTV(): List<MediaItem> = withContext(Dispatchers.IO) {
        fetchMediaList("trending?timeWindow=week")
    }

    suspend fun getPopularTV(): List<MediaItem> = withContext(Dispatchers.IO) {
        fetchMediaList("binge")
    }

    suspend fun getTopRatedMovies(): List<MediaItem> = withContext(Dispatchers.IO) {
        fetchMediaList("recommended")
    }

    suspend fun getMostWatchlisted(): List<MediaItem> = withContext(Dispatchers.IO) {
        fetchMediaList("watchlisted")
    }

    suspend fun getRecommendedMovies(): List<MediaItem> = withContext(Dispatchers.IO) {
        fetchMediaList("recommended")
    }

    suspend fun getBingeWorthyShows(): List<MediaItem> = withContext(Dispatchers.IO) {
        fetchMediaList("binge")
    }

    suspend fun getHorrorMovies(): List<MediaItem> = withContext(Dispatchers.IO) {
        fetchMediaList("horror")
    }

    suspend fun getAnimeShows(): List<MediaItem> = withContext(Dispatchers.IO) {
        fetchMediaList("anime")
    }

    suspend fun getActionMovies(): List<MediaItem> = withContext(Dispatchers.IO) {
        fetchMediaList("action")
    }

    suspend fun getSciFiMovies(): List<MediaItem> = withContext(Dispatchers.IO) {
        fetchMediaList("scifi")
    }

    suspend fun getAwardWinningDramas(): List<MediaItem> = withContext(Dispatchers.IO) {
        fetchMediaList("dramas")
    }

    suspend fun getRealityShows(): List<MediaItem> = withContext(Dispatchers.IO) {
        fetchMediaList("reality")
    }

    suspend fun getRecommendations(tmdbId: Long, isMovie: Boolean): List<MediaItem> = withContext(Dispatchers.IO) {
        val full = getFullMediaDetails(tmdbId, isMovie)
        val recs = full?.recommendations.orEmpty()
        recs.ifEmpty { getTrendingMovies() }
    }

    suspend fun searchMedia(query: String): List<MediaItem> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        try {
            val encoded = java.net.URLEncoder.encode(query.trim(), "UTF-8")
            fetchMediaList("search?query=$encoded")
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun getSearchRecommendations(): List<MediaItem> = withContext(Dispatchers.IO) {
        getTrendingMovies()
    }

    suspend fun getMediaByGenre(genre: String): List<MediaItem> = withContext(Dispatchers.IO) {
        try {
            val encoded = java.net.URLEncoder.encode(genre.trim(), "UTF-8")
            fetchMediaList("category/$encoded")
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun getLogo(id: Long, isMovie: Boolean): String? = withContext(Dispatchers.IO) {
        val type = if (isMovie) "movie" else "tv"
        val urlString = "$apiBaseUrl/$id/logo?type=$type"
        try {
            val request = Request.Builder().url(urlString).build()
            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val responseText = response.body?.string() ?: ""
                val jsonObject = JSONObject(responseText)
                val data = jsonObject.optJSONObject("data")
                return@withContext data?.optString("logo")?.takeIf { it.isNotBlank() && it != "null" }
            }
        } catch (_: Exception) {}
        return@withContext null
    }

    suspend fun getMediaDetails(id: Long, isMovie: Boolean): MediaItem? = withContext(Dispatchers.IO) {
        getFullMediaDetails(id, isMovie)?.mediaItem
    }

    suspend fun getFullMediaDetails(id: Long, isMovie: Boolean): FullMediaDetails? = withContext(Dispatchers.IO) {
        val type = if (isMovie) "movie" else "tv"
        val urlString = "$apiBaseUrl/details/$id?type=$type"
        try {
            val request = Request.Builder().url(urlString).build()
            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val responseText = response.body?.string() ?: ""
                val jsonObject = JSONObject(responseText)
                val data = jsonObject.optJSONObject("data") ?: return@withContext null

                val mediaItem = parseSingleMediaItem(data)

                val seasons = mutableListOf<TvSeason>()
                val seasonsArray = data.optJSONArray("seasons")
                if (seasonsArray != null) {
                    for (i in 0 until seasonsArray.length()) {
                        val sObj = seasonsArray.getJSONObject(i)
                        val sNum = sObj.optInt("seasonNumber", sObj.optInt("season_number", i + 1))
                        if (sNum > 0) {
                            seasons.add(
                                TvSeason(
                                    seasonNumber = sNum,
                                    name = sObj.optString("name", "Season $sNum"),
                                    episodeCount = sObj.optInt("episodeCount", sObj.optInt("episode_count", 0))
                                )
                            )
                        }
                    }
                }

                val recommendations = parseMediaArray(data.optJSONArray("recommendations"))
                val studioWorks = parseMediaArray(data.optJSONArray("studioWorks"))
                val castWorks = parseMediaArray(data.optJSONArray("castWorks"))
                val studioName = data.optString("studioName", "").takeIf { it.isNotBlank() && it != "null" } ?: ""

                return@withContext FullMediaDetails(
                    mediaItem = mediaItem,
                    seasons = seasons,
                    recommendations = recommendations,
                    studioWorks = studioWorks,
                    studioName = studioName,
                    castWorks = castWorks
                )
            }
        } catch (_: Exception) {}
        null
    }

    suspend fun getStreamInfo(tmdbId: Long, isMovie: Boolean, season: Int = 1, episode: Int = 1): StreamInfo? = withContext(Dispatchers.IO) {
        val introSegments = getIntroSegments(tmdbId, season, episode, isMovie)
        val sampleIndex = (tmdbId % sampleVideoUrls.size).toInt().coerceIn(0, sampleVideoUrls.size - 1)
        val playableUrl = sampleVideoUrls[sampleIndex]
        StreamInfo(
            url = playableUrl,
            subtitles = emptyList(),
            referer = "",
            introSegments = introSegments,
            sources = listOf(
                StreamSource(name = "Fallback Stream", provider = "CDN", url = playableUrl)
            )
        )
    }

    suspend fun getIntroSegments(tmdbId: Long, season: Int = 1, episode: Int = 1, isMovie: Boolean = false): List<IntroSegment> = withContext(Dispatchers.IO) {
        if (isMovie) return@withContext emptyList()
        val urlString = "https://api.theintrodb.org/v3/media?tmdb_id=$tmdbId&season=$season&episode=$episode"
        try {
            val request = Request.Builder()
                .url(urlString)
                .addHeader("User-Agent", "Mozilla/5.0")
                .build()
            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val body = response.body?.string() ?: ""
                val json = JSONObject(body)
                val intros = json.optJSONArray("intro")
                if (intros != null && intros.length() > 0) {
                    val list = mutableListOf<IntroSegment>()
                    for (i in 0 until intros.length()) {
                        val obj = intros.getJSONObject(i)
                        val startMs = if (!obj.isNull("start_ms")) obj.optLong("start_ms", 0L)
                        else if (!obj.isNull("start")) (obj.optDouble("start", 0.0) * 1000).toLong()
                        else 0L
                        val endMs = if (!obj.isNull("end_ms")) obj.optLong("end_ms", 0L)
                        else if (!obj.isNull("end")) (obj.optDouble("end", 0.0) * 1000).toLong()
                        else 0L
                        if (endMs > startMs && endMs > 0) {
                            list.add(IntroSegment(startMs, endMs))
                        }
                    }
                    return@withContext list
                }
            }
        } catch (_: Exception) {}
        emptyList()
    }

    suspend fun getTvSeasons(tmdbId: Long): List<TvSeason> = withContext(Dispatchers.IO) {
        val urlString = "$apiBaseUrl/details/$tmdbId?type=tv"
        try {
            val request = Request.Builder().url(urlString).build()
            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val json = JSONObject(response.body?.string() ?: "")
                val data = json.optJSONObject("data")
                val seasonsArray = data?.optJSONArray("seasons")
                if (seasonsArray != null) {
                    val list = mutableListOf<TvSeason>()
                    for (i in 0 until seasonsArray.length()) {
                        val sObj = seasonsArray.getJSONObject(i)
                        val sNum = sObj.optInt("seasonNumber", sObj.optInt("season_number", i + 1))
                        if (sNum > 0) {
                            list.add(
                                TvSeason(
                                    seasonNumber = sNum,
                                    name = sObj.optString("name", "Season $sNum"),
                                    episodeCount = sObj.optInt("episodeCount", sObj.optInt("episode_count", 0))
                                )
                            )
                        }
                    }
                    if (list.isNotEmpty()) return@withContext list
                }
            }
        } catch (_: Exception) {}
        listOf(TvSeason(1, "Season 1", 8))
    }

    suspend fun getTvEpisodes(tmdbId: Long, seasonNumber: Int): List<TvEpisode> = withContext(Dispatchers.IO) {
        val urlString = "$apiBaseUrl/tv/$tmdbId/season/$seasonNumber"
        try {
            val request = Request.Builder().url(urlString).build()
            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val json = JSONObject(response.body?.string() ?: "")
                val episodesArray = json.optJSONArray("data")
                if (episodesArray != null) {
                    val list = mutableListOf<TvEpisode>()
                    for (i in 0 until episodesArray.length()) {
                        val epObj = episodesArray.getJSONObject(i)
                        val epNum = epObj.optInt("episodeNumber", epObj.optInt("episode_number", i + 1))
                        list.add(
                            TvEpisode(
                                episodeNumber = epNum,
                                seasonNumber = seasonNumber,
                                name = epObj.optString("name", "Episode $epNum"),
                                overview = epObj.optString("overview", ""),
                                stillPath = epObj.optString("still", epObj.optString("still_path", ""))
                                    .takeIf { it.isNotBlank() && it != "null" },
                                runtime = epObj.optInt("runtime", 0),
                                airDate = epObj.optString("airDate", epObj.optString("air_date", "")),
                                rating = epObj.optDouble("rating", 0.0)
                            )
                        )
                    }
                    if (list.isNotEmpty()) return@withContext list
                }
            }
        } catch (_: Exception) {}
        emptyList()
    }

    private fun fetchMediaList(endpoint: String): List<MediaItem> {
        return try {
            val urlString = "$apiBaseUrl/$endpoint"
            val request = Request.Builder().url(urlString).build()
            val response = client.newCall(request).execute()

            if (response.isSuccessful) {
                val responseText = response.body?.string() ?: ""
                parseApiResponseList(responseText)
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseMediaArray(array: JSONArray?): List<MediaItem> {
        if (array == null) return emptyList()
        val list = mutableListOf<MediaItem>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            list.add(parseSingleMediaItem(obj))
        }
        return list
    }

    private fun parseApiResponseList(jsonString: String): List<MediaItem> {
        val list = mutableListOf<MediaItem>()
        try {
            val jsonObject = JSONObject(jsonString)
            val data = jsonObject.opt("data")

            val resultsArray: JSONArray = when (data) {
                is JSONArray -> data
                is JSONObject -> data.optJSONArray("results") ?: JSONArray()
                else -> JSONArray()
            }

            for (i in 0 until resultsArray.length()) {
                val item = resultsArray.getJSONObject(i)
                list.add(parseSingleMediaItem(item))
            }
        } catch (_: Exception) {}
        return list
    }

    private fun parseSingleMediaItem(item: JSONObject): MediaItem {
        val id = item.optLong("id", 0L)
        val title = item.optString("title", item.optString("name", "Untitled"))
        val overview = item.optString("overview", "No description available.")
        val posterPath = item.optString("poster", item.optString("posterPath", "")).takeIf { it.isNotBlank() && it != "null" }
        val backdropPath = item.optString("backdrop", item.optString("backdropPath", "")).takeIf { it.isNotBlank() && it != "null" }
        val logoPath = item.optString("logo", item.optString("logoPath", "")).takeIf { it.isNotBlank() && it != "null" }
        val releaseDate = item.optString("releaseDate", item.optString("release_date", "2024"))
        val year = item.optString("releaseYear", if (releaseDate.length >= 4) releaseDate.substring(0, 4) else "2024")
        val ratingDouble = item.optDouble("rating", 8.0)
        val rating = item.optString("certification", if (ratingDouble > 8.0) "TV-MA" else "PG-13")
        val mediaType = item.optString("mediaType", "movie")
        val isMovie = mediaType == "movie"

        val genresList = mutableListOf<String>()
        val genresArr = item.optJSONArray("genres")
        if (genresArr != null) {
            for (i in 0 until genresArr.length()) {
                genresList.add(genresArr.optString(i))
            }
        }

        val durationOrSeasons = item.optString("runtime", if (isMovie) "2h 15m" else "2 Seasons")

        return MediaItem(
            id = id,
            title = title,
            overview = overview,
            posterPath = posterPath,
            backdropPath = backdropPath,
            logoPath = logoPath,
            releaseDate = releaseDate,
            rating = rating,
            genres = if (genresList.isNotEmpty()) genresList else if (isMovie) listOf("Action", "Drama") else listOf("Sci-Fi", "Mystery"),
            year = year,
            durationOrSeasons = durationOrSeasons,
            isMovie = isMovie
        )
    }
}

/**
 * Type alias so all existing UI composables referencing `TmdbRepository` work seamlessly.
 */
typealias TmdbRepository = KinoApiRepository

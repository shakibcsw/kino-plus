package com.kino.tv.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import org.json.JSONArray
import org.json.JSONObject

data class ContinueWatchingItem(
    val tmdbId: Long,
    val title: String,
    val posterPath: String?,
    val backdropPath: String?,
    val isMovie: Boolean,
    val season: Int = 1,
    val episode: Int = 1,
    val episodeTitle: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis(),
    val year: String = "",
    val overview: String = ""
) {
    val progressRatio: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    val progressPercent: Int
        get() = (progressRatio * 100).toInt()

    fun toMediaItem(): MediaItem = MediaItem(
        id = tmdbId,
        title = title,
        overview = if (overview.isNotBlank()) overview else if (episodeTitle.isNotEmpty()) "S$season:E$episode \"$episodeTitle\"" else if (!isMovie) "S$season:E$episode" else "Continue Watching",
        posterPath = posterPath,
        backdropPath = backdropPath,
        isMovie = isMovie,
        durationOrSeasons = if (isMovie) "$progressPercent% watched" else "S$season:E$episode",
        year = year
    )
}

class UserDataRepository private constructor(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("damncool_user_data", Context.MODE_PRIVATE)

    private val _watchlist = mutableStateOf<List<MediaItem>>(loadWatchlist())
    val watchlist: State<List<MediaItem>> = _watchlist

    private val _continueWatching = mutableStateOf<List<ContinueWatchingItem>>(loadContinueWatching())
    val continueWatching: State<List<ContinueWatchingItem>> = _continueWatching

    private val _searchHistory = mutableStateOf<List<String>>(loadSearchHistory())
    val searchHistory: State<List<String>> = _searchHistory

    companion object {
        @Volatile
        private var instance: UserDataRepository? = null

        fun getInstance(context: Context): UserDataRepository {
            return instance ?: synchronized(this) {
                instance ?: UserDataRepository(context.applicationContext).also { instance = it }
            }
        }
    }

    // --- Watchlist ---
    private fun loadWatchlist(): List<MediaItem> {
        val jsonStr = prefs.getString("watchlist", null) ?: return emptyList()
        return try {
            val arr = JSONArray(jsonStr)
            val list = mutableListOf<MediaItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val genresArr = obj.optJSONArray("genres")
                val genres = mutableListOf<String>()
                if (genresArr != null) {
                    for (g in 0 until genresArr.length()) {
                        genres.add(genresArr.getString(g))
                    }
                }
                list.add(
                    MediaItem(
                        id = obj.getLong("id"),
                        title = obj.getString("title"),
                        overview = obj.optString("overview", ""),
                        posterPath = obj.optString("posterPath").takeIf { it.isNotEmpty() && it != "null" },
                        backdropPath = obj.optString("backdropPath").takeIf { it.isNotEmpty() && it != "null" },
                        rating = obj.optString("rating", "PG-13"),
                        genres = if (genres.isNotEmpty()) genres else listOf("Action"),
                        year = obj.optString("year", ""),
                        durationOrSeasons = obj.optString("durationOrSeasons", ""),
                        isMovie = obj.optBoolean("isMovie", true)
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun isInWatchlist(id: Long): Boolean {
        return _watchlist.value.any { it.id == id }
    }

    fun toggleWatchlist(item: MediaItem) {
        if (isInWatchlist(item.id)) {
            removeFromWatchlist(item.id)
        } else {
            addToWatchlist(item)
        }
    }

    fun addToWatchlist(item: MediaItem) {
        val current = _watchlist.value.toMutableList()
        current.removeAll { it.id == item.id }
        current.add(0, item)
        _watchlist.value = current
        saveWatchlist(current)
    }

    fun removeFromWatchlist(id: Long) {
        val current = _watchlist.value.toMutableList()
        current.removeAll { it.id == id }
        _watchlist.value = current
        saveWatchlist(current)
    }

    private fun saveWatchlist(items: List<MediaItem>) {
        try {
            val arr = JSONArray()
            for (item in items) {
                val obj = JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("overview", item.overview)
                    put("posterPath", item.posterPath ?: "")
                    put("backdropPath", item.backdropPath ?: "")
                    put("rating", item.rating)
                    put("year", item.year)
                    put("durationOrSeasons", item.durationOrSeasons)
                    put("isMovie", item.isMovie)
                    val gArr = JSONArray()
                    item.genres.forEach { gArr.put(it) }
                    put("genres", gArr)
                }
                arr.put(obj)
            }
            prefs.edit().putString("watchlist", arr.toString()).apply()
        } catch (_: Exception) {}
    }

    // --- Continue Watching ---
    private fun loadContinueWatching(): List<ContinueWatchingItem> {
        val jsonStr = prefs.getString("continue_watching", null) ?: return emptyList()
        return try {
            val arr = JSONArray(jsonStr)
            val list = mutableListOf<ContinueWatchingItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    ContinueWatchingItem(
                        tmdbId = obj.getLong("tmdbId"),
                        title = obj.getString("title"),
                        posterPath = obj.optString("posterPath").takeIf { it.isNotBlank() && it != "null" },
                        backdropPath = obj.optString("backdropPath").takeIf { it.isNotBlank() && it != "null" },
                        isMovie = obj.optBoolean("isMovie", true),
                        season = obj.optInt("season", 1),
                        episode = obj.optInt("episode", 1),
                        episodeTitle = obj.optString("episodeTitle", ""),
                        positionMs = obj.optLong("positionMs", 0L),
                        durationMs = obj.optLong("durationMs", 0L),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                        year = obj.optString("year", ""),
                        overview = obj.optString("overview", "")
                    )
                )
            }
            list.sortedByDescending { it.updatedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveProgress(item: ContinueWatchingItem) {
        if (item.durationMs <= 0 || item.positionMs < 5000L) return

        val current = _continueWatching.value.toMutableList()
        val existing = current.find { it.tmdbId == item.tmdbId }
        val poster = item.posterPath?.takeIf { it.isNotBlank() } ?: existing?.posterPath
        val backdrop = item.backdropPath?.takeIf { it.isNotBlank() } ?: existing?.backdropPath
        val year = item.year.ifBlank { existing?.year ?: "" }
        val overview = item.overview.ifBlank { existing?.overview ?: "" }
        val updatedItem = item.copy(
            posterPath = poster,
            backdropPath = backdrop,
            year = year,
            overview = overview
        )

        current.removeAll { it.tmdbId == item.tmdbId }

        if (item.positionMs.toFloat() / item.durationMs < 0.95f) {
            current.add(0, updatedItem)
        }

        _continueWatching.value = current
        saveContinueWatching(current)
    }

    fun updateContinueWatchingItemMedia(
        tmdbId: Long,
        posterPath: String?,
        backdropPath: String?,
        title: String? = null,
        year: String? = null,
        overview: String? = null
    ) {
        val current = _continueWatching.value.toMutableList()
        val index = current.indexOfFirst { it.tmdbId == tmdbId }
        if (index >= 0) {
            val old = current[index]
            val updated = old.copy(
                posterPath = posterPath?.takeIf { it.isNotBlank() } ?: old.posterPath,
                backdropPath = backdropPath?.takeIf { it.isNotBlank() } ?: old.backdropPath,
                title = title?.takeIf { it.isNotBlank() } ?: old.title,
                year = year?.takeIf { it.isNotBlank() } ?: old.year,
                overview = overview?.takeIf { it.isNotBlank() } ?: old.overview
            )
            current[index] = updated
            _continueWatching.value = current
            saveContinueWatching(current)
        }
    }

    fun removeContinueWatching(tmdbId: Long) {
        val current = _continueWatching.value.toMutableList()
        current.removeAll { it.tmdbId == tmdbId }
        _continueWatching.value = current
        saveContinueWatching(current)
    }

    private fun saveContinueWatching(items: List<ContinueWatchingItem>) {
        try {
            val arr = JSONArray()
            for (item in items) {
                val obj = JSONObject().apply {
                    put("tmdbId", item.tmdbId)
                    put("title", item.title)
                    put("posterPath", item.posterPath ?: "")
                    put("backdropPath", item.backdropPath ?: "")
                    put("isMovie", item.isMovie)
                    put("season", item.season)
                    put("episode", item.episode)
                    put("episodeTitle", item.episodeTitle)
                    put("positionMs", item.positionMs)
                    put("durationMs", item.durationMs)
                    put("updatedAt", item.updatedAt)
                    put("year", item.year)
                    put("overview", item.overview)
                }
                arr.put(obj)
            }
            prefs.edit().putString("continue_watching", arr.toString()).apply()
        } catch (_: Exception) {}
    }

    // --- Search History ---
    private fun loadSearchHistory(): List<String> {
        val jsonStr = prefs.getString("search_history", null) ?: return emptyList()
        return try {
            val arr = JSONArray(jsonStr)
            val list = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val s = arr.getString(i).trim()
                if (s.isNotEmpty()) list.add(s)
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addSearchQuery(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        val current = _searchHistory.value.toMutableList()
        current.removeAll { it.equals(q, ignoreCase = true) }
        current.add(0, q)
        val trimmed = current.take(15)
        _searchHistory.value = trimmed
        try {
            val arr = JSONArray()
            trimmed.forEach { arr.put(it) }
            prefs.edit().putString("search_history", arr.toString()).apply()
        } catch (_: Exception) {}
    }

    fun clearSearchHistory() {
        _searchHistory.value = emptyList()
        prefs.edit().remove("search_history").apply()
    }
}

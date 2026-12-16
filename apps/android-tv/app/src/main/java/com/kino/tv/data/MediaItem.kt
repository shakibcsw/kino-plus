package com.kino.tv.data

import java.time.LocalDate

data class MediaItem(
    val id: Long,
    val title: String,
    val overview: String,
    val posterPath: String?,
    val backdropPath: String?,
    val logoPath: String? = null,
    val releaseDate: String = "",
    val rating: String = "TV-MA",
    val genres: List<String> = listOf("Drama", "Thriller"),
    val year: String = "2024",
    val durationOrSeasons: String = "2 Seasons",
    val badges: List<String> = emptyList(),
    val isMovie: Boolean = false
) {
    val fullPosterUrl: String?
        get() = posterPath?.takeIf { it.isNotBlank() && it != "null" }?.let {
            if (it.startsWith("http")) it else "https://image.tmdb.org/t/p/w342$it"
        }

    val fullBackdropUrl: String?
        get() = backdropPath?.takeIf { it.isNotBlank() && it != "null" }?.let {
            if (it.startsWith("http")) it else "https://image.tmdb.org/t/p/w780$it"
        }

    val fullLogoUrl: String?
        get() = logoPath?.takeIf { it.isNotBlank() && it != "null" }?.let {
            if (it.startsWith("http")) it else "https://image.tmdb.org/t/p/w300$it"
        }

    val genreText: String
        get() = genres.joinToString(" • ")

    fun isReleased(today: LocalDate = LocalDate.now()): Boolean {
        val raw = releaseDate.trim()
        if (raw.isNotEmpty() && raw != "null") {
            try {
                if (raw.length >= 10) {
                    val parsed = LocalDate.parse(raw.substring(0, 10))
                    return !parsed.isAfter(today)
                }
                val yr = raw.take(4).toIntOrNull()
                if (yr != null) return yr <= today.year
            } catch (_: Exception) {}
        }
        val yr = year.trim().take(4).toIntOrNull()
        return yr == null || yr <= today.year
    }
}

data class TvSeason(
    val seasonNumber: Int,
    val name: String,
    val episodeCount: Int
)

data class TvEpisode(
    val episodeNumber: Int,
    val seasonNumber: Int,
    val name: String,
    val overview: String,
    val stillPath: String?,
    val runtime: Int = 0,
    val airDate: String = "",
    val rating: Double = 0.0
) {
    val fullStillUrl: String?
        get() = stillPath?.takeIf { it.isNotBlank() && it != "null" }?.let {
            if (it.startsWith("http")) it else "https://image.tmdb.org/t/p/w500$it"
        }
}

data class FullMediaDetails(
    val mediaItem: MediaItem,
    val seasons: List<TvSeason> = emptyList(),
    val recommendations: List<MediaItem> = emptyList(),
    val studioWorks: List<MediaItem> = emptyList(),
    val studioName: String = "",
    val castWorks: List<MediaItem> = emptyList()
)

data class SubtitleItem(
    val label: String,
    val url: String,
    val type: String = "vtt"
)

data class IntroSegment(
    val startMs: Long,
    val endMs: Long
)

data class StreamSource(
    val name: String,
    val provider: String,
    val url: String,
    val referer: String = ""
)

data class StreamInfo(
    val url: String,
    val subtitles: List<SubtitleItem> = emptyList(),
    val referer: String = "",
    val introSegments: List<IntroSegment> = emptyList(),
    val sources: List<StreamSource> = emptyList(),
    val isMultiAudio: Boolean = false,
    val isRateLimited: Boolean = false,
    val errorMessage: String? = null
)

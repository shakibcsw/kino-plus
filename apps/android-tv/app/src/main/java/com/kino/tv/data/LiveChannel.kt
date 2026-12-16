package com.kino.tv.data

data class LiveChannel(
    val id: String,
    val name: String,
    val logo: String? = null,
    val groupTitle: String = "General",
    val countryCode: String = "",
    val streamUrl: String,
    val userAgent: String? = null,
    val resolution: String? = null
)

data class LiveTvSection(
    val title: String,
    val channels: List<LiveChannel>
)

data class UserLocationInfo(
    val country: String,
    val countryCode: String,
    val isDetected: Boolean = false
)

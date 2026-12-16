package com.kino.tv.data

import android.content.Context
import android.util.JsonReader
import android.util.JsonToken
import android.util.Log
import com.kino.tv.util.getUnsafeOkHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.io.InputStreamReader
import java.util.Locale

data class LiveTvData(
    val location: UserLocationInfo,
    val heroChannel: LiveChannel?,
    val sections: List<LiveTvSection>
)

class LiveTvRepository(private val context: Context? = null) {

    private val client = getUnsafeOkHttpClient()

    companion object {
        private var cachedAllChannels: List<LiveChannel>? = null
        private var cachedCountryNames: Map<String, String>? = null
        private var cachedData: LiveTvData? = null
        private var cachedLocation: UserLocationInfo? = null
    }

    suspend fun getUserLocation(): UserLocationInfo = withContext(Dispatchers.IO) {
        cachedLocation?.let { return@withContext it }

        val defaultCountry = try {
            Locale.getDefault().displayCountry.ifEmpty { "United States" }
        } catch (_: Exception) { "United States" }

        val defaultCountryCode = try {
            Locale.getDefault().country.uppercase().ifEmpty { "US" }
        } catch (_: Exception) { "US" }

        // 1. Try ip-api.com
        try {
            val request = Request.Builder().url("http://ip-api.com/json/").build()
            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val body = response.body?.string() ?: ""
                val json = JSONObject(body)
                if (json.optString("status") == "success") {
                    val country = json.optString("country", defaultCountry)
                    val countryCode = json.optString("countryCode", defaultCountryCode).uppercase()
                    val loc = UserLocationInfo(country = country, countryCode = countryCode, isDetected = true)
                    cachedLocation = loc
                    return@withContext loc
                }
            }
        } catch (e: Exception) {
            Log.w("LiveTvRepository", "ip-api.com failed: ${e.message}")
        }

        // 2. Try api.country.is
        try {
            val request = Request.Builder().url("https://api.country.is/").build()
            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val body = response.body?.string() ?: ""
                val json = JSONObject(body)
                val countryCode = json.optString("country", "").uppercase()
                if (countryCode.isNotBlank()) {
                    val countryName = try {
                        Locale.Builder().setRegion(countryCode).build().displayCountry.ifEmpty { defaultCountry }
                    } catch (_: Exception) {
                        defaultCountry
                    }
                    val loc = UserLocationInfo(country = countryName, countryCode = countryCode, isDetected = true)
                    cachedLocation = loc
                    return@withContext loc
                }
            }
        } catch (e: Exception) {
            Log.w("LiveTvRepository", "api.country.is failed: ${e.message}")
        }

        val fallback = UserLocationInfo(country = defaultCountry, countryCode = defaultCountryCode, isDetected = false)
        cachedLocation = fallback
        fallback
    }

    private fun loadChannelsFromAssets(): List<LiveChannel> {
        val ctx = context ?: return getFallbackChannels()
        val list = mutableListOf<LiveChannel>()
        try {
            ctx.assets.open("channels.json").use { stream ->
                val reader = JsonReader(InputStreamReader(stream, Charsets.UTF_8))
                reader.beginArray()
                while (reader.hasNext()) {
                    reader.beginObject()
                    var id = ""
                    var name = ""
                    var category = "General"
                    var logoUrl: String? = null
                    var resolution: String? = null
                    var country = ""
                    var streamUrl = ""
                    var isWorking = true
                    while (reader.hasNext()) {
                        when (reader.nextName()) {
                            "id" -> id = reader.nextString()
                            "name" -> name = reader.nextString()
                            "category" -> category = reader.nextString()
                            "logoUrl" -> {
                                if (reader.peek() == JsonToken.NULL) {
                                    reader.nextNull()
                                } else {
                                    logoUrl = reader.nextString()
                                }
                            }
                            "resolution" -> {
                                if (reader.peek() == JsonToken.NULL) {
                                    reader.nextNull()
                                } else {
                                    resolution = reader.nextString()
                                }
                            }
                            "country" -> country = reader.nextString()
                            "streamUrl" -> streamUrl = reader.nextString()
                            "isWorking" -> isWorking = reader.nextBoolean()
                            else -> reader.skipValue()
                        }
                    }
                    reader.endObject()
                    if (isWorking && streamUrl.isNotBlank()) {
                        list.add(
                            LiveChannel(
                                id = id,
                                name = name,
                                logo = logoUrl?.takeIf { it.isNotBlank() },
                                groupTitle = if (category.isNotBlank()) category else "General",
                                countryCode = country.uppercase(),
                                streamUrl = streamUrl,
                                resolution = resolution
                            )
                        )
                    }
                }
                reader.endArray()
            }
        } catch (e: Exception) {
            Log.e("LiveTvRepository", "Error reading channels.json: ${e.message}")
            return getFallbackChannels()
        }
        return if (list.isNotEmpty()) list else getFallbackChannels()
    }

    private fun loadCountriesFromAssets(): Map<String, String> {
        val ctx = context ?: return emptyMap()
        val map = mutableMapOf<String, String>()
        try {
            ctx.assets.open("countries.json").use { stream ->
                val reader = JsonReader(InputStreamReader(stream, Charsets.UTF_8))
                reader.beginArray()
                while (reader.hasNext()) {
                    reader.beginObject()
                    var name = ""
                    var code = ""
                    while (reader.hasNext()) {
                        when (reader.nextName()) {
                            "name" -> name = reader.nextString()
                            "code" -> code = reader.nextString().uppercase()
                            else -> reader.skipValue()
                        }
                    }
                    reader.endObject()
                    if (code.isNotBlank() && name.isNotBlank()) {
                        map[code] = name
                    }
                }
                reader.endArray()
            }
        } catch (e: Exception) {
            Log.e("LiveTvRepository", "Error reading countries.json: ${e.message}")
        }
        return map
    }

    suspend fun getLiveTvData(): LiveTvData = withContext(Dispatchers.IO) {
        cachedData?.let { return@withContext it }

        val location = getUserLocation()
        var allChannels = cachedAllChannels
        if (allChannels == null) {
            allChannels = loadChannelsFromAssets()
            cachedAllChannels = allChannels
        }

        var countryNames = cachedCountryNames
        if (countryNames == null) {
            countryNames = loadCountriesFromAssets()
            cachedCountryNames = countryNames
        }

        val locCode = location.countryCode.uppercase()
        val locName = location.country.ifBlank { countryNames[locCode] ?: "Your Country" }

        val localChannels = allChannels.filter { it.countryCode.equals(locCode, ignoreCase = true) }

        var heroChannel: LiveChannel? = null
        if (location.isDetected && localChannels.isNotEmpty()) {
            if (locCode == "BD") {
                heroChannel = localChannels.find { it.name.contains("Somoy", ignoreCase = true) }
                    ?: localChannels.find { it.name.contains("Jamuna", ignoreCase = true) }
                    ?: localChannels.find { it.name.contains("Channel i", ignoreCase = true) }
            }
            if (heroChannel == null) {
                heroChannel = localChannels.find {
                    !it.logo.isNullOrBlank() &&
                    (it.groupTitle.contains("News", ignoreCase = true) || it.groupTitle.contains("General", ignoreCase = true) || it.groupTitle.contains("Sports", ignoreCase = true))
                } ?: localChannels.find { !it.logo.isNullOrBlank() } ?: localChannels.firstOrNull()
            }
        }

        if (heroChannel == null) {
            heroChannel = allChannels.find {
                it.name.contains("Somoy", ignoreCase = true) ||
                it.name.contains("Bloomberg TV Australia", ignoreCase = true) ||
                it.name.contains("Al Jazeera English", ignoreCase = true) ||
                it.name.contains("Red Bull TV", ignoreCase = true)
            } ?: allChannels.find { !it.logo.isNullOrBlank() } ?: allChannels.firstOrNull()
        }

        val sections = mutableListOf<LiveTvSection>()

        if (location.isDetected && localChannels.isNotEmpty()) {
            sections.add(
                LiveTvSection(
                    title = locName,
                    channels = localChannels.distinctBy { it.name }
                )
            )
        }

        val popularCountryCodes = listOf("US", "GB", "IN", "CA", "FR", "DE", "ES", "IT", "AU", "BR", "MX")
        for (code in popularCountryCodes) {
            if (location.isDetected && code.equals(locCode, ignoreCase = true)) continue
            val cChannels = allChannels.filter { it.countryCode.equals(code, ignoreCase = true) }
            if (cChannels.isNotEmpty()) {
                val cName = countryNames[code] ?: code
                sections.add(
                    LiveTvSection(
                        title = cName,
                        channels = cChannels.distinctBy { it.name }.take(40)
                    )
                )
            }
        }

        val globalSports = allChannels.filter { it.groupTitle.contains("Sports", ignoreCase = true) && !it.logo.isNullOrBlank() }.distinctBy { it.name }.take(35)
        if (globalSports.isNotEmpty()) {
            sections.add(LiveTvSection("Global Sports", globalSports))
        }

        val globalNews = allChannels.filter { it.groupTitle.contains("News", ignoreCase = true) && !it.logo.isNullOrBlank() }.distinctBy { it.name }.take(35)
        if (globalNews.isNotEmpty()) {
            sections.add(LiveTvSection("International News", globalNews))
        }

        val globalMovies = allChannels.filter {
            (it.groupTitle.contains("Movies", ignoreCase = true) || it.groupTitle.contains("Series", ignoreCase = true)) && !it.logo.isNullOrBlank()
        }.distinctBy { it.name }.take(35)
        if (globalMovies.isNotEmpty()) {
            sections.add(LiveTvSection("Movies & Cinema", globalMovies))
        }

        val globalKids = allChannels.filter {
            (it.groupTitle.contains("Kids", ignoreCase = true) || it.groupTitle.contains("Animation", ignoreCase = true)) && !it.logo.isNullOrBlank()
        }.distinctBy { it.name }.take(35)
        if (globalKids.isNotEmpty()) {
            sections.add(LiveTvSection("Kids & Family", globalKids))
        }

        val globalMusic = allChannels.filter { it.groupTitle.contains("Music", ignoreCase = true) && !it.logo.isNullOrBlank() }.distinctBy { it.name }.take(35)
        if (globalMusic.isNotEmpty()) {
            sections.add(LiveTvSection("Music & Concerts", globalMusic))
        }

        val globalDoc = allChannels.filter { it.groupTitle.contains("Documentary", ignoreCase = true) && !it.logo.isNullOrBlank() }.distinctBy { it.name }.take(35)
        if (globalDoc.isNotEmpty()) {
            sections.add(LiveTvSection("Documentary & Nature", globalDoc))
        }

        val result = LiveTvData(
            location = location,
            heroChannel = heroChannel,
            sections = sections
        )
        cachedData = result
        result
    }

    suspend fun searchChannels(query: String): List<LiveChannel> = withContext(Dispatchers.Default) {
        if (query.isBlank()) return@withContext emptyList()
        val clean = query.trim()
        val qLower = clean.lowercase()
        var all = cachedAllChannels
        if (all == null) {
            all = loadChannelsFromAssets()
            cachedAllChannels = all
        }
        all.filter {
            it.name.contains(qLower, ignoreCase = true) ||
            it.groupTitle.contains(qLower, ignoreCase = true) ||
            it.countryCode.equals(clean, ignoreCase = true)
        }.distinctBy { it.name }.take(40)
    }

    suspend fun getLiveTvSections(): List<LiveTvSection> = getLiveTvData().sections

    private fun getFallbackChannels(): List<LiveChannel> = emptyList()
}

package com.example.location

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Geocoder
import android.os.Build
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

data class PlaceSearchResult(
    val displayName: String,
    val shortName: String,
    val latitude: Double,
    val longitude: Double
)

object LocationSearchHelper {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private const val USER_AGENT = "ObituryAndroidApp/1.0 (MemorialNoticeApp)"

    private val tileCache = object : LruCache<String, Bitmap>(64) {}

    suspend fun searchPlaces(context: Context, query: String): List<PlaceSearchResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        // First check if the user pasted raw coordinates or a Google Maps link
        parseGoogleMapsLinkOrCoords(trimmed)?.let { (lat, lng) ->
            return@withContext listOf(
                PlaceSearchResult(
                    displayName = "Coordinates (${"%.5f".format(Locale.US, lat)}, ${"%.5f".format(Locale.US, lng)})",
                    shortName = "Selected Pin",
                    latitude = lat,
                    longitude = lng
                )
            )
        }

        val results = mutableListOf<PlaceSearchResult>()

        // 1. Try Nominatim OpenStreetMap search (rich Indian venue/ghat/landmark coverage, no API key required)
        try {
            val encoded = URLEncoder.encode(trimmed, Charsets.UTF_8.name())
            val url = "https://nominatim.openstreetmap.org/search?format=json&limit=6&addressdetails=1&q=$encoded"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept-Language", "en")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    val array = JSONArray(body)
                    for (i in 0 until array.length()) {
                        val item = array.getJSONObject(i)
                        val lat = item.optString("lat").toDoubleOrNull() ?: continue
                        val lon = item.optString("lon").toDoubleOrNull() ?: continue
                        val display = item.optString("display_name")
                        val shortName = item.optString("name").ifBlank {
                            display.substringBefore(",").trim()
                        }
                        results.add(PlaceSearchResult(display, shortName, lat, lon))
                    }
                }
            }
        } catch (_: Exception) {
            // Fall through to Android Geocoder
        }

        if (results.isNotEmpty()) return@withContext results

        // 2. Fallback to Android platform Geocoder
        try {
            if (Geocoder.isPresent()) {
                val geocoder = Geocoder(context, Locale.getDefault())
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocationName(trimmed, 5).orEmpty()
                addresses.forEach { addr ->
                    val full = (0..addr.maxAddressLineIndex)
                        .mapNotNull { addr.getAddressLine(it) }
                        .joinToString(", ")
                    val short = addr.featureName ?: addr.locality ?: full.substringBefore(",")
                    results.add(PlaceSearchResult(full.ifBlank { trimmed }, short, addr.latitude, addr.longitude))
                }
            }
        } catch (_: Exception) {
            // Offline or unavailable
        }

        results
    }

    suspend fun reverseGeocode(context: Context, lat: Double, lng: Double): String? = withContext(Dispatchers.IO) {
        // 1. Try Android Geocoder first (fast on Realme & GMS devices)
        try {
            if (Geocoder.isPresent()) {
                val geocoder = Geocoder(context, Locale.getDefault())
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(lat, lng, 1)
                val first = addresses?.firstOrNull()
                if (first != null) {
                    val line = (0..first.maxAddressLineIndex)
                        .mapNotNull { first.getAddressLine(it) }
                        .joinToString(", ")
                    if (line.isNotBlank()) return@withContext line
                }
            }
        } catch (_: Exception) {
            // Fall through to Nominatim
        }

        // 2. Fallback to Nominatim reverse geocode
        try {
            val url = "https://nominatim.openstreetmap.org/reverse?format=json&lat=$lat&lon=$lng"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept-Language", "en")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val obj = JSONObject(resp.body?.string().orEmpty())
                    val name = obj.optString("display_name")
                    if (name.isNotBlank()) return@withContext name
                }
            }
        } catch (_: Exception) {
            // Offline
        }
        null
    }

    suspend fun loadMapTile(zoom: Int, x: Int, y: Int): Bitmap? = withContext(Dispatchers.IO) {
        val maxTile = 1 shl zoom
        val wrappedX = ((x % maxTile) + maxTile) % maxTile
        if (y < 0 || y >= maxTile) return@withContext null

        val key = "$zoom/$wrappedX/$y"
        tileCache.get(key)?.let { return@withContext it }

        return@withContext try {
            val url = "https://tile.openstreetmap.org/$zoom/$wrappedX/$y.png"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val bytes = resp.body?.bytes() ?: return@withContext null
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                if (bmp != null) {
                    tileCache.put(key, bmp)
                }
                bmp
            }
        } catch (_: Exception) {
            null
        }
    }

    fun getCachedTile(zoom: Int, x: Int, y: Int): Bitmap? {
        val maxTile = 1 shl zoom
        val wrappedX = ((x % maxTile) + maxTile) % maxTile
        if (y < 0 || y >= maxTile) return null
        return tileCache.get("$zoom/$wrappedX/$y")
    }

    fun parseGoogleMapsLinkOrCoords(input: String): Pair<Double, Double>? {
        val cleaned = input.trim()
        // Pattern 1: @lat,lng
        val atRegex = Regex("@(-?\\d+\\.\\d+),(-?\\d+\\.\\d+)")
        atRegex.find(cleaned)?.let { m ->
            val lat = m.groupValues[1].toDoubleOrNull()
            val lng = m.groupValues[2].toDoubleOrNull()
            if (isValidLatLng(lat, lng)) return lat!! to lng!!
        }
        // Pattern 2: destination=lat,lng or query=lat,lng or q=lat,lng
        val paramRegex = Regex("(?:destination|query|q)=(-?\\d+\\.\\d+),\\s*(-?\\d+\\.\\d+)")
        paramRegex.find(cleaned)?.let { m ->
            val lat = m.groupValues[1].toDoubleOrNull()
            val lng = m.groupValues[2].toDoubleOrNull()
            if (isValidLatLng(lat, lng)) return lat!! to lng!!
        }
        // Pattern 3: Plain "lat, lng"
        val rawRegex = Regex("^(-?\\d+(?:\\.\\d+)?)[,\\s]+(-?\\d+(?:\\.\\d+)?)$")
        rawRegex.find(cleaned)?.let { m ->
            val lat = m.groupValues[1].toDoubleOrNull()
            val lng = m.groupValues[2].toDoubleOrNull()
            if (isValidLatLng(lat, lng)) return lat!! to lng!!
        }
        return null
    }

    private fun isValidLatLng(lat: Double?, lng: Double?): Boolean {
        return lat != null && lng != null && lat in -85.0..85.0 && lng in -180.0..180.0
    }

    // Web Mercator projection helpers (256px tile size)
    fun latLngToWorldPixel(lat: Double, lng: Double, zoom: Int, tileSizePx: Float = 256f): Pair<Double, Double> {
        val clampedLat = lat.coerceIn(-85.0511, 85.0511)
        val scale = tileSizePx * 2.0.pow(zoom)
        val x = (lng + 180.0) / 360.0 * scale
        val latRad = Math.toRadians(clampedLat)
        val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * scale
        return x to y
    }

    fun worldPixelToLatLng(worldX: Double, worldY: Double, zoom: Int, tileSizePx: Float = 256f): Pair<Double, Double> {
        val scale = tileSizePx * 2.0.pow(zoom)
        var lng = (worldX / scale) * 360.0 - 180.0
        while (lng < -180.0) lng += 360.0
        while (lng > 180.0) lng -= 360.0
        val n = PI - 2.0 * PI * (worldY / scale)
        val lat = Math.toDegrees(atan(sinh(n))).coerceIn(-85.0511, 85.0511)
        return lat to lng
    }
}

package com.tyshi00.astraltrak.astro

import android.util.Log
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private const val TAG = "NoaaTidesApi"

// ---- API response models ----

@Serializable
data class NoaaStation(
    val id: String,
    val name: String,
    val lat: Double,
    val lng: Double,
)

@Serializable
data class NoaaPredictionResponse(
    val predictions: List<NoaaPrediction> = emptyList(),
)

@Serializable
data class NoaaPrediction(
    val t: String, // "2025-08-19 03:24"
    val v: String, // water level
    val type: String, // "H" or "L"
)

// ---- Embedded coastal tide stations ----

/**
 * Pre-loaded list of ~80 major NOAA tide stations along US coastlines
 * and territories. The API requires a station ID, so we find the nearest
 * station to the user's location before making predictions requests.
 *
 * Station data from https://tidesandcurrents.noaa.gov/stations.html
 * filtered to harmonic prediction stations (those that support
 * the predictions endpoint).
 */
object NoaaStations {

    val stations = listOf(
        // US East Coast
        NoaaStation("8410140", "Eastport, ME", 44.9033, -66.985),
        NoaaStation("8413320", "Bar Harbor, ME", 44.3922, -68.2039),
        NoaaStation("8418150", "Portland, ME", 43.6567, -70.2467),
        NoaaStation("8443970", "Boston, MA", 42.355, -71.0517),
        NoaaStation("8447930", "Woods Hole, MA", 41.5233, -70.6717),
        NoaaStation("8449130", "Nantucket Island, MA", 41.285, -70.0967),
        NoaaStation("8452660", "Newport, RI", 41.505, -71.3267),
        NoaaStation("8461490", "New London, CT", 41.355, -72.09),
        NoaaStation("8467150", "Bridgeport, CT", 41.1733, -73.1817),
        NoaaStation("8510560", "Montauk, NY", 41.0483, -71.96),
        NoaaStation("8516945", "Kings Point, NY", 40.8103, -73.765),
        NoaaStation("8518750", "The Battery, NY", 40.7006, -74.0142),
        NoaaStation("8519483", "Bergen Point, NY", 40.6367, -74.1417),
        NoaaStation("8531680", "Sandy Hook, NJ", 40.4667, -74.0083),
        NoaaStation("8534720", "Atlantic City, NJ", 39.355, -74.4183),
        NoaaStation("8545240", "Philadelphia, PA", 39.9333, -75.1417),
        NoaaStation("8551762", "Delaware City, DE", 39.5817, -75.5883),
        NoaaStation("8555889", "Brandywine Shoal Light, DE", 38.9867, -75.1133),
        NoaaStation("8570283", "Ocean City, MD", 38.3283, -75.0917),
        NoaaStation("8573364", "Tolchester Beach, MD", 39.2133, -76.245),
        NoaaStation("8574680", "Baltimore, MD", 39.2667, -76.5783),
        NoaaStation("8594900", "Washington, DC", 38.8733, -77.0217),
        NoaaStation("8637689", "Yorktown, VA", 37.2267, -76.4783),
        NoaaStation("8638610", "Sewells Point, VA", 36.9467, -76.3300),
        NoaaStation("8651370", "Duck, NC", 36.1833, -75.7467),
        NoaaStation("8656483", "Beaufort, NC", 34.72, -76.67),
        NoaaStation("8658120", "Wilmington, NC", 34.2267, -77.9533),
        NoaaStation("8665530", "Charleston, SC", 32.7817, -79.925),
        NoaaStation("8670870", "Fort Pulaski, GA", 32.0333, -80.9017),
        NoaaStation("8720218", "Mayport, FL", 30.3967, -81.4317),
        NoaaStation("8723214", "Virginia Key, FL", 25.7317, -80.1617),
        NoaaStation("8724580", "Key West, FL", 24.5508, -81.8081),

        // US Gulf Coast
        NoaaStation("8725110", "Naples, FL", 26.1317, -81.8075),
        NoaaStation("8726520", "St. Petersburg, FL", 27.7606, -82.6269),
        NoaaStation("8726607", "Old Port Tampa, FL", 27.8578, -82.5528),
        NoaaStation("8727520", "Cedar Key, FL", 29.135, -83.0317),
        NoaaStation("8728690", "Apalachicola, FL", 29.7267, -84.9817),
        NoaaStation("8729108", "Panama City, FL", 30.1522, -85.6669),
        NoaaStation("8729840", "Pensacola, FL", 30.4044, -87.2112),
        NoaaStation("8735180", "Dauphin Island, AL", 30.25, -88.075),
        NoaaStation("8741533", "Pascagoula, MS", 30.3483, -88.5633),
        NoaaStation("8747437", "Bay Waveland, MS", 30.325, -89.325),
        NoaaStation("8761724", "Grand Isle, LA", 29.2633, -89.9567),
        NoaaStation("8770570", "Sabine Pass, TX", 29.7283, -93.87),
        NoaaStation("8771013", "Eagle Point, TX", 29.48, -94.9183),
        NoaaStation("8771450", "Galveston, TX", 29.31, -94.7933),
        NoaaStation("8773259", "Port Lavaca, TX", 28.64, -96.6100),
        NoaaStation("8775870", "Bob Hall Pier, TX", 27.5808, -97.2167),
        NoaaStation("8779770", "Port Isabel, TX", 26.0617, -97.215),

        // US West Coast
        NoaaStation("9410170", "San Diego, CA", 32.7142, -117.1736),
        NoaaStation("9410660", "Los Angeles, CA", 33.72, -118.2717),
        NoaaStation("9411340", "Santa Barbara, CA", 34.408, -119.685),
        NoaaStation("9412110", "Port San Luis, CA", 35.1694, -120.76),
        NoaaStation("9413450", "Monterey, CA", 36.605, -121.8883),
        NoaaStation("9414290", "San Francisco, CA", 37.8067, -122.465),
        NoaaStation("9414750", "Alameda, CA", 37.7717, -122.3),
        NoaaStation("9415020", "Point Reyes, CA", 37.9961, -122.9767),
        NoaaStation("9418767", "North Spit, CA", 40.7667, -124.2167),
        NoaaStation("9419750", "Crescent City, CA", 41.745, -124.1844),
        NoaaStation("9431647", "Port Orford, OR", 42.7389, -124.4983),
        NoaaStation("9432780", "Charleston, OR", 43.345, -124.3217),
        NoaaStation("9435380", "South Beach, OR", 44.625, -124.045),
        NoaaStation("9437540", "Garibaldi, OR", 45.555, -123.9183),
        NoaaStation("9439040", "Astoria, OR", 46.2073, -123.7683),
        NoaaStation("9440910", "Toke Point, WA", 46.7075, -123.9669),
        NoaaStation("9443090", "Neah Bay, WA", 48.3686, -124.6117),
        NoaaStation("9444090", "Port Angeles, WA", 48.125, -123.44),
        NoaaStation("9444900", "Port Townsend, WA", 48.1128, -122.7583),
        NoaaStation("9446484", "Tacoma, WA", 47.2667, -122.4133),
        NoaaStation("9447130", "Seattle, WA", 47.6026, -122.3393),

        // Alaska
        NoaaStation("9450460", "Ketchikan, AK", 55.3317, -131.6261),
        NoaaStation("9451600", "Juneau, AK", 58.2989, -134.4117),
        NoaaStation("9455920", "Anchorage, AK", 61.2381, -149.8903),
        NoaaStation("9457292", "Kodiak, AK", 57.7317, -152.5117),

        // Hawaii
        NoaaStation("1612340", "Honolulu, HI", 21.3067, -157.8670),
        NoaaStation("1615680", "Kahului, HI", 20.895, -156.4767),
        NoaaStation("1617760", "Hilo, HI", 19.7303, -155.06),
    )

    /**
     * Haversine distance in km between two lat/lng points.
     */
    private fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        return r * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    /**
     * Find the nearest NOAA station to a given location.
     * Returns null if the nearest station is more than [maxDistanceKm] away
     * (meaning the user is likely too far from any US coast for NOAA data
     * to be meaningful).
     */
    fun findNearest(lat: Double, lng: Double, maxDistanceKm: Double = 300.0): NoaaStation? {
        var best: NoaaStation? = null
        var bestDist = Double.MAX_VALUE
        for (station in stations) {
            val dist = haversineKm(lat, lng, station.lat, station.lng)
            if (dist < bestDist) {
                bestDist = dist
                best = station
            }
        }
        return if (bestDist <= maxDistanceKm) best else null
    }
}

// ---- API Client ----

/**
 * Client for NOAA CO-OPS Tides & Currents API.
 * https://api.tidesandcurrents.noaa.gov/api/prod/
 *
 * Fetches tide predictions (hi/lo) for a given station and date.
 * This is a free, keyless API.
 */
class NoaaTidesApi {

    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    data class TidePrediction(
        val time: String,  // formatted time like "3:24 AM"
        val height: String, // water level in feet
        val isHigh: Boolean,
    )

    data class TideResult(
        val stationName: String,
        val predictions: List<TidePrediction>,
    )

    /**
     * Fetch tide predictions for a given station on a given date.
     * Returns high and low tide times and heights.
     */
    suspend fun fetchPredictions(
        stationId: String,
        stationName: String,
        date: Calendar,
    ): Result<TideResult> = runCatching {
        val dateFmt = SimpleDateFormat("yyyyMMdd", Locale.US)
        dateFmt.timeZone = TimeZone.getTimeZone("UTC")
        val dateStr = dateFmt.format(date.time)

        // Fetch 24 hours of hi/lo predictions
        val url = "https://api.tidesandcurrents.noaa.gov/api/prod/datagetter" +
            "?begin_date=$dateStr" +
            "&range=24" +
            "&station=$stationId" +
            "&product=predictions" +
            "&datum=MLLW" +
            "&time_zone=lst_ldt" +
            "&interval=hilo" +
            "&units=english" +
            "&application=Astraltrak" +
            "&format=json"

        Log.d(TAG, "Fetching tides: $url")
        val response = client.get(url)

        if (!response.status.isSuccess()) {
            val body = response.bodyAsText().take(500)
            throw IllegalStateException("NOAA API HTTP ${response.status.value}: $body")
        }

        val bodyText = response.bodyAsText()
        Log.d(TAG, "NOAA response: ${bodyText.take(300)}")

        val json = Json { ignoreUnknownKeys = true }
        val parsed = json.decodeFromString<NoaaPredictionResponse>(bodyText)

        if (parsed.predictions.isEmpty()) {
            throw IllegalStateException("No predictions returned for station $stationId")
        }

        val predictions = parsed.predictions.map { p ->
            // Parse "2025-08-19 03:24" to a friendlier format
            val timePart = p.t.substringAfter(" ").trim()
            val formatted = formatApiTime(timePart)
            val heightFt = p.v.trim()
            TidePrediction(
                time = formatted,
                height = "${heightFt}ft",
                isHigh = p.type == "H",
            )
        }

        TideResult(stationName = stationName, predictions = predictions)
    }

    /**
     * Convert "03:24" (24h) to "3:24 AM" (12h).
     */
    private fun formatApiTime(time24: String): String {
        val parts = time24.split(":")
        if (parts.size < 2) return time24
        val hour = parts[0].toIntOrNull() ?: return time24
        val min = parts[1]
        val ampm = if (hour < 12) "AM" else "PM"
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return "$h12:$min $ampm"
    }

    fun close() = client.close()
}

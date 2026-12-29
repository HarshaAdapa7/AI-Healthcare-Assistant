package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// --- Google Routes API (v2:computeRoutes) request/response models ---

@JsonClass(generateAdapter = true)
data class ComputeRoutesRequest(
    @Json(name = "origin") val origin: RouteWaypoint,
    @Json(name = "destination") val destination: RouteWaypoint,
    @Json(name = "travelMode") val travelMode: String = "DRIVE",
    @Json(name = "routingPreference") val routingPreference: String? = null
)

@JsonClass(generateAdapter = true)
data class RouteWaypoint(
    @Json(name = "location") val location: RouteLocationWrapper
)

@JsonClass(generateAdapter = true)
data class RouteLocationWrapper(
    @Json(name = "latLng") val latLng: PlacesLatLng
)

@JsonClass(generateAdapter = true)
data class ComputeRoutesResponse(
    @Json(name = "routes") val routes: List<ComputedRoute>? = null
)

@JsonClass(generateAdapter = true)
data class ComputedRoute(
    @Json(name = "distanceMeters") val distanceMeters: Int? = null,
    @Json(name = "duration") val duration: String? = null,
    @Json(name = "polyline") val polyline: EncodedPolyline? = null
)

@JsonClass(generateAdapter = true)
data class EncodedPolyline(
    @Json(name = "encodedPolyline") val encodedPolyline: String? = null
)

object GoogleMapsApiHelper {
    private val GOV_KEYWORDS = listOf(
        "government", "govt", "general hospital", "district hospital",
        "king george", "kgh", "aiims", "esic", "esi ", "railway hospital",
        "municipal", "primary health", "phc", "community health", "chc",
        "osmania", "gandhi hospital", "nims", "safdarjung", "ram manohar",
        "area hospital", "teaching hospital", "civil hospital", "public hospital"
    )

    fun isGovernmentFacility(name: String, types: List<String> = emptyList()): Boolean {
        val lower = name.lowercase()
        if (GOV_KEYWORDS.any { lower.contains(it) }) return true
        return types.any { it.contains("government", ignoreCase = true) }
    }

    fun parseDurationSeconds(duration: String?): Int {
        if (duration.isNullOrBlank()) return 0
        val numeric = duration.trim().removeSuffix("s").toDoubleOrNull() ?: return 0
        return numeric.toInt().coerceAtLeast(0)
    }

    /**
     * Decodes a Google encoded polyline string into (latitude, longitude) pairs.
     */
    fun decodePolyline(encoded: String?): List<Pair<Double, Double>> {
        if (encoded.isNullOrBlank()) return emptyList()
        val poly = mutableListOf<Pair<Double, Double>>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0

        while (index < len) {
            var b: Int
            var shift = 0
            var result = 0
            do {
                if (index >= len) return poly
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlat = if ((result and 1) != 0) (result shr 1).inv() else result shr 1
            lat += dlat

            shift = 0
            result = 0
            do {
                if (index >= len) return poly
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlng = if ((result and 1) != 0) (result shr 1).inv() else result shr 1
            lng += dlng

            poly.add(Pair(lat / 1E5, lng / 1E5))
        }
        return poly
    }
}

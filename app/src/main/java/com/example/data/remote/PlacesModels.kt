package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// --- Places API (New) request/response models ---

@JsonClass(generateAdapter = true)
data class PlacesNearbyRequest(
    @Json(name = "includedTypes") val includedTypes: List<String> = listOf("hospital"),
    @Json(name = "maxResultCount") val maxResultCount: Int = 15,
    @Json(name = "rankPreference") val rankPreference: String = "DISTANCE",
    @Json(name = "locationRestriction") val locationRestriction: PlacesLocationRestriction
)

@JsonClass(generateAdapter = true)
data class PlacesLocationRestriction(
    @Json(name = "circle") val circle: PlacesCircle
)

@JsonClass(generateAdapter = true)
data class PlacesCircle(
    @Json(name = "center") val center: PlacesLatLng,
    @Json(name = "radius") val radius: Double
)

@JsonClass(generateAdapter = true)
data class PlacesLatLng(
    @Json(name = "latitude") val latitude: Double,
    @Json(name = "longitude") val longitude: Double
)

@JsonClass(generateAdapter = true)
data class PlacesNewSearchResponse(
    @Json(name = "places") val places: List<PlaceNewResult>? = null
)

@JsonClass(generateAdapter = true)
data class PlaceNewResult(
    @Json(name = "id") val id: String,
    @Json(name = "displayName") val displayName: PlaceLocalizedText? = null,
    @Json(name = "formattedAddress") val formattedAddress: String? = null,
    @Json(name = "shortFormattedAddress") val shortFormattedAddress: String? = null,
    @Json(name = "location") val location: PlacesLatLng? = null,
    @Json(name = "rating") val rating: Double? = null,
    @Json(name = "userRatingCount") val userRatingCount: Int? = null,
    @Json(name = "nationalPhoneNumber") val nationalPhoneNumber: String? = null,
    @Json(name = "internationalPhoneNumber") val internationalPhoneNumber: String? = null,
    @Json(name = "websiteUri") val websiteUri: String? = null,
    @Json(name = "currentOpeningHours") val currentOpeningHours: PlaceNewOpeningHours? = null,
    @Json(name = "types") val types: List<String>? = null,
    @Json(name = "primaryType") val primaryType: String? = null
)

@JsonClass(generateAdapter = true)
data class PlaceLocalizedText(
    @Json(name = "text") val text: String? = null,
    @Json(name = "languageCode") val languageCode: String? = null
)

@JsonClass(generateAdapter = true)
data class PlaceNewOpeningHours(
    @Json(name = "openNow") val openNow: Boolean? = null,
    @Json(name = "weekdayDescriptions") val weekdayDescriptions: List<String>? = null
)

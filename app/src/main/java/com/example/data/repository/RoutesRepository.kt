package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.example.BuildConfig
import com.example.data.model.Hospital
import com.example.data.model.RouteInfo
import com.example.data.model.RouteOption
import com.example.data.model.TravelMode
import com.example.data.remote.ComputeRoutesRequest
import com.example.data.remote.GoogleMapsApiHelper
import com.example.data.remote.PlacesLatLng
import com.example.data.remote.RouteLocationWrapper
import com.example.data.remote.RouteWaypoint
import com.example.data.remote.RoutesApiService
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class RoutesRepository(private val context: Context) {

    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val routesApi: RoutesApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://routes.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(RoutesApiService::class.java)
    }

    private fun getMapsApiKey(): String {
        return try {
            BuildConfig::class.java.getField("GOOGLE_MAPS_API_KEY").get(null) as? String ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    suspend fun calculateRoute(
        originLat: Double,
        originLng: Double,
        hospital: Hospital
    ): RouteInfo = withContext(Dispatchers.IO) {
        val destLat = hospital.latitude
        val destLng = hospital.longitude

        val straightDistMeters = VerifiedHealthcareData.calculateDistanceMeters(
            originLat, originLng, destLat, destLng
        ).toInt()

        var roadDistMeters = (straightDistMeters * 1.25).roundToInt().coerceAtLeast(100)
        var carMin = ((roadDistMeters / 1000.0) / 25.0 * 60.0).roundToInt().coerceAtLeast(2)
        var bikeDistMeters = roadDistMeters
        var bikeMin = ((roadDistMeters / 1000.0) / 28.0 * 60.0).roundToInt().coerceAtLeast(2)
        var walkDistMeters = (straightDistMeters * 1.15).roundToInt().coerceAtLeast(50)
        var walkMin = ((walkDistMeters / 1000.0) / 4.5 * 60.0).roundToInt().coerceAtLeast(3)
        var polylinePoints: List<Pair<Double, Double>> = emptyList()
        var isLiveTraffic = false

        val apiKey = getMapsApiKey()
        if (apiKey.isNotBlank() && !apiKey.startsWith("MY_")) {
            val originWp = RouteWaypoint(RouteLocationWrapper(PlacesLatLng(originLat, originLng)))
            val destWp = RouteWaypoint(RouteLocationWrapper(PlacesLatLng(destLat, destLng)))

            try {
                val driveResp = routesApi.computeRoutes(
                    apiKey = apiKey,
                    body = ComputeRoutesRequest(
                        origin = originWp,
                        destination = destWp,
                        travelMode = "DRIVE",
                        routingPreference = "TRAFFIC_AWARE"
                    )
                )
                val primary = driveResp.routes?.firstOrNull()
                if (primary != null) {
                    primary.distanceMeters?.let { if (it > 0) roadDistMeters = it }
                    val sec = GoogleMapsApiHelper.parseDurationSeconds(primary.duration)
                    if (sec > 0) {
                        carMin = (sec / 60.0).roundToInt().coerceAtLeast(1)
                        isLiveTraffic = true
                    }
                    val decoded = GoogleMapsApiHelper.decodePolyline(primary.polyline?.encodedPolyline)
                    if (decoded.size >= 2) {
                        polylinePoints = decoded
                    }
                }
            } catch (e: Exception) {
                Log.w("RoutesRepository", "Live DRIVE route failed, using estimate: ${e.message}")
            }

            try {
                val twoWheelResp = routesApi.computeRoutes(
                    apiKey = apiKey,
                    body = ComputeRoutesRequest(
                        origin = originWp,
                        destination = destWp,
                        travelMode = "TWO_WHEELER",
                        routingPreference = "TRAFFIC_AWARE"
                    )
                )
                val bike = twoWheelResp.routes?.firstOrNull()
                if (bike != null) {
                    bike.distanceMeters?.let { if (it > 0) bikeDistMeters = it }
                    val sec = GoogleMapsApiHelper.parseDurationSeconds(bike.duration)
                    if (sec > 0) bikeMin = (sec / 60.0).roundToInt().coerceAtLeast(1)
                } else {
                    bikeDistMeters = roadDistMeters
                    bikeMin = ((roadDistMeters / 1000.0) / 28.0 * 60.0).roundToInt().coerceAtLeast(1)
                }
            } catch (_: Exception) {
                bikeDistMeters = roadDistMeters
                bikeMin = ((roadDistMeters / 1000.0) / 28.0 * 60.0).roundToInt().coerceAtLeast(1)
            }

            try {
                val walkResp = routesApi.computeRoutes(
                    apiKey = apiKey,
                    body = ComputeRoutesRequest(
                        origin = originWp,
                        destination = destWp,
                        travelMode = "WALK"
                    )
                )
                val walk = walkResp.routes?.firstOrNull()
                if (walk != null) {
                    walk.distanceMeters?.let { if (it > 0) walkDistMeters = it }
                    val sec = GoogleMapsApiHelper.parseDurationSeconds(walk.duration)
                    if (sec > 0) walkMin = (sec / 60.0).roundToInt().coerceAtLeast(1)
                }
            } catch (_: Exception) {}
        }

        val trafficSuffix = if (isLiveTraffic) " (live traffic)" else ""
        val (recMode, recReason) = when {
            walkDistMeters < 800 -> Pair(TravelMode.WALK, "Short walking distance (< 1 km). Quickest and avoids traffic.")
            bikeDistMeters < 3500 && bikeMin < carMin -> Pair(TravelMode.MOTORCYCLE, "Fastest route through local traffic$trafficSuffix.")
            else -> Pair(TravelMode.CAR, "Fastest and safest transit option for reaching medical care$trafficSuffix.")
        }

        val options = listOf(
            RouteOption(
                mode = TravelMode.CAR,
                distanceMeters = roadDistMeters,
                durationMinutes = carMin,
                isRecommended = recMode == TravelMode.CAR,
                reason = if (recMode == TravelMode.CAR) recReason else "Comfortable vehicle option$trafficSuffix."
            ),
            RouteOption(
                mode = TravelMode.MOTORCYCLE,
                distanceMeters = bikeDistMeters,
                durationMinutes = bikeMin,
                isRecommended = recMode == TravelMode.MOTORCYCLE,
                reason = if (recMode == TravelMode.MOTORCYCLE) recReason else "Nimble travel through dense traffic."
            ),
            RouteOption(
                mode = TravelMode.WALK,
                distanceMeters = walkDistMeters,
                durationMinutes = walkMin,
                isRecommended = recMode == TravelMode.WALK,
                reason = if (recMode == TravelMode.WALK) recReason else "Walking route."
            )
        )

        if (polylinePoints.isEmpty()) {
            polylinePoints = generatePolylinePoints(originLat, originLng, destLat, destLng, 12)
        }

        RouteInfo(
            originLat = originLat,
            originLng = originLng,
            destinationLat = destLat,
            destinationLng = destLng,
            hospitalName = hospital.name,
            options = options,
            polylinePoints = polylinePoints,
            primaryMode = recMode
        )
    }

    private fun generatePolylinePoints(
        startLat: Double, startLng: Double,
        endLat: Double, endLng: Double,
        steps: Int
    ): List<Pair<Double, Double>> {
        val points = mutableListOf<Pair<Double, Double>>()
        points.add(Pair(startLat, startLng))
        for (i in 1 until steps) {
            val fraction = i.toDouble() / steps
            val deviation = kotlin.math.sin(fraction * Math.PI) * 0.0012
            val lat = startLat + (endLat - startLat) * fraction + deviation
            val lng = startLng + (endLng - startLng) * fraction - (deviation * 0.5)
            points.add(Pair(lat, lng))
        }
        points.add(Pair(endLat, endLng))
        return points
    }

    fun launchGoogleMapsNavigation(destLat: Double, destLng: Double, hospitalName: String) {
        val gmmIntentUri = Uri.parse("google.navigation:q=$destLat,$destLng&mode=d")
        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply {
            setPackage("com.google.android.apps.maps")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            context.startActivity(mapIntent)
        } catch (_: Exception) {
            val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$destLat,$destLng")
            val browserIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            try {
                context.startActivity(browserIntent)
            } catch (_: Exception) {}
        }
    }

    fun makePhoneCall(phoneNumber: String) {
        val cleanNumber = phoneNumber.replace(" ", "").replace("-", "")
        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanNumber")).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            context.startActivity(dialIntent)
        } catch (_: Exception) {}
    }
}

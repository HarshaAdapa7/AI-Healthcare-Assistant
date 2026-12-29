package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.data.local.HospitalDao
import com.example.data.local.HospitalEntity
import com.example.data.model.Hospital
import com.example.data.remote.GoogleMapsApiHelper
import com.example.data.remote.PlacesApiService
import com.example.data.remote.PlacesCircle
import com.example.data.remote.PlacesLatLng
import com.example.data.remote.PlacesLocationRestriction
import com.example.data.remote.PlacesNearbyRequest
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

enum class HospitalFilter {
    ALL,
    GOVERNMENT,
    PRIVATE,
    EMERGENCY,
    HIGH_RATED,
    NEAREST
}

class HospitalRepository(
    private val context: Context,
    private val hospitalDao: HospitalDao,
    private val coroutineScope: CoroutineScope
) {
    private val _hospitals = MutableStateFlow<List<Hospital>>(emptyList())
    val hospitals: StateFlow<List<Hospital>> = _hospitals.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    private val _selectedFilter = MutableStateFlow(HospitalFilter.ALL)
    val selectedFilter: StateFlow<HospitalFilter> = _selectedFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchRadiusKm = MutableStateFlow(10)
    val searchRadiusKm: StateFlow<Int> = _searchRadiusKm.asStateFlow()

    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val placesApi: PlacesApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://places.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(PlacesApiService::class.java)
    }

    init {
        coroutineScope.launch(Dispatchers.IO) {
            val cached = hospitalDao.getAllCachedHospitals().firstOrNull()
            if (!cached.isNullOrEmpty()) {
                _hospitals.value = cached.map { it.toDomainModel() }
            }
        }
    }

    fun setFilter(filter: HospitalFilter) {
        _selectedFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSearchRadiusKm(radiusKm: Int, userLat: Double, userLng: Double) {
        _searchRadiusKm.value = radiusKm
        refreshNearbyHospitals(userLat, userLng, radiusKm)
    }

    private fun getMapsApiKey(): String {
        return try {
            BuildConfig::class.java.getField("GOOGLE_MAPS_API_KEY").get(null) as? String ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    fun refreshNearbyHospitals(userLat: Double, userLng: Double, radiusKm: Int = _searchRadiusKm.value) {
        coroutineScope.launch(Dispatchers.IO) {
            _isLoading.value = true
            val radiusMeters = (radiusKm * 1000).coerceIn(500, 50000)
            val apiKey = getMapsApiKey()

            var fetchedList: List<Hospital>? = null

            if (apiKey.isNotBlank() && !apiKey.startsWith("MY_")) {
                try {
                    val response = placesApi.searchNearbyHospitals(
                        apiKey = apiKey,
                        body = PlacesNearbyRequest(
                            includedTypes = listOf("hospital"),
                            maxResultCount = 15,
                            rankPreference = "DISTANCE",
                            locationRestriction = PlacesLocationRestriction(
                                circle = PlacesCircle(
                                    center = PlacesLatLng(latitude = userLat, longitude = userLng),
                                    radius = radiusMeters.toDouble()
                                )
                            )
                        )
                    )
                    val mapped = response.places.orEmpty().mapNotNull { place ->
                        val lat = place.location?.latitude ?: return@mapNotNull null
                        val lng = place.location.longitude
                        val name = place.displayName?.text?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                        val distMeters = VerifiedHealthcareData.calculateDistanceMeters(
                            userLat, userLng, lat, lng
                        ).toFloat()
                        val types = place.types.orEmpty()
                        val isGov = GoogleMapsApiHelper.isGovernmentFacility(name, types)
                        val isEmergency = name.contains("emergency", ignoreCase = true) ||
                            name.contains("general", ignoreCase = true) ||
                            name.contains("multispeciality", ignoreCase = true) ||
                            name.contains("multi-speciality", ignoreCase = true) ||
                            name.contains("medicover", ignoreCase = true) ||
                            name.contains("apollo", ignoreCase = true) ||
                            name.contains("kgh", ignoreCase = true) ||
                            name.contains("king george", ignoreCase = true) ||
                            types.contains("hospital")
                        val estDriveMin = ((distMeters * 1.25) / 1000.0 / 25.0 * 60.0)
                            .roundToInt()
                            .coerceAtLeast(2)

                        Hospital(
                            id = place.id,
                            name = name,
                            type = when {
                                isGov -> "Government Hospital"
                                isEmergency -> "Emergency & Multispeciality"
                                else -> "Hospital"
                            },
                            address = place.shortFormattedAddress
                                ?: place.formattedAddress
                                ?: "Verified nearby hospital",
                            latitude = lat,
                            longitude = lng,
                            rating = place.rating ?: 0.0,
                            userRatingsTotal = place.userRatingCount ?: 0,
                            phoneNumber = place.nationalPhoneNumber ?: place.internationalPhoneNumber,
                            website = place.websiteUri,
                            isOpen = place.currentOpeningHours?.openNow,
                            openingHours = place.currentOpeningHours?.weekdayDescriptions?.firstOrNull(),
                            isGovernment = isGov,
                            isPrivate = !isGov,
                            hasEmergencyCare = isEmergency,
                            distanceMeters = distMeters,
                            estimatedDriveMinutes = estDriveMin,
                            services = listOfNotNull(
                                if (isEmergency) "24/7 Emergency" else null,
                                if (isGov) "Public Healthcare" else "OPD & Diagnostics"
                            ),
                            verified = true,
                            isCached = false
                        )
                    }.sortedBy { it.distanceMeters }

                    if (mapped.isNotEmpty()) {
                        fetchedList = mapped
                        _isOffline.value = false
                        Log.d("HospitalRepository", "Loaded ${mapped.size} live hospitals via Places API (New)")
                    }
                } catch (e: Exception) {
                    Log.w("HospitalRepository", "Places API (New) fallback to verified/offline data: ${e.message}")
                }
            }

            if (fetchedList == null) {
                _isOffline.value = true
                fetchedList = VerifiedHealthcareData.getHospitalsForLocation(userLat, userLng, radiusMeters)
            }

            try {
                val entities = fetchedList.map { HospitalEntity.fromDomainModel(it) }
                hospitalDao.insertHospitals(entities)
            } catch (_: Exception) {}

            _hospitals.value = fetchedList
            _isLoading.value = false
        }
    }

    fun getFilteredHospitals(): List<Hospital> {
        val list = _hospitals.value
        val query = _searchQuery.value.trim().lowercase()
        val filter = _selectedFilter.value

        return list.filter { hospital ->
            val matchesQuery = query.isEmpty() ||
                    hospital.name.lowercase().contains(query) ||
                    hospital.address.lowercase().contains(query) ||
                    hospital.type.lowercase().contains(query) ||
                    hospital.services.any { it.lowercase().contains(query) }

            val matchesFilter = when (filter) {
                HospitalFilter.ALL -> true
                HospitalFilter.GOVERNMENT -> hospital.isGovernment
                HospitalFilter.PRIVATE -> hospital.isPrivate
                HospitalFilter.EMERGENCY -> hospital.hasEmergencyCare
                HospitalFilter.HIGH_RATED -> hospital.rating >= 4.2
                HospitalFilter.NEAREST -> true
            }

            matchesQuery && matchesFilter
        }.sortedWith { a, b ->
            when (filter) {
                HospitalFilter.HIGH_RATED -> b.rating.compareTo(a.rating)
                else -> a.distanceMeters.compareTo(b.distanceMeters)
            }
        }
    }

    suspend fun getHospitalById(id: String): Hospital? = withContext(Dispatchers.IO) {
        val inMemory = _hospitals.value.find { it.id == id }
        if (inMemory != null) return@withContext inMemory
        val entity = hospitalDao.getHospitalById(id)
        entity?.toDomainModel()
    }
}

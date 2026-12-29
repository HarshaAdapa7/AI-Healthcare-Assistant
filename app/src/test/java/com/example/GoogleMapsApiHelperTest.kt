package com.example

import com.example.data.remote.GoogleMapsApiHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleMapsApiHelperTest {

    @Test
    fun isGovernmentFacility_detectsIndianPublicHospitals() {
        assertTrue(GoogleMapsApiHelper.isGovernmentFacility("King George Hospital"))
        assertTrue(GoogleMapsApiHelper.isGovernmentFacility("Government General Hospital"))
        assertTrue(GoogleMapsApiHelper.isGovernmentFacility("AIIMS Mangalagiri"))
        assertTrue(GoogleMapsApiHelper.isGovernmentFacility("Urban Primary Health Centre (PHC)"))
        assertFalse(GoogleMapsApiHelper.isGovernmentFacility("Medicover Hospital - Vizag"))
        assertFalse(GoogleMapsApiHelper.isGovernmentFacility("Apollo Heart Centre"))
    }

    @Test
    fun parseDurationSeconds_parsesGoogleRoutesFormat() {
        assertEquals(446, GoogleMapsApiHelper.parseDurationSeconds("446s"))
        assertEquals(120, GoogleMapsApiHelper.parseDurationSeconds("120.4s"))
        assertEquals(0, GoogleMapsApiHelper.parseDurationSeconds(null))
        assertEquals(0, GoogleMapsApiHelper.parseDurationSeconds(""))
        assertEquals(0, GoogleMapsApiHelper.parseDurationSeconds("invalid"))
    }

    @Test
    fun decodePolyline_decodesStandardSampleAccurately() {
        // Classic Google Polyline reference sample: (38.5, -120.2), (40.7, -120.95), (43.252, -126.453)
        val encoded = "_p~iF~ps|U_ulLnnqC_mqNvxq`@"
        val decoded = GoogleMapsApiHelper.decodePolyline(encoded)
        assertEquals(3, decoded.size)
        assertEquals(38.5, decoded[0].first, 0.001)
        assertEquals(-120.2, decoded[0].second, 0.001)
        assertEquals(40.7, decoded[1].first, 0.001)
        assertEquals(-120.95, decoded[1].second, 0.001)
        assertEquals(43.252, decoded[2].first, 0.001)
        assertEquals(-126.453, decoded[2].second, 0.001)
    }

    @Test
    fun decodePolyline_handlesEmptyOrBlankSafely() {
        assertTrue(GoogleMapsApiHelper.decodePolyline(null).isEmpty())
        assertTrue(GoogleMapsApiHelper.decodePolyline("").isEmpty())
    }
}

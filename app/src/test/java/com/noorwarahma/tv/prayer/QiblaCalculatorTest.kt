package com.noorwarahma.tv.prayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QiblaCalculatorTest {

    @Test
    fun `distance from kaaba coordinates is near zero`() {
        val result = QiblaCalculator.calculate(QiblaCalculator.KAABA_LAT, QiblaCalculator.KAABA_LNG, false)
        assertEquals(0.0, result.distanceKm, 0.5)
        assertFalse(result.isTvSensorSupported)
    }

    @Test
    fun `cairo and london bearings match true geodesic direction to makkah`() {
        val cairo = QiblaCalculator.calculate(30.0444, 31.2357, false)
        assertTrue("Cairo Qibla should be ~136 deg, was ${cairo.bearingDegrees}", cairo.bearingDegrees in 130.0..142.0)
        assertTrue("Cairo distance should be ~1280 km", cairo.distanceKm in 1200.0..1380.0)

        val london = QiblaCalculator.calculate(51.5072, -0.1276, false)
        assertTrue("London Qibla should be ~119 deg, was ${london.bearingDegrees}", london.bearingDegrees in 115.0..124.0)

        val kualaLumpur = QiblaCalculator.calculate(3.1390, 101.6869, false)
        assertTrue("KL Qibla should be ~292 deg, was ${kualaLumpur.bearingDegrees}", kualaLumpur.bearingDegrees in 288.0..297.0)
    }
}

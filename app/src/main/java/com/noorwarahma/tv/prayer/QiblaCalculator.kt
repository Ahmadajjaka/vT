package com.noorwarahma.tv.prayer

import com.noorwarahma.tv.domain.model.QiblaResult
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object QiblaCalculator {
    const val KAABA_LAT = 21.422487
    const val KAABA_LNG = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0

    fun calculate(latitude: Double, longitude: Double, hasMagnetometer: Boolean = false): QiblaResult {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LAT)
        val deltaLambda = Math.toRadians(KAABA_LNG - longitude)

        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        val rawBearing = Math.toDegrees(atan2(y, x))
        val bearing = (rawBearing + 360.0) % 360.0

        val dLat = phi2 - phi1
        val a = sin(dLat / 2.0).pow(2) + cos(phi1) * cos(phi2) * sin(deltaLambda / 2.0).pow(2)
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        val distanceKm = EARTH_RADIUS_KM * c

        val (cardAr, cardEn) = cardinalDirection(bearing)
        return QiblaResult(
            bearingDegrees = bearing,
            distanceKm = distanceKm,
            cardinalAr = cardAr,
            cardinalEn = cardEn,
            isTvSensorSupported = hasMagnetometer
        )
    }

    private fun cardinalDirection(deg: Double): Pair<String, String> = when {
        deg < 22.5 || deg >= 337.5 -> "الشمال" to "North"
        deg < 67.5 -> "الشمال الشرقي" to "Northeast"
        deg < 112.5 -> "الشرق" to "East"
        deg < 157.5 -> "الجنوب الشرقي" to "Southeast"
        deg < 202.5 -> "الجنوب" to "South"
        deg < 247.5 -> "الجنوب الغربي" to "Southwest"
        deg < 292.5 -> "الغرب" to "West"
        else -> "الشمال الغربي" to "Northwest"
    }
}

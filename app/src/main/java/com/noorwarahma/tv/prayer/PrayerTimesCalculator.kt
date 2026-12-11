package com.noorwarahma.tv.prayer

import com.noorwarahma.tv.domain.model.AsrMadhhab
import com.noorwarahma.tv.domain.model.CalculationMethod
import com.noorwarahma.tv.domain.model.PrayerTimeEntry
import com.noorwarahma.tv.domain.model.PrayerType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.tan

data class PrayerOffsets(
    val fajrMin: Int = 0,
    val sunriseMin: Int = 0,
    val dhuhrMin: Int = 0,
    val asrMin: Int = 0,
    val maghribMin: Int = 0,
    val ishaMin: Int = 0
)

/**
 * Pure Kotlin astronomical prayer time engine implementing solar declination,
 * equation of time, and hour-angle calculations with zero hardcoded times.
 */
object PrayerTimesCalculator {

    fun calculateForDate(
        year: Int,
        month: Int, // 1..12
        day: Int,   // 1..31
        latitude: Double,
        longitude: Double,
        timeZoneId: String,
        method: CalculationMethod,
        madhhab: AsrMadhhab,
        offsets: PrayerOffsets = PrayerOffsets(),
        dstOffsetMinutes: Int = 0,
        use24HourFormat: Boolean = false
    ): List<PrayerTimeEntry> {
        val tz = TimeZone.getTimeZone(timeZoneId)
        val cal = Calendar.getInstance(tz).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val baseOffsetHours = tz.getOffset(cal.timeInMillis) / 3_600_000.0
        val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)

        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = darcsin(dsin(e) * dsin(l))

        val dhuhrSolar = fixHour(12.0 + baseOffsetHours - longitude / 15.0 - eqt)

        val sunriseAngle = 0.833
        val sunriseDiff = hourAngle(latitude, decl, -sunriseAngle)
        val fajrDiff = hourAngle(latitude, decl, -method.fajrAngle)
        val maghribDiff = hourAngle(latitude, decl, -sunriseAngle)
        val asrAlt = darccot(madhhab.shadowFactor.toDouble() + dtan(kotlin.math.abs(latitude - decl)))
        val asrDiff = hourAngle(latitude, decl, asrAlt)

        val fajrHour = dhuhrSolar - fajrDiff
        val sunriseHour = dhuhrSolar - sunriseDiff
        val dhuhrHour = dhuhrSolar + (1.0 / 60.0)
        val asrHour = dhuhrSolar + asrDiff
        val maghribHour = dhuhrSolar + maghribDiff
        val ishaHour = if (method.ishaMinutesAfterMaghrib != null) {
            val hijri = HijriDateConverter.fromGregorian(year, month, day)
            val isRamadan = hijri.month == 9 && method == CalculationMethod.UMM_AL_QURA
            val mins = if (isRamadan) 120 else method.ishaMinutesAfterMaghrib
            maghribHour + mins / 60.0
        } else {
            val angle = method.ishaAngle ?: 17.0
            dhuhrSolar + hourAngle(latitude, decl, -angle)
        }

        val rawHours = mapOf(
            PrayerType.FAJR to (fajrHour + (offsets.fajrMin + dstOffsetMinutes) / 60.0),
            PrayerType.SUNRISE to (sunriseHour + (offsets.sunriseMin + dstOffsetMinutes) / 60.0),
            PrayerType.DHUHR to (dhuhrHour + (offsets.dhuhrMin + dstOffsetMinutes) / 60.0),
            PrayerType.ASR to (asrHour + (offsets.asrMin + dstOffsetMinutes) / 60.0),
            PrayerType.MAGHRIB to (maghribHour + (offsets.maghribMin + dstOffsetMinutes) / 60.0),
            PrayerType.ISHA to (ishaHour + (offsets.ishaMin + dstOffsetMinutes) / 60.0)
        )

        val formatter = SimpleDateFormat(if (use24HourFormat) "HH:mm" else "hh:mm a", Locale.US).apply {
            timeZone = tz
        }

        return PrayerType.entries.map { type ->
            val h = rawHours.getValue(type)
            val epoch = hoursToEpochMillis(year, month, day, h, tz)
            PrayerTimeEntry(
                type = type,
                epochMillis = epoch,
                formattedTime = formatter.format(Date(epoch))
            )
        }
    }

    fun resolveNextPrayerAndCountdown(
        nowMillis: Long,
        todayEntries: List<PrayerTimeEntry>,
        tomorrowEntries: List<PrayerTimeEntry>
    ): Pair<PrayerTimeEntry?, Long> {
        val nextToday = todayEntries.firstOrNull { it.epochMillis > nowMillis && it.type != PrayerType.SUNRISE }
            ?: todayEntries.firstOrNull { it.epochMillis > nowMillis }
        if (nextToday != null) {
            return nextToday.copy(isNext = true) to (nextToday.epochMillis - nowMillis).coerceAtLeast(0L)
        }
        val nextTomorrow = tomorrowEntries.firstOrNull { it.type == PrayerType.FAJR } ?: tomorrowEntries.firstOrNull()
        val countdown = if (nextTomorrow != null) (nextTomorrow.epochMillis - nowMillis).coerceAtLeast(0L) else 0L
        return nextTomorrow?.copy(isNext = true) to countdown
    }

    fun formatCountdown(millis: Long): String {
        val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    private fun hoursToEpochMillis(year: Int, month: Int, day: Int, hours: Double, tz: TimeZone): Long {
        val totalMinutes = (hours * 60.0).roundToLong()
        val cal = Calendar.getInstance(tz).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, totalMinutes.toInt())
        }
        return cal.timeInMillis
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun hourAngle(lat: Double, decl: Double, angle: Double): Double {
        val cosH = (dsin(angle) - dsin(lat) * dsin(decl)) / (dcos(lat) * dcos(decl))
        val clamped = cosH.coerceIn(-0.999999, 0.999999)
        return darccos(clamped) / 15.0
    }

    private fun dsin(d: Double) = sin(Math.toRadians(d))
    private fun dcos(d: Double) = cos(Math.toRadians(d))
    private fun dtan(d: Double) = tan(Math.toRadians(d))
    private fun darcsin(x: Double) = Math.toDegrees(asin(x.coerceIn(-1.0, 1.0)))
    private fun darccos(x: Double) = Math.toDegrees(acos(x.coerceIn(-1.0, 1.0)))
    private fun darccot(x: Double) = Math.toDegrees(atan(1.0 / x))
    private fun darctan2(y: Double, x: Double) = Math.toDegrees(atan2(y, x))

    private fun fixAngle(a: Double): Double {
        var v = a - 360.0 * floor(a / 360.0)
        if (v < 0) v += 360.0
        return v
    }

    private fun fixHour(h: Double): Double {
        var v = h - 24.0 * floor(h / 24.0)
        if (v < 0) v += 24.0
        return v
    }
}

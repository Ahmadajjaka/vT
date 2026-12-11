package com.noorwarahma.tv.prayer

import com.noorwarahma.tv.domain.model.HijriDateInfo
import kotlin.math.floor

object HijriDateConverter {

    private val monthsAr = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    private val monthsEn = listOf(
        "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani",
        "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )

    /**
     * Tabular / Kuwaiti algorithm converting Gregorian date to Hijri date offline.
     */
    fun fromGregorian(year: Int, month: Int, day: Int): HijriDateInfo {
        var m = month
        var y = year
        if (m < 3) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        var b = 2 - a + floor(a / 4.0)
        if (y < 1583) b = 0.0
        if (y == 1582) {
            if (m > 10 || (m == 10 && day > 4)) b = -10.0 else b = 0.0
        }
        val jd = floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524
        val iyear = 10631.0 / 30.0
        val epochAstro = 1948084.0
        val shift1 = 8.01 / 60.0
        var z = jd - epochAstro
        val cyc = floor(z / 10631.0)
        z -= 10631.0 * cyc
        val j = floor((z - shift1) / iyear)
        val iy = (30 * cyc + j).toInt()
        z -= floor(j * iyear + shift1)
        var im = floor((z + 28.5001) / 29.5).toInt()
        if (im == 13) im = 12
        val id = (z - floor(29.5001 * im - 29)).toInt().coerceIn(1, 30)
        val safeMonth = im.coerceIn(1, 12)
        val mAr = monthsAr[safeMonth - 1]
        val mEn = monthsEn[safeMonth - 1]
        return HijriDateInfo(
            day = id,
            month = safeMonth,
            year = iy,
            monthNameAr = mAr,
            monthNameEn = mEn,
            formattedAr = "$id $mAr $iy هـ",
            formattedEn = "$id $mEn $iy AH"
        )
    }
}

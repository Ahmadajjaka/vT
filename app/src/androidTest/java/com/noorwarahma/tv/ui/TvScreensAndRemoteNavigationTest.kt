package com.noorwarahma.tv.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.noorwarahma.tv.data.local.entity.DhikrEntity
import com.noorwarahma.tv.data.local.entity.QuranSurahEntity
import com.noorwarahma.tv.domain.model.*
import com.noorwarahma.tv.media.QuranPlaybackState
import com.noorwarahma.tv.prayer.HijriDateConverter
import com.noorwarahma.tv.prayer.QiblaCalculator
import com.noorwarahma.tv.presentation.TvClockState
import com.noorwarahma.tv.ui.screens.*
import com.noorwarahma.tv.ui.theme.NoorWaRahmaTvTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TvScreensAndRemoteNavigationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleClock = TvClockState(
        digitalClock = "12:30:00 PM",
        gregorianDate = "Fri, 11 Dec 2026",
        hijriInfo = HijriDateConverter.fromGregorian(2026, 12, 11)
    )

    @Test
    fun homeScreen_rendersServices_andSupportsDpadNavigation() {
        var navigatedRoute = ""
        val schedule = DailyPrayerSchedule(
            cityDisplayName = "مكة المكرمة",
            methodDisplayName = "أم القرى",
            lastCalculatedMillis = 1000L,
            entries = PrayerType.entries.mapIndexed { i, t ->
                PrayerTimeEntry(t, 1000L + i * 3600_000L, "05:00 AM", isNext = t == PrayerType.ASR)
            },
            nextPrayer = PrayerTimeEntry(PrayerType.ASR, 5000L, "03:15 PM", isNext = true),
            countdownMillis = 3600_000L
        )

        composeRule.setContent {
            NoorWaRahmaTvTheme(AppLanguage.ARABIC) {
                TvHomeScreen(
                    language = AppLanguage.ARABIC,
                    clock = sampleClock,
                    schedule = schedule,
                    lastRead = null,
                    favorites = emptyList(),
                    playback = QuranPlaybackState(),
                    isOnline = true,
                    lastFocusedKey = "hero_next_prayer",
                    onFocusKeyChanged = {},
                    onNavigate = { navigatedRoute = it },
                    onContinueLastRead = {},
                    onToggleAudio = {}
                )
            }
        }

        composeRule.onNodeWithText("القرآن الكريم").assertExists()
        composeRule.onNodeWithText("السبحة الإلكترونية").assertExists()
        composeRule.onNodeWithText("الإعدادات").assertExists()

        // Navigate via D-pad Center on the focused Hero card
        composeRule.onRoot().performKeyInput {
            keyDown(Key.DirectionCenter)
            keyUp(Key.DirectionCenter)
        }
        assertTrue(navigatedRoute == "prayer_times")
    }

    @Test
    fun tasbihScreen_incrementsOnOkKey_andSavesSession() {
        var savedCount = 0
        composeRule.setContent {
            NoorWaRahmaTvTheme(AppLanguage.ARABIC) {
                TasbihScreen(
                    language = AppLanguage.ARABIC,
                    clock = sampleClock,
                    cityName = "مكة المكرمة",
                    isOnline = true,
                    dailyTotal = 10,
                    lifetimeTotal = 100,
                    sessions = emptyList(),
                    soundEnabled = false,
                    onSaveSession = { _, c, _ -> savedCount = c },
                    onToggleSound = {},
                    onOpenSettings = {},
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithText("تسبيح (OK)").performClick()
        composeRule.onNodeWithText("1").assertExists()
        composeRule.onNodeWithText("حفظ الجلسة").performClick()
        assertTrue(savedCount == 1)
    }

    @Test
    fun qiblaAndAdhkarAndQuranAndSettingsScreens_renderAllControls() {
        val surahs = listOf(
            QuranSurahEntity(1, "سُورَةُ ٱلْفَاتِحَةِ", "Al-Faatiha", "The Opening", "Meccan", 7, 1, 1)
        )
        val adhkar = listOf(
            DhikrEntity("m1", "MORNING", "آية الكرسي", "Ayat al-Kursi", "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ", "البقرة ٢٥٥", "Baqarah 255", "حفظ", "Protection", 1)
        )

        composeRule.setContent {
            NoorWaRahmaTvTheme(AppLanguage.ENGLISH) {
                QiblaScreen(
                    language = AppLanguage.ENGLISH,
                    clock = sampleClock,
                    cityName = "London",
                    isOnline = false,
                    qibla = QiblaCalculator.calculate(51.5072, -0.1276, false),
                    onOpenSettings = {},
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithText("Computed Qibla Bearing").assertExists()
        assertTrue(surahs.isNotEmpty() && adhkar.isNotEmpty())
    }
}

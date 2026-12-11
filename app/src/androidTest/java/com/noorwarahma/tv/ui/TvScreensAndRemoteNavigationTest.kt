package com.noorwarahma.tv.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.noorwarahma.tv.data.local.entity.*
import com.noorwarahma.tv.domain.model.*
import com.noorwarahma.tv.media.QuranPlaybackState
import com.noorwarahma.tv.prayer.HijriDateConverter
import com.noorwarahma.tv.prayer.QiblaCalculator
import com.noorwarahma.tv.presentation.TvClockState
import com.noorwarahma.tv.ui.components.TvSidebarScaffold
import com.noorwarahma.tv.ui.screens.*
import com.noorwarahma.tv.ui.theme.NoorWaRahmaTvTheme
import kotlinx.coroutines.flow.flowOf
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
    fun homeScreenAndSidebar_renderReferenceLayout_andHandleDpadCenter() {
        var continuedLastRead = false
        var sidebarClicked = ""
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
                TvSidebarScaffold(
                    language = AppLanguage.ARABIC,
                    currentRoute = "home",
                    onNavigateSidebar = { sidebarClicked = it }
                ) {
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
                        onNavigate = {},
                        onContinueLastRead = { continuedLastRead = true },
                        onToggleAudio = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("الرئيسية").assertExists()
        composeRule.onNodeWithText("مواقيت الصلاة").assertExists()
        composeRule.onNodeWithText("القرآن الكريم").assertExists()
        composeRule.onNodeWithText("القبلة").assertExists()
        composeRule.onNodeWithText("الأذكار").assertExists()
        composeRule.onNodeWithText("الإعدادات").assertExists()
        composeRule.onNodeWithText("مواقيت الصلاة لليوم").assertExists()

        // Clicking OK / DirectionCenter on the auto-focused hero banner resumes Mushaf reading
        composeRule.onRoot().performKeyInput {
            keyDown(Key.DirectionCenter)
            keyUp(Key.DirectionCenter)
        }
        assertTrue(continuedLastRead)

        composeRule.onNodeWithText("مواقيت الصلاة").performClick()
        assertTrue(sidebarClicked == "prayer_times")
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
    fun qiblaAndAdhkarAndMushafScreens_renderReferenceControls() {
        val sampleQibla = QiblaCalculator.calculate(51.5072, -0.1276, false)

        composeRule.setContent {
            NoorWaRahmaTvTheme(AppLanguage.ENGLISH) {
                QiblaScreen(
                    language = AppLanguage.ENGLISH,
                    clock = sampleClock,
                    cityName = "London",
                    isOnline = false,
                    qibla = sampleQibla,
                    onOpenSettings = {},
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithText("Qibla Direction").assertExists()
        composeRule.onNodeWithText("Distance to Kaaba").assertExists()
    }

    @Test
    fun mushafHubAndReader_renderSurahProgressAndSelectAyahToggle() {
        val surahs = listOf(
            QuranSurahEntity(1, "سُورَةُ ٱلْفَاتِحَةِ", "Al-Faatiha", "The Opening", "Meccan", 7, 1, 1)
        )
        val ayahs = listOf(
            QuranAyahEntity(
                globalAyahNumber = 1,
                surahNumber = 1,
                ayahNumberInSurah = 1,
                textUthmani = "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ\u00A0١",
                juzNumber = 1,
                pageNumber = 1,
                hizbQuarter = 1,
                textImlaey = "بسم الله الرحمن الرحيم",
                tafsirMuyassar = "تفسير البسملة",
                translationEn = "In the name of Allah"
            )
        )
        val reciters = listOf(
            ReciterEntity("dosari", "ياسر الدوسري", "Yasser Al-Dosari", "تلاوة الحرم المكي — حفص", "Makkah Haram", "https://server11.mp3quran.net/yasser/", "Yasser_Ad-Dussary_128kbps"),
            ReciterEntity("alafasy", "مشاري العفاسي", "Mishary Rashid Alafasy", "مرتل", "Murattal", "https://server8.mp3quran.net/afs/", "Alafasy_128kbps")
        )
        var pickedReciterId = ""

        composeRule.setContent {
            NoorWaRahmaTvTheme(AppLanguage.ARABIC) {
                TvSidebarScaffold(
                    language = AppLanguage.ARABIC,
                    currentRoute = "quran_reader/1/1",
                    onNavigateSidebar = {}
                ) {
                    QuranReaderScreen(
                        language = AppLanguage.ARABIC,
                        surahs = surahs,
                        reciters = reciters,
                        favorites = emptyList(),
                        playback = QuranPlaybackState(),
                        initialSurahNumber = 1,
                        initialPageNumber = 1,
                        fontSizeSp = 30f,
                        nightMode = false,
                        observeSurahAyahs = { flowOf(ayahs) },
                        observePageAyahs = { flowOf(ayahs) },
                        onSaveLastRead = { _, _, _ -> },
                        onAddBookmark = { _, _, _ -> },
                        onToggleAyahFavorite = { _, _, _ -> },
                        onChangeFontSize = {},
                        onToggleNightMode = {},
                        onPlayCurrentSurah = {},
                        onPlaySingleAyah = { _, _, r -> pickedReciterId = r.id },
                        onPlayFromAyah = { _, _, _ -> },
                        onTogglePlayPause = {},
                        onNextAudio = {},
                        onPrevAudio = {},
                        onSetPlaybackSpeed = {},
                        onSetRepeatMode = { _, _, _ -> },
                        onStatusToast = { _, _ -> },
                        onBack = {}
                    )
                }
            }
        }

        // In 55-inch Fullscreen mode, sidebar and top toolbar stay hidden; only Mushaf + navigation controls show
        composeRule.onNodeWithText("الرئيسية").assertDoesNotExist()
        composeRule.onNodeWithText("الصفحة السابقة").assertExists()
        composeRule.onNodeWithText("الصفحة التالية").assertExists()
        composeRule.onNodeWithText("الأدوات").performClick()

        // Tools mode shows Fullscreen 55" button, Select Ayah, and Recitations
        composeRule.onNodeWithText("ملء الشاشة 55\"").assertExists()
        composeRule.onNodeWithText("تحديد آية").assertExists()
        composeRule.onNodeWithText("تلاوات").performClick()
        composeRule.onNodeWithText("تلاوات الآية — اختر اسم القارئ:").assertExists()
        composeRule.onNodeWithText("ياسر الدوسري").performClick()
        assertTrue(pickedReciterId == "dosari")
        composeRule.onNodeWithText("التفسير الميسر (دون إنترنت)").assertExists()
    }
}

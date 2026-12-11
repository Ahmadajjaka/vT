package com.noorwarahma.tv.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.noorwarahma.tv.presentation.NoorTvViewModel
import com.noorwarahma.tv.ui.components.AdhanFullScreenOverlay
import com.noorwarahma.tv.ui.components.IslamicGeometricBackground
import com.noorwarahma.tv.ui.components.NoorTvSplashOverlay
import com.noorwarahma.tv.ui.components.TvSidebarScaffold
import com.noorwarahma.tv.ui.screens.*
import com.noorwarahma.tv.ui.theme.NoorColors
import com.noorwarahma.tv.ui.theme.TvSpacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun NoorTvAppRoot(viewModel: NoorTvViewModel) {
    val navController = rememberNavController()
    val navScope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "home"

    val language by viewModel.language.collectAsState()
    val clock by viewModel.clock.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()
    val schedule by viewModel.prayerSchedule.collectAsState()
    val prayerSettings by viewModel.prayerSettings.collectAsState()
    val notifications by viewModel.prayerNotifications.collectAsState()
    val appSettings by viewModel.appSettings.collectAsState()
    val surahs by viewModel.surahs.collectAsState()
    val surahProgress by viewModel.surahProgress.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val lastRead by viewModel.lastRead.collectAsState()
    val reciters by viewModel.reciters.collectAsState()
    val downloads by viewModel.downloads.collectAsState()
    val adhkar by viewModel.adhkar.collectAsState()
    val duas by viewModel.duas.collectAsState()
    val occasions by viewModel.occasions.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val tasbihSessions by viewModel.tasbihSessions.collectAsState()
    val dailyTasbih by viewModel.dailyTasbih.collectAsState()
    val lifetimeTasbih by viewModel.lifetimeTasbih.collectAsState()
    val playback by viewModel.playbackState.collectAsState()
    val qibla by viewModel.qiblaResult.collectAsState()
    val assistantResponse by viewModel.assistantResponse.collectAsState()
    val activeAdhan by viewModel.activeAdhan.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()

    var lastHomeFocusKey by remember { mutableStateOf("hero_next_prayer") }
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            delay(3500L)
            viewModel.clearStatusMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        IslamicGeometricBackground(backdropId = appSettings?.backdropId ?: "mosque_night")

        TvSidebarScaffold(
            language = language,
            currentRoute = currentRoute,
            onNavigateSidebar = { target ->
                if (currentRoute != target) {
                    navController.navigate(target) {
                        popUpTo("home") { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        ) {
            NavHost(
                navController = navController,
                startDestination = "home"
            ) {
                composable("home") {
                    TvHomeScreen(
                        language = language,
                        clock = clock,
                        schedule = schedule,
                        lastRead = lastRead,
                        favorites = favorites,
                        playback = playback,
                        isOnline = isOnline,
                        lastFocusedKey = lastHomeFocusKey,
                        onFocusKeyChanged = { lastHomeFocusKey = it },
                        onNavigate = { route -> navController.navigate(route) },
                        onContinueLastRead = {
                            val s = lastRead?.surahNumber ?: 1
                            val p = lastRead?.pageNumber ?: 1
                            navController.navigate("quran_reader/$s/$p")
                        },
                        onToggleAudio = { viewModel.audioController.togglePlayPause() }
                    )
                }

                composable("quran_hub") {
                    QuranHubScreen(
                        language = language,
                        clock = clock,
                        cityName = schedule?.cityDisplayName ?: "",
                        isOnline = isOnline,
                        surahs = surahs,
                        surahProgress = surahProgress,
                        bookmarks = bookmarks,
                        lastRead = lastRead,
                        favorites = favorites,
                        verificationReport = viewModel.repository.verificationReport,
                        onSearchAyahs = { q -> viewModel.searchQuranAyahs(q) },
                        onOpenReader = { s, p -> navController.navigate("quran_reader/$s/$p") },
                        onOpenPlayer = { surahNum ->
                            val s = surahs.firstOrNull { it.surahNumber == surahNum }
                            val rec = reciters.firstOrNull { it.id == (appSettings?.selectedReciterId ?: "alafasy") } ?: reciters.firstOrNull()
                            if (s != null && rec != null) viewModel.playSurah(s, rec)
                            navController.navigate("quran_player")
                        },
                        onResolveJuzPage = { juz -> viewModel.getFirstPageOfJuz(juz) },
                        onResolveHizbPage = { hq -> viewModel.getFirstPageOfHizb(hq) },
                        onDeleteBookmark = { viewModel.deleteBookmark(it) },
                        onToggleSurahFavorite = { surah, currentlyFav ->
                            viewModel.toggleFavorite(
                                key = "SURAH_${surah.surahNumber}",
                                type = "SURAH",
                                itemId = surah.surahNumber.toString(),
                                titleAr = surah.nameAr,
                                titleEn = surah.nameEn,
                                subtitleAr = "${surah.ayahCount} آية",
                                currentlyFav = currentlyFav
                            )
                        },
                        onOpenSettings = { navController.navigate("settings") },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = "quran_reader/{surah}/{page}",
                    arguments = listOf(
                        navArgument("surah") { type = NavType.IntType },
                        navArgument("page") { type = NavType.IntType }
                    )
                ) { entry ->
                    val sNum = entry.arguments?.getInt("surah") ?: 1
                    val pNum = entry.arguments?.getInt("page") ?: 1
                    QuranReaderScreen(
                        language = language,
                        surahs = surahs,
                        reciters = reciters,
                        favorites = favorites,
                        playback = playback,
                        initialSurahNumber = sNum,
                        initialPageNumber = pNum,
                        fontSizeSp = appSettings?.quranFontSizeSp ?: 30f,
                        nightMode = appSettings?.nightReadingMode ?: false,
                        observeSurahAyahs = { viewModel.observeSurahAyahs(it) },
                        observePageAyahs = { viewModel.observePageAyahs(it) },
                        onSaveLastRead = { s, a, p -> viewModel.saveLastRead(s, a, p) },
                        onAddBookmark = { s, a, p -> viewModel.addBookmark(s, a, p) },
                        onToggleAyahFavorite = { ayah, surah, currentlyFav ->
                            viewModel.toggleFavorite(
                                key = "AYAH_${ayah.surahNumber}_${ayah.ayahNumberInSurah}",
                                type = "AYAH",
                                itemId = "${ayah.surahNumber}:${ayah.ayahNumberInSurah}",
                                titleAr = "${surah.nameAr} — آية ${ayah.ayahNumberInSurah}",
                                titleEn = "${surah.nameEn} (${ayah.surahNumber}:${ayah.ayahNumberInSurah})",
                                subtitleAr = ayah.textUthmani.take(48),
                                currentlyFav = currentlyFav
                            )
                        },
                        onChangeFontSize = { sz -> viewModel.updateAppSettings { it.copy(quranFontSizeSp = sz) } },
                        onToggleNightMode = { nm -> viewModel.updateAppSettings { it.copy(nightReadingMode = nm) } },
                        onPlayCurrentSurah = { surahNum ->
                            val s = surahs.firstOrNull { it.surahNumber == surahNum }
                            val rec = reciters.firstOrNull { it.id == (appSettings?.selectedReciterId ?: "alafasy") } ?: reciters.firstOrNull()
                            if (s != null && rec != null) viewModel.playSurah(s, rec)
                        },
                        onPlaySingleAyah = { ayah, surah, reciter ->
                            viewModel.updateAppSettings { it.copy(selectedReciterId = reciter.id) }
                            viewModel.playSingleAyah(ayah, surah, reciter)
                        },
                        onPlayFromAyah = { ayah, surah, reciter ->
                            viewModel.updateAppSettings { it.copy(selectedReciterId = reciter.id) }
                            viewModel.playFromAyah(ayah, surah, reciter)
                        },
                        onTogglePlayPause = { viewModel.audioController.togglePlayPause() },
                        onNextAudio = { navScope.launch { viewModel.audioController.nextAyahOrSurah() } },
                        onPrevAudio = { navScope.launch { viewModel.audioController.previousAyahOrSurah() } },
                        onSetPlaybackSpeed = { viewModel.audioController.setPlaybackSpeed(it) },
                        onSetRepeatMode = { mode, startGlobal, endGlobal ->
                            viewModel.audioController.setRepeatMode(mode, startGlobal, endGlobal)
                        },
                        onStatusToast = { ar, en -> viewModel.showStatus(ar, en) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("quran_player") {
                    QuranPlayerScreen(
                        language = language,
                        clock = clock,
                        cityName = schedule?.cityDisplayName ?: "",
                        isOnline = isOnline,
                        surahs = surahs,
                        reciters = reciters,
                        downloads = downloads,
                        playback = playback,
                        onPlaySurah = { s, r -> viewModel.playSurah(s, r) },
                        onTogglePlayPause = { viewModel.audioController.togglePlayPause() },
                        onNextSurah = { navScope.launch { viewModel.audioController.nextSurah() } },
                        onPrevSurah = { navScope.launch { viewModel.audioController.previousSurah() } },
                        onSeekBy = { viewModel.audioController.seekBy(it) },
                        onVolumeChange = { v ->
                            viewModel.audioController.setVolume(v)
                            viewModel.updateAppSettings { it.copy(quranVolume = v.coerceIn(0f, 1f)) }
                        },
                        onDownloadSurah = { num, r -> viewModel.downloadSurah(num, r) },
                        onDeleteDownload = { viewModel.deleteDownload(it) },
                        onOpenSettings = { navController.navigate("settings") },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("prayer_times") {
                    PrayerTimesScreen(
                        language = language,
                        clock = clock,
                        isOnline = isOnline,
                        schedule = schedule,
                        settings = prayerSettings,
                        notifications = notifications,
                        appSettings = appSettings,
                        cities = viewModel.repository.cities,
                        previewingMuezzinId = playback.previewingMuezzinId,
                        onComputeScheduleForDay = { dayOffset -> viewModel.computeScheduleForDayOffset(dayOffset) },
                        onSelectCity = { viewModel.selectCity(it) },
                        onTryGps = { viewModel.tryUpdateLocationFromGps() },
                        onSelectMethod = { viewModel.updateCalculationMethod(it) },
                        onSelectMadhhab = { viewModel.updateMadhhab(it) },
                        onToggleTimeFormat = { viewModel.updateTimeFormat(it) },
                        onAdjustDst = { viewModel.updateDstOffset(it) },
                        onAdjustOffset = { t, d -> viewModel.adjustPrayerOffset(t, d) },
                        onUpdateNotification = { viewModel.updatePrayerNotification(it) },
                        onSelectMuezzin = { preset -> viewModel.updateAppSettings { it.copy(selectedMuezzinId = preset.id) } },
                        onPreviewMuezzin = { preset ->
                            viewModel.audioController.toggleMuezzinPreview(preset, appSettings?.adhanVolume ?: 0.85f)
                        },
                        onTestFullScreenAdhan = { viewModel.triggerTestAdhan(it) },
                        onOpenSettings = { navController.navigate("settings") },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("adhkar") {
                    AdhkarScreen(
                        language = language,
                        clock = clock,
                        cityName = schedule?.cityDisplayName ?: "",
                        isOnline = isOnline,
                        adhkar = adhkar,
                        favorites = favorites,
                        onToggleFavorite = { d, isFav ->
                            viewModel.toggleFavorite("DHIKR_${d.id}", "DHIKR", d.id, d.titleAr, d.titleEn, d.sourceAr, isFav)
                        },
                        onOpenSettings = { navController.navigate("settings") },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("duas") {
                    DuasScreen(
                        language = language,
                        clock = clock,
                        cityName = schedule?.cityDisplayName ?: "",
                        isOnline = isOnline,
                        duas = duas,
                        favorites = favorites,
                        onToggleFavorite = { d, isFav ->
                            viewModel.toggleFavorite("DUA_${d.id}", "DUA", d.id, d.titleAr, d.titleEn, d.sourceAr, isFav)
                        },
                        onOpenSettings = { navController.navigate("settings") },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("tasbih") {
                    TasbihScreen(
                        language = language,
                        clock = clock,
                        cityName = schedule?.cityDisplayName ?: "",
                        isOnline = isOnline,
                        dailyTotal = dailyTasbih,
                        lifetimeTotal = lifetimeTasbih,
                        sessions = tasbihSessions,
                        soundEnabled = appSettings?.tasbihSoundEnabled ?: true,
                        onSaveSession = { txt, c, t -> viewModel.saveTasbihSession(txt, c, t) },
                        onToggleSound = { enabled -> viewModel.updateAppSettings { it.copy(tasbihSoundEnabled = enabled) } },
                        onOpenSettings = { navController.navigate("settings") },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("qibla") {
                    QiblaScreen(
                        language = language,
                        clock = clock,
                        cityName = schedule?.cityDisplayName ?: "",
                        isOnline = isOnline,
                        qibla = qibla,
                        onOpenSettings = { navController.navigate("settings") },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("library") {
                    IslamicLibraryScreen(
                        language = language,
                        clock = clock,
                        cityName = schedule?.cityDisplayName ?: "",
                        isOnline = isOnline,
                        surahs = surahs,
                        salawat = viewModel.repository.salawatList,
                        occasions = occasions,
                        favorites = favorites,
                        onOpenSurah = { s, p -> navController.navigate("quran_reader/$s/$p") },
                        onNavigate = { route -> navController.navigate(route) },
                        onOpenSettings = { navController.navigate("settings") },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("assistant") {
                    AssistantScreen(
                        language = language,
                        clock = clock,
                        cityName = schedule?.cityDisplayName ?: "",
                        isOnline = isOnline,
                        response = assistantResponse,
                        onAsk = { viewModel.askAssistant(it) },
                        onNavigateRoute = { route ->
                            if (route.startsWith("quran_reader/")) {
                                val s = route.removePrefix("quran_reader/").toIntOrNull() ?: 1
                                val p = surahs.firstOrNull { it.surahNumber == s }?.startPage ?: 1
                                navController.navigate("quran_reader/$s/$p")
                            } else {
                                navController.navigate(route)
                            }
                        },
                        onOpenSettings = { navController.navigate("settings") },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("settings") {
                    SettingsScreen(
                        language = language,
                        clock = clock,
                        cityName = schedule?.cityDisplayName ?: "",
                        isOnline = isOnline,
                        appSettings = appSettings,
                        prayerSettings = prayerSettings,
                        downloadsCount = downloads.count { it.status == "COMPLETED" },
                        verificationReport = viewModel.repository.verificationReport,
                        onToggleLanguage = { code -> viewModel.updateAppSettings { it.copy(languageCode = code) } },
                        onToggleNightReading = { nm -> viewModel.updateAppSettings { it.copy(nightReadingMode = nm) } },
                        onChangeFontSize = { sz -> viewModel.updateAppSettings { it.copy(quranFontSizeSp = sz) } },
                        onSelectBackdrop = { id -> viewModel.updateAppSettings { it.copy(backdropId = id) } },
                        onAdjustAdhanVolume = { vol -> viewModel.updateAppSettings { it.copy(adhanVolume = vol) } },
                        onAdjustQuranVolume = { vol ->
                            viewModel.audioController.setVolume(vol)
                            viewModel.updateAppSettings { it.copy(quranVolume = vol) }
                        },
                        onNavigate = { route -> navController.navigate(route) },
                        onExportBackup = { viewModel.exportBackup() },
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }

        // TCL Android TV Splash Screen with Yasser Al-Dosari Quranic Ayah Recitation
        AnimatedVisibility(
            visible = showSplash && activeAdhan == null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            NoorTvSplashOverlay(
                language = language,
                volume = appSettings?.quranVolume ?: 0.9f,
                onFinished = { showSplash = false }
            )
        }

        // Full-Screen Adhan Overlay
        val adhan = activeAdhan
        if (adhan != null) {
            AdhanFullScreenOverlay(
                language = language,
                prayerType = adhan.prayerType,
                digitalClock = clock.digitalClock,
                cityName = schedule?.cityDisplayName ?: "",
                onStopAdhan = { viewModel.stopActiveAdhan() }
            )
        }

        // Transient Confirmation Banner
        AnimatedVisibility(
            visible = statusMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp)
        ) {
            Surface(
                shape = TvSpacing.ButtonRadius,
                color = NoorColors.ActiveOliveFill,
                border = BorderStroke(1.dp, NoorColors.AntiqueGold)
            ) {
                Text(
                    text = statusMessage ?: "",
                    style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.Ivory),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }
        }
    }
}

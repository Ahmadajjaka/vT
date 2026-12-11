package com.noorwarahma.tv

import android.app.Application
import com.noorwarahma.tv.data.local.NoorDatabase
import com.noorwarahma.tv.data.local.UserPreferencesStore
import com.noorwarahma.tv.data.repository.NoorRepository
import com.noorwarahma.tv.media.QuranAudioController
import com.noorwarahma.tv.notifications.AdhanNotificationHelper
import com.noorwarahma.tv.notifications.AdhanScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NoorWaRahmaApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: NoorDatabase by lazy { NoorDatabase.getInstance(this) }
    val preferencesStore: UserPreferencesStore by lazy { UserPreferencesStore(this) }
    val repository: NoorRepository by lazy { NoorRepository(this, database, preferencesStore) }
    val audioController: QuranAudioController by lazy { QuranAudioController(this, repository) }

    override fun onCreate() {
        super.onCreate()
        AdhanNotificationHelper.ensureChannels(this)
        AdhanScheduler.scheduleDailyWorker(this)
        applicationScope.launch {
            repository.initializeOfflineDataIfNeeded()
            AdhanScheduler.rescheduleAll(this@NoorWaRahmaApplication)
        }
    }
}

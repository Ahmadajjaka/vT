package com.noorwarahma.tv

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.noorwarahma.tv.domain.model.PrayerType
import com.noorwarahma.tv.navigation.NoorTvAppRoot
import com.noorwarahma.tv.notifications.AdhanEventBus
import com.noorwarahma.tv.notifications.AdhanNotificationHelper
import com.noorwarahma.tv.presentation.NoorTvViewModel
import com.noorwarahma.tv.ui.theme.NoorWaRahmaTvTheme

class MainActivity : ComponentActivity() {
    private val viewModel: NoorTvViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingAdhanIntent(intent)

        setContent {
            val language by viewModel.language.collectAsState()
            NoorWaRahmaTvTheme(language = language) {
                NoorTvAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingAdhanIntent(intent)
    }

    private fun handleIncomingAdhanIntent(intent: Intent?) {
        val prayerKey = intent?.getStringExtra(AdhanNotificationHelper.EXTRA_PRAYER_KEY) ?: return
        val type = PrayerType.entries.firstOrNull { it.key == prayerKey } ?: return
        AdhanEventBus.trigger(type)
    }
}

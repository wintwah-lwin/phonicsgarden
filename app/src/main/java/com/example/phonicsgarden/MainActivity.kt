package com.example.phonicsgarden

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.phonicsgarden.data.repository.AppSettings
import com.example.phonicsgarden.data.repository.SettingsRepository
import com.example.phonicsgarden.ui.navigation.AppNavHost
import com.example.phonicsgarden.ui.theme.PhonicsGardenTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
            PhonicsGardenTheme(darkTheme = settings.darkModeEnabled) {
                AppNavHost()
            }
        }
    }
}

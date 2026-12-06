package com.salatic.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.salatic.app.ui.MainViewModel
import com.salatic.app.ui.home.HomeScreen
import com.salatic.app.ui.settings.CityPickerDialog
import com.salatic.app.ui.settings.SettingsScreen
import com.salatic.app.ui.theme.SalaticTheme

class MainActivity : AppCompatActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
            val isArabic = LocalConfiguration.current.locales[0].language == "ar"

            var showSettings by remember { mutableStateOf(false) }
            var showHomeCityPicker by remember { mutableStateOf(false) }

            val notificationPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { /* Permission handled */ }

            val coarseLocationLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) {
                // Even if denied, detectLocation falls back cleanly to IP geolocation
                viewModel.detectLocation(silent = false)
            }

            // Ask for POST_NOTIFICATIONS once on Android 13+
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            SalaticTheme(themeOption = state.preferences.theme) {
                if (showSettings) {
                    SettingsScreen(
                        prefs = state.preferences,
                        playbackState = playbackState,
                        onBack = { showSettings = false },
                        onDetectLocation = {
                            coarseLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        },
                        onSelectCity = viewModel::selectCity,
                        onSelectMethod = viewModel::setCalculationMethod,
                        onSelectMadhab = viewModel::setMadhab,
                        onSelectAdhanSound = viewModel::setAdhanSound,
                        onPreviewAdhan = viewModel::previewAdhan,
                        onPreviewIqama = viewModel::previewIqama,
                        onToggleIqama = viewModel::setIqamaEnabled,
                        onChangeIqamaMinutes = viewModel::setIqamaMinutes,
                        onChangeManualOffset = viewModel::setManualOffset,
                        onToggleFlip = viewModel::setFlipToSilence,
                        onToggleVibrate = viewModel::setVibrateOnFlip,
                        onStartFlipTest = viewModel::startFlipTest,
                        onStopAudio = viewModel::stopAudio,
                        onSelectTheme = viewModel::setTheme,
                        onSelectLanguage = viewModel::setLanguage,
                        onRequestNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    )
                } else {
                    HomeScreen(
                        state = state,
                        playbackState = playbackState,
                        onOpenSettings = { showSettings = true },
                        onOpenCityPicker = { showHomeCityPicker = true },
                        onDetectLocation = {
                            coarseLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        },
                        onCycleAlertMode = viewModel::cycleAlertMode,
                        onStopAudio = viewModel::stopAudio,
                        onClearFeedback = viewModel::clearLocationFeedback
                    )

                    if (showHomeCityPicker) {
                        CityPickerDialog(
                            isArabic = isArabic,
                            onDismiss = { showHomeCityPicker = false },
                            onSelectCity = {
                                viewModel.selectCity(it)
                                showHomeCityPicker = false
                            }
                        )
                    }
                }
            }
        }
    }
}

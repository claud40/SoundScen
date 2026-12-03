package com.soundscene.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.soundscene.app.domain.model.UserSettings
import com.soundscene.app.domain.repository.SettingsRepository
import com.soundscene.app.ui.components.LaunchGlassOverlay
import com.soundscene.app.ui.navigation.SoundSceneNavGraph
import com.soundscene.app.ui.theme.SoundSceneTheme
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface AppStartupState {
    data object Loading : AppStartupState
    data class Ready(val settings: UserSettings) : AppStartupState
}

@HiltViewModel
class MainViewModel @Inject constructor(
    settingsRepository: SettingsRepository
) : ViewModel() {
    val startupState: StateFlow<AppStartupState> = settingsRepository.settings
        .map { AppStartupState.Ready(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppStartupState.Loading
        )
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mainViewModel: MainViewModel = hiltViewModel()
            val startupState by mainViewModel.startupState.collectAsStateWithLifecycle()
            var showLaunchOverlay by rememberSaveable { mutableStateOf(true) }

            when (val state = startupState) {
                AppStartupState.Loading -> {
                    SoundSceneTheme {
                        // Brief dark theme surface while DataStore emits initial settings
                    }
                }
                is AppStartupState.Ready -> {
                    SoundSceneTheme(themeMode = state.settings.themeMode) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            SoundSceneNavGraph(
                                onboardingCompleted = state.settings.onboardingCompleted
                            )
                            if (showLaunchOverlay) {
                                LaunchGlassOverlay(
                                    onComplete = { showLaunchOverlay = false }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

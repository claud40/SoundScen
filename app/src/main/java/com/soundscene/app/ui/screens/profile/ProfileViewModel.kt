package com.soundscene.app.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soundscene.app.domain.model.UserProfile
import com.soundscene.app.domain.repository.AuthRepository
import com.soundscene.app.domain.repository.DiscoveryHistoryRepository
import com.soundscene.app.domain.repository.FavouritesRepository
import com.soundscene.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val user: UserProfile = UserProfile("guest", "Guest Explorer", null, false, true, false),
    val discoveriesCount: Int = 0,
    val favouritesCount: Int = 0,
    val isFirebaseConfigured: Boolean = false,
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val settingsRepository: SettingsRepository,
    discoveryHistoryRepository: DiscoveryHistoryRepository,
    favouritesRepository: FavouritesRepository
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ProfileUiState> = combine(
        authRepository.currentUser,
        discoveryHistoryRepository.observeAllDiscoveries(),
        favouritesRepository.observeAllFavourites(),
        _isBusy,
        _statusMessage,
        _errorMessage
    ) { values ->
        val user = values[0] as UserProfile
        val discoveries = values[1] as List<*>
        val favourites = values[2] as List<*>
        val busy = values[3] as Boolean
        val status = values[4] as String?
        val error = values[5] as String?
        ProfileUiState(
            user = user,
            discoveriesCount = discoveries.size,
            favouritesCount = favourites.size,
            isFirebaseConfigured = authRepository.isFirebaseConfigured,
            isBusy = busy,
            statusMessage = status,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState(isFirebaseConfigured = authRepository.isFirebaseConfigured)
    )

    fun signInWithEmail(email: String, password: String) {
        if (email.isBlank() || password.length < 6) {
            _errorMessage.value = "Enter a valid email and a password of at least 6 characters."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            _statusMessage.value = null
            authRepository.signInWithEmail(email, password)
                .onSuccess { _statusMessage.value = "Signed in as ${it.displayName}." }
                .onFailure { _errorMessage.value = it.message ?: "Sign-in failed." }
            _isBusy.value = false
        }
    }

    fun registerWithEmail(displayName: String, email: String, password: String) {
        if (displayName.isBlank() || email.isBlank() || password.length < 6) {
            _errorMessage.value = "Provide a name, valid email, and password (6+ characters)."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            _statusMessage.value = null
            authRepository.registerWithEmail(displayName, email, password)
                .onSuccess {
                    _statusMessage.value = "Account created! Please verify your email address to enable cloud sync."
                }
                .onFailure { _errorMessage.value = it.message ?: "Registration failed." }
            _isBusy.value = false
        }
    }

    fun signInWithGoogleIdToken(idToken: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            authRepository.signInWithGoogleIdToken(idToken)
                .onSuccess { _statusMessage.value = "Signed in with Google as ${it.displayName}." }
                .onFailure { _errorMessage.value = it.message ?: "Google Sign-In failed." }
            _isBusy.value = false
        }
    }

    fun resendVerificationEmail() {
        viewModelScope.launch {
            authRepository.sendEmailVerification()
                .onSuccess { _statusMessage.value = "Verification email sent." }
                .onFailure { _errorMessage.value = it.message ?: "Could not send verification email." }
        }
    }

    fun refreshVerificationStatus() {
        viewModelScope.launch {
            authRepository.reloadUser()
                .onSuccess {
                    _statusMessage.value = if (it.isEmailVerified) {
                        "Email verified! Cloud sync is ready."
                    } else {
                        "Email is still pending verification."
                    }
                }
                .onFailure { _errorMessage.value = it.message }
        }
    }

    fun setCloudSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setCloudSyncEnabled(enabled)
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _statusMessage.value = "Signed out. Continuing in Guest Mode."
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _statusMessage.value = null
    }
}

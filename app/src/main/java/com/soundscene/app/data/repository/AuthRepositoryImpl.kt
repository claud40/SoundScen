package com.soundscene.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.soundscene.app.data.local.UserPreferencesDataStore
import com.soundscene.app.domain.model.UserProfile
import com.soundscene.app.domain.repository.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth?,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val firestoreSyncService: FirestoreSyncService
) : AuthRepository {

    override val isFirebaseConfigured: Boolean
        get() = firebaseAuth != null

    private val authUserFlow: Flow<UserProfile?> = callbackFlow {
        val auth = firebaseAuth
        if (auth == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val listener = FirebaseAuth.AuthStateListener { state ->
            val user = state.currentUser
            trySend(
                user?.let {
                    UserProfile(
                        uid = it.uid,
                        displayName = it.displayName?.takeIf { n -> n.isNotBlank() }
                            ?: it.email?.substringBefore("@")
                            ?: "SoundScene Member",
                        email = it.email,
                        isEmailVerified = it.isEmailVerified,
                        isGuest = false,
                        cloudSyncEnabled = false
                    )
                }
            )
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override val currentUser: Flow<UserProfile> = combine(
        authUserFlow,
        preferencesDataStore.settingsFlow
    ) { profile, settings ->
        profile?.copy(cloudSyncEnabled = settings.cloudSyncEnabled)
            ?: UserProfile(
                uid = "guest",
                displayName = "Guest Explorer",
                email = null,
                isEmailVerified = false,
                isGuest = true,
                cloudSyncEnabled = false
            )
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<UserProfile> =
        withContext(Dispatchers.IO) {
            val auth = firebaseAuth
                ?: return@withContext Result.failure(
                    IllegalStateException("Firebase is not configured yet. Add google-services.json to enable sign-in, or continue as Guest.")
                )
            runCatching {
                val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
                val user = result.user ?: error("Sign-in succeeded without a user session.")
                val settings = preferencesDataStore.settingsFlow.first()
                if (user.isEmailVerified && settings.cloudSyncEnabled) {
                    firestoreSyncService.ensureUserProfile(settings.themeMode, true)
                }
                UserProfile(
                    uid = user.uid,
                    displayName = user.displayName ?: email.substringBefore("@"),
                    email = user.email,
                    isEmailVerified = user.isEmailVerified,
                    isGuest = false,
                    cloudSyncEnabled = settings.cloudSyncEnabled
                )
            }
        }

    override suspend fun registerWithEmail(
        displayName: String,
        email: String,
        password: String
    ): Result<UserProfile> = withContext(Dispatchers.IO) {
        val auth = firebaseAuth
            ?: return@withContext Result.failure(
                IllegalStateException("Firebase is not configured yet. Add google-services.json to enable registration, or continue as Guest.")
            )
        runCatching {
            val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val user = result.user ?: error("Registration failed.")
            user.updateProfile(
                UserProfileChangeRequest.Builder()
                    .setDisplayName(displayName.trim())
                    .build()
            ).await()
            runCatching { user.sendEmailVerification().await() }
            val settings = preferencesDataStore.settingsFlow.first()
            UserProfile(
                uid = user.uid,
                displayName = displayName.trim(),
                email = user.email,
                isEmailVerified = user.isEmailVerified,
                isGuest = false,
                cloudSyncEnabled = settings.cloudSyncEnabled
            )
        }
    }

    override suspend fun signInWithGoogleIdToken(idToken: String): Result<UserProfile> =
        withContext(Dispatchers.IO) {
            val auth = firebaseAuth
                ?: return@withContext Result.failure(
                    IllegalStateException("Firebase is not configured yet. Add google-services.json to enable Google Sign-In.")
                )
            runCatching {
                val credential = GoogleAuthProvider.getCredential(idToken, null)
                val result = auth.signInWithCredential(credential).await()
                val user = result.user ?: error("Google sign-in failed.")
                preferencesDataStore.setCloudSyncEnabled(true)
                val settings = preferencesDataStore.settingsFlow.first()
                firestoreSyncService.ensureUserProfile(settings.themeMode, true)
                UserProfile(
                    uid = user.uid,
                    displayName = user.displayName ?: "Google User",
                    email = user.email,
                    isEmailVerified = user.isEmailVerified,
                    isGuest = false,
                    cloudSyncEnabled = true
                )
            }
        }

    override suspend fun sendEmailVerification(): Result<Unit> = withContext(Dispatchers.IO) {
        val user = firebaseAuth?.currentUser
            ?: return@withContext Result.failure(IllegalStateException("No active signed-in user."))
        runCatching {
            user.sendEmailVerification().await()
            Unit
        }
    }

    override suspend fun reloadUser(): Result<UserProfile> = withContext(Dispatchers.IO) {
        val user = firebaseAuth?.currentUser
            ?: return@withContext Result.failure(IllegalStateException("No active signed-in user."))
        runCatching {
            user.reload().await()
            val settings = preferencesDataStore.settingsFlow.first()
            if (user.isEmailVerified && settings.cloudSyncEnabled) {
                firestoreSyncService.ensureUserProfile(settings.themeMode, true)
            }
            UserProfile(
                uid = user.uid,
                displayName = user.displayName ?: user.email?.substringBefore("@") ?: "SoundScene Member",
                email = user.email,
                isEmailVerified = user.isEmailVerified,
                isGuest = false,
                cloudSyncEnabled = settings.cloudSyncEnabled
            )
        }
    }

    override suspend fun signOut() {
        withContext(Dispatchers.IO) {
            firebaseAuth?.signOut()
            preferencesDataStore.setCloudSyncEnabled(false)
        }
    }
}

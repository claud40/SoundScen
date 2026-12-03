package com.soundscene.app.data.remote.interceptor

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Attaches the user's Firebase ID token as a Bearer header when signed in.
 * Guest users continue without an Authorization header.
 */
@Singleton
class FirebaseAuthInterceptor @Inject constructor(
    private val firebaseAuth: FirebaseAuth?
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val user = firebaseAuth?.currentUser
        if (user == null) {
            return chain.proceed(original)
        }

        val token = runCatching {
            runBlocking { user.getIdToken(false).await()?.token }
        }.getOrNull()

        val request = if (!token.isNullOrBlank()) {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            original
        }
        return chain.proceed(request)
    }
}

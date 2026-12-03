package com.soundscene.app.di

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.soundscene.app.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {

    @Provides
    @Singleton
    fun provideFirebaseApp(@ApplicationContext context: Context): FirebaseApp? {
        return runCatching {
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseApp.getInstance()
            } else {
                FirebaseApp.initializeApp(context)
            }
        }.getOrNull()
    }

    @Provides
    @Singleton
    fun provideFirebaseAuth(firebaseApp: FirebaseApp?): FirebaseAuth? {
        if (firebaseApp == null) return null
        return runCatching { FirebaseAuth.getInstance(firebaseApp) }.getOrNull()
    }

    @Provides
    @Singleton
    fun provideFirebaseFirestore(firebaseApp: FirebaseApp?): FirebaseFirestore? {
        if (firebaseApp == null) return null
        return runCatching {
            val dbId = BuildConfig.FIRESTORE_DATABASE_ID
            if (dbId.isNotBlank()) {
                FirebaseFirestore.getInstance(firebaseApp, dbId)
            } else {
                FirebaseFirestore.getInstance(firebaseApp)
            }
        }.getOrNull()
    }
}

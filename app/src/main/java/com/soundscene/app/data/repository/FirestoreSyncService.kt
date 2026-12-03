package com.soundscene.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.soundscene.app.domain.model.DiscoveryRecord
import com.soundscene.app.domain.model.FavouriteItem
import com.soundscene.app.domain.model.ThemeMode
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Synchronises local Room discoveries and favourites to Firestore
 * strictly for signed-in, email-verified users with Cloud Sync enabled.
 * Guest data remains local in Room.
 */
@Singleton
class FirestoreSyncService @Inject constructor(
    private val firebaseAuth: FirebaseAuth?,
    private val firestore: FirebaseFirestore?
) {
    private val safeIdRegex = Regex("^[a-zA-Z0-9_\\-]+$")

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return if (cleaned.isNotBlank() && safeIdRegex.matches(cleaned)) cleaned else "item_${raw.hashCode().toUInt()}"
    }

    suspend fun ensureUserProfile(themeMode: ThemeMode, cloudSyncEnabled: Boolean) {
        val user = firebaseAuth?.currentUser ?: return
        val db = firestore ?: return
        if (!user.isEmailVerified) return

        val docRef = db.collection("users").document(user.uid)
        val snapshot = runCatching { docRef.get().await() }.getOrNull()
        val displayName = (user.displayName?.takeIf { it.isNotBlank() } ?: user.email?.substringBefore("@") ?: "SoundScene User").take(100)

        if (snapshot == null || !snapshot.exists()) {
            val payload = buildMap<String, Any> {
                put("uid", user.uid)
                put("displayName", displayName)
                user.email?.takeIf { it.isNotBlank() }?.let { put("email", it.take(254)) }
                put("cloudSyncEnabled", cloudSyncEnabled)
                put("preferredTheme", themeMode.name)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            runCatching { docRef.set(payload).await() }
        } else {
            val updates = mapOf(
                "displayName" to displayName,
                "cloudSyncEnabled" to cloudSyncEnabled,
                "preferredTheme" to themeMode.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            runCatching { docRef.set(updates, SetOptions.merge()).await() }
        }
    }

    suspend fun uploadDiscovery(record: DiscoveryRecord) {
        val user = firebaseAuth?.currentUser ?: return
        val db = firestore ?: return
        if (!user.isEmailVerified) return

        val docId = sanitizeDocId(record.id)
        val categoryValue = when (record.mediaCategory.name) {
            "MUSIC", "MOVIE", "TV" -> record.mediaCategory.name
            else -> "MOVIE"
        }
        val payload = buildMap<String, Any> {
            put("id", docId)
            put("ownerUid", user.uid)
            put("mediaCategory", categoryValue)
            put("recognitionMethod", record.recognitionMethod.name)
            put("confidence", record.confidence.name)
            put("title", record.title.take(240).ifBlank { "Untitled" })
            put("subtitle", record.subtitle.take(240))
            record.artworkUrl?.takeIf { it.isNotBlank() }?.let { put("artworkUrl", it.take(1000)) }
            put("externalId", record.externalId.take(128))
            record.releaseYear?.takeIf { it.isNotBlank() }?.let { put("releaseYear", it.take(16)) }
            record.genre?.takeIf { it.isNotBlank() }?.let { put("genre", it.take(120)) }
            put("createdAt", FieldValue.serverTimestamp())
        }
        runCatching {
            db.collection("users")
                .document(user.uid)
                .collection("discoveries")
                .document(docId)
                .set(payload)
                .await()
        }
    }

    suspend fun deleteDiscovery(id: String) {
        val user = firebaseAuth?.currentUser ?: return
        val db = firestore ?: return
        if (!user.isEmailVerified) return
        val docId = sanitizeDocId(id)
        runCatching {
            db.collection("users")
                .document(user.uid)
                .collection("discoveries")
                .document(docId)
                .delete()
                .await()
        }
    }

    suspend fun uploadFavourite(item: FavouriteItem) {
        val user = firebaseAuth?.currentUser ?: return
        val db = firestore ?: return
        if (!user.isEmailVerified) return

        val docId = sanitizeDocId(item.id)
        val payload = buildMap<String, Any> {
            put("id", docId)
            put("ownerUid", user.uid)
            put("mediaCategory", item.mediaCategory.name)
            put("title", item.title.take(240).ifBlank { "Untitled" })
            put("subtitle", item.subtitle.take(240))
            item.artworkUrl?.takeIf { it.isNotBlank() }?.let { put("artworkUrl", it.take(1000)) }
            put("externalId", item.externalId.take(128))
            item.releaseYear?.takeIf { it.isNotBlank() }?.let { put("releaseYear", it.take(16)) }
            put("createdAt", FieldValue.serverTimestamp())
        }
        runCatching {
            db.collection("users")
                .document(user.uid)
                .collection("favourites")
                .document(docId)
                .set(payload)
                .await()
        }
    }

    suspend fun deleteFavourite(id: String) {
        val user = firebaseAuth?.currentUser ?: return
        val db = firestore ?: return
        if (!user.isEmailVerified) return
        val docId = sanitizeDocId(id)
        runCatching {
            db.collection("users")
                .document(user.uid)
                .collection("favourites")
                .document(docId)
                .delete()
                .await()
        }
    }
}

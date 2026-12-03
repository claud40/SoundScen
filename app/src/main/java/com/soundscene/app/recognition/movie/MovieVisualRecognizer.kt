package com.soundscene.app.recognition.movie

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.soundscene.app.data.remote.api.SoundSceneBackendApi
import com.soundscene.app.data.remote.dto.MovieVisualRecognitionRequestDto
import com.soundscene.app.data.remote.dto.VisualFramePayloadDto
import com.soundscene.app.data.repository.toDomain
import com.soundscene.app.data.repository.toReadableNetworkError
import com.soundscene.app.domain.model.MovieRecognitionResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MovieVisualRecognizer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val backendApi: SoundSceneBackendApi
) {
    suspend fun recognizeFromImages(imageUris: List<Uri>): Result<MovieRecognitionResult> =
        withContext(Dispatchers.IO) {
            if (imageUris.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Select or capture at least one scene frame."))
            }

            runCatching {
                val frames = imageUris.take(4).mapNotNull { uri ->
                    encodeUriToCompressedJpeg(uri)?.let { base64 ->
                        VisualFramePayloadDto(imageBase64 = base64, mimeType = "image/jpeg")
                    }
                }
                if (frames.isEmpty()) {
                    throw IllegalStateException("Could not read the captured image files.")
                }
                backendApi.recognizeMovieFromVisual(
                    MovieVisualRecognitionRequestDto(frames = frames)
                ).toDomain()
            }.recoverCatching { err ->
                throw IllegalStateException(err.toReadableNetworkError(), err)
            }
        }

    private fun encodeUriToCompressedJpeg(uri: Uri): String? {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }
        val maxDim = maxOf(boundsOptions.outWidth, boundsOptions.outHeight)
        var inSampleSize = 1
        while (maxDim / inSampleSize > 1024) {
            inSampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return null

        return try {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        } finally {
            bitmap.recycle()
        }
    }
}

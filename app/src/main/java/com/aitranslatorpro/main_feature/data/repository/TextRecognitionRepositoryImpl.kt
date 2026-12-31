package com.aitranslatorpro.main_feature.data.repository

import android.graphics.Bitmap
import com.aitranslatorpro.main_feature.domain.repository.TextRecognitionRepository
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/** On-device OCR with ML Kit (Latin scripts). */
class TextRecognitionRepositoryImpl : TextRecognitionRepository {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    override suspend fun recognize(bitmap: Bitmap, rotationDegrees: Int): String =
        suspendCancellableCoroutine { continuation ->
            recognizer.process(InputImage.fromBitmap(bitmap, rotationDegrees))
                .addOnSuccessListener { continuation.resume(it.text.trim()) }
                .addOnFailureListener { continuation.resumeWithException(it) }
        }
}

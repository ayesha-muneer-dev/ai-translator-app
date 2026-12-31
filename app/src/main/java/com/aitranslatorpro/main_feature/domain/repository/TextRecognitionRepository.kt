package com.aitranslatorpro.main_feature.domain.repository

import android.graphics.Bitmap

interface TextRecognitionRepository {
    /** Reads the text in [bitmap] (rotated by [rotationDegrees]); empty when there is none. */
    suspend fun recognize(bitmap: Bitmap, rotationDegrees: Int): String
}

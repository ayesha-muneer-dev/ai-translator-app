package com.aitranslatorpro.utilis

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.widget.ImageView
import com.aitranslatorpro.main_feature.domain.entity.TranslationLanguage

private val emojiFlags = HashMap<String, Bitmap>()

/** Shows the flag of [language]: its drawable, or the emoji flag of its country. */
fun ImageView.setFlag(language: TranslationLanguage) {
    if (language.flagRes != 0) {
        setImageResource(language.flagRes)
        return
    }
    val country = language.country
    val emoji = if (country == null) "\uD83C\uDF10" else country.uppercase()
        .map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
    val bitmap = emojiFlags.getOrPut(emoji) {
        val size = 96
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size * 0.8f
            textAlign = Paint.Align.CENTER
        }
        val y = size / 2f - (paint.descent() + paint.ascent()) / 2
        Canvas(bmp).drawText(emoji, size / 2f, y, paint)
        bmp
    }
    setImageDrawable(BitmapDrawable(resources, bitmap))
}

package com.grama.waste.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import kotlin.math.min

object ImageTools {
    fun bitmapFromUri(context: Context, uri: Uri): Bitmap? {
        return context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input)
        }
    }

    fun bitmapToBase64(bitmap: Bitmap, maxEdge: Int = 720, quality: Int = 72): String {
        val scaled = scaleBitmap(bitmap, maxEdge)
        val output = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, output)
        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    }

    fun base64ToBitmap(encoded: String): Bitmap? {
        if (encoded.isBlank()) return null
        return runCatching {
            val bytes = Base64.decode(encoded, Base64.NO_WRAP)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private fun scaleBitmap(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val largest = maxOf(width, height)
        if (largest <= maxEdge) return bitmap

        val scale = maxEdge.toFloat() / largest.toFloat()
        val targetWidth = min(maxEdge, (width * scale).toInt().coerceAtLeast(1))
        val targetHeight = min(maxEdge, (height * scale).toInt().coerceAtLeast(1))
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }
}

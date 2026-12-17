package com.mywidgets.app.presentation.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Memory-cached, strictly off-main-thread thumbnail loader for custom preset background photos.
 * Composition only performs an O(1) LruCache lookup; all disk I/O & bitmap decoding run on Dispatchers.IO.
 */
object PresetImageCache {

    private const val DEFAULT_MAX_DIM = 384

    private val cache = object : LruCache<String, ImageBitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            (value.width * value.height * 4).coerceAtLeast(1)
    }

    fun getCached(path: String?, maxDim: Int = DEFAULT_MAX_DIM): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        return cache.get(cacheKey(path, maxDim))
    }

    suspend fun load(path: String?, maxDim: Int = DEFAULT_MAX_DIM): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        val key = cacheKey(path, maxDim)
        cache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            cache.get(key)?.let { return@withContext it }
            val decoded = decodeDownsampled(path, maxDim) ?: return@withContext null
            val imageBitmap = decoded.asImageBitmap()
            cache.put(key, imageBitmap)
            imageBitmap
        }
    }

    private fun cacheKey(path: String, maxDim: Int): String = "$path#$maxDim"

    private fun decodeDownsampled(path: String, maxDim: Int): Bitmap? = runCatching {
        val file = File(path)
        if (!file.exists() || !file.isFile) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxDim && bounds.outHeight / (sample * 2) >= maxDim) {
            sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = BitmapFactory.decodeFile(path, decodeOpts) ?: return null

        val rotationDegrees = readExifRotation(path)
        val oriented = if (rotationDegrees != 0f) {
            val matrix = Matrix().apply { postRotate(rotationDegrees) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                if (it !== raw) raw.recycle()
            }
        } else {
            raw
        }

        val scale = minOf(
            maxDim.toFloat() / oriented.width.coerceAtLeast(1),
            maxDim.toFloat() / oriented.height.coerceAtLeast(1),
            1f
        )
        if (scale < 1f) {
            val targetW = (oriented.width * scale).toInt().coerceAtLeast(1)
            val targetH = (oriented.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(oriented, targetW, targetH, true).also {
                if (it !== oriented) oriented.recycle()
            }
        } else {
            oriented
        }
    }.getOrNull()

    private fun readExifRotation(path: String): Float = runCatching {
        when (ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    }.getOrDefault(0f)
}

@Composable
fun rememberPresetImageBitmap(path: String?): ImageBitmap? {
    val cached = PresetImageCache.getCached(path)
    val state by produceState<ImageBitmap?>(initialValue = cached, key1 = path) {
        value = if (path.isNullOrBlank()) {
            null
        } else {
            PresetImageCache.getCached(path) ?: PresetImageCache.load(path)
        }
    }
    return state
}

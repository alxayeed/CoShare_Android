package com.raindropstudio.coshare.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.graphics.scale
import androidx.exifinterface.media.ExifInterface
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class ImageCompressor @Inject constructor(
  @param:ApplicationContext private val context: Context,
) {
  suspend fun compressUri(
    uri: Uri,
    maxDimensionPx: Int = 1440,
    targetMaxBytes: Int = 240_000,
  ): ByteArray? = withContext(Dispatchers.IO) {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    // A bounds-only decode always returns a null bitmap and only fills outWidth/outHeight, so the
    // result of decodeStream must not be used to decide whether the image could be read.
    val opened = context.contentResolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, bounds)
      true
    } ?: return@withContext null
    if (!opened || bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

    var sampleSize = 1
    while (bounds.outWidth / sampleSize > maxDimensionPx * 2 ||
      bounds.outHeight / sampleSize > maxDimensionPx * 2
    ) {
      sampleSize *= 2
    }

    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, decodeOpts)
    } ?: return@withContext null

    val rotated = applyExifOrientation(uri, rawBitmap)
    val scaled = scaleDown(rotated, maxDimensionPx)
    if (scaled !== rotated) rotated.recycle()
    if (rotated !== rawBitmap) rawBitmap.recycle()

    val output = ByteArrayOutputStream()
    var quality = 86
    do {
      output.reset()
      scaled.compress(Bitmap.CompressFormat.JPEG, quality, output)
      quality -= 10
    } while (output.size() > targetMaxBytes && quality >= 40)

    scaled.recycle()
    output.toByteArray()
  }

  private fun applyExifOrientation(uri: Uri, bitmap: Bitmap): Bitmap {
    val orientation = runCatching {
      context.contentResolver.openInputStream(uri)?.use { input ->
        ExifInterface(input).getAttributeInt(
          ExifInterface.TAG_ORIENTATION,
          ExifInterface.ORIENTATION_NORMAL,
        )
      }
    }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
      ExifInterface.ORIENTATION_TRANSPOSE -> {
        matrix.postRotate(90f)
        matrix.postScale(-1f, 1f)
      }
      ExifInterface.ORIENTATION_TRANSVERSE -> {
        matrix.postRotate(270f)
        matrix.postScale(-1f, 1f)
      }
      else -> return bitmap
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
  }

  private fun scaleDown(bitmap: Bitmap, maxDimensionPx: Int): Bitmap {
    val maxSide = maxOf(bitmap.width, bitmap.height)
    if (maxSide <= maxDimensionPx) return bitmap
    val ratio = maxDimensionPx.toFloat() / maxSide.toFloat()
    val targetWidth = (bitmap.width * ratio).toInt().coerceAtLeast(1)
    val targetHeight = (bitmap.height * ratio).toInt().coerceAtLeast(1)
    return bitmap.scale(targetWidth, targetHeight)
  }
}

package com.raindropstudio.coshare.core.media

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface ReceiptFileStorage {
  fun createCameraCaptureFile(): File

  suspend fun persistCompressedFromUri(uri: Uri): StoredReceiptPhoto?

  suspend fun readPhotoBytes(filePath: String): ByteArray?

  suspend fun deleteIfExists(filePath: String?)
}

@Singleton
class ReceiptPhotoStorage @Inject constructor(
  @param:ApplicationContext private val context: Context,
  private val imageCompressor: ImageCompressor,
) : ReceiptFileStorage {
  private fun receiptsDir(): File = File(context.filesDir, "pending_receipts").apply { mkdirs() }

  private fun cameraCaptureDir(): File = File(context.cacheDir, "camera_captures").apply { mkdirs() }

  override fun createCameraCaptureFile(): File =
    File(cameraCaptureDir(), "capture_${UUID.randomUUID()}.jpg")

  override suspend fun persistCompressedFromUri(uri: Uri): StoredReceiptPhoto? =
    withContext(Dispatchers.IO) {
      val bytes = imageCompressor.compressUri(uri) ?: return@withContext null
      val target = File(receiptsDir(), "receipt_${UUID.randomUUID()}.jpg")
      target.writeBytes(bytes)
      StoredReceiptPhoto(
        filePath = target.absolutePath,
        fileName = target.name,
        byteCount = bytes.size,
      )
    }

  override suspend fun readPhotoBytes(filePath: String): ByteArray? =
    withContext(Dispatchers.IO) {
      val file = File(filePath)
      if (!file.exists()) null else file.readBytes()
    }

  override suspend fun deleteIfExists(filePath: String?) {
    if (filePath.isNullOrBlank()) return
    withContext(Dispatchers.IO) {
      runCatching { File(filePath).takeIf { it.exists() }?.delete() }
    }
  }
}

data class StoredReceiptPhoto(
  val filePath: String,
  val fileName: String,
  val byteCount: Int,
)

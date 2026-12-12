package com.raindropstudio.coshare.data.remote.source

import com.raindropstudio.coshare.data.remote.CoShareApiClient
import com.raindropstudio.coshare.data.remote.dto.ChatInboxItemDto
import com.raindropstudio.coshare.data.remote.dto.ChatMessageDto
import com.raindropstudio.coshare.data.remote.dto.MarkMessagesDeliveredRequest
import com.raindropstudio.coshare.data.remote.dto.MarkMessagesReadRequest
import com.raindropstudio.coshare.data.remote.dto.SendChatMessageRequest
import com.raindropstudio.coshare.data.remote.dto.PresignUploadRequest
import com.raindropstudio.coshare.data.remote.dto.PresignUploadResponseDto
import io.ktor.client.request.parameter
import io.ktor.http.ContentType
import javax.inject.Inject
import javax.inject.Singleton

interface ChatRemoteDataSource {
  suspend fun getChatInbox(): List<ChatInboxItemDto>

  suspend fun getMessages(
    projectId: String,
    afterMessageId: String? = null,
    limit: Int = 50,
  ): List<ChatMessageDto>

  suspend fun sendMessage(
    projectId: String,
    request: SendChatMessageRequest,
  ): ChatMessageDto

  suspend fun markMessagesRead(
    projectId: String,
    request: MarkMessagesReadRequest,
  )

  suspend fun markMessagesDelivered(
    projectId: String,
    request: MarkMessagesDeliveredRequest,
  )

  /** Uploads a compressed chat photo and returns its storage key. */
  suspend fun uploadPhoto(projectId: String, objectKey: String, bytes: ByteArray): String
}

@Singleton
class CoShareChatRemoteDataSource @Inject constructor(
  private val apiClient: CoShareApiClient,
) : ChatRemoteDataSource {

  override suspend fun getChatInbox(): List<ChatInboxItemDto> =
    apiClient.get("/v1/chat/inbox")

  override suspend fun getMessages(
    projectId: String,
    afterMessageId: String?,
    limit: Int,
  ): List<ChatMessageDto> = apiClient.get("/v1/projects/$projectId/messages") {
    parameter("limit", limit)
    if (!afterMessageId.isNullOrBlank()) {
      parameter("after", afterMessageId)
    }
  }

  override suspend fun sendMessage(
    projectId: String,
    request: SendChatMessageRequest,
  ): ChatMessageDto = apiClient.post(
    path = "/v1/projects/$projectId/messages",
    body = request,
  )

  override suspend fun markMessagesRead(
    projectId: String,
    request: MarkMessagesReadRequest,
  ) {
    apiClient.postUnit(
      path = "/v1/projects/$projectId/messages/read",
      body = request,
    )
  }

  override suspend fun uploadPhoto(projectId: String, objectKey: String, bytes: ByteArray): String {
    val presign: PresignUploadResponseDto = apiClient.post(
      "/v1/uploads/presign",
      PresignUploadRequest(projectId = projectId, objectKey = objectKey),
    )
    apiClient.putBinary(signedUrl = presign.uploadUrl, bytes = bytes, contentType = ContentType.Image.JPEG)
    return presign.objectKey
  }

  override suspend fun markMessagesDelivered(
    projectId: String,
    request: MarkMessagesDeliveredRequest,
  ) {
    apiClient.postUnit(
      path = "/v1/projects/$projectId/messages/delivered",
      body = request,
    )
  }
}

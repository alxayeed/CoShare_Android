package com.raindropstudio.coshare.data.remote.source

import com.raindropstudio.coshare.data.remote.CoShareApiClient
import com.raindropstudio.coshare.data.remote.dto.ChatMessageDto
import com.raindropstudio.coshare.data.remote.dto.MarkMessagesDeliveredRequest
import com.raindropstudio.coshare.data.remote.dto.MarkMessagesReadRequest
import com.raindropstudio.coshare.data.remote.dto.SendChatMessageRequest
import io.ktor.client.request.parameter
import javax.inject.Inject
import javax.inject.Singleton

interface ChatRemoteDataSource {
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
}

@Singleton
class CoShareChatRemoteDataSource @Inject constructor(
  private val apiClient: CoShareApiClient,
) : ChatRemoteDataSource {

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

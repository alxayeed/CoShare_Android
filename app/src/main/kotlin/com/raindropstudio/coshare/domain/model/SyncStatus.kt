package com.raindropstudio.coshare.domain.model

enum class SyncStatus {
  SYNCED,
  QUEUED,
  UPLOADING_PHOTO,
  SYNCING,
  HELD_FOR_APPROVAL,
  FAILED,
}

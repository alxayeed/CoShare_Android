package com.raindropstudio.coshare.domain.repository

interface LocalCacheCleaner {
  suspend fun clearAll()
}

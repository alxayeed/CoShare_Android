package com.raindropstudio.coshare.core.media

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface MediaEntryPoint {
  fun receiptFileStorage(): ReceiptFileStorage
}

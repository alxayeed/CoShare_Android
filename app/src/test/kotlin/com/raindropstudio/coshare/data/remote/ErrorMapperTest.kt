package com.raindropstudio.coshare.data.remote

import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ErrorMapperTest {

  private val json = Json { ignoreUnknownKeys = true }

  @Test
  fun mapStatusCode_mapsAllHttpStatusesAccurately() {
    assertEquals(AppError.Unauthorized, ErrorMapper.mapStatusCode(401, null, null))
    assertEquals(AppError.Forbidden("Denied"), ErrorMapper.mapStatusCode(403, null, "Denied"))
    assertEquals(AppError.NotFound("Missing"), ErrorMapper.mapStatusCode(404, null, "Missing"))
    assertEquals(AppError.Conflict("Dup"), ErrorMapper.mapStatusCode(409, null, "Dup"))
    assertEquals(AppError.Validation("Bad amount"), ErrorMapper.mapStatusCode(400, null, "Bad amount"))
    assertEquals(AppError.Server(503, "Down"), ErrorMapper.mapStatusCode(503, null, "Down"))
  }

  @Test
  fun safeCall_mapsNetworkErrorAndRethrowsCancellation() = runTest {
    val networkRes = safeCall<String>(json) { throw IOException("offline") }
    assertTrue((networkRes is AppResult.Error) && (networkRes.error == AppError.NetworkUnavailable))

    var rethrown = false
    try {
      safeCall<String>(json) { throw CancellationException("cancelled") }
    } catch (_: CancellationException) {
      rethrown = true
    }
    assertTrue(rethrown)
  }
}

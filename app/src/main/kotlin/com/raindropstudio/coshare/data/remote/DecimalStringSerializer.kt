package com.raindropstudio.coshare.data.remote

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

object DecimalStringSerializer : KSerializer<String> {
  override val descriptor: SerialDescriptor =
    PrimitiveSerialDescriptor("DecimalString", PrimitiveKind.STRING)

  override fun serialize(encoder: Encoder, value: String) {
    encoder.encodeString(value)
  }

  override fun deserialize(decoder: Decoder): String {
    val jsonDecoder = decoder as? JsonDecoder
      ?: return decoder.decodeString()
    val element = jsonDecoder.decodeJsonElement()
    if (element is JsonNull) return "0"
    val primitive = element as? JsonPrimitive
      ?: error("Expected numeric or string primitive for decimal field, got $element")
    return primitive.content
  }
}

object NullableDecimalStringSerializer : KSerializer<String?> {
  override val descriptor: SerialDescriptor =
    PrimitiveSerialDescriptor("NullableDecimalString", PrimitiveKind.STRING)

  @OptIn(ExperimentalSerializationApi::class)
  override fun serialize(encoder: Encoder, value: String?) {
    if (value == null) {
      encoder.encodeNull()
    } else {
      encoder.encodeString(value)
    }
  }

  override fun deserialize(decoder: Decoder): String? {
    val jsonDecoder = decoder as? JsonDecoder
      ?: return decoder.decodeString()
    val element = jsonDecoder.decodeJsonElement()
    if (element is JsonNull) return null
    val primitive = element as? JsonPrimitive
      ?: error("Expected numeric or string primitive for nullable decimal field, got $element")
    return primitive.content.takeIf { it.isNotBlank() }
  }
}

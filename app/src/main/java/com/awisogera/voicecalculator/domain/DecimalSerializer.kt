package com.awasigogera.voicecalculator.domain

import java.math.BigDecimal
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.*
import kotlinx.serialization.encoding.*

object DecimalSerializer : KSerializer<BigDecimal> {
    override val descriptor = PrimitiveSerialDescriptor("Decimal", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: BigDecimal) = encoder.encodeString(value.toPlainString())
    override fun deserialize(decoder: Decoder): BigDecimal {
        val text = decoder.decodeString()
        require(text.length <= 64 && text.matches(Regex("[0-9]+(?:\\.[0-9]+)?")))
        return text.toBigDecimal()
    }
}

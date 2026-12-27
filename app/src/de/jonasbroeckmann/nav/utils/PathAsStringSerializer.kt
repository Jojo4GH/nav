package de.jonasbroeckmann.nav.utils

import kotlinx.io.files.Path
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

object PathAsStringSerializer : KSerializer<Path> {
    override val descriptor get() = PrimitiveSerialDescriptor(PathAsStringSerializer::class.qualifiedName!!, STRING)

    override fun serialize(encoder: Encoder, value: Path) = encoder.encodeString(value.toString())

    override fun deserialize(decoder: Decoder) = Path(decoder.decodeString())
}

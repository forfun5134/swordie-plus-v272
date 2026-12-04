package net.swordie.ms.world.field

import net.swordie.ms.connection.Encodable
import net.swordie.ms.connection.OutPacket

/** A spine animation change on a map's tagged back or object layer (Map.wz backTags / tags). */
class SpineEffect private constructor(
    private val tag: String,
    private val type: Type,
    private val alpha: Int,
    private val durationMs: Int,
) : Encodable {

    enum class Type(private val value: Int) {
        Alpha(1);

        fun getVal(): Int = value
    }

    /** Back and Object are the spine layers; Tag is a tagged map object, TagState the field's state of a tag. */
    enum class Layer {
        Back, Object, Tag, TagState, Fade
    }

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeString(tag)
        outPacket.encodeInt(type.getVal())
        outPacket.encodeInt(alpha)
        outPacket.encodeInt(durationMs)
    }

    companion object {
        /** Fades the tagged spine to the alpha (0 hidden, 255 shown) over the duration. */
        @JvmStatic
        fun alpha(tag: String, alpha: Int, durationMs: Int): SpineEffect =
            SpineEffect(tag, Type.Alpha, alpha, durationMs)
    }
}

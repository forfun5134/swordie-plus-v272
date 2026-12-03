package net.swordie.ms.client.character.hexa

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.constants.HexaConstants

/**
 * HEXA_SKILL_ERDA_CONVERSION: int type, int (meaning not mapped), then the list of items Sol Erda converts to, or the
 * result of a conversion.
 */
class HexaErdaConversion private constructor(private val type: Type) {

    enum class Type(private val v: Int) {
        List(0),
        Convert(1),
        ;

        fun getVal(): Int = v

        companion object {
            /** @return the type with this number, or null */
            @JvmStatic
            fun getByVal(`val`: Int): Type? = entries.firstOrNull { it.getVal() == `val` }
        }
    }

    private var solErda: Int = 0
    private var itemId: Int = 0
    private var quantity: Int = 0

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(type.getVal())
        outPacket.encodeInt(0) // meaning not mapped
        when (type) {
            Type.List -> {
                outPacket.encodeInt(LIST_UNKNOWN)
                outPacket.encodeInt(HexaConstants.ERDA_CONVERSIONS.size)
                for (conversion in HexaConstants.ERDA_CONVERSIONS) {
                    outPacket.encodeInt(LIST_UNKNOWN)
                    outPacket.encodeInt(conversion[0])
                    outPacket.encodeInt(conversion[1])
                }
            }

            Type.Convert -> {
                outPacket.encodeShort(solErda)
                outPacket.encodeInt(itemId)
                outPacket.encodeInt(quantity)
            }
        }
    }

    companion object {
        /** The list's int before its entries and each entry's first int (meaning not mapped). */
        private const val LIST_UNKNOWN = 1

        /** The items Sol Erda converts to ([HexaConstants.ERDA_CONVERSIONS]). */
        @JvmStatic
        fun list(): HexaErdaConversion = HexaErdaConversion(Type.List)

        /** This much Sol Erda became quantity of the item. */
        @JvmStatic
        fun converted(solErda: Int, itemId: Int, quantity: Int): HexaErdaConversion =
            HexaErdaConversion(Type.Convert).apply {
                this.solErda = solErda
                this.itemId = itemId
                this.quantity = quantity
            }
    }
}

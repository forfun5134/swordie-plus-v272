package net.swordie.ms.connection.packet.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

object BossFieldSetInfoPacket {

    enum class FieldSetEventType(private val v: Int) {
        End(3),
        FieldEffect(4),
        UiVisible(12),
        TimerTick(25),
        ;

        fun getVal(): Int = v
    }

    private const val PATTERN_CATEGORY = 1069
    private const val PATH_TYPE = 2
    private const val Z_TYPE = 11
    private const val Z = 999
    private val END_VALUES: IntArray = intArrayOf(0, 1, 6)

    // always the same on GMS 272 for type 0 and 4 effects
    private const val EFFECT_LONG: Long = 0x14BCE8L
    private const val EFFECT_TAIL = 4
    private const val EFFECT_272_INTS = 5

    @JvmStatic
    private fun of(type: FieldSetEventType): OutPacket {
        val outPacket = OutPacket(OutHeader.FIELD_SET_EVENT)
        outPacket.encodeInt(type.getVal())
        return outPacket
    }

    /** As GMS sends it at a later phase's start and when a player's Adversarial Will reaches 0 (not decoded). */
    @JvmStatic
    fun end(): OutPacket {
        val outPacket = of(FieldSetEventType.End)
        outPacket.encodeByte(false)
        outPacket.encodeInt(END_VALUES.size)
        for (value in END_VALUES) {
            outPacket.encodeInt(value)
        }
        outPacket.encodeByte(false)
        return outPacket
    }

    /** Shows or hides a field-set UI (Kai's fever count: 1895, shown for each Time Distortion as on GMS). */
    @JvmStatic
    fun uiVisible(uiType: Int, visible: Boolean): OutPacket {
        val outPacket = of(FieldSetEventType.UiVisible)
        outPacket.encodeInt(uiType)
        outPacket.encodeByte(visible)
        return outPacket
    }

    /** A named field-set timer tick ("weather" about every 1.08 s in First Adversary). */
    @JvmStatic
    fun timerTick(ms: Int, name: String?): OutPacket {
        val outPacket = of(FieldSetEventType.TimerTick)
        outPacket.encodeInt(ms)
        outPacket.encodeString(name)
        return outPacket
    }

    /**
     * A field effect from BossFirstAdversary.img/common/GaugeEffect/&lt;index&gt; (Power of Order up "Levelnc",
     * down "LeveDec").
     */
    @JvmStatic
    fun levelEffect(key: String?, effectIndex: Int, charId: Int): OutPacket {
        val outPacket = of(FieldSetEventType.FieldEffect)
        outPacket.encodeString(key)
        outPacket.encodeInt(0)
        outPacket.encodeInt(1)
        outPacket.encodeInt(0)
        outPacket.encodeInt(1)
        outPacket.encodeInt(PATTERN_CATEGORY)
        outPacket.encodeInt(0)
        outPacket.encodeInt(charId)
        outPacket.encodeInt(PATH_TYPE)
        outPacket.encodeInt(0)
        outPacket.encodeString("BossFirstAdversary.img/common/GaugeEffect/$effectIndex")
        outPacket.encodeInt(Z_TYPE)
        outPacket.encodeInt(Z)
        outPacket.encodeLong(EFFECT_LONG)
        outPacket.encodeLong(0)
        for (i in 0 until EFFECT_272_INTS) {
            outPacket.encodeInt(0)
        }
        outPacket.encodeInt(EFFECT_TAIL)
        return outPacket
    }
}

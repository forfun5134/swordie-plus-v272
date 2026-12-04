package net.swordie.ms.connection.packet.field.kaling

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.constants.MobConstants

/**
 * Hundun's map: the Black Flame Amplification timer and damage bar, his template, and his animation.
 */
class HundunResult private constructor(private val type: HundunResultType) {

    private var arg: Int = 0
    private var on: Boolean = false
    private var value: Long = 0
    private var templateId: Int = 0
    private var action: String? = null
    private var nextAction: String? = null

    companion object {
        /** Rest of the client's animation block (0x1408318b0) after the second action; GMS sends zeros. */
        private const val ANIMATION_TAIL_SIZE = 20

        /** Ms until the next Black Flame Amplification. */
        @JvmStatic
        fun amplifyTimer(ms: Int): HundunResult {
            val r = HundunResult(HundunResultType.AmplifyTimer)
            r.arg = ms
            return r
        }

        /** Hundun's template, sent on entering his map. */
        @JvmStatic
        fun init(templateId: Int): HundunResult {
            val r = HundunResult(HundunResultType.Init)
            r.arg = templateId
            return r
        }

        /** The amplification damage bar above Hundun, on with its size or off. */
        @JvmStatic
        fun bar(on: Boolean, max: Long): HundunResult {
            val r = HundunResult(HundunResultType.Bar)
            r.on = on
            r.value = max
            return r
        }

        /** Damage dealt to Hundun so far in this amplification. */
        @JvmStatic
        fun barValue(value: Long): HundunResult {
            val r = HundunResult(HundunResultType.BarValue)
            r.value = value
            return r
        }

        /** Plays one action, then the next (an amplification running out unbroken: skill1, then sleep). */
        @JvmStatic
        fun animation(mobObjectId: Int, templateId: Int, action: String, nextAction: String): HundunResult {
            val r = HundunResult(HundunResultType.Animation)
            r.arg = mobObjectId
            r.templateId = templateId
            r.action = action
            r.nextAction = nextAction
            return r
        }
    }

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(type.getVal())
        when (type) {
            HundunResultType.Bar -> {
                outPacket.encodeByte(on)
                if (on) {
                    outPacket.encodeLong(value)
                }
            }
            HundunResultType.Animation -> {
                outPacket.encodeByte(true)
                outPacket.encodeInt(arg)
                outPacket.encodeString(MobConstants.actionPath(templateId, action!!))
                outPacket.encodeShort(0)
                outPacket.encodeString(MobConstants.actionPath(templateId, nextAction!!))
                outPacket.encodeArr(ByteArray(ANIMATION_TAIL_SIZE))
            }
            HundunResultType.AmplifyTimer, HundunResultType.Init -> outPacket.encodeInt(arg)
            HundunResultType.BarValue -> outPacket.encodeLong(value)
        }
    }
}

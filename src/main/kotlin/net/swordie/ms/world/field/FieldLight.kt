package net.swordie.ms.world.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.enums.FieldLightAction
import net.swordie.ms.enums.FieldLightType

/**
 * One light command of a field (FIELD_EFFECT): a type, then for light objects an action, its kind, its name and the
 * action's own ints.
 *
 * Java had two private constructors, the five-argument one delegating its varargs straight through. Kotlin's vararg
 * cannot be a stored property, so the array is kept as a plain field and the factories pass it along unchanged.
 */
class FieldLight private constructor(
    private val type: FieldLightType,
    private val action: FieldLightAction?,
    private val kind: Int,
    private val name: String?,
    args: IntArray,
) {
    private val args: IntArray = args

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(type.getVal())
        if (action != null) {
            outPacket.encodeInt(action.getVal())
            outPacket.encodeInt(kind)
            outPacket.encodeString(name)
        }
        for (arg in args) {
            outPacket.encodeInt(arg)
        }
    }

    companion object {
        @JvmStatic
        fun on(mode: Int): FieldLight =
            FieldLight(FieldLightType.On, null, 0, null, intArrayOf(mode))

        @JvmStatic
        fun off(): FieldLight =
            FieldLight(FieldLightType.Off, null, 0, null, intArrayOf())

        @JvmStatic
        fun color(layer: Int, red: Int, green: Int, blue: Int): FieldLight =
            FieldLight(FieldLightType.Color, null, 0, null, intArrayOf(layer, red, green, blue))

        @JvmStatic
        fun fade(layer: Int, red: Int, green: Int, blue: Int, tween: Int, durationMs: Int): FieldLight =
            FieldLight(FieldLightType.Fade, null, 0, null, intArrayOf(layer, red, green, blue, tween, durationMs))

        @JvmStatic
        fun create(kind: Int, name: String?): FieldLight =
            FieldLight(FieldLightType.LightObject, FieldLightAction.Create, kind, name, intArrayOf())

        @JvmStatic
        fun remove(kind: Int, name: String?): FieldLight =
            FieldLight(FieldLightType.LightObject, FieldLightAction.Remove, kind, name, intArrayOf())

        @JvmStatic
        fun position(kind: Int, name: String?, x: Int, y: Int): FieldLight =
            FieldLight(FieldLightType.LightObject, FieldLightAction.Position, kind, name, intArrayOf(x, y))

        @JvmStatic
        fun color(kind: Int, name: String?, red: Int, green: Int, blue: Int, alpha: Int): FieldLight =
            FieldLight(
                FieldLightType.LightObject, FieldLightAction.Color, kind, name,
                intArrayOf(red, green, blue, alpha)
            )

        @JvmStatic
        fun radius(kind: Int, name: String?, inner: Int, outer: Int): FieldLight =
            FieldLight(FieldLightType.LightObject, FieldLightAction.Radius, kind, name, intArrayOf(inner, outer))

        @JvmStatic
        fun radiusTween(kind: Int, name: String?, inner: Int, outer: Int, tween: Int, durationMs: Int): FieldLight =
            FieldLight(
                FieldLightType.LightObject, FieldLightAction.RadiusTween, kind, name,
                intArrayOf(inner, outer, tween, durationMs)
            )
    }
}

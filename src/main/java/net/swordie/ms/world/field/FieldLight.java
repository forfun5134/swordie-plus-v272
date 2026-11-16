package net.swordie.ms.world.field;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.FieldLightAction;
import net.swordie.ms.enums.FieldLightType;

/** One field lighting command: the field's light on or off, its colour, or one named light in it. */
public final class FieldLight {

    private final FieldLightType type;
    private final FieldLightAction action;
    private final int kind;
    private final String name;
    private final int[] args;

    private FieldLight(FieldLightType type, FieldLightAction action, int kind, String name, int... args) {
        this.type = type;
        this.action = action;
        this.kind = kind;
        this.name = name;
        this.args = args;
    }

    private FieldLight(FieldLightType type, int... args) {
        this(type, null, 0, null, args);
    }

    public static FieldLight on(int mode) {
        return new FieldLight(FieldLightType.On, mode);
    }

    public static FieldLight off() {
        return new FieldLight(FieldLightType.Off);
    }

    public static FieldLight color(int layer, int red, int green, int blue) {
        return new FieldLight(FieldLightType.Color, layer, red, green, blue);
    }

    public static FieldLight fade(int layer, int red, int green, int blue, int tween, int durationMs) {
        return new FieldLight(FieldLightType.Fade, layer, red, green, blue, tween, durationMs);
    }

    public static FieldLight create(int kind, String name) {
        return new FieldLight(FieldLightType.LightObject, FieldLightAction.Create, kind, name);
    }

    public static FieldLight remove(int kind, String name) {
        return new FieldLight(FieldLightType.LightObject, FieldLightAction.Remove, kind, name);
    }

    public static FieldLight position(int kind, String name, int x, int y) {
        return new FieldLight(FieldLightType.LightObject, FieldLightAction.Position, kind, name, x, y);
    }

    public static FieldLight color(int kind, String name, int red, int green, int blue, int alpha) {
        return new FieldLight(FieldLightType.LightObject, FieldLightAction.Color, kind, name, red, green, blue, alpha);
    }

    public static FieldLight radius(int kind, String name, int inner, int outer) {
        return new FieldLight(FieldLightType.LightObject, FieldLightAction.Radius, kind, name, inner, outer);
    }

    public static FieldLight radiusTween(int kind, String name, int inner, int outer, int tween, int durationMs) {
        return new FieldLight(FieldLightType.LightObject, FieldLightAction.RadiusTween, kind, name, inner, outer,
                tween, durationMs);
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(type.getVal());
        if (action != null) {
            outPacket.encodeInt(action.getVal());
            outPacket.encodeInt(kind);
            outPacket.encodeString(name);
        }
        for (int arg : args) {
            outPacket.encodeInt(arg);
        }
    }
}

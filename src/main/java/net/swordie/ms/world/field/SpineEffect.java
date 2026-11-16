package net.swordie.ms.world.field;

import net.swordie.ms.connection.Encodable;
import net.swordie.ms.connection.OutPacket;

/** A spine animation change on a map's tagged back or object layer (Map.wz backTags / tags). */
public class SpineEffect implements Encodable {

    public enum Type {
        Alpha(1);

        private final int val;

        Type(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }
    }

    /** Back and Object are the spine layers; Tag is a tagged map object, TagState the field's state of a tag. */
    public enum Layer {
        Back, Object, Tag, TagState, Fade
    }

    private final String tag;
    private final Type type;
    private final int alpha;
    private final int durationMs;

    private SpineEffect(String tag, Type type, int alpha, int durationMs) {
        this.tag = tag;
        this.type = type;
        this.alpha = alpha;
        this.durationMs = durationMs;
    }

    /** Fades the tagged spine to the alpha (0 hidden, 255 shown) over the duration. */
    public static SpineEffect alpha(String tag, int alpha, int durationMs) {
        return new SpineEffect(tag, Type.Alpha, alpha, durationMs);
    }

    @Override
    public void encode(OutPacket outPacket) {
        outPacket.encodeString(tag);
        outPacket.encodeInt(type.getVal());
        outPacket.encodeInt(alpha);
        outPacket.encodeInt(durationMs);
    }
}

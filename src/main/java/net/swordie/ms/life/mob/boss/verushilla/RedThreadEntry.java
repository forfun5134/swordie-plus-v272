package net.swordie.ms.life.mob.boss.verushilla;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.mob.skill.MobSkillID;
import net.swordie.ms.util.Rect;

import java.util.List;

/**
 * One Red Thread skill entry of Verus Hilla's mob pool packets (client 0x140b699b0): index, mob skill 246, level,
 * has-object, object type, x and y as shorts, delay, two ints, the hit rects.
 */
public record RedThreadEntry(int index, int slv, int x, int y, int delay, List<Rect> rects) {

    /** The object is a position (x, y as shorts). */
    private static final int OBJECT_POSITION = 1;

    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(index);
        outPacket.encodeInt(MobSkillID.TrueHillaRedStringHand.getVal());
        outPacket.encodeInt(slv);
        outPacket.encodeByte(true); // has object
        outPacket.encodeInt(OBJECT_POSITION);
        outPacket.encodeShort(x);
        outPacket.encodeShort(y);
        outPacket.encodeInt(delay);
        outPacket.encodeInt(0); // meaning not mapped
        outPacket.encodeInt(0); // meaning not mapped
        outPacket.encodeInt(rects.size());
        for (Rect r : rects) {
            outPacket.encodeRectInt(r);
        }
    }
}

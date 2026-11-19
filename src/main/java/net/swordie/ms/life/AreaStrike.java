package net.swordie.ms.life;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;

/**
 * 272 0x14122c210: one strike of an affected area that attacks in steps (Bolt Barrage's bolts). The client hits the
 * rect with the skill as USER_AREA_DOT_ATTACK, the first strike firstDelayMs after the area starts, each later one
 * afterPreviousMs after the strike before it (0x14185f890), and draws the skill's effect at the position.
 */
public record AreaStrike(int index, int skillId, int slv, Position position, Rect rect, int afterPreviousMs,
                         int firstDelayMs) {

    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(index);
        outPacket.encodeInt(skillId);
        outPacket.encodeInt(slv);
        outPacket.encodePositionInt(position);
        rect.encode(outPacket);
        outPacket.encodeInt(afterPreviousMs);
        outPacket.encodeInt(firstDelayMs);
    }
}

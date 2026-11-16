package net.swordie.ms.handlers.boss;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelperFactory;
import net.swordie.ms.world.field.instance.instancehelper.boss.LimboInstanceHelper;

public class LimboHandler {

    private static final int EROSION_AREA = 0;
    private static final int PURIFY = 1;

    @Handler(op = InHeader.LIMBO_FIELD_REQUEST)
    public static void handleFieldRequest(Char chr, InPacket inPacket) {
        if (chr.getInstance() == null || inPacket.getUnreadAmount() < 4
                || !(InstanceHelperFactory.getHelperByInstance(chr.getInstance()) instanceof LimboInstanceHelper limbo)) {
            return;
        }
        int type = inPacket.decodeInt();
        if (type == EROSION_AREA && inPacket.getUnreadAmount() >= 4) {
            limbo.onErosionArea(chr, inPacket.decodeInt() != 0);
        } else if (type == PURIFY && inPacket.getUnreadAmount() >= 8) {
            int skillId = inPacket.decodeInt();
            limbo.onPurify(chr, skillId, inPacket.decodeInt());
        }
    }
}

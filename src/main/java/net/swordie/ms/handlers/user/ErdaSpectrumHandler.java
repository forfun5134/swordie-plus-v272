package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.world.field.instance.instancehelper.arcane.ErdaSpectrumInstanceHelper;

/** Erda Spectrum's own requests (layouts as the v271 client writes them). */
public class ErdaSpectrumHandler {

    /** the client lists at most 15 mobs per gate (0x143195540) */
    private static final int MAX_REPORTED = 15;

    private static ErdaSpectrumInstanceHelper helper(Char chr) {
        var inst = chr.getInstance();
        return inst != null && inst.getInstanceHelper() instanceof ErdaSpectrumInstanceHelper es ? es : null;
    }

    /** 0x143194370: no body. */
    @Handler(op = InHeader.ERDA_SPECTRUM_COLLECTOR_REQUEST)
    public static void handleCollectorRequest(Char chr, InPacket inPacket) {
        var es = helper(chr);
        if (es != null) {
            es.activateCollector(chr);
        }
        chr.dispose();
    }

    /** 0x143196280 (press) / 0x143196500 (release): int char id, int 1 / 0, int skill id (80002685). */
    @Handler(op = InHeader.ERDA_SPECTRUM_LASER_REQUEST)
    public static void handleLaserRequest(Char chr, InPacket inPacket) {
        if (inPacket.getUnreadAmount() < 12) {
            return;
        }
        int charId = inPacket.decodeInt();
        boolean on = inPacket.decodeInt() != 0;
        int skillId = inPacket.decodeInt();
        var es = helper(chr);
        if (es != null) {
            es.laser(chr, charId, on, skillId);
        }
    }

    /**
     * 0x14310d4a0: int (450001401 in the GMS log), then the gimmick key (int 1, int type, int id, int char id), sent when
     * its user stood in an erdaLoss as it ended. GMS answers nothing and the gauge stays the same.
     */
    @Handler(op = InHeader.FIELD_GIMMICK_HIT)
    public static void handleGimmickHit(Char chr, InPacket inPacket) {
    }

    /** 0x143195680: int side (1 left gate, 0 right gate), int count, count x int mob object id. */
    @Handler(op = InHeader.ERDA_SPECTRUM_CLUSTER_REQUEST)
    public static void handleClusterRequest(Char chr, InPacket inPacket) {
        if (inPacket.getUnreadAmount() < 8) {
            return;
        }
        int side = inPacket.decodeInt();
        int count = inPacket.decodeInt();
        if (count <= 0 || count > MAX_REPORTED || inPacket.getUnreadAmount() < count * 4) {
            return;
        }
        int[] objectIds = new int[count];
        for (int i = 0; i < count; i++) {
            objectIds[i] = inPacket.decodeInt();
        }
        var es = helper(chr);
        if (es != null) {
            es.clustersInGate(chr, side, objectIds);
        }
    }
}

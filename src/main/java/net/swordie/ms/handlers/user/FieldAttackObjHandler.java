package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.FieldAttackObjPool;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.life.FieldAttackObj;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.instancehelper.arcane.EsferaGuardianInstanceHelper;

/**
 * Riding a field attack object (a turret: Esfera Guardian's Special Turret and the like). The 272.3 client boards on
 * its own, sends the request and then waits: until FIELD_ATTACK_RESULT_BOARD comes it takes no further request, so
 * the turret can't be used (seen in Esfera Guardian, where 828 went unanswered).
 */
public class FieldAttackObjHandler {

    /** The object the character may ride: in its map, and free or kept for it (an Esfera turret is kept per player). */
    static FieldAttackObj rideable(Char chr, int objectId) {
        Field field = chr.getField();
        if (field == null || !(field.getLifeByObjectID(objectId) instanceof FieldAttackObj obj)) {
            return null;
        }
        return obj.getReserveID() == 0 || obj.getReserveID() == chr.getId() ? obj : null;
    }

    /** In 828 (272.3 0x143967ab0): int object id, int x, int y. */
    @Handler(op = InHeader.USER_FIELD_ATTACK_OBJ_REQUEST_BOARDING)
    public static void handleBoarding(Char chr, InPacket inPacket) {
        int objectId = inPacket.decodeInt();
        FieldAttackObj obj = rideable(chr, objectId);
        if (obj == null) {
            // a refusal still lifts the client's lock
            chr.write(FieldAttackObjPool.boardResult(objectId, false, chr.getId()));
            return;
        }
        chr.getField().broadcastPacket(FieldAttackObjPool.boardResult(objectId, true, chr.getId()));
        if (esfera(chr) != null) {
            esfera(chr).boarded(chr);
        }
    }

    private static EsferaGuardianInstanceHelper esfera(Char chr) {
        var inst = chr.getInstance();
        return inst != null && inst.getInstanceHelper() instanceof EsferaGuardianInstanceHelper eg ? eg : null;
    }

    /** In 829 (272.3 0x1439684c3): int object id, byte. */
    @Handler(op = InHeader.USER_FIELD_ATTACK_OBJ_REQUEST_GET_OFF)
    public static void handleGetOff(Char chr, InPacket inPacket) {
        int objectId = inPacket.decodeInt();
        Field field = chr.getField();
        if (field == null) {
            return;
        }
        boolean known = field.getLifeByObjectID(objectId) instanceof FieldAttackObj;
        OutPacket answer = FieldAttackObjPool.getOffResult(objectId, known);
        if (known) {
            field.broadcastPacket(answer);
            if (esfera(chr) != null) {
                esfera(chr).gotOff(chr);
            }
        } else {
            chr.write(answer);
        }
    }
}

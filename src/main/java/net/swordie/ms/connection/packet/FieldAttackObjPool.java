package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.FieldAttackObj;

/**
 * @author Sjonnie
 * Created on 8/19/2018.
 */
public class FieldAttackObjPool {

    public static OutPacket objCreate(FieldAttackObj fieldAttackObj) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_ATTACK_CREATE);

        outPacket.encode(fieldAttackObj);

        return outPacket;
    }

    public static OutPacket objRemoveByKey(int objectID) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_ATTACK_REMOVE_BY_KEY);

        outPacket.encodeInt(objectID);

        return outPacket;
    }

    /** The int after the boarded byte: the client reads it and drops it (export 0x1439627d0, 272.3 0x1439642b0). */
    static final int BOARD_SKIPPED_INT = 0;

    /**
     * The answer to a boarding request (272.3 0x1439642b0): object id, byte boarded, an int the client skips, the
     * rider's char id. It also lifts the client's lock on further requests.
     */
    public static OutPacket boardResult(int objectId, boolean boarded, int charId) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_ATTACK_RESULT_BOARD);

        outPacket.encodeInt(objectId);
        outPacket.encodeByte(boarded);
        outPacket.encodeInt(BOARD_SKIPPED_INT);
        outPacket.encodeInt(charId);

        return outPacket;
    }

    /** The answer to a get-off request (272.3 0x143964320): object id, byte got off; lifts the request lock too. */
    public static OutPacket getOffResult(int objectId, boolean gotOff) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_ATTACK_RESULT_GET_OFF);

        outPacket.encodeInt(objectId);
        outPacket.encodeByte(gotOff);

        return outPacket;
    }

    public static OutPacket setAttack(int objectId, int attackIdx) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_ATTACK_SET_ATTACK);

        outPacket.encodeInt(objectId);
        outPacket.encodeInt(attackIdx);

        return outPacket;
    }
}

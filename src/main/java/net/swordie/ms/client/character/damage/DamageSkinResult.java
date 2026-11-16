package net.swordie.ms.client.character.damage;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharEncoder;
import net.swordie.ms.connection.OutPacket;

/**
 * A DAMAGE_SKIN_SAVE_RESULT (v265 reader 0x145517f30): byte type; the collection (the character data block), or a
 * request's answer: byte status (0 ok and the window redraws from its copy of the collection, else a message).
 */
public class DamageSkinResult {

    /** The type byte of the collection; a request's answer carries the request's type. */
    private static final int COLLECTION = 4;

    private final Char chr;
    private final DamageSkinType request, result;

    private DamageSkinResult(Char chr, DamageSkinType request, DamageSkinType result) {
        this.chr = chr;
        this.request = request;
        this.result = result;
    }

    /** The character's damage skin collection. */
    public static DamageSkinResult collection(Char chr) {
        return new DamageSkinResult(chr, null, null);
    }

    /** The answer to a request (DamageSkinType Req_*) with its result (Res_*). */
    public static DamageSkinResult answer(DamageSkinType request, DamageSkinType result) {
        return new DamageSkinResult(null, request, result);
    }

    public void encode(OutPacket outPacket) {
        if (request == null) {
            outPacket.encodeByte(COLLECTION);
            CharEncoder.encodeDamageSkins(chr, outPacket);
            return;
        }
        outPacket.encodeByte(request.getVal());
        outPacket.encodeByte(status(result));
    }

    // client 0x145517e50: 1 error, 2 no free slot, 3 already stored, 4 the applied skin can't be stored,
    // 5 unavailable, 6 already applied, 7 nothing saved, 13 not enough mesos
    private static final int OK = 0, ERROR = 1, NO_FREE_SLOT = 2, ALREADY_STORED = 3, CANT_STORE_APPLIED = 4,
            UNAVAILABLE = 5, ALREADY_APPLIED = 6;

    private static int status(DamageSkinType result) {
        return switch (result) {
            case Res_Success -> OK;
            case Res_Fail_SlotCount -> NO_FREE_SLOT;
            case Res_Fail_AlreadyExist -> ALREADY_STORED;
            case Res_Fail_NotSave -> CANT_STORE_APPLIED;
            case Res_Fail_ServerValueBlock -> UNAVAILABLE;
            case Res_Fail_AlreadyActive -> ALREADY_APPLIED;
            default -> ERROR;
        };
    }
}

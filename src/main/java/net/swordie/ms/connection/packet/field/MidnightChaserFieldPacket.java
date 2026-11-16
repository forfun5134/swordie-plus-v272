package net.swordie.ms.connection.packet.field;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;

import java.util.List;

/**
 * Midnight Chaser field packets (v271 client field class 0x142972030, dispatcher 0x142972040). Keep apart: the room
 * (1-9, the client's area key), the furniture in it (0-8), the hint slot (the objective, 0-8) and the minimap index.
 */
public class MidnightChaserFieldPacket {

    public enum MidnightChaserState {
        Start(1),
        Clear(2),
        Fail(3),
        ;

        private final int val;

        MidnightChaserState(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }
    }

    /** byte n, n x (byte area key = room, byte furniture): draws Etc/midnightChaser.img/area/{room}/pos:object/{furniture} */
    public static OutPacket objects(List<Integer> rooms, int[] furnitureOfRoom) {
        OutPacket out = new OutPacket(OutHeader.MIDNIGHT_CHASER_OBJECTS);
        out.encodeByte(rooms.size());
        for (int room : rooms) {
            out.encodeByte(room);
            out.encodeByte(furnitureOfRoom[room]);
        }
        return out;
    }

    public static OutPacket state(MidnightChaserState state) {
        OutPacket out = new OutPacket(OutHeader.MIDNIGHT_CHASER_STATE);
        out.encodeInt(state.getVal());
        return out;
    }

    /** byte minimap index (the UIWindow6 field/pos:area entry that gets the clear mark on success), byte success */
    public static OutPacket stepResult(int minimapIndex, boolean success) {
        OutPacket out = new OutPacket(OutHeader.MIDNIGHT_CHASER_STEP_RESULT);
        out.encodeByte(minimapIndex);
        out.encodeByte(success ? 1 : 0);
        return out;
    }

    /** byte hint slot, byte furniture: shows the furniture in that slot; a slot above 0 also marks the previous one found */
    public static OutPacket hint(int hintSlot, int furnitureId) {
        OutPacket out = new OutPacket(OutHeader.MIDNIGHT_CHASER_HINT);
        out.encodeByte(hintSlot);
        out.encodeByte(furnitureId);
        return out;
    }
}

package net.swordie.ms.handlers.item;

import net.swordie.ms.connection.InPacket;

import java.util.ArrayList;
import java.util.List;

/**
 * One Enhance window cube call (In POTENTIAL_RPC_REQUEST), decoded: 4 method, 2 sub-call, B field mask, the method's
 * fields, then B, 2 reply header and 4 call id (the packet's last int). The fields per call:
 * <ul>
 *     <li>cube family use: [1: compact n, n x 4 cube slot] [2: 4 equip] [the method's own]</li>
 *     <li>cube family pick (sub-call 1): [1: 4 picked card]</li>
 *     <li>Unicube roll (sub-call 0): [1: 4 slot] [2: 4 equip] [4: 4, 0 from the Enhance window, -1 from the Unicube
 *     window's Reselect]</li>
 *     <li>Unicube keep / revert (sub-call 1): [1: 1 keep]</li>
 *     <li>Bonus Unicube, its sub-calls the other way round: roll (sub-call 1) [1: 2 slot] [2: 2 equip], keep / revert
 *     (sub-call 0) [1: 4 cube item id] [2: 2 equip] [4: 4 keep]</li>
 *     <li>Violet Cube roll (sub-call 0): [1: 2 slot] [2: 2 equip]</li>
 *     <li>Violet Cube pick (sub-call 1): [1: compact n, n x 4 picked option id, in the list's order]</li>
 * </ul>
 *
 * @param cubeSlots the cube slots sent (one for the Unicube and Violet Cube)
 * @param equipPos  the equip's slot, 0 when not sent
 * @param complete  a cube family use sent its whole slot list and the equip
 * @param picks     the picked card (family pick) or option ids (Violet pick)
 * @param keep      a Unicube keep / revert keeps the new line
 */
public record CubeRpcRequest(Kind kind, int method, int mask, int callId, List<Integer> cubeSlots, int equipPos,
                             boolean complete, List<Integer> picks, boolean keep) {

    public enum Kind {
        CubeUse,
        CubePick,
        UniCubeUse,
        UniCubeConfirm,
        BonusUniCubeUse,
        BonusUniCubeConfirm,
        VioletCubeUse,
        VioletCubePick,
    }

    // Enhance window calls (client 0x1433df8a0 picks them by the cube's family table)
    public static final int RPC_VIOLET = 0x21A77572; // UserHexaCube
    public static final int RPC_UNICUBE = 0x269C20DE; // UserUniCube
    public static final int RPC_BONUS_UNICUBE = 0xE477FEDA; // UserAdditionalUniCube

    /** Method, sub-call, mask and the call id. */
    public static final int MIN_SIZE = 11;
    private static final int SUB_CALL_PICK = 1;
    private static final int UNICUBE_SUB_CALL_CONFIRM = 1;
    private static final int BONUS_UNICUBE_SUB_CALL_CONFIRM = 0;
    private static final int FIELD_CUBE = 0x1;
    private static final int FIELD_EQUIP = 0x2;
    private static final int FIELD_PICK = 0x1;
    private static final int FIELD_UNICUBE_KEEP = 0x1;
    private static final int FIELD_BONUS_UNICUBE_CUBE_ID = 0x1; // 4, the cube's item id; the roll is on Char
    private static final int FIELD_BONUS_UNICUBE_CONFIRM_EQUIP = 0x2;
    private static final int FIELD_BONUS_UNICUBE_KEEP = 0x4;
    private static final int REVERT = 0;
    private static final int CALL_ID_SIZE = Integer.BYTES;

    public static CubeRpcRequest decode(InPacket in) {
        int method = in.decodeInt();
        int subCall = in.decodeShort();
        int mask = in.decodeUByte();
        int callId = in.peekLastInt();
        Kind kind = switch (method) {
            case RPC_UNICUBE -> subCall == UNICUBE_SUB_CALL_CONFIRM ? Kind.UniCubeConfirm : Kind.UniCubeUse;
            case RPC_BONUS_UNICUBE -> subCall == BONUS_UNICUBE_SUB_CALL_CONFIRM ? Kind.BonusUniCubeConfirm
                    : Kind.BonusUniCubeUse;
            case RPC_VIOLET -> subCall == SUB_CALL_PICK ? Kind.VioletCubePick : Kind.VioletCubeUse;
            default -> subCall == SUB_CALL_PICK ? Kind.CubePick : Kind.CubeUse;
        };
        List<Integer> slots = new ArrayList<>();
        List<Integer> picks = new ArrayList<>();
        int equipPos = 0;
        boolean complete = false;
        boolean keep = true;
        switch (kind) {
            case UniCubeUse -> {
                if ((mask & FIELD_CUBE) != 0 && fits(in, Integer.BYTES)) {
                    slots.add(in.decodeInt());
                }
                equipPos = (mask & FIELD_EQUIP) != 0 && fits(in, Integer.BYTES) ? in.decodeInt() : 0;
            }
            case BonusUniCubeUse, VioletCubeUse -> {
                if ((mask & FIELD_CUBE) != 0 && fits(in, Short.BYTES)) {
                    slots.add(in.decodeUShort());
                }
                equipPos = (mask & FIELD_EQUIP) != 0 && fits(in, Short.BYTES) ? in.decodeShort() : 0;
            }
            case UniCubeConfirm -> {
                if ((mask & FIELD_UNICUBE_KEEP) != 0 && fits(in, Byte.BYTES)) {
                    keep = in.decodeByte() != REVERT;
                }
            }
            case BonusUniCubeConfirm -> {
                if ((mask & FIELD_BONUS_UNICUBE_CUBE_ID) != 0 && fits(in, Integer.BYTES)) {
                    in.decodeInt();
                }
                if ((mask & FIELD_BONUS_UNICUBE_CONFIRM_EQUIP) != 0 && fits(in, Short.BYTES)) {
                    equipPos = in.decodeShort();
                }
                if ((mask & FIELD_BONUS_UNICUBE_KEEP) != 0 && fits(in, Integer.BYTES)) {
                    keep = in.decodeInt() != REVERT;
                }
            }
            case VioletCubePick -> {
                if ((mask & FIELD_PICK) != 0 && fits(in, Byte.BYTES)) {
                    int n = in.decodeCompactInt();
                    for (int i = 0; i < n && fits(in, Integer.BYTES); i++) {
                        picks.add(in.decodeInt());
                    }
                }
            }
            case CubePick -> {
                if ((mask & FIELD_PICK) != 0 && fits(in, Integer.BYTES)) {
                    picks.add(in.decodeInt());
                }
            }
            case CubeUse -> {
                if ((mask & FIELD_CUBE) != 0 && (mask & FIELD_EQUIP) != 0) {
                    int n = in.decodeCompactInt();
                    for (int i = 0; i < n && fits(in, Integer.BYTES); i++) {
                        slots.add(in.decodeInt());
                    }
                    complete = n > 0 && slots.size() == n && fits(in, Integer.BYTES);
                    if (complete) {
                        equipPos = in.decodeInt();
                    }
                }
            }
        }
        return new CubeRpcRequest(kind, method, mask, callId, List.copyOf(slots), equipPos, complete,
                List.copyOf(picks), keep);
    }

    /** Whether a field of this size is there, never reading into the call id. */
    private static boolean fits(InPacket in, int size) {
        return in.getUnreadAmount() >= size + CALL_ID_SIZE;
    }

    /** The one cube slot sent, -1 when none. */
    public int cubeSlot() {
        return cubeSlots.isEmpty() ? -1 : cubeSlots.get(0);
    }

    /** The picked card, -1 when none (keep the old lines). */
    public int pick() {
        return picks.isEmpty() ? -1 : picks.get(0);
    }

    @Override
    public String toString() {
        return String.format("%s %08X mask %d call %d slots %s equip %d picks %s keep %b", kind, method, mask, callId,
                cubeSlots, equipPos, picks, keep);
    }
}

package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.InPacket;

import java.util.Arrays;
import java.util.Optional;

/** The client's word from a mission guide: a watched quest record reached its value, or the guide was skipped. */
public record MissionGuideRequest(Type type, int questId, int step) {

    public enum Type {
        STEP_MET(5),
        SKIP(6);

        private final int val;

        Type(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }

        static Optional<Type> of(int val) {
            return Arrays.stream(values()).filter(t -> t.val == val).findFirst();
        }
    }

    private static final int HEADER_BYTES = 3 * Integer.BYTES;

    /** @return the request, or empty when the type is unknown or the packet is short */
    public static Optional<MissionGuideRequest> decode(InPacket in) {
        if (in.getUnreadAmount() < HEADER_BYTES) {
            return Optional.empty();
        }
        Optional<Type> type = Type.of(in.decodeInt());
        in.decodeInt();
        int questId = in.decodeInt();
        if (type.isEmpty()) {
            return Optional.empty();
        }
        int step = type.get() == Type.STEP_MET && in.getUnreadAmount() >= Integer.BYTES ? in.decodeInt() : 0;
        return Optional.of(new MissionGuideRequest(type.get(), questId, step));
    }
}

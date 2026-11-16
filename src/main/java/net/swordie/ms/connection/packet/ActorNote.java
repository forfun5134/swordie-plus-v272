package net.swordie.ms.connection.packet;

public record ActorNote(Kind kind, int ownerId, int[] ids, ActorOwner source) {

    public enum Kind {
        FIELD, ENTER, LEAVE, CREATE, UPDATE, RPC, DESTROY
    }

    private static final int[] NONE = {};

    public static ActorNote field(int ownerId, int[] ids) {
        return new ActorNote(Kind.FIELD, ownerId, ids == null ? NONE : ids, null);
    }

    public static ActorNote enter(int ownerId, int[] ids) {
        return new ActorNote(Kind.ENTER, ownerId, ids == null ? NONE : ids, null);
    }

    public static ActorNote leave(int ownerId) {
        return new ActorNote(Kind.LEAVE, ownerId, NONE, null);
    }
}

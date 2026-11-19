package net.swordie.ms.life.mob;

/**
 * A mob's action as the move action byte carries it (CMob::Init, 272 move order reader 0x142347500): the action
 * times two, plus 1 when facing left.
 */
public enum MobMoveAction {
    MOVE(1),
    STAND(2);

    private final int action;

    MobMoveAction(int action) {
        this.action = action;
    }

    public byte facing(boolean left) {
        return (byte) (action << 1 | (left ? 1 : 0));
    }
}

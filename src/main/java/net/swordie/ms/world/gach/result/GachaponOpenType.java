package net.swordie.ms.world.gach.result;

/**
 * The first byte of GACH_OPEN. 272 0x144b5f5c0: with 0 the client opens a tab for each gachapon ticket in the Cash
 * inventory (5220000, 5220098, 5220097, 5220099); otherwise it opens the one dialog type that follows.
 */
public enum GachaponOpenType {
    HELD_TICKETS(0),
    GIVEN_DIALOG(1);

    private final int value;

    GachaponOpenType(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }
}

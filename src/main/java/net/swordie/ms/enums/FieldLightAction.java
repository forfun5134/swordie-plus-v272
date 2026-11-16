package net.swordie.ms.enums;

/** What a FIELD_LIGHT packet does to one named light (272 0x142d75040). */
public enum FieldLightAction {
    Create(1),
    Remove(2),
    Position(3),
    Color(4),
    Radius(5),
    RadiusTween(11);

    private final int val;

    FieldLightAction(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }
}

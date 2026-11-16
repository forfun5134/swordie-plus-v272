package net.swordie.ms.enums;

/** The field lighting command a FIELD_LIGHT packet carries (272 0x1438e02d0). */
public enum FieldLightType {
    On(1),
    Off(2),
    Color(5),
    Fade(6),
    LightObject(7);

    private final int val;

    FieldLightType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }
}

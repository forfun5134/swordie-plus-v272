package net.swordie.ms.life.mob.boss.verushilla;

/** VERUS_HILLA_FIELD_OBJECT_CHANGED types (client 0x14319cee0). */
public enum VerusHillaFieldType {
    Candles(0),
    LitCandles(1),
    SpiritStones(3),
    Hourglass(4),
    AltarCreate(6),
    AltarTapsLeft(7),
    AltarRemove(8),
    DeathCounts(10),
    ;

    private final int val;

    VerusHillaFieldType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }
}

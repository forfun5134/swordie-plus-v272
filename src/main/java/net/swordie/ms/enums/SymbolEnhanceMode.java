package net.swordie.ms.enums;

/** The first int of the symbol window's result packets. */
public enum SymbolEnhanceMode {
    Merge(0),
    LevelUp(1),
    AutoCombine(2);

    private final int val;

    SymbolEnhanceMode(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }
}

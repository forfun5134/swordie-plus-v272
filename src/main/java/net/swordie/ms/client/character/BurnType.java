package net.swordie.ms.client.character;

import net.swordie.ms.constants.ServerFeatures;

/** The two kinds of burn an account can have left, counted apart (see {@link BurnAllowance}). */
public enum BurnType {
    HYPER("hyper", "Hyper Burn", "Hyper Burns", ServerFeatures.Feature.BURNING_FREE_HYPER),
    BEYOND("beyond", "Burning Beyond", "Burning Beyonds", ServerFeatures.Feature.BURNING_FREE_BEYOND);

    private final String key;
    private final String one;
    private final String many;
    private final ServerFeatures.Feature freeSetting;

    BurnType(String key, String one, String many, ServerFeatures.Feature freeSetting) {
        this.key = key;
        this.one = one;
        this.many = many;
        this.freeSetting = freeSetting;
    }

    public String key() {
        return key;
    }

    public String one() {
        return one;
    }

    public String many() {
        return many;
    }

    public ServerFeatures.Feature freeSetting() {
        return freeSetting;
    }

    /** @return the type with this key, or null */
    public static BurnType byKey(String key) {
        for (BurnType type : values()) {
            if (type.key.equals(key)) {
                return type;
            }
        }
        return null;
    }
}

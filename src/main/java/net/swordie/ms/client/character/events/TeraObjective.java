package net.swordie.ms.client.character.events;

/**
 * The record keys of Tera Blink's mission quests (Quest.wz Check.img infoex exVariable on the quest's own record).
 * An action key is set by the game system where the player does it; a state key is judged from the character when
 * the mission is started, looked at or handed in.
 */
public enum TeraObjective {
    POTION("potion", false),
    SKILL_SP("sp", false),
    QUICK_SLOT("quickSlot", false),
    PET_BUFF("petBuff", false),
    PET_POTION("petPotion", false),
    PET_FOOD("petFood", false),
    HONOR_ITEM("honorItem", false),
    MANNEQUIN("mannequin", false),
    EQUIPMENT_TRANSFER("toad", false),
    ELITE_MONSTER("eliteMob", false),
    ELITE_BOSS("eliteBoss", false),
    LEAVE_THE_HAT("final", false),
    /** "Reach Lv. 30": the next mission's level */
    HUNT("1", true),
    /** "Reach Lv. 100": the next mission's level */
    SECOND_HUNT("success", true),
    ALL_AP("ap", true),
    ALL_SCROLLS("ruc", true),
    STAR_FORCE("curStar", true),
    ALL_HYPER_SP("hyper", true);

    private final String key;
    private final boolean state;

    TeraObjective(String key, boolean state) {
        this.key = key;
        this.state = state;
    }

    public String key() {
        return key;
    }

    /** @return whether it is judged from the character rather than set by an action */
    public boolean state() {
        return state;
    }

    /** @return the objective with that record key, or null */
    public static TeraObjective byKey(String key) {
        for (TeraObjective objective : values()) {
            if (objective.key.equals(key)) {
                return objective;
            }
        }
        return null;
    }
}

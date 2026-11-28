package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.events.ItemBurningProfile.EquipState;
import net.swordie.ms.client.character.events.ItemBurningProfile.Stat;
import net.swordie.ms.client.character.items.Equip;

import java.util.ArrayList;
import java.util.List;

/**
 * The parts of an issued piece Item Burning Plus sets: stars, the six potential lines, bonus stats (flames) and
 * scroll stats. A piece holds exactly its stage's preset on top of its own data.
 */
final class ItemBurningItems {

    private static final String SNAPSHOT_VERSION = "v1:";
    private static final int LINES = 3;
    private static final int OPTION_LINES = 2 * LINES;
    /** the main stats a flat All Stats scroll raises */
    private static final List<Stat> ALL_STATS = List.of(Stat.STR, Stat.DEX, Stat.INT, Stat.LUK);

    private ItemBurningItems() {
    }

    /**
     * Sets a piece to its stage's preset: {@code template} is a fresh copy of the piece's data.
     *
     * @param magic whether the class's attack is Magic ATT (the weapon's attack flame and base attack)
     * @throws IllegalStateException the preset has no attack flame for this weapon's base attack
     */
    static void issue(Equip equip, Equip template, EquipState state, boolean magic) {
        int all = state.scrollStats().getOrDefault(Stat.ALL, 0);
        for (Stat stat : Stat.values()) {
            if (stat.flame()) {
                setFlame(equip, stat, state.bonusStats().getOrDefault(stat, 0));
            }
            if (stat.scroll() && stat != Stat.ALL) {
                int add = state.scrollStats().getOrDefault(stat, 0) + (ALL_STATS.contains(stat) ? all : 0);
                setScroll(equip, stat, scroll(template, stat) + add);
            }
        }
        if (!state.weaponFlame().isEmpty()) {
            int base = magic ? template.getiMad() : template.getiPad();
            Integer flame = state.weaponFlame().get(base);
            if (flame == null) {
                throw new IllegalStateException("No attack flame for item " + template.getItemId() + " with base "
                        + base + " in " + state.weaponFlame());
            }
            setFlame(equip, magic ? Stat.MATT : Stat.ATT, flame);
        }
        for (int i = 0; i < LINES; i++) {
            equip.setOptionBase(i, state.potential() == null ? 0 : state.potential()[i]);
            equip.setOptionBonus(i, state.bonusPotential() == null ? 0 : state.bonusPotential()[i]);
        }
        equip.setChuc((short) (state.starForce() == null ? 0 : state.starForce()));
    }

    /** @return every part the event sets, as one comparable text */
    static String snapshot(Equip equip) {
        List<String> values = new ArrayList<>();
        values.add(Integer.toString(equip.getChuc()));
        for (int i = 0; i < OPTION_LINES; i++) {
            values.add(Integer.toString(equip.getOptions().get(i)));
        }
        for (Stat stat : Stat.values()) {
            if (stat.flame()) {
                values.add(Integer.toString(flame(equip, stat)));
            }
        }
        for (Stat stat : Stat.values()) {
            if (stat.scroll() && stat != Stat.ALL) {
                values.add(Integer.toString(scroll(equip, stat)));
            }
        }
        return SNAPSHOT_VERSION + String.join(",", values);
    }

    private static void restore(Equip equip, String snapshot) {
        String[] v = snapshot.substring(SNAPSHOT_VERSION.length()).split(",");
        int i = 0;
        short stars = Short.parseShort(v[i++]);
        for (int line = 0; line < OPTION_LINES; line++) {
            equip.getOptions().set(line, Integer.parseInt(v[i++]));
        }
        for (Stat stat : Stat.values()) {
            if (stat.flame()) {
                setFlame(equip, stat, Integer.parseInt(v[i++]));
            }
        }
        for (Stat stat : Stat.values()) {
            if (stat.scroll() && stat != Stat.ALL) {
                setScroll(equip, stat, Integer.parseInt(v[i++]));
            }
        }
        equip.setChuc(stars);
    }

    /** @return whether the two hold the same values in every part the event sets */
    static boolean same(Equip a, Equip b) {
        return snapshot(a).equals(snapshot(b));
    }

    /** Copies every part the event sets. */
    static void copy(Equip from, Equip to) {
        restore(to, snapshot(from));
    }

    private static int flame(Equip e, Stat stat) {
        return switch (stat) {
            case STR -> e.getfSTR();
            case DEX -> e.getfDEX();
            case INT -> e.getfINT();
            case LUK -> e.getfLUK();
            case ATT -> e.getfATT();
            case MATT -> e.getfMATT();
            case DEF -> e.getfDEF();
            case HP -> e.getfHP();
            case MP -> e.getfMP();
            case ALL_STAT -> e.getfAllStat();
            case BOSS -> e.getfBoss();
            case DAMAGE -> e.getfDamage();
            case ALL -> throw new IllegalArgumentException("ALL isn't a flame stat");
        };
    }

    private static void setFlame(Equip e, Stat stat, int value) {
        switch (stat) {
            case STR -> e.setfSTR(value);
            case DEX -> e.setfDEX(value);
            case INT -> e.setfINT(value);
            case LUK -> e.setfLUK(value);
            case ATT -> e.setfATT(value);
            case MATT -> e.setfMATT(value);
            case DEF -> e.setfDEF(value);
            case HP -> e.setfHP(value);
            case MP -> e.setfMP(value);
            case ALL_STAT -> e.setfAllStat(value);
            case BOSS -> e.setfBoss(value);
            case DAMAGE -> e.setfDamage(value);
            case ALL -> throw new IllegalArgumentException("ALL isn't a flame stat");
        }
    }

    private static int scroll(Equip e, Stat stat) {
        return switch (stat) {
            case STR -> e.getiStr();
            case DEX -> e.getiDex();
            case INT -> e.getiInt();
            case LUK -> e.getiLuk();
            case ATT -> e.getiPad();
            case MATT -> e.getiMad();
            case DEF -> e.getiPDD();
            case HP -> e.getiMaxHp();
            case MP -> e.getiMaxMp();
            default -> throw new IllegalArgumentException(stat + " isn't a scroll stat");
        };
    }

    private static void setScroll(Equip e, Stat stat, int value) {
        short s = (short) value;
        switch (stat) {
            case STR -> e.setiStr(s);
            case DEX -> e.setiDex(s);
            case INT -> e.setiInt(s);
            case LUK -> e.setiLuk(s);
            case ATT -> e.setiPad(s);
            case MATT -> e.setiMad(s);
            case DEF -> e.setiPDD(s);
            case HP -> e.setiMaxHp(value);
            case MP -> e.setiMaxMp(s);
            default -> throw new IllegalArgumentException(stat + " isn't a scroll stat");
        }
    }
}

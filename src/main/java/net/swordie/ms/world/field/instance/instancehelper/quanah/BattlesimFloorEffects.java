package net.swordie.ms.world.field.instance.instancehelper.quanah;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.packet.BattlesimPacket;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.SkillData;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * A battle floor's environment, as the one GMS v272 run shows it: the floor record's mainEffect, effectCount and
 * subEffect (69482: 1/1/0 on floor 1, 3/2/6 on floor 3, 6/2/4 on floor 4, none on the console's and the boss floor),
 * the effects' skills shown on the bar while the floor lasts, Hardship Adjustment (80013313) at a level more on each
 * floor against the player (1 on floor 3, 2 on floor 4), Blood for Blood's damage taken and Protective Shield's x% of
 * max HP. Which effects a floor gets is not known: the first battle floor takes a main effect, the later ones a main
 * and a sub, each at random (unconfirmed).
 */
final class BattlesimFloorEffects {

    static final int BLOOD_FOR_BLOOD = 80013310;
    static final int PROTECTIVE_SHIELD = 80013309;
    static final int POTION_RESISTANCE = 80013312;
    static final int HARDSHIP = 80013313;
    private static final int FULL_PERCENT = 100;

    record FieldEffect(boolean main, int id, boolean forPlayer, int skill) {
    }

    private static final Supplier<List<FieldEffect>> EFFECTS = DataTable.cached("battlesim-floor-effects",
            t -> t.rows().stream().map(r -> new FieldEffect("main".equals(r.str("kind")), r.i("id"),
                    r.i("positive") != 0, r.i("skill"))).toList());

    private FieldEffect main;
    private FieldEffect sub;
    private int harmfulFloors;
    private final List<Held> held = new ArrayList<>();

    private record Held(CharacterTemporaryStat stat, Option option) {
    }

    void roll(boolean firstBattleFloor) {
        set(pick(true), firstBattleFloor ? 0 : pick(false));
    }

    private static int pick(boolean mainEffect) {
        List<FieldEffect> pool = EFFECTS.get().stream().filter(e -> e.main() == mainEffect).toList();
        return pool.isEmpty() ? 0 : pool.get(ThreadLocalRandom.current().nextInt(pool.size())).id();
    }

    void set(int mainId, int subId) {
        main = find(true, mainId);
        sub = find(false, subId);
    }

    private static FieldEffect find(boolean mainEffect, int id) {
        return EFFECTS.get().stream().filter(e -> e.main() == mainEffect && e.id() == id).findFirst().orElse(null);
    }

    int mainEffect() {
        return main == null ? 0 : main.id();
    }

    int subEffect() {
        return sub == null ? 0 : sub.id();
    }

    int effectCount() {
        return (main == null ? 0 : 1) + (sub == null ? 0 : 1);
    }

    boolean has(int skill) {
        return main != null && main.skill() == skill || sub != null && sub.skill() == skill;
    }

    /** Entering the floor, after its record: the shield, the bar's skills, Hardship Adjustment, Blood for Blood. */
    void apply(Char chr, BattlesimBar bar, int barId) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (has(PROTECTIVE_SHIELD)) {
            hold(tsm, CharacterTemporaryStat.IndieProtectiveShield, PROTECTIVE_SHIELD,
                    (int) ((long) chr.getMaxHP() * value(PROTECTIVE_SHIELD, SkillStat.x) / FULL_PERCENT));
            tsm.sendSetStatPacket();
        }
        for (FieldEffect e : new FieldEffect[]{main, sub}) {
            if (e != null && e.skill() != 0) {
                chr.write(BattlesimPacket.skillBarRecords(barId, bar.set(e.skill(), BattlesimPacket.SHOWN)));
            }
        }
        if (main != null && !main.forPlayer() || sub != null && !sub.forPlayer()) {
            SkillInfo si = SkillData.getSkillInfoById(HARDSHIP);
            harmfulFloors = Math.min(harmfulFloors + 1, si == null ? harmfulFloors + 1 : si.getMaxLevel());
            chr.write(BattlesimPacket.skillBarRecords(barId, bar.set(HARDSHIP, harmfulFloors)));
        }
        if (has(BLOOD_FOR_BLOOD) && (long) chr.getHP() * FULL_PERCENT
                >= (long) chr.getMaxHP() * value(BLOOD_FOR_BLOOD, SkillStat.z)) {
            hold(tsm, CharacterTemporaryStat.IndieHitDamageInclHPR, BLOOD_FOR_BLOOD, value(BLOOD_FOR_BLOOD, SkillStat.x));
            tsm.sendSetStatPacket();
        }
    }

    /** Leaving the floor: its skills off the bar, then its stats. */
    void leave(Char chr, BattlesimBar bar, int barId) {
        for (FieldEffect e : new FieldEffect[]{main, sub}) {
            if (e != null && e.skill() != 0 && bar.state(e.skill()) > 0) {
                chr.write(BattlesimPacket.skillBarRecords(barId, bar.set(e.skill(), 0)));
            }
        }
        if (bar.state(HARDSHIP) > 0) {
            chr.write(BattlesimPacket.skillBarRecords(barId, bar.set(HARDSHIP, 0)));
        }
        removeStats(chr);
    }

    void clearFloor() {
        main = null;
        sub = null;
    }

    void reset(Char chr) {
        removeStats(chr);
        clearFloor();
        harmfulFloors = 0;
    }

    /** Potion Resistance: the run's potions heal x% less (Skill.wz 80013312 x = 50, "Halves recovery"). */
    int potionPercent(int percent) {
        return has(POTION_RESISTANCE) ? percent * (FULL_PERCENT - value(POTION_RESISTANCE, SkillStat.x)) / FULL_PERCENT
                : percent;
    }

    private void hold(TemporaryStatManager tsm, CharacterTemporaryStat stat, int skill, int value) {
        if (value <= 0) {
            return;
        }
        Option o = new Option(value, skill, Integer.MAX_VALUE);
        o.setInMillis(true);
        tsm.putCharacterStatValue(stat, o, true);
        held.add(new Held(stat, o));
    }

    private void removeStats(Char chr) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (held.isEmpty()) {
            return;
        }
        for (Held h : held) {
            if (tsm.hasStatBySkillId(h.option().rOption)) {
                tsm.removeIndieStat(h.stat(), h.option());
            }
        }
        held.clear();
        tsm.sendResetStatPacket();
    }

    private static int value(int skill, SkillStat stat) {
        return BattlesimProgramEffects.value(skill, stat, 1);
    }
}

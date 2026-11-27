package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.SkillData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Astra Infusion (Skill.wz 800040 80004098): a Demon's Astra Force Shield (astra-shield-skills.tsv) holds the skill
 * while worn, and the skill is a toggle: Final Damage +x%, and damage taken +v2% for a Demon Slayer or +v% for a
 * Demon Avenger (String.wz). The shield items carry no skill node, so how the skill is handed out is inferred (INFERRED): the skill is kept while a shield is worn and dropped, with its buff, when it comes off.
 */
public final class AstraInfusion {
    public static final int SKILL = 80004098;

    private static final Supplier<Map<Integer, Integer>> TABLE = DataTable.cached("astra-shield-skills", t -> {
        Map<Integer, Integer> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            m.put(r.i("item"), r.i("skill"));
        }
        return m;
    });

    private AstraInfusion() {
    }

    /** Whether this item is an Astra Force Shield. */
    public static boolean isShield(int itemId) {
        return TABLE.get().containsKey(itemId);
    }

    /** Whether any of the worn items is an Astra Force Shield. */
    public static boolean worn(Iterable<? extends Item> worn) {
        for (Item item : worn) {
            if (isShield(item.getItemId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Gives the skill while a shield is worn and takes it (and the buff) when none is, in one skill update. Call it
     * after an equip, after an unequip and on field entry (a relog).
     */
    public static void sync(Char chr) {
        boolean wanted = worn(new ArrayList<Item>(chr.getEquippedInventory().getItems()));
        Skill have = chr.getSkill(SKILL);
        if (wanted) {
            if (have == null || have.getCurrentLevel() != 1) {
                Skill skill = SkillData.getSkillDeepCopyById(SKILL);
                if (skill != null) {
                    skill.setCurrentLevel(1);
                    chr.addSkill(skill);
                    chr.write(WvsContext.changeSkillRecordResult(List.of(skill), true, false, false, false));
                }
            }
        } else if (have != null) {
            chr.removeSkill(SKILL);
            have.setCurrentLevel(-1); // the client drops it from its window without a channel change
            chr.getTemporaryStatManager().removeStatsBySkill(SKILL);
            chr.write(WvsContext.changeSkillRecordResult(List.of(have), true, false, false, false));
        }
    }

    /**
     * The skill key: switches the buff on, or off when it is on. No time runs out (a toggle). The damage taken is
     * IndieDamReduceR with a negative value.
     *
     * @return false when the character has no shield worn
     */
    public static boolean toggle(Char chr, TemporaryStatManager tsm, int slv) {
        if (chr.getSkill(SKILL) == null) {
            return false;
        }
        if (tsm.hasStatBySkillId(SKILL)) {
            tsm.removeStatsBySkill(SKILL);
            tsm.sendResetStatPacket();
            return true;
        }
        SkillInfo si = SkillData.getSkillInfoById(SKILL);
        int taken = si.getValue(JobConstants.isDemonAvenger(chr.getJob()) ? SkillStat.v : SkillStat.v2, slv);
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndiePMdR, new Option(si.getValue(SkillStat.x, slv), SKILL, 0), true);
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndieDamReduceR, new Option(-taken, SKILL, 0), true);
        tsm.sendSetStatPacket();
        return true;
    }
}

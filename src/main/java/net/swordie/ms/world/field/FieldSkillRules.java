package net.swordie.ms.world.field;

import net.swordie.ms.client.character.AstraInfusion;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.world.field.instance.Instance;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

/**
 * GMS v272 field rules for some skills: Erda Shower and Erda Fountain can't be used in boss battle maps (nor Astra Infusion), Mu Lung Dojo
 * or Sharenian Culvert (resources/data/erda-blocked-fields.tsv), and summons don't attack in Boss Reward Rooms
 * (Map.wz rewardMap, resources/data/boss-reward-fields.tsv).
 */
public final class FieldSkillRules {

    private static final Supplier<Set<Integer>> ERDA_BLOCKED = DataTable.cached("erda-blocked-fields", FieldSkillRules::fields);
    private static final Supplier<Set<Integer>> REWARD_ROOMS = DataTable.cached("boss-reward-fields", FieldSkillRules::fields);

    private FieldSkillRules() {
    }

    private static Set<Integer> fields(DataTable table) {
        Set<Integer> fields = new HashSet<>();
        for (DataTable.Row r : table.rows()) {
            fields.add(r.i("field"));
        }
        return fields;
    }

    public static boolean isErdaSkill(int skillId) {
        return skillId == Job.ERDA_SHOWER || skillId == Job.ERDA_FOUNTAIN;
    }

    /** A boss battle (a field of a boss run), a Mu Lung Dojo floor or a Sharenian Culvert map. */
    public static boolean blocksErda(Field field) {
        if (field == null) {
            return false;
        }
        if (ERDA_BLOCKED.get().contains(field.getId())) {
            return true;
        }
        Instance instance = field.getInstance();
        return instance != null && instance.isBossRun();
    }

    public static boolean refusesSkill(Field field, int skillId) {
        return (isErdaSkill(skillId) || skillId == AstraInfusion.SKILL) && blocksErda(field);
    }

    public static boolean isBossRewardRoom(int fieldId) {
        return REWARD_ROOMS.get().contains(fieldId);
    }

    /** An attack that deals no damage here: an Erda skill where it's refused, or a summon's in a Boss Reward Room. */
    public static boolean dropsAttack(Field field, AttackInfo attackInfo) {
        if (field == null) {
            return false;
        }
        boolean summon = attackInfo.attackHeader == OutHeader.SUMMONED_ATTACK;
        return summon && isBossRewardRoom(field.getId()) || refusesSkill(field, attackInfo.skillId);
    }
}

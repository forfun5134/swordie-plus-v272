package net.swordie.ms.world.field;

import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.world.field.instance.Instance;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

import java.util.HashSet;
import java.util.Set;

/**
 * GMS v272 patch notes: Erda Shower (and Erda Fountain since v271) can't be used in boss battle maps, Mu Lung Dojo or
 * Sharenian Culvert; summons don't attack in Boss Reward Rooms (Map.wz info rewardMap = 1).
 */
public class FieldSkillRulesTest {

    private static final int HENESYS = 100000000;
    private static final int DOJO_FLOOR = 925070100;
    private static final int CULVERT_WATERWAY = 940600100;
    private static final int LUCID_REWARD_ROOM = 450004300;

    private static Field field(int id, Boolean bossRun) {
        Field field = Mockito.mock(Field.class);
        Mockito.when(field.getId()).thenReturn(id);
        if (bossRun != null) {
            Instance instance = Mockito.mock(Instance.class);
            Mockito.when(instance.isBossRun()).thenReturn(bossRun);
            Mockito.when(field.getInstance()).thenReturn(instance);
        }
        return field;
    }

    private static AttackInfo attack(int skillId, OutHeader header) {
        AttackInfo ai = new AttackInfo();
        ai.skillId = skillId;
        ai.attackHeader = header;
        return ai;
    }

    @Test
    public void erdaSkillsAreRefusedInABossRun() {
        Field boss = field(HENESYS + 1, true);
        Assert.assertTrue(FieldSkillRules.refusesSkill(boss, Job.ERDA_SHOWER));
        Assert.assertTrue(FieldSkillRules.refusesSkill(boss, Job.ERDA_FOUNTAIN));
        Assert.assertFalse(FieldSkillRules.refusesSkill(boss, Job.ERDA_NOVA));
    }

    @Test
    public void erdaSkillsWorkInHuntingMapsAndOtherInstances() {
        Assert.assertFalse(FieldSkillRules.refusesSkill(field(HENESYS, null), Job.ERDA_SHOWER));
        Assert.assertFalse(FieldSkillRules.refusesSkill(field(HENESYS, false), Job.ERDA_FOUNTAIN));
        Assert.assertFalse(FieldSkillRules.refusesSkill(null, Job.ERDA_SHOWER));
    }

    @Test
    public void erdaSkillsAreRefusedInTheDojoAndTheCulvert() {
        Assert.assertTrue(FieldSkillRules.refusesSkill(field(DOJO_FLOOR, null), Job.ERDA_SHOWER));
        Assert.assertTrue(FieldSkillRules.refusesSkill(field(CULVERT_WATERWAY, false), Job.ERDA_FOUNTAIN));
    }

    @Test
    public void anErdaShowerAttackIsDroppedWhereItIsRefused() {
        Assert.assertTrue(FieldSkillRules.dropsAttack(field(DOJO_FLOOR, null), attack(Job.ERDA_SHOWER, OutHeader.REMOTE_MELEE_ATTACK)));
        Assert.assertTrue(FieldSkillRules.dropsAttack(field(HENESYS, true), attack(Job.ERDA_FOUNTAIN, OutHeader.SUMMONED_ATTACK)));
        Assert.assertFalse(FieldSkillRules.dropsAttack(field(HENESYS, null), attack(Job.ERDA_SHOWER, OutHeader.REMOTE_MELEE_ATTACK)));
    }

    @Test
    public void summonsDoNotAttackInABossRewardRoom() {
        Field room = field(LUCID_REWARD_ROOM, true);
        Assert.assertTrue(FieldSkillRules.isBossRewardRoom(LUCID_REWARD_ROOM));
        Assert.assertTrue(FieldSkillRules.dropsAttack(room, attack(1, OutHeader.SUMMONED_ATTACK)));
        Assert.assertFalse(FieldSkillRules.dropsAttack(room, attack(1, OutHeader.REMOTE_MELEE_ATTACK)));
        Assert.assertFalse(FieldSkillRules.dropsAttack(field(HENESYS, null), attack(1, OutHeader.SUMMONED_ATTACK)));
    }

    @Test
    public void everyRowIsAMapId() {
        for (String table : new String[]{"erda-blocked-fields", "boss-reward-fields"}) {
            Set<Integer> seen = new HashSet<>();
            for (var r : DataTable.read(table).rows()) {
                Assert.assertTrue(table + " line " + r.line(), r.i("field") > 0);
                Assert.assertTrue(table + " duplicate at line " + r.line(), seen.add(r.i("field")));
            }
            Assert.assertFalse(table, seen.isEmpty());
        }
    }
}

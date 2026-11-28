package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.ToggleSkillMemory;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.FieldSkillRules;
import net.swordie.ms.world.field.instance.Instance;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Astra Force Shields give Astra Infusion while worn; the skill key toggles its buff. */
public class AstraInfusionTest {
    private final List<Skill> skills = new ArrayList<>();
    private final List<Equip> worn = new ArrayList<>();
    private Char chr;

    private void setUp(MockedStatic<SkillData> data) {
        data.when(() -> SkillData.getSkillDeepCopyById(anyInt())).thenAnswer(i -> {
            Skill s = new Skill();
            s.setSkillId(i.getArgument(0));
            return s;
        });
        chr = mock(Char.class);
        Inventory inv = mock(Inventory.class);
        when(inv.getItems()).thenAnswer(i -> new ArrayList<>(worn));
        when(chr.getEquippedInventory()).thenReturn(inv);
        when(chr.getTemporaryStatManager()).thenReturn(mock(TemporaryStatManager.class));
        when(chr.getSkill(anyInt())).thenAnswer(i -> skills.stream()
                .filter(s -> s.getSkillId() == (int) i.getArgument(0)).findFirst().orElse(null));
        doAnswer(i -> skills.add(i.getArgument(0))).when(chr).addSkill(any(Skill.class));
        doAnswer(i -> skills.removeIf(s -> s.getSkillId() == (int) i.getArgument(0))).when(chr).removeSkill(anyInt());
    }

    private static Equip equip(int id) {
        Equip e = new Equip();
        e.setItemId(id);
        return e;
    }

    @Test
    public void everyAstraForceShieldGivesTheSkillAndTakesItAway() {
        for (int id = 1099023; id <= 1099034; id++) {
            try (MockedStatic<SkillData> data = mockStatic(SkillData.class)) {
                setUp(data);
                worn.add(equip(id));
                AstraInfusion.sync(chr);
                Assert.assertTrue("worn " + id, skills.size() == 1 && skills.get(0).getSkillId() == AstraInfusion.SKILL
                        && skills.get(0).getCurrentLevel() == 1);
                AstraInfusion.sync(chr); // relog: nothing changes
                Assert.assertEquals(1, skills.size());
                worn.clear();
                AstraInfusion.sync(chr);
                Assert.assertTrue("off " + id, skills.isEmpty());
                verify(chr).removeSkill(AstraInfusion.SKILL);
            }
        }
    }

    @Test
    public void otherShieldsGiveNothing() {
        Assert.assertFalse(AstraInfusion.isShield(1099022)); // Demon Aegis of an older line
        Assert.assertFalse(AstraInfusion.isShield(1099035));
        Assert.assertFalse(AstraInfusion.isShield(1302000));
        try (MockedStatic<SkillData> data = mockStatic(SkillData.class)) {
            setUp(data);
            worn.add(equip(1099022));
            AstraInfusion.sync(chr);
            Assert.assertTrue(skills.isEmpty());
        }
    }

    @Test
    public void toggleNeedsTheSkillAndSwitchesTheBuffOnAndOff() {
        try (MockedStatic<SkillData> data = mockStatic(SkillData.class)) {
            setUp(data);
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            Assert.assertFalse(AstraInfusion.toggle(chr, tsm, 1));
            verify(tsm, never()).sendSetStatPacket();
            skills.add(new Skill() {{ setSkillId(AstraInfusion.SKILL); }});
            SkillInfo si = mock(SkillInfo.class);
            when(si.getValue(SkillStat.x, 1)).thenReturn(10);
            when(si.getValue(SkillStat.v, 1)).thenReturn(25);
            when(si.getValue(SkillStat.v2, 1)).thenReturn(8);
            data.when(() -> SkillData.getSkillInfoById(AstraInfusion.SKILL)).thenReturn(si);
            when(chr.getJob()).thenReturn((short) 3112);
            Assert.assertTrue(AstraInfusion.toggle(chr, tsm, 1));
            verify(tsm).putCharacterStatValue(eq(CharacterTemporaryStat.IndiePMdR), argThat(o -> o.nOption == 10 && o.tOption == 0), eq(true));
            verify(tsm).putCharacterStatValue(eq(CharacterTemporaryStat.IndieDamReduceR), argThat(o -> o.nOption == -8), eq(true));
            when(tsm.hasStatBySkillId(AstraInfusion.SKILL)).thenReturn(true);
            Assert.assertTrue(AstraInfusion.toggle(chr, tsm, 1));
            verify(tsm).removeStatsBySkill(AstraInfusion.SKILL);
        }
    }

    @Test
    public void anAvengerTakesTheLargerDamageIncrease() {
        try (MockedStatic<SkillData> data = mockStatic(SkillData.class)) {
            setUp(data);
            skills.add(new Skill() {{ setSkillId(AstraInfusion.SKILL); }});
            SkillInfo si = mock(SkillInfo.class);
            when(si.getValue(SkillStat.v, 1)).thenReturn(25);
            when(si.getValue(SkillStat.v2, 1)).thenReturn(8);
            data.when(() -> SkillData.getSkillInfoById(AstraInfusion.SKILL)).thenReturn(si);
            when(chr.getJob()).thenReturn((short) 3122);
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            AstraInfusion.toggle(chr, tsm, 1);
            verify(tsm).putCharacterStatValue(eq(CharacterTemporaryStat.IndieDamReduceR), argThat(o -> o.nOption == -25), eq(true));
        }
    }

    @Test
    public void bossMapsRefuseTheToggleAndTheKeepListHoldsIt() {
        Field boss = mock(Field.class);
        Instance inst = mock(Instance.class);
        when(boss.getInstance()).thenReturn(inst);
        when(inst.isBossRun()).thenReturn(true);
        Assert.assertTrue(FieldSkillRules.refusesSkill(boss, AstraInfusion.SKILL));
        Assert.assertFalse(FieldSkillRules.refusesSkill(mock(Field.class), AstraInfusion.SKILL));
        Assert.assertTrue(ToggleSkillMemory.rows().containsKey(AstraInfusion.SKILL));
        Assert.assertEquals(ToggleSkillMemory.Store.tsm, ToggleSkillMemory.rows().get(AstraInfusion.SKILL).store());
    }
}

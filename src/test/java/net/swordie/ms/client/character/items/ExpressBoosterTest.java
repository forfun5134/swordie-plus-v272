package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.life.mob.ForcedMobStat;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.MobGen;
import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Express Booster (2831482): ten Searing Flame Monsters for 100 seconds at Lv. 260+ (Zero: Story Quest Act 2). */
public class ExpressBoosterTest {

    private static final int EXPRESS_BOOSTER = 2831482;
    private static final int SEARING_FLAME = 9834700;
    private static final int FLAME_MONSTER = 9834331;
    private static final int BURNING_FIELD_MAP_ID = 450016100;
    private static final long MOB_BASE_EXP = 100_000L;
    private static final int LEVEL_EXP_RATE = 2;
    private static final int BURNING_BONUS_PERCENT = 100;
    private static final int LEVEL_260 = 260;

    @Test
    public void recognizesExpressAndVipBoosters() {
        assertTrue(VipBooster.isBooster(EXPRESS_BOOSTER));
        assertTrue(VipBooster.isExpressBooster(EXPRESS_BOOSTER));
        assertTrue(VipBooster.isBooster(2637168));
        assertTrue(VipBooster.isBooster(2639826));
        assertFalse(VipBooster.isExpressBooster(2637168));
        assertFalse(VipBooster.isBooster(2000000));
        assertTrue(VipBooster.ignoresExpBuff(SEARING_FLAME));
        assertFalse(VipBooster.ignoresExpBuff(9834331));
    }

    @Test
    public void spawnsTenSearingFlameMonstersFor100Seconds() {
        Char chr = mock(Char.class);
        Field field = mock(Field.class);
        Mob mob = mock(Mob.class);
        ForcedMobStat forced = mock(ForcedMobStat.class);
        huntingField(field, false, 260);
        when(chr.getField()).thenReturn(field);
        when(chr.getLevel()).thenReturn((short) 265);
        when(chr.getPosition()).thenReturn(new Position(100, 200));
        when(field.getMobs()).thenReturn(Collections.emptySet());
        when(field.spawnMob(eq(SEARING_FLAME), anyInt(), eq(200), eq(false), eq(0L))).thenReturn(mob);
        when(mob.getForcedMobStat()).thenReturn(forced);

        assertNull(VipBooster.use(chr, EXPRESS_BOOSTER));

        verify(field, times(10)).spawnMob(eq(SEARING_FLAME), anyInt(), eq(200), eq(false), eq(0L));
        verify(forced, times(10)).setLevel(265);
        verify(forced, times(10)).setExp(GameConstants.charExp[265] / 500);
        verify(field, times(10)).addLifeForTime(eq(mob), eq(100_000));
    }

    @Test
    public void refusesUnderLevel260AndIncompleteZeroAct2() {
        Char chr = mock(Char.class);
        Field field = mock(Field.class);
        huntingField(field, false, 260);
        when(chr.getField()).thenReturn(field);
        when(chr.getLevel()).thenReturn((short) 259);

        assertEquals("Only characters at Lv. 260 or higher can use this.", VipBooster.use(chr, EXPRESS_BOOSTER));

        when(chr.getLevel()).thenReturn((short) 260);
        when(chr.getJob()).thenReturn((short) JobConstants.JobEnum.ZERO_4.getJobId());
        QuestManager qm = mock(QuestManager.class);
        when(chr.getQuestManager()).thenReturn(qm);
        when(qm.hasQuestCompleted(QuestConstants.ZERO_LAST_QUEST)).thenReturn(false);

        assertEquals("Zero characters can only use this after completing Story Quest Act 2.",
                VipBooster.use(chr, EXPRESS_BOOSTER));
        verify(field, never()).spawnMob(anyInt(), anyInt(), anyInt(), eq(false), eq(0L));

        when(qm.hasQuestCompleted(QuestConstants.ZERO_LAST_QUEST)).thenReturn(true);
        Mob mob = mock(Mob.class);
        when(mob.getForcedMobStat()).thenReturn(mock(ForcedMobStat.class));
        when(chr.getPosition()).thenReturn(new Position(0, 0));
        when(field.getMobs()).thenReturn(Collections.emptySet());
        when(field.spawnMob(eq(SEARING_FLAME), anyInt(), anyInt(), eq(false), eq(0L))).thenReturn(mob);

        assertNull(VipBooster.use(chr, EXPRESS_BOOSTER));
    }

    @Test
    public void refusesTownOutOfRangeFieldAndActiveBooster() {
        Char chr = mock(Char.class);
        Field field = mock(Field.class);
        huntingField(field, true, 260);
        when(chr.getField()).thenReturn(field);
        when(chr.getLevel()).thenReturn((short) 260);
        assertEquals("This can only be used in a field where monsters appear.",
                VipBooster.use(chr, EXPRESS_BOOSTER));

        huntingField(field, false, 150);
        assertEquals("This can only be used in a field with monsters near your level.",
                VipBooster.use(chr, EXPRESS_BOOSTER));

        huntingField(field, false, 260);
        Mob existing = mock(Mob.class);
        when(existing.getTemplateId()).thenReturn(SEARING_FLAME);
        when(field.getMobs()).thenReturn(Set.of(existing));
        assertEquals("The Searing Flame Monsters are already summoned here.",
                VipBooster.use(chr, EXPRESS_BOOSTER));
        verify(field, never()).spawnMob(anyInt(), anyInt(), anyInt(), eq(false), eq(0L));
    }

    @Test
    public void consumeScriptConsumesOneOnSuccessAndSaysReasonOnRefusal() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = mock(Char.class);
        when(chr.getLevel()).thenReturn((short) 250);

        runScript(sm, chr);
        verify(sm, never()).consumeItem();
        verify(sm).sendSayOkay("Only characters at Lv. 260 or higher can use this.");

        Field field = mock(Field.class);
        huntingField(field, false, 260);
        when(chr.getLevel()).thenReturn((short) 260);
        when(chr.getField()).thenReturn(field);
        when(chr.getPosition()).thenReturn(new Position(0, 0));
        when(field.getMobs()).thenReturn(Collections.emptySet());
        Mob mob = mock(Mob.class);
        when(mob.getForcedMobStat()).thenReturn(mock(ForcedMobStat.class));
        when(field.spawnMob(eq(SEARING_FLAME), anyInt(), anyInt(), eq(false), eq(0L))).thenReturn(mob);

        runScript(sm, chr);
        verify(sm, times(1)).consumeItem();
        verify(sm, times(1)).sendSayOkay(anyString());
    }

    @Test
    public void searingFlameSoloKillIgnoresExpBuffs() {
        Field field = burningField();

        Char soloFlameChar = mockHunter(field, null);
        Mob searingFlame = boosterMob(SEARING_FLAME, field);
        searingFlame.getDamageDone().put(soloFlameChar, 1L);
        searingFlame.distributeExp();

        verify(soloFlameChar).addExactExp(MOB_BASE_EXP * LEVEL_EXP_RATE, true);
        verify(soloFlameChar, never()).addExp(anyLong(), any());

        Char normalChar = mockHunter(field, null);
        Mob normalFlame = boosterMob(FLAME_MONSTER, field);
        normalFlame.getDamageDone().put(normalChar, 1L);
        normalFlame.distributeExp();

        verify(normalChar).addExp(eq(MOB_BASE_EXP * LEVEL_EXP_RATE * 2), any());
        verify(normalChar, never()).addExactExp(anyLong(), anyBoolean());
    }

    @Test
    public void searingFlamePartyKillIgnoresExpBuffs() {
        Field field = burningField();

        Party searingParty = mock(Party.class);
        Char searingAttacker = mockHunter(field, searingParty);
        Char searingLeecher = mockHunter(field, searingParty);
        when(searingParty.getOnlineChars()).thenReturn(List.of(searingAttacker, searingLeecher));
        when(searingParty.getAvgPartyLevel(any())).thenReturn(LEVEL_260);
        when(searingAttacker.isInSameField(searingLeecher)).thenReturn(true);

        Mob searingFlame = boosterMob(SEARING_FLAME, field);
        searingFlame.getDamageDone().put(searingAttacker, 1L);
        searingFlame.distributeExp();

        verify(searingAttacker).addExactExp(MOB_BASE_EXP * LEVEL_EXP_RATE, true);
        verify(searingAttacker).addExactExp(MOB_BASE_EXP * LEVEL_EXP_RATE / 4, true);
        verify(searingLeecher).addExactExp((MOB_BASE_EXP * 4 / 5) * LEVEL_EXP_RATE / 4, true);
        verify(searingAttacker, never()).addExp(anyLong(), any());
        verify(searingLeecher, never()).addExp(anyLong(), any());

        Party normalParty = mock(Party.class);
        Char normalAttacker = mockHunter(field, normalParty);
        Char normalLeecher = mockHunter(field, normalParty);
        when(normalParty.getOnlineChars()).thenReturn(List.of(normalAttacker, normalLeecher));
        when(normalParty.getAvgPartyLevel(any())).thenReturn(LEVEL_260);
        when(normalAttacker.isInSameField(normalLeecher)).thenReturn(true);

        Mob normalFlame = boosterMob(FLAME_MONSTER, field);
        normalFlame.getDamageDone().put(normalAttacker, 1L);
        normalFlame.distributeExp();

        verify(normalAttacker).addExp(eq(MOB_BASE_EXP * LEVEL_EXP_RATE * 2), any());
        verify(normalAttacker).addExp(eq(MOB_BASE_EXP * LEVEL_EXP_RATE / 2), any());
        verify(normalLeecher).addExp(eq((MOB_BASE_EXP * 4 / 5) * LEVEL_EXP_RATE / 2), any());
        verify(normalAttacker, never()).addExactExp(anyLong(), anyBoolean());
        verify(normalLeecher, never()).addExactExp(anyLong(), anyBoolean());
    }

    private static Field burningField() {
        Field field = mock(Field.class);
        when(field.getId()).thenReturn(BURNING_FIELD_MAP_ID);
        when(field.getBurningFieldLevel()).thenReturn(10);
        when(field.getBonusExpByBurningFieldLevel()).thenReturn(BURNING_BONUS_PERCENT);
        return field;
    }

    private static Mob boosterMob(int templateId, Field field) {
        Mob mob = spy(new Mob(templateId));
        doReturn(false).when(mob).isBoss();
        mob.getForcedMobStat().setLevel(LEVEL_260);
        mob.getForcedMobStat().setExp(MOB_BASE_EXP);
        mob.setField(field);
        return mob;
    }

    private static Char mockHunter(Field field, Party party) {
        Char chr = mock(Char.class);
        when(chr.getField()).thenReturn(field);
        when(chr.getLevel()).thenReturn((short) LEVEL_260);
        when(chr.getCurrentLevelExpRate()).thenReturn(LEVEL_EXP_RATE);
        when(chr.getQuestManager()).thenReturn(mock(QuestManager.class));
        when(chr.getParty()).thenReturn(party);
        return chr;
    }

    private static void runScript(ScriptManagerImpl sm, Char chr) {
        try (PythonInterpreter py = new PythonInterpreter()) {
            py.set("sm", sm);
            py.set("chr", chr);
            py.set("parentID", EXPRESS_BOOSTER);
            py.execfile("scripts/item/consume_2831482.py");
        }
    }

    private static void huntingField(Field field, boolean town, int avgMobLevel) {
        FieldInfo info = mock(FieldInfo.class);
        when(info.isTown()).thenReturn(town);
        when(info.getAverageMobLevel()).thenReturn(avgMobLevel);
        when(field.getInfo()).thenReturn(info);
        when(field.isChannelField()).thenReturn(true);
        when(field.getMobGens()).thenReturn(Set.of(mock(MobGen.class)));
    }
}

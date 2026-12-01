package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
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
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Express Booster (2831482): ten Searing Flame Monsters for 100 seconds at Lv. 260+ (Zero: Story Quest Act 2). */
public class ExpressBoosterTest {

    private static final int EXPRESS_BOOSTER = 2831482;
    private static final int SEARING_FLAME = 9834700;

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

package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.life.mob.ForcedMobStat;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.MobGen;
import org.junit.Test;

import java.util.Collections;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** VIP Booster: ten Flame Monsters, each with a level-scaled share of EXP, removed after 100 seconds. */
public class VipBoosterTest {

    @Test
    public void spawnsTenFlameMonstersWithLevelScaledExp() {
        Char chr = mock(Char.class);
        Field field = mock(Field.class);
        Mob mob = mock(Mob.class);
        ForcedMobStat forced = mock(ForcedMobStat.class);
        huntingField(field, false);
        when(chr.getField()).thenReturn(field);
        when(chr.getLevel()).thenReturn((short) 260);
        when(chr.getPosition()).thenReturn(new Position(0, 0));
        when(field.getMobs()).thenReturn(Collections.emptySet());
        when(field.spawnMob(anyInt(), anyInt(), anyInt(), eq(false), eq(0L))).thenReturn(mob);
        when(mob.getForcedMobStat()).thenReturn(forced);

        assertNull(VipBooster.use(chr));

        verify(field, times(10)).spawnMob(anyInt(), anyInt(), anyInt(), eq(false), eq(0L));
        verify(forced, times(10)).setLevel(260);
        verify(forced, times(10)).setExp(GameConstants.charExp[260] / 500);
        verify(field, times(10)).addLifeForTime(eq(mob), eq(100_000));
    }

    @Test
    public void refusesWhenFlameMonstersAreAlreadyThere() {
        Char chr = mock(Char.class);
        Field field = mock(Field.class);
        Mob existing = mock(Mob.class);
        huntingField(field, false);
        when(chr.getField()).thenReturn(field);
        when(chr.getLevel()).thenReturn((short) 200);
        when(field.getMobs()).thenReturn(Set.of(existing));
        when(existing.getTemplateId()).thenReturn(9834331);

        assertEquals("The Flame Monsters are already summoned here.", VipBooster.use(chr));
        verify(field, never()).spawnMob(anyInt(), anyInt(), anyInt(), eq(false), eq(0L));
    }

    @Test
    public void refusesUnderLevel101AndInTowns() {
        Char chr = mock(Char.class);
        Field field = mock(Field.class);
        huntingField(field, true);
        when(chr.getField()).thenReturn(field);
        when(chr.getLevel()).thenReturn((short) 100);
        assertEquals("Only characters at Lv. 101 or higher can use this.", VipBooster.use(chr));

        when(chr.getLevel()).thenReturn((short) 200);
        assertEquals("This can only be used in a field where monsters appear.", VipBooster.use(chr));
        verify(field, never()).spawnMob(anyInt(), anyInt(), anyInt(), eq(false), eq(0L));
    }

    private static void huntingField(Field field, boolean town) {
        FieldInfo info = mock(FieldInfo.class);
        when(info.isTown()).thenReturn(town);
        when(field.getInfo()).thenReturn(info);
        when(field.isChannelField()).thenReturn(true);
        when(field.getMobGens()).thenReturn(Set.of(mock(MobGen.class)));
    }
}

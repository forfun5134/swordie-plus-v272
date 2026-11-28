package net.swordie.ms.client.jobs.adventurer.archer;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.swordie.ms.enums.UserEffectType;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.QuiverCatridge;
import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** The Bowmaster bug reports: Speed Mirage reach, Quiver Cartridge icon, Fury of the Wild with no bird. */
public class BowMasterReportFixesTest {

    private static Mob mob(long hp) {
        Mob mob = mock(Mob.class);
        when(mob.getHp()).thenReturn(hp);
        return mob;
    }

    @Test
    public void speedMirageShootsTheHitMonsterFirstThenTheOthersInRange() {
        Mob hit = mob(100), other1 = mob(100), other2 = mob(100), dead = mob(0);
        List<Mob> targets = BowMaster.speedMirageTargets(hit, List.of(other1, hit, dead, other2));
        assertEquals(hit, targets.get(0));
        assertEquals(3, targets.size());
        assertEquals(Set.of(hit, other1, other2), new HashSet<>(targets));
    }

    @Test
    public void speedMirageStillFiresWhenTheHitMonsterDiedButOthersAreInRange() {
        Mob other = mob(100);
        assertEquals(List.of(other), BowMaster.speedMirageTargets(null, List.of(other)));
        assertTrue(BowMaster.speedMirageTargets(null, List.of()).isEmpty());
    }

    @Test
    public void theFirstAttackLoadsMagicArrowsWithTheIcon() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        when(chr.hasSkill(BowMaster.QUIVER_CARTRIDGE)).thenReturn(true);
        new BowMaster(chr).loadQuiverCartridge(tsm);
        ArgumentCaptor<Option> put = ArgumentCaptor.forClass(Option.class);
        verify(tsm).putCharacterStatValue(eq(QuiverCatridge), put.capture());
        assertEquals(1, put.getValue().nOption);
        assertEquals(BowMaster.QUIVER_CARTRIDGE, put.getValue().rOption);
    }

    @Test
    public void theHexaCartridgeIsLoadedWhenLearned() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        when(chr.hasSkill(BowMaster.QUIVER_CARTRIDGE)).thenReturn(true);
        when(chr.hasSkill(BowMaster.HEXA_QUIVER_CARTRIDGE)).thenReturn(true);
        new BowMaster(chr).loadQuiverCartridge(tsm);
        ArgumentCaptor<Option> put = ArgumentCaptor.forClass(Option.class);
        verify(tsm).putCharacterStatValue(eq(QuiverCatridge), put.capture());
        assertEquals(BowMaster.HEXA_QUIVER_CARTRIDGE, put.getValue().rOption);
    }

    @Test
    public void aLoadedCartridgeKeepsItsArrowheads() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        when(chr.hasSkill(BowMaster.QUIVER_CARTRIDGE)).thenReturn(true);
        when(tsm.hasStat(QuiverCatridge)).thenReturn(true);
        new BowMaster(chr).loadQuiverCartridge(tsm);
        verify(tsm, never()).putCharacterStatValue(eq(QuiverCatridge), any(Option.class));
    }

    private static Char bowmasterIn(Field field) {
        Char chr = mock(Char.class);
        when(chr.getField()).thenReturn(field);
        return chr;
    }

    @Test
    public void furyOfTheWildNeedsABirdOut() {
        Field field = mock(Field.class);
        Char chr = bowmasterIn(field);
        BowMaster bm = new BowMaster(chr);
        when(field.getSummons()).thenReturn(Set.of());
        assertTrue(bm.refusesSkillUse(Archer.FURY_OF_THE_WILD));
        assertTrue(bm.refusesSkillUse(Archer.HEXA_FURY_OF_THE_WILD_BOW));
        assertFalse(bm.refusesSkillUse(BowMaster.PHOENIX));

        Summon phoenix = mock(Summon.class);
        when(phoenix.getChr()).thenReturn(chr);
        when(phoenix.getSkillID()).thenReturn(BowMaster.HEXA_PHOENIX);
        when(field.getSummons()).thenReturn(Set.of(phoenix));
        assertFalse(bm.refusesSkillUse(Archer.HEXA_FURY_OF_THE_WILD_BOW));
    }

    @Test
    public void anotherPlayersBirdDoesNotCount() {
        Field field = mock(Field.class);
        Char chr = bowmasterIn(field);
        Summon theirs = mock(Summon.class);
        when(theirs.getChr()).thenReturn(mock(Char.class));
        when(theirs.getSkillID()).thenReturn(BowMaster.PHOENIX);
        when(field.getSummons()).thenReturn(Set.of(theirs));
        assertTrue(new BowMaster(chr).refusesSkillUse(Archer.FURY_OF_THE_WILD));
    }

    @Test
    public void theSwapPlaysTheModeOfTheNewArrowheads() {
        var magic = BowMaster.quiverSwapEffect(1);
        assertEquals(UserEffectType.SkillMode, magic.getUserEffectType());
        assertEquals(BowMaster.QUIVER_CARTRIDGE, magic.getArg1());
        assertEquals(0, magic.getArg2());
        assertEquals(1, BowMaster.quiverSwapEffect(2).getArg2());
    }
}

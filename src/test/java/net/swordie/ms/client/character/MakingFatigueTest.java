package net.swordie.ms.client.character;

import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.loaders.containerclasses.MakingSkillRecipe;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.World;
import org.junit.After;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.Assert.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Crafting fatigue: each craft adds the recipe's fatigue, the day's total stops at the world's cap and starts over the next day. */
public class MakingFatigueTest {

    private static final int SMITHING = 92020000;

    @After
    public void clock() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private static void at(String instant) {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse(instant), ZoneOffset.UTC));
    }

    private static Char crafter(boolean heroic) {
        World world = mock(World.class);
        when(world.isReboot()).thenReturn(heroic);
        Char chr = new Char() {
            @Override
            public World getWorld() {
                return world;
            }

            @Override
            public int getMakingSkillLevel(int skillID) {
                return 10;
            }

            @Override
            public int getMakingSkillProficiency(int skillID) {
                return 1000;
            }

            @Override
            public boolean canHoldItem(int id, int quantity) {
                return true;
            }

            @Override
            public long getMoney() {
                return Long.MAX_VALUE;
            }

            @Override
            public void write(OutPacket outPacket) {
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        return chr;
    }

    private static MakingSkillRecipe recipe() {
        MakingSkillRecipe msr = new MakingSkillRecipe();
        msr.setReqSkillID(SMITHING);
        msr.setIncFatigability(5);
        return msr;
    }

    @Test
    public void eachCraftAddsTheRecipesFatigue() {
        at("2026-11-26T20:00:00Z");
        Char chr = crafter(false);
        chr.addMakingFatigue(recipe().getIncFatigability());
        chr.addMakingFatigue(recipe().getIncFatigability());
        assertEquals(10, chr.getStat(Stat.fatigue));
    }

    @Test
    public void crafting200FatigueIsStillAllowed() {
        at("2026-11-26T20:00:00Z");
        Char chr = crafter(false);
        chr.addMakingFatigue(200);
        assertTrue(recipe().isAbleToBeUsedBy(chr));
    }

    @Test
    public void theCraftStopsAt500OnInteractiveWorlds() {
        at("2026-11-26T20:00:00Z");
        Char chr = crafter(false);
        chr.addMakingFatigue(499);
        assertTrue(recipe().isAbleToBeUsedBy(chr));
        chr.addMakingFatigue(5);
        assertEquals(500, chr.getStat(Stat.fatigue));
        assertFalse(recipe().isAbleToBeUsedBy(chr));
    }

    @Test
    public void heroicWorldsAllow600() {
        at("2026-11-26T20:00:00Z");
        Char chr = crafter(true);
        chr.addMakingFatigue(550);
        assertTrue(recipe().isAbleToBeUsedBy(chr));
        chr.addMakingFatigue(100);
        assertEquals(600, chr.getStat(Stat.fatigue));
        assertFalse(recipe().isAbleToBeUsedBy(chr));
    }

    @Test
    public void fatigueStartsOverTheNextDay() {
        at("2026-11-26T20:00:00Z");
        Char chr = crafter(false);
        chr.addMakingFatigue(500);
        at("2026-11-27T20:00:00Z");
        assertEquals(0, chr.getStat(Stat.fatigue));
        assertTrue(recipe().isAbleToBeUsedBy(chr));
        chr.addMakingFatigue(5);
        assertEquals(5, chr.getStat(Stat.fatigue));
    }

    @Test
    public void drinksRecoverFatigueButNotBelowZero() {
        at("2026-11-26T20:00:00Z");
        Char chr = crafter(false);
        chr.addMakingFatigue(30);
        chr.addMakingFatigue(-50);
        assertEquals(0, chr.getStat(Stat.fatigue));
    }

    @Test
    public void theDayAndTotalAreWhatGetsSaved() {
        at("2026-11-26T20:00:00Z");
        Char chr = crafter(false);
        chr.addMakingFatigue(25);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        assertEquals(25, cs.getFatigue());
        assertEquals(Integer.parseInt(ResetClock.today("yyyyMMdd")), cs.getLastFatigueUpdateTime());
    }
}

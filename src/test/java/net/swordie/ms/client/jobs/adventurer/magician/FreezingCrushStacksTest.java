package net.swordie.ms.client.jobs.adventurer.magician;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Test;

import static net.swordie.ms.client.character.skills.SkillStat.subTime;
import static net.swordie.ms.client.character.skills.SkillStat.time;
import static net.swordie.ms.client.character.skills.SkillStat.x;
import static net.swordie.ms.client.character.skills.SkillStat.z;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;

/** Freezing Crush's stack rules and the Skill.wz values they read (v272 Skill.wz). */
public class FreezingCrushStacksTest {

    @Test
    public void iceAddsAndStopsAtFive() {
        assertEquals(1, IceLightning.freezingStacksAfterHit(0, true, 1, 5));
        assertEquals(3, IceLightning.freezingStacksAfterHit(0, true, 3, 5));
        assertEquals(5, IceLightning.freezingStacksAfterHit(4, true, 3, 5));
    }

    @Test
    public void glacialFuryRaisesTheCapToItsX() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        assertEquals(5, IceLightning.maxFreezingStacks(tsm));
        tsm.putCharacterStatValue(CharacterTemporaryStat.GlacialFury, new Option(8, IceLightning.GLACIAL_FURY, 20), true);
        assertEquals(8, IceLightning.maxFreezingStacks(tsm));
        assertEquals(8, IceLightning.freezingStacksAfterHit(5, true, 3, IceLightning.maxFreezingStacks(tsm)));
        assertEquals(7, IceLightning.freezingStacksAfterHit(6, true, 1, 8));
    }

    @Test
    public void glacialFuryXIsEightInSkillWz() {
        GameDataAssume.skills();
        assertEquals(8, SkillData.getSkillInfoById(IceLightning.GLACIAL_FURY).getValue(x, 1));
    }

    @Test
    public void lightningTakesOneOffAndNeverStartsAStack() {
        assertEquals(0, IceLightning.freezingStacksAfterHit(0, false, 1, 5));
        assertEquals(0, IceLightning.freezingStacksAfterHit(1, false, 1, 5));
        assertEquals(4, IceLightning.freezingStacksAfterHit(5, false, 1, 5));
    }

    @Test
    public void iceIsElemAttrIPlusAbsoluteZeroAura() {
        assertTrue(IceLightning.addsFreezingStacks("i", IceLightning.COLD_BEAM));
        assertTrue(IceLightning.addsFreezingStacks("", IceLightning.ABSOLUTE_ZERO_AURA));
        assertFalse(IceLightning.addsFreezingStacks("l", 2201005));
        assertFalse(IceLightning.addsFreezingStacks("", 2201005));
    }

    @Test
    public void aLightningSkillWithElemAttr2IceCountsAsIce() {
        assertTrue(IceLightning.addsFreezingStacks("l", 2241507));
        assertTrue(IceLightning.addsFreezingStacks("l", 2241500));
        assertFalse(IceLightning.addsFreezingStacks("l", 2241501));
    }

    @Test
    public void theFreezeTimesAndSpiritOfSnowStacksComeFromSkillWz() {
        GameDataAssume.skills();
        int[][] subTimes = {{2221005, 8}, {2221012, 8}, {2241002, 8}, {400021002, 8}, {400021067, 9}};
        for (int[] row : subTimes) {
            SkillInfo si = SkillData.getSkillInfoById(row[0]);
            assertEquals("elemAttr " + row[0], "i", si.getElemAttr());
            assertEquals("subTime " + row[0], row[1], si.getValue(subTime, 1));
        }
        assertEquals(3, SkillData.getSkillInfoById(IceLightning.SPIRIT_OF_SNOW).getValue(z, 1));
        assertEquals("i", SkillData.getSkillInfoById(IceLightning.COLD_BEAM).getElemAttr());
        assertEquals(8, SkillData.getSkillInfoById(IceLightning.COLD_BEAM).getValue(time, 1));
    }
}

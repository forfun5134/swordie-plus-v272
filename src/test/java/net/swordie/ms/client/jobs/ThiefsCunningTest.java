package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.adventurer.magician.IceLightning;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Thief's Cunning: a borrowed stacking link is the stack skill itself at the total level (LinkSkillsModule). */
public class ThiefsCunningTest {
    private static final int NIGHT_LORD_ORIGIN = 261;
    private static final int BORROWED_LEVEL = 3, OWN_LEVEL = 6;

    private Char chr;
    private TemporaryStatManager tsm;
    private IceLightning il;

    @Before
    public void setUp() {
        GameDataAssume.skills();
        chr = mock(Char.class);
        tsm = new TemporaryStatManager(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        when(chr.getSkillLevel(Job.THIEFS_CUNNING)).thenReturn(BORROWED_LEVEL);
        il = new IceLightning(chr);
    }

    private Option cunning() {
        return tsm.getOptByCTSAndSkill(CharacterTemporaryStat.IndieDamR, Job.THIEFS_CUNNING);
    }

    @Test
    public void aBorrowedLinkProcsOnAMobStatWithItsCooldown() {
        Option slow = new Option();
        slow.rOption = IceLightning.COLD_BEAM;
        slow.nOption = -15;
        slow.mOption = 1;

        il.handleApplyMobStat(null, MobStat.Speed, slow);

        assertNotNull(cunning());
        assertEquals(9, cunning().nOption); // Skill.wz 80002770 indieDamR 3 per level
        verify(chr).addSkillCoolTime(Job.THIEFS_CUNNING, 20_000);
    }

    @Test
    public void aThiefsOwnLinkIsItsOriginAtTheTotal() {
        when(chr.getSkillLevel(Job.THIEFS_CUNNING)).thenReturn(0);
        when(chr.getSkillLevel(NIGHT_LORD_ORIGIN)).thenReturn(OWN_LEVEL);
        assertEquals(OWN_LEVEL, Job.stackingLinkLevel(chr, Job.THIEFS_CUNNING));
        il.procThiefsCunning();
        assertEquals(18, cunning().nOption);
    }

    @Test
    public void aBorrowedEmpiricalKnowledgeHasItsLevel() {
        when(chr.getSkillLevel(Job.EMPIRICAL_KNOWLEDGE)).thenReturn(BORROWED_LEVEL);
        assertEquals(BORROWED_LEVEL, Job.stackingLinkLevel(chr, Job.EMPIRICAL_KNOWLEDGE));
    }

    @Test
    public void notOnCooldownAndNotWithoutTheLink() {
        when(chr.hasSkillOnCooldown(Job.THIEFS_CUNNING)).thenReturn(true);
        il.procThiefsCunning();
        assertNull(cunning());

        when(chr.hasSkillOnCooldown(Job.THIEFS_CUNNING)).thenReturn(false);
        when(chr.getSkillLevel(Job.THIEFS_CUNNING)).thenReturn(0);
        il.procThiefsCunning();
        assertNull(cunning());
        verify(chr, never()).addSkillCoolTime(eq(Job.THIEFS_CUNNING), anyInt());
    }
}

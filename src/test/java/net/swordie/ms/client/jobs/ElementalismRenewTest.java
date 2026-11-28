package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.sengoku.Kanna;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.SkillData;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieDamR;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;

/**
 * Elementalism (link 80000004) as on GMS: every attack-skill use counts, one that hits no monster too, and uses made
 * while the buff is up count as well, so it renews every x + 1 uses (GMS re-set it after 41 uses at the peak, before
 * the 12 s ran out).
 */
public class ElementalismRenewTest {

    private static final int LEVEL = 2;
    // Skill.wz 80000004: x 40, indieDamR 5+5*x, time 12
    private static final int USES_BEFORE = 40;
    private static final int LEVEL_TWO_DAMAGE = 15;
    private static final int SECONDS = 12;
    private static final int ATTACK_SKILL = 154121000;

    private static Char newChar() {
        Char chr = Mockito.mock(Char.class);
        Mockito.when(chr.getSkillLevel(Kanna.ELEMENTALISM)).thenReturn(0);
        Mockito.when(chr.getSkillLevel(Job.ELEMENTALISM_LINK)).thenReturn(LEVEL);
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        Mockito.when(chr.getTemporaryStatManager()).thenReturn(tsm);
        return chr;
    }

    private static SkillInfo elementalism() {
        SkillInfo si = Mockito.mock(SkillInfo.class);
        Mockito.when(si.getValue(SkillStat.indieDamR, LEVEL)).thenReturn(LEVEL_TWO_DAMAGE);
        Mockito.when(si.getValue(SkillStat.x, LEVEL)).thenReturn(USES_BEFORE);
        Mockito.when(si.getValue(SkillStat.time, LEVEL)).thenReturn(SECONDS);
        return si;
    }

    private static AttackInfo airAttack() {
        AttackInfo ai = new AttackInfo();
        ai.skillId = ATTACK_SKILL;
        ai.attackHeader = OutHeader.REMOTE_MELEE_ATTACK;
        return ai;
    }

    private static int buffSets(Char chr) {
        ArgumentCaptor<OutPacket> captor = ArgumentCaptor.forClass(OutPacket.class);
        Mockito.verify(chr, Mockito.atLeast(0)).write(captor.capture());
        int sets = 0;
        for (OutPacket p : captor.getAllValues()) {
            byte[] data = p.getData();
            if (((data[0] & 0xff) | ((data[1] & 0xff) << 8)) == OutHeader.TEMPORARY_STAT_SET.getValue()) {
                sets++;
            }
        }
        return sets;
    }

    @Test
    public void attacksThatHitNothingGiveTheBuffAfterXUses() {
        Char chr = newChar();
        Job job = Mockito.mock(Job.class, Mockito.withSettings().useConstructor(chr).defaultAnswer(Mockito.CALLS_REAL_METHODS));
        SkillInfo si = elementalism();
        try (MockedStatic<SkillData> skills = Mockito.mockStatic(SkillData.class)) {
            skills.when(() -> SkillData.getSkillInfoById(Job.ELEMENTALISM_LINK)).thenReturn(si);
            for (int i = 0; i < USES_BEFORE; i++) {
                job.elementalism(airAttack());
            }
            assertEquals(0, buffSets(chr));
            job.elementalism(airAttack());
        }
        Option o = chr.getTemporaryStatManager().getOptByCTSAndSkill(IndieDamR, Job.ELEMENTALISM_LINK);
        assertNotNull(o);
        assertEquals(LEVEL_TWO_DAMAGE, o.nOption);
        assertEquals(1, buffSets(chr));
    }

    @Test
    public void usesWhileTheBuffIsUpRenewIt() {
        Char chr = newChar();
        Job job = Mockito.mock(Job.class, Mockito.withSettings().useConstructor(chr).defaultAnswer(Mockito.CALLS_REAL_METHODS));
        Option first;
        SkillInfo si = elementalism();
        try (MockedStatic<SkillData> skills = Mockito.mockStatic(SkillData.class)) {
            skills.when(() -> SkillData.getSkillInfoById(Job.ELEMENTALISM_LINK)).thenReturn(si);
            for (int i = 0; i <= USES_BEFORE; i++) {
                job.elementalism(airAttack());
            }
            first = chr.getTemporaryStatManager().getOptByCTSAndSkill(IndieDamR, Job.ELEMENTALISM_LINK);
            for (int i = 0; i <= USES_BEFORE; i++) {
                job.elementalism(airAttack());
            }
        }
        assertEquals(2, buffSets(chr));
        Option renewed = chr.getTemporaryStatManager().getOptByCTSAndSkill(IndieDamR, Job.ELEMENTALISM_LINK);
        assertNotNull(renewed);
        assertNotSame(first, renewed);
        assertEquals(1, chr.getTemporaryStatManager().getCurrentStats().get(IndieDamR).size());
    }
}

package net.swordie.ms.client.jobs.cygnus;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.user.SkillHandler;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.BuckShot;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.GlimmeringTime;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieBooster;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieCr;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndiePMdR;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.PoseType;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Turning a stance off starts Equinox Cycle. GMS, Dawn Warrior Skills.txt: the cancel request of Rising Sun
 * (14:07:40.239) is answered by TSR IndieBooster, IndiePMdR, PoseType and then TSS PoseType n=2 r=11001025,
 * GlimmeringTime n=1 r=11100031, IndieBooster / IndiePMdR r=11001025 and BuckShot / IndieCr r=11101032; the cancel
 * request of Falling Moon (14:07:49.953) by TSR IndieCr, BuckShot, PoseType and the same TSS. Casting a stance with
 * the cycle off leaves it off whatever the right-click lock says (14:03:07.425 and 14:05:30.249, lock on).
 */
public class DawnWarriorStanceOffTest {

    private static final String CANCEL_TAIL = " 00 00 00 00 00" + " 00".repeat(160) + " FF FF FF FF";
    private static final String CANCEL_RISING_SUN = "C1 DC A7 00" + CANCEL_TAIL;
    private static final String CANCEL_FALLING_MOON = "C0 DC A7 00" + CANCEL_TAIL;
    private static final int FALLING_MOON_POSE = 1;
    private static final int RISING_SUN_POSE = 2;
    private static final int MOON_BUCKSHOT = 10;
    private static final int GMS_CRIT = 35;
    private static final int GMS_FINAL_DAMAGE = 25;
    private static final int GMS_BOOSTER = -2;

    private Char chr;
    private Client client;
    private TemporaryStatManager tsm;

    @Before
    public void aDawnWarriorWithEquinoxCycle() {
        chr = mock(Char.class);
        client = mock(Client.class);
        when(client.getChr()).thenReturn(chr);
        when(chr.getField()).thenReturn(mock(Field.class));
        when(chr.hasSkill(DawnWarrior.EQUINOX_CYCLE)).thenReturn(true);
        tsm = new TemporaryStatManager(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        DawnWarrior dawnWarrior = new DawnWarrior(chr);
        when(chr.getJobHandler()).thenReturn(dawnWarrior);
    }

    private void inStance(int pose, int stanceSkill) {
        tsm.putCharacterStatValue(PoseType, new Option(pose, stanceSkill, 0), true);
        if (pose == FALLING_MOON_POSE) {
            tsm.putCharacterStatValue(BuckShot, new Option(MOON_BUCKSHOT, stanceSkill, 0), true);
        }
        tsm.sendSetStatPacket();
        clearInvocations(chr);
    }

    private void cancel(String request) {
        SkillHandler.handleUserSkillCancelRequest(client, new InPacket(Util.getByteArrayByString(request)));
    }

    private List<Integer> sentHeaders() {
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeast(0)).write(sent.capture());
        return sent.getAllValues().stream().map(OutPacket::getHeader).toList();
    }

    private void assertCycleInRisingSun() {
        Assert.assertEquals(RISING_SUN_POSE, tsm.getOption(PoseType).nOption);
        Assert.assertEquals(DawnWarrior.RISING_SUN, tsm.getOption(PoseType).rOption);
        Assert.assertEquals(1, tsm.getOption(GlimmeringTime).nOption);
        Assert.assertEquals(DawnWarrior.EQUINOX_CYCLE, tsm.getOption(GlimmeringTime).rOption);
        List<Integer> headers = sentHeaders();
        int reset = headers.indexOf((int) OutHeader.TEMPORARY_STAT_RESET.getValue());
        int set = headers.indexOf((int) OutHeader.TEMPORARY_STAT_SET.getValue());
        Assert.assertTrue("reset " + reset + " then set " + set, reset >= 0 && set > reset);
    }

    @Test
    public void turningRisingSunOffStartsTheCycle() {
        inStance(RISING_SUN_POSE, DawnWarrior.RISING_SUN);
        cancel(CANCEL_RISING_SUN);
        assertCycleInRisingSun();
    }

    @Test
    public void turningFallingMoonOffStartsTheCycleInRisingSun() {
        inStance(FALLING_MOON_POSE, DawnWarrior.FALLING_MOON);
        cancel(CANCEL_FALLING_MOON);
        assertCycleInRisingSun();
        Assert.assertNull(tsm.getOptByCTSAndSkill(BuckShot, DawnWarrior.FALLING_MOON));
    }

    @Test
    public void withoutEquinoxCycleTheStanceJustEnds() {
        when(chr.hasSkill(DawnWarrior.EQUINOX_CYCLE)).thenReturn(false);
        inStance(RISING_SUN_POSE, DawnWarrior.RISING_SUN);
        cancel(CANCEL_RISING_SUN);
        Assert.assertFalse(tsm.hasStat(PoseType));
        Assert.assertFalse(tsm.hasStat(GlimmeringTime));
    }

    @Test
    public void aCancelWithNoStanceOnStartsNothing() {
        cancel(CANCEL_RISING_SUN);
        Assert.assertFalse(tsm.hasStat(PoseType));
        Assert.assertFalse(tsm.hasStat(GlimmeringTime));
    }

    @Test
    public void aMasterOfTheSwordGetsBothStancesAsOnGms() {
        GameDataAssume.skills();
        SkillInfo master = SkillData.getSkillInfoById(DawnWarrior.MASTER_OF_THE_SWORD);
        when(chr.hasSkill(DawnWarrior.MASTER_OF_THE_SWORD)).thenReturn(true);
        when(chr.getSkillLevel(DawnWarrior.MASTER_OF_THE_SWORD)).thenReturn(master.getMaxLevel());
        inStance(FALLING_MOON_POSE, DawnWarrior.FALLING_MOON);
        cancel(CANCEL_FALLING_MOON);
        assertCycleInRisingSun();
        Assert.assertEquals(GMS_BOOSTER, tsm.getOptByCTSAndSkill(IndieBooster, DawnWarrior.RISING_SUN).nOption);
        Assert.assertEquals(GMS_FINAL_DAMAGE, tsm.getOptByCTSAndSkill(IndiePMdR, DawnWarrior.RISING_SUN).nOption);
        Assert.assertEquals(GMS_CRIT, tsm.getOptByCTSAndSkill(IndieCr, DawnWarrior.EQUINOX_CYCLE_MOON).nOption);
        Assert.assertEquals(MOON_BUCKSHOT, tsm.getOption(BuckShot).nOption);
        Assert.assertEquals(DawnWarrior.EQUINOX_CYCLE_MOON, tsm.getOption(BuckShot).rOption);
    }
}

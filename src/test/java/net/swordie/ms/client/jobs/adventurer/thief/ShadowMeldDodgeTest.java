package net.swordie.ms.client.jobs.adventurer.thief;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.CriticalBuff;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndiePAD;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Shadow Meld as GMS runs it (Blade Master Skills.txt 14:43:15-14:45:56): a dodge, or any hit on Mirrored Target,
 * gets DODGE_SKILL_READY at most once per 5 s (18 of 18, 40 zero-damage hits), the client asks for the buff with the
 * skill id (18 of 18) and gets IndiePAD indiePad for time sec. alone (14:43:15.605: n=15 t=7000 at level 20).
 */
public class ShadowMeldDodgeTest {

    private static final int SHADOW_MELD_TIMER = -BladeMaster.SHADOW_MELD;
    private static final int SHADOW_MELD_LEVEL = 20;
    private static final int PAD_AT_LEVEL_20 = 15;
    private static final int TIME_AT_LEVEL_20_MS = 7000;

    private Char chr;
    private Thief thief;
    private TemporaryStatManager tsm;

    @Before
    public void aThiefWithShadowMeld() {
        chr = mock(Char.class);
        when(chr.hasSkill(BladeMaster.SHADOW_MELD)).thenReturn(true);
        when(chr.getSkillLevel(BladeMaster.SHADOW_MELD)).thenReturn(SHADOW_MELD_LEVEL);
        tsm = new TemporaryStatManager(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        thief = new Thief(chr);
    }

    private int readyPackets() {
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeast(0)).write(sent.capture());
        return (int) sent.getAllValues().stream().filter(p -> p.getHeader() == OutHeader.DODGE_SKILL_READY.getValue()).count();
    }

    @Test
    public void aDodgeReadiesShadowMeldOncePerCooldown() {
        when(chr.hasSkillOnCooldown(SHADOW_MELD_TIMER)).thenReturn(false, true);
        thief.readyShadowMeld();
        thief.readyShadowMeld();
        assertEquals(1, readyPackets());
        verify(chr, times(1)).addSkillCoolTime(SHADOW_MELD_TIMER, 5000);
        verify(chr, never()).addSkillCoolTime(BladeMaster.SHADOW_MELD, 5000);
    }

    @Test
    public void noReadyMeansNoBuff() {
        thief.handleDodgeSkillRequest(BladeMaster.SHADOW_MELD);
        assertNull(tsm.getOptByCTSAndSkill(IndiePAD, BladeMaster.SHADOW_MELD));
    }

    @Test
    public void theRequestAfterAReadyGivesTheAttackBuffAlone() {
        GameDataAssume.skills();
        thief.readyShadowMeld();
        thief.handleDodgeSkillRequest(BladeMaster.SHADOW_MELD);
        Option pad = tsm.getOptByCTSAndSkill(IndiePAD, BladeMaster.SHADOW_MELD);
        assertNotNull(pad);
        assertEquals(PAD_AT_LEVEL_20, pad.nOption);
        assertEquals(TIME_AT_LEVEL_20_MS, pad.tOption);
        assertFalse(tsm.hasStat(CriticalBuff));
    }
}

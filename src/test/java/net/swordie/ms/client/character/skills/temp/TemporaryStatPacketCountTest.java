package net.swordie.ms.client.character.skills.temp;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieBooster;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieDamR;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieSummon;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * How many buff packets GMS sends for one skill: no empty set, one reset for all of a skill's stats, each followed by
 * the stat change point.
 */
public class TemporaryStatPacketCountTest {

    private static final int SKILL = 11001025;

    @Test
    public void aSetOfStatsTheClientHasNoSlotForSendsNothing() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        tsm.putCharacterStatValue(IndieSummon, new Option(1, SKILL, 60), true);

        tsm.sendSetStatPacket();

        verify(chr, never()).write(any(OutPacket.class));
        org.junit.Assert.assertFalse(tsm.hasNewStat(IndieSummon));
    }

    @Test
    public void aSkillsStatsAreResetInOnePacket() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        tsm.putCharacterStatValue(IndieBooster, new Option(-2, SKILL, 0), true);
        tsm.putCharacterStatValue(IndieDamR, new Option(25, SKILL, 0), true);
        tsm.sendSetStatPacket();
        org.mockito.Mockito.clearInvocations(chr);

        tsm.removeStatsBySkill(SKILL);

        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, times(2)).write(sent.capture());
        List<OutPacket> packets = sent.getAllValues();
        Assert.assertEquals(OutHeader.TEMPORARY_STAT_RESET.getValue(), packets.get(0).getHeader());
        Assert.assertEquals(OutHeader.STAT_CHANGED.getValue(), packets.get(1).getHeader());
    }
}

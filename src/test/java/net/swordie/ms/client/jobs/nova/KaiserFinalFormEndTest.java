package net.swordie.ms.client.jobs.nova;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.atom.forceatom.StopForceAtom;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * When Final Form ends with the swords out, GMS resets the form's stats and the Final Form swords in one packet,
 * then sends the normal swords back (Kaiser Skills.txt 14:22:31.652).
 */
public class KaiserFinalFormEndTest {

    private static final int FINAL_FORM = 61120008;
    private static final int FINAL_FORM_MORPH = 1201;
    private static final int SWORDS = 5;

    @Test
    public void theNormalSwordsComeBackAfterOneReset() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        Kaiser kaiser = new Kaiser(chr);
        when(chr.getJobHandler()).thenReturn(kaiser);
        StopForceAtom swords = new StopForceAtom();
        swords.setCount(SWORDS);
        swords.setAngleInfo(new ArrayList<>(Collections.nCopies(SWORDS, 0)));
        tsm.setStopForceAtom(swords);
        tsm.putCharacterStatValue(SmashStack, new Option(700, FINAL_FORM, 0), true);
        tsm.putCharacterStatValue(Speed, new Option(10, FINAL_FORM, 60), true);
        tsm.putCharacterStatValue(StopForceAtomInfo, new Option(30, Kaiser.TEMPEST_BLADES_FIVE_FF, 0), true);
        tsm.putCharacterStatValue(WillOfSword, new Option(1, Kaiser.TEMPEST_BLADES_FIVE_FF, 0), true);

        tsm.sendSetStatPacket();
        clearInvocations(chr);
        kaiser.handleRemoveCTS(Morph, new Option(FINAL_FORM_MORPH, FINAL_FORM, 60));

        Assert.assertFalse(tsm.hasStat(SmashStack));
        Assert.assertFalse(tsm.hasStat(Speed));
        Assert.assertEquals(Kaiser.TEMPEST_BLADES_FIVE, tsm.getOption(StopForceAtomInfo).rOption);
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeastOnce()).write(sent.capture());
        int reset = OutHeader.TEMPORARY_STAT_RESET.getValue();
        int set = OutHeader.TEMPORARY_STAT_SET.getValue();
        List<Integer> statPackets = sent.getAllValues().stream().map(OutPacket::getHeader)
                .filter(h -> h == reset || h == set).toList();
        Assert.assertEquals(List.of(reset, set), statPackets);
    }
}

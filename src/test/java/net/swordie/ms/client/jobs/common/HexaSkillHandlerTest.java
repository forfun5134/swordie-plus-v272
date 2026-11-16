package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class HexaSkillHandlerTest {

    private static final int STYX_SEED_MS = 3000;

    @Test
    public void styxPutsTheSeedSkillOnTheCaster() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        new HexaSkillHandler(chr).handleSkill(chr, tsm, HexaSkillHandler.SOL_HECATE_STYX, 1, null, null);
        ArgumentCaptor<Option> option = ArgumentCaptor.forClass(Option.class);
        verify(tsm).putCharacterStatValue(eq(CharacterTemporaryStat.HekateStyx), option.capture());
        assertEquals(1, option.getValue().nOption);
        assertEquals(HexaSkillHandler.SOL_HECATE_STYX_SEED, option.getValue().rOption);
        assertEquals(STYX_SEED_MS, option.getValue().tOption);
    }
}

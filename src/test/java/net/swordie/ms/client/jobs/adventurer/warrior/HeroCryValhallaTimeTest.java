package net.swordie.ms.client.jobs.adventurer.warrior;

import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.Option;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Each strike's strike-count update keeps the buff's time left and doesn't stretch it by buff duration again. */
public class HeroCryValhallaTimeTest {

    @Test
    public void theCountIsSentWithTheTimeLeftAndNoBuffDurationStretch() {
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        Option old = new Option();
        when(tsm.getOptByCTSAndSkill(CharacterTemporaryStat.Stance, Hero.CRY_VALHALLA)).thenReturn(old);
        when(tsm.getRemainingTime(CharacterTemporaryStat.Stance, Hero.CRY_VALHALLA)).thenReturn(42000L);

        Hero.sendCallsLeft(tsm, Hero.CRY_VALHALLA, 7);

        ArgumentCaptor<Option> put = ArgumentCaptor.forClass(Option.class);
        verify(tsm).putCharacterStatValue(eq(CharacterTemporaryStat.Stance), put.capture(), eq(true));
        Assert.assertEquals(7, put.getValue().xOption);
        Assert.assertEquals(42000, put.getValue().tOption);
        Assert.assertTrue(put.getValue().isInMillis());
        verify(tsm).sendSetStatPacket();
    }

    @Test
    public void nothingIsSentWhenTheBuffIsGone() {
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        Hero.sendCallsLeft(tsm, Hero.CRY_VALHALLA, 7);
        verify(tsm, org.mockito.Mockito.never()).putCharacterStatValue(any(), any(Option.class), org.mockito.ArgumentMatchers.anyBoolean());
    }
}

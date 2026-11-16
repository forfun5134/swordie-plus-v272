package net.swordie.ms.client.character;

import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.life.Summon;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;
import java.util.Set;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieSummon;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

/** A summon stat without a summon object (a skill that only shows as one) is left out of the character's summons. */
public class CharSummonsTest {

    @Test
    public void summonStatWithoutSummonIsLeftOut() {
        Summon summon = mock(Summon.class);
        Option withSummon = new Option(1, 1, 30);
        withSummon.summon = summon;
        Option statOnly = new Option(1, 2, 30);

        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        doReturn(List.of(withSummon, statOnly)).when(tsm).getOptions(IndieSummon);
        Char chr = mock(Char.class, CALLS_REAL_METHODS);
        doReturn(tsm).when(chr).getTemporaryStatManager();

        Assert.assertEquals(Set.of(summon), chr.getSummons());
    }
}

package net.swordie.ms.client.character;

import net.swordie.ms.life.Life;
import net.swordie.ms.life.Summon;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

public class WarpHelpersTest {

    @Test
    public void aCharacterDataWarpTakesTheSummonsOutOfTheLifesToMove() {
        Summon summon = mock(Summon.class);
        Life other = mock(Life.class);
        Set<Life> lifes = new HashSet<>(Set.of(summon, other));
        assertEquals(List.of(summon), Char.takeSummons(lifes));
        assertEquals(Set.of(other), lifes);
    }
}

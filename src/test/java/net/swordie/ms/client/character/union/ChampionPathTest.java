package net.swordie.ms.client.character.union;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class ChampionPathTest {

    @Test
    public void legendaryLegionWithALevel260CharacterQualifies() {
        assertTrue(ChampionModule.pathQualified(account(ChampionModule.PATH_LEGION_LEVEL, 200, 260)));
    }

    @Test
    public void aLegionBelowLegendaryIsRefused() {
        assertFalse(ChampionModule.pathQualified(account(ChampionModule.PATH_LEGION_LEVEL - 1, 275)));
    }

    @Test
    public void noLevel260CharacterInTheWorldIsRefused() {
        assertFalse(ChampionModule.pathQualified(account(12000, 259, 250)));
    }

    @Test
    public void noLegionIsRefused() {
        Account acc = mock(Account.class);
        when(acc.getCharacters()).thenReturn(chars(275));
        assertFalse(ChampionModule.pathQualified(acc));
        assertFalse(ChampionModule.pathQualified(null));
    }

    private static Account account(int legionLevel, int... levels) {
        Account acc = mock(Account.class);
        Union union = mock(Union.class);
        when(union.getUnionLevel()).thenReturn(legionLevel);
        when(acc.getUnion()).thenReturn(union);
        when(acc.getCharacters()).thenReturn(chars(levels));
        return acc;
    }

    private static Set<Char> chars(int... levels) {
        Set<Char> chars = new HashSet<>();
        for (int i = 0; i < levels.length; i++) {
            Char chr = MockUtil.createChar();
            chr.setId(i + 1);
            chr.getAvatarData().getCharacterStat().setLevel(levels[i]);
            chars.add(chr);
        }
        return chars;
    }
}

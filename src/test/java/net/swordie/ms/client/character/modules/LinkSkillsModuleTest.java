package net.swordie.ms.client.character.modules;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The link-level list the client reads for My Link Skills. */
public class LinkSkillsModuleTest {
    private static final int EMPIRICAL_KNOWLEDGE = 80002762;

    private static Char character(int job, int level) {
        Char chr = new Char();
        chr.setId(1);
        CharacterStat stat = new CharacterStat("Mage", job);
        stat.setLevel(level);
        AvatarData data = new AvatarData();
        data.setCharacterStat(stat);
        chr.setAvatarData(data);
        return chr;
    }

    @Test
    public void aLoneStackingLinkCharacterStillGetsItsOwnRow() {
        Char chr = character(212, 266);
        Map<Integer, Integer> levels = LinkSkillsModule.levels(chr, List.of());
        assertTrue(levels.containsKey(EMPIRICAL_KNOWLEDGE));
        assertEquals(LinkSkillsModule.ownRawLevel(chr), (int) levels.get(EMPIRICAL_KNOWLEDGE));
        assertTrue(levels.get(EMPIRICAL_KNOWLEDGE) > 0);
    }

    @Test
    public void belowLevel70NoRowIsAdded() {
        assertTrue(LinkSkillsModule.levels(character(212, 30), List.of()).isEmpty());
    }
}

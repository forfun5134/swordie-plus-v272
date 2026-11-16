package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.WorldId;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * A new character's stats (what a field draws) get the face and hair the creation handler settled on, the same ones as
 * its look (what the select screen draws). Ren's creation screen sends its hair before its face; LoginHandler sorts
 * them, and the stats used to take the unsorted order instead, so Ren played bald and faceless.
 */
public class CreatedCharacterLookTest {

    private static final int REN_FACE = 58246; // Dancing Petals Ren Face
    private static final int REN_HAIR = 67625; // Snow Blossoms Hair

    /** An account with no characters yet, so the constructor's Core Aura doesn't load them from the database. */
    private static Account newAccount() {
        return new Account(0, WorldId.Bera.getVal()) {
            private final Set<Char> characters = new HashSet<>();

            @Override
            public Set<Char> getCharacters() {
                return characters;
            }
        };
    }

    /** The constructor opens the new character's slots by its account's world: Bera. */
    @Before
    public void bera() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
    }

    @After
    public void restore() {
        FeatureOverrides.clear();
    }

    @Test
    public void theStatsGetTheFaceAndHairTheCharacterWasCreatedWith() {
        // no starting items, so no item data is read
        Char chr = new Char(newAccount(), "Arixia", 0, 0, 16100, (short) 0, (byte) 1, (byte) 0, REN_FACE, REN_HAIR,
                new int[0]);
        CharacterStat stat = chr.getAvatarData().getCharacterStat();
        Assert.assertEquals(REN_FACE, stat.getFace());
        Assert.assertEquals(REN_HAIR, stat.getHair());
    }
}

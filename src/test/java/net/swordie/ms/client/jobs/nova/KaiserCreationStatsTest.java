package net.swordie.ms.client.jobs.nova;

import org.junit.BeforeClass;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.jobs.adventurer.Beginner;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;

import java.util.HashSet;

import static org.mockito.Mockito.mock;

/**
 * GMS creates a Kaiser, like every class, at Lv. 1 with STR 12, DEX 5, INT 4, LUK 4, 50 HP and 5 MP, in the Great
 * Temple Interior where the tutorial asks SKIP or PLAY.
 */
public class KaiserCreationStatsTest {
    /** Skips without the generated item and skill data (a plain `mvn package` has none). */
    @BeforeClass
    public static void needsGameData() {
        GameDataAssume.dats();
    }


    private static final int GREAT_TEMPLE_INTERIOR = 940001000;

    @Rule public StandInDatabase db = new StandInDatabase();

    private static Char newCharacter() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().setAvatarLook(new AvatarLook(true));
        chr.setSkills(new HashSet<>());
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        return chr;
    }

    private static void assertGmsCreationStats(CharacterStat cs) {
        Assert.assertEquals(1, cs.getLevel());
        Assert.assertEquals(12, cs.getStr());
        Assert.assertEquals(5, cs.getDex());
        Assert.assertEquals(4, cs.getInt());
        Assert.assertEquals(4, cs.getLuk());
        Assert.assertEquals(50, cs.getHp());
        Assert.assertEquals(50, cs.getMaxHp());
        Assert.assertEquals(5, cs.getMp());
        Assert.assertEquals(5, cs.getMaxMp());
    }

    @Test
    public void aPlayersKaiserStartsAtLevelOneWithGmsStats() {
        Assume.assumeNotNull(ItemData.getEquipDeepCopy(Kaiser.NOVAS_ESSENCE, false));
        Item.setIdAssigner(mock(IdAssigner.class));
        Char chr = newCharacter();

        Assert.assertTrue(new Kaiser(chr).setTutorialCreationStats(chr));

        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        assertGmsCreationStats(cs);
        Assert.assertEquals(GREAT_TEMPLE_INTERIOR, cs.getPosMap());
    }

    @Test
    public void everyNewCharacterStartsWithFiveMp() {
        Char chr = newCharacter();

        new Beginner(chr).setCharCreationStats(chr);

        assertGmsCreationStats(chr.getAvatarData().getCharacterStat());
    }
}

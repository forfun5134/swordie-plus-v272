package net.swordie.ms.client.character;

import org.junit.BeforeClass;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class CharLevelUpBetweenMapsTest {
    /** Skips without the generated item and skill data (a plain `mvn package` has none). */
    @BeforeClass
    public static void needsGameData() {
        GameDataAssume.dats();
    }


    private static final int NO_EXP_BONUS = 100;

    @Rule
    public StandInDatabase database = new StandInDatabase();

    @Test
    public void aLevelUpWithNoFieldStillLevelsAndHeals() {
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        Char chr = MockUtil.createChar();
        chr.setQuestManager(new QuestManager(chr));
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setLevel(81);
        cs.setJob(112);
        cs.setExp(0);
        cs.setMaxHp(5000);
        cs.setMaxMp(3000);
        cs.setHp(1);
        cs.setMp(1);
        assertNull(chr.getField());
        chr.gainOneLevel();
        assertEquals(82, chr.getLevel());
        assertTrue(chr.getHP() > 1);
        assertTrue(chr.getMP() > 1);
    }

    @Test
    public void killExpWithNoFieldStillAddsEveryLevelAndTheRest() {
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        Char chr = new Char() {
            @Override
            public int getTotalStat(BaseStat stat) {
                return stat == BaseStat.expR ? NO_EXP_BONUS : super.getTotalStat(stat);
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setLevel(81);
        cs.setJob(112);
        cs.setExp(0);
        long leftOver = 123;
        long amount = GameConstants.charExp[81] + GameConstants.charExp[82] + leftOver;
        assertNull(chr.getField());
        chr.addExp(amount);
        assertEquals(83, chr.getLevel());
        assertEquals(leftOver, cs.getExp());
    }
}

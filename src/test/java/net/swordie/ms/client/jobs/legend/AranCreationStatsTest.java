package net.swordie.ms.client.jobs.legend;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;

import java.util.HashSet;

/**
 * GMS makes a new Aran at Lv. 1 as a beginner (2000, STR 12 DEX 5 INT 4 LUK 4, 50 HP, 5 MP) in Heroes' Barracks
 * (993218100), whose onUserEnter asks the story's SKIP or PLAY. Bots and !makechar keep the Snow Island Ice Cave start.
 */
public class AranCreationStatsTest {

    private static final int GMS_START_FIELD = 993218100;
    private static final int ICE_CAVE_FIELD = 140090010;

    @Rule public StandInDatabase db = new StandInDatabase();

    private static Char newAran() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().setAvatarLook(new AvatarLook(true));
        chr.setSkills(new HashSet<>());
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.getAvatarData().getCharacterStat().setJob(JobEnum.LEGEND.getJobId()); // as the login sets it
        return chr;
    }

    @Test
    public void aPlayersAranStartsAtLevelOneInHeroesBarracks() {
        Char chr = newAran();

        Assert.assertTrue(new Aran(chr).setTutorialCreationStats(chr));

        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        Assert.assertEquals(GMS_START_FIELD, cs.getPosMap());
        Assert.assertEquals(JobEnum.LEGEND.getJobId(), cs.getJob());
        Assert.assertEquals(1, cs.getLevel());
        Assert.assertEquals(12, cs.getStr());
        Assert.assertEquals(5, cs.getDex());
        Assert.assertEquals(4, cs.getInt());
        Assert.assertEquals(4, cs.getLuk());
        Assert.assertEquals(50, cs.getMaxHp());
        Assert.assertEquals(5, cs.getMaxMp());
    }

    @Test
    public void botsAndMakecharKeepTheIceCaveStart() {
        Char chr = newAran();

        new Aran(chr).setCharCreationStats(chr);

        Assert.assertEquals(ICE_CAVE_FIELD, chr.getAvatarData().getCharacterStat().getPosMap());
    }
}

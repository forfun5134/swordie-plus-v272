package net.swordie.ms.client.jobs.sengoku;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;

import java.util.HashSet;

/**
 * GMS makes a new Hayato at Lv. 1 as a beginner (4001, STR 12 DEX 5 INT 4 LUK 4, 50 HP, 5 MP) in 807100010 with no
 * secondary worn, and asks SKIP or PLAY there.
 */
public class HayatoCreationStatsTest {

    private static final int GMS_START_FIELD = 807100010;

    @Rule public StandInDatabase db = new StandInDatabase();

    private static Char newHayato() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().setAvatarLook(new AvatarLook(true));
        chr.setSkills(new HashSet<>());
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        return chr;
    }

    @Test
    public void aPlayersHayatoStartsAtLevelOneInTheMapThatAsksSkipOrPlay() {
        Char chr = newHayato();
        Hayato handler = new Hayato(chr);
        chr.getAvatarData().getCharacterStat().setJob(JobEnum.HAYATO.getJobId()); // as the login sets it

        Assert.assertTrue(handler.setTutorialCreationStats(chr));

        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        Assert.assertEquals(GMS_START_FIELD, cs.getPosMap());
        Assert.assertEquals(JobEnum.HAYATO.getJobId(), cs.getJob());
        Assert.assertEquals(1, cs.getLevel());
        Assert.assertEquals(12, cs.getStr());
        Assert.assertEquals(5, cs.getDex());
        Assert.assertEquals(4, cs.getInt());
        Assert.assertEquals(4, cs.getLuk());
        Assert.assertEquals(50, cs.getMaxHp());
        Assert.assertEquals(5, cs.getMaxMp());
        Assert.assertNull(chr.getEquippedInventory().getItemBySlot(BodyPart.Shield.getVal()));
    }
}

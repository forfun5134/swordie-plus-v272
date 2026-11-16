package net.swordie.ms.client.jobs.anima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.HashSet;

/**
 * Soul Immeasurable's divine strikes: one per direct attack that lands, one per u (3) Storm-type hits. Each of the
 * twelve blade hits of a Blade of the Unbound Heart cast and its final attack is one strike (272 End Bosses.txt
 * 18:39:35.279: twelve blade attacks, twelve blossom strikes).
 */
public class RenStrikeCountTest {

    private static final int BLADES_PER_CAST = 12;

    private Ren ren;

    @Before
    public void aRenWithSoulImmeasurable() {
        GameDataAssume.skills();
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setSkills(new HashSet<>());
        chr.setQuestManager(new QuestManager(chr));
        ren = new Ren(chr);
        chr.setJobHandler(ren);
        Skill soul = SkillData.getSkillDeepCopyById(Ren.SOUL_IMMEASURABLE);
        soul.setCurrentLevel(30);
        chr.getSkills().add(soul);
    }

    @Test
    public void everyDirectAttackStrikes() {
        for (int i = 0; i < 4; i++) {
            Assert.assertTrue(ren.countStrike(Ren.HEXA_YEARS_UNCOUNTED));
        }
    }

    @Test
    public void stormStrikesEveryThirdHit() {
        boolean[] expected = {false, false, true, false, false, true};
        for (boolean strike : expected) {
            Assert.assertEquals(strike, ren.countStrike(Ren.HEXA_PLUM_BLOSSOM_SWORD_STORM));
        }
    }

    @Test
    public void everyBladeOfTheUnboundHeartHitStrikes() {
        for (int blade = 0; blade < BLADES_PER_CAST; blade++) {
            Assert.assertTrue(ren.countStrike(Ren.BLADE_OF_THE_UNBOUND_HEART));
        }
        Assert.assertTrue(ren.countStrike(Ren.BLADE_OF_THE_UNBOUND_HEART_ATT));
    }
}

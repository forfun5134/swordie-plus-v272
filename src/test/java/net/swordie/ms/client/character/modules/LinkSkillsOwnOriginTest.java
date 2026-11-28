package net.swordie.ms.client.character.modules;

import org.junit.BeforeClass;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.jobs.flora.Ark;
import org.junit.Test;

import java.util.HashSet;

import static org.junit.Assert.assertEquals;

public class LinkSkillsOwnOriginTest {
    /** Skips without the generated item and skill data (a plain `mvn package` has none). */
    @BeforeClass
    public static void needsGameData() {
        GameDataAssume.dats();
    }

    private static Char ark(int job, int level) {
        Char chr = new Char();
        chr.setId(1);
        CharacterStat stat = new CharacterStat("Ark", job);
        stat.setLevel(level);
        AvatarData data = new AvatarData();
        data.setCharacterStat(stat);
        chr.setAvatarData(data);
        chr.setSkills(new HashSet<>());
        return chr;
    }

    @Test
    public void arkBelowLevel70HoldsSolusAtLevelOne() {
        Char chr = ark(15500, 52);
        LinkSkillsModule.apply(chr, false);
        assertEquals(1, chr.getSkill(Ark.SOLUS).getCurrentLevel());
    }

    @Test
    public void arkSolusLevelFollowsCharacterLevel() {
        Char chr = ark(15512, 212);
        LinkSkillsModule.apply(chr, false);
        assertEquals(3, chr.getSkill(Ark.SOLUS).getCurrentLevel());
    }

    @Test
    public void firstAdvanceToArkGivesSolusBeforeLevel70() {
        Char chr = ark(15500, 52);
        LinkSkillsModule.onFirstJobAdvance(chr);
        LinkSkillsModule.onLevelOrJobChange(chr);
        assertEquals(1, chr.getSkill(Ark.SOLUS).getCurrentLevel());
    }
}

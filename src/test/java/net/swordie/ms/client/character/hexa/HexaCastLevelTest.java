package net.swordie.ms.client.character.hexa;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.loaders.HexaCoreData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/** The level of a cast with no skill record comes from the HEXA nodes loaded at login, never from a database read. */
public class HexaCastLevelTest {
    private static final short ZERO = 10112;
    private static final int ZERO_MASTERY_NODE = 20000038;
    private static final int NODE_SKILL = 101141000;
    private static final int NODE_LEVEL = 17;

    private boolean databaseClosed;
    private Char chr;

    @Before
    public void setUp() {
        chr = new Char() {
            @Override
            public List<HexaSkill> getHexaSkills() {
                if (databaseClosed) {
                    throw new AssertionError("HEXA nodes read from the database on a cast");
                }
                return super.getHexaSkills();
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setJob(ZERO);
    }

    @Test
    public void aCastBeforeTheNodesLoadReadsNoDatabase() {
        chr.setId(106);
        databaseClosed = true;

        assertEquals(0, HexaModule.boostedCastLevel(chr, NODE_SKILL, NODE_LEVEL));
    }

    @Test
    public void aMasteryNodesSkillGoesAtTheLoadedNodesLevelAtMostTheSentOne() {
        GameDataAssume.wz();
        Assume.assumeNotNull("the game data is older than v272", HexaCoreData.getSkillCore(ZERO_MASTERY_NODE));
        chr.getHexaSkills().add(new HexaSkill(ZERO_MASTERY_NODE, NODE_LEVEL));
        chr.setId(106);
        databaseClosed = true;

        assertEquals(NODE_LEVEL, HexaModule.boostedCastLevel(chr, NODE_SKILL, 30));
        assertEquals(5, HexaModule.boostedCastLevel(chr, NODE_SKILL, 5));
    }
}

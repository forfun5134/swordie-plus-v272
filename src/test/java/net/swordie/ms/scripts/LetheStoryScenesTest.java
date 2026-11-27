package net.swordie.ms.scripts;

import org.junit.BeforeClass;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.avatar.AvatarLook;
import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Lethe's story scenes against what GMS v272 sent to a male and a female Lethe (src/test/resources/flows): every line
 * Lethe speaks shows the Lethe of the character's gender (3007121 male, 3007120 female), the Bedroom's male Lethe
 * object is shown to a male and hidden from a female, and each scene still leads into the next one.
 */
public class LetheStoryScenesTest {
    /** Skips without the generated item and skill data (a plain `mvn package` has none). */
    @BeforeClass
    public static void needsGameData() {
        GameDataAssume.dats();
    }


    private static final int MALE = 0;
    private static final int FEMALE = 1;
    private static final short LETHE_BEGINNER = 19000;
    private static final short STORY_LEVEL = 10;
    private static final String STORY_FIGHT = "enter_lethe_mp";
    /** Map.wz onUserEnter where it isn't the map's own enter script. */
    private static final Map<Integer, String> FIELD_SCRIPTS = Map.of(
            301080000, "enter_lethe", 993299750, STORY_FIGHT, 993299760, STORY_FIGHT, 993299770, STORY_FIGHT,
            993299780, STORY_FIGHT, 993299790, STORY_FIGHT);
    /** Map.wz: the tower floor's exit portal. */
    private static final Map<Integer, String> PORTAL_SCRIPTS = Map.of(993299770, "lethe_mp_out");
    /** The job quests' items: GMS hands out Quills the scripts do not. */
    private static final Set<String> LEFT_OUT = Set.of("item");

    private final List<String> sent = new ArrayList<>();

    private static Char lethe(int gender) {
        Char chr = mock(Char.class);
        AvatarData avatar = mock(AvatarData.class);
        AvatarLook look = mock(AvatarLook.class);
        when(look.getGender()).thenReturn(gender);
        when(avatar.getAvatarLook()).thenReturn(look);
        when(chr.getAvatarData()).thenReturn(avatar);
        when(chr.getJob()).thenReturn(LETHE_BEGINNER);
        when(chr.getLevel()).thenReturn(STORY_LEVEL);
        return chr;
    }

    private void assertPlaysAsGms(String flow, int gender) throws IOException {
        ScriptFlow.assertPlaysAsGms(flow, sent, Map.of("player", lethe(gender), "endQuests", Map.of(), "endMobs",
                Map.of(), "anyValue", Set.of(), "startNeeds", Map.of(), "fieldScripts", FIELD_SCRIPTS, "portalScripts",
                PORTAL_SCRIPTS, "npcScripts", Map.of()), LEFT_OUT);
    }

    /** PLAY, through the dream and back. */
    @Test
    public void aMaleLethesOpeningPlaysAsGmsSentIt() throws IOException {
        assertPlaysAsGms("lethe-272-male-opening.tsv", MALE);
    }

    /** SKIP. */
    @Test
    public void aFemaleLethesRoomHidesTheMaleLethe() throws IOException {
        assertPlaysAsGms("lethe-272-female-opening.tsv", FEMALE);
    }

    @Test
    public void aMaleLethesThirdAndFourthJobScenesPlayAsGmsSentThem() throws IOException {
        assertPlaysAsGms("lethe-272-male-third-fourth.tsv", MALE);
    }

    @Test
    public void aFemaleLethesThirdAndFourthJobScenesPlayAsGmsSentThem() throws IOException {
        assertPlaysAsGms("lethe-272-female-third-fourth.tsv", FEMALE);
    }
}

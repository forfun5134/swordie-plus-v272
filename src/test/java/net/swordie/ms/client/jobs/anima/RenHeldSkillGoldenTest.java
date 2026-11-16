package net.swordie.ms.client.jobs.anima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.WvsContext;
import org.junit.Assert;
import org.junit.Test;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.KeyDownMoving;
import static org.mockito.Mockito.mock;

/** The buff packet GMS sends when Ren presses a held skill, up to the flags before the stat count. */
public class RenHeldSkillGoldenTest {

    private static final String ZEROS = "00000000000000000000000000000000";
    private static final String MASK = "A5000000000000000000000000000000" + ZEROS + ZEROS
            + "00000000000000000000000000010000" + ZEROS + ZEROS + ZEROS + ZEROS + ZEROS + ZEROS;
    private static final String ENTRY_TAIL = "0000000000000000" + "00000000000100000000000000000000"
            + "000000000000010101";

    private static String press(int skillId) {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Option o = new Option(1, skillId, 0);
        o.xOption = Ren.KEY_DOWN_MOVING_X;
        tsm.putCharacterStatValue(KeyDownMoving, o);
        return PacketBytes.hex(WvsContext.temporaryStatSet(tsm)).replace(" ", "");
    }

    private static void assertPress(int skillId, String reason) {
        String expected = MASK + "00000100" + reason + ENTRY_TAIL;
        Assert.assertEquals(expected, press(skillId).substring(0, expected.length()));
    }

    @Test
    public void stormPressMatchesGms() {
        assertPress(Ren.PLUM_BLOSSOM_SWORD_STORM, "E8829A09");
    }

    @Test
    public void liltingPetalPressMatchesGms() {
        assertPress(Ren.LILTING_PETAL, "2BAE9809");
    }
}

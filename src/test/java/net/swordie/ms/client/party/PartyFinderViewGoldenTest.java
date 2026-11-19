package net.swordie.ms.client.party;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;

import java.lang.reflect.Field;

/** A Party Finder ad as the board's view shows it, against the GMS view of a one-member ad. */
public class PartyFinderViewGoldenTest {

    @Rule public StandInDatabase database = new StandInDatabase();

    private static final int CHAR_ID = 0x00112233;

    private static final String VIEW =
            "D700540B0000002659070001003322110033221100040054657373083B0000000000"
            + "00220100002D000000020000002300000000000046050000E4020000CF250000"
            + "C664F01C00000000000000000000000001281BC2EE8A8D3B85308881139F8ECC"
            + "44CC70A3D9018405970C0000000000003258020480FFFF000051656D5951AF14"
            + "018050D8581A0000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000002900000000000000000000000000000000"
            + "0000000033221100000000001C0000000409007465737420346D616E00000000"
            + "000000000000000000000000000000000000000000F0514CA40E6CDD01040054"
            + "65737309007465737420346D616EC40C76BB891A0000FF332211000100000004"
            + "005465737333221100000000000000";

    /** Party id, world, channel, Arcane and Sacred Force, union level, activity points, the look, the ad's time and sender account. */
    private static final int[][] OPEN = {{7, 4}, {39, 4}, {54, 8}, {47, 4}, {62, 4}, {66, 8}, {82, 480}, {631, 8}, {656, 8}};

    private static Char leader() {
        Char chr = MockUtil.createChar();
        chr.setId(CHAR_ID);
        try {
            Field online = Char.class.getDeclaredField("online");
            online.setAccessible(true);
            online.setBoolean(chr, true);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        World kronos = new World(WorldId.Kronos, "Kronos", 0, "", 100, 100, 0, 0, false, WorldType.Reboot);
        chr.setClient(new Client(null, new byte[4], new byte[4]) {
            @Override public World getWorld() { return kronos; }
        });
        chr.setUser(new User());
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().getCharacterStat().setName("Tess");
        chr.getAvatarData().getCharacterStat().setJob(15112);
        chr.getAvatarData().getCharacterStat().setLevel(290);
        return chr;
    }

    @Test
    public void view() {
        Char chr = leader();
        PartyRecruitment.Post post = new PartyRecruitment.Post(28, 4, "test 4man", 0, 0, 0, 0, 0);
        int id = PartyRecruitment.postHosted(chr, () -> chr, post);
        Assert.assertTrue(id > 0);
        OutPacket packet = PartyRecruitment.viewResult(chr, id);
        PartyRecruitment.endHosted(id);
        byte[] expected = bytes(VIEW);
        String actualHex = PacketBytes.hex(packet).replace(" ", "");
        byte[] actual = bytes(actualHex);
        Assert.assertEquals(expected.length, actual.length);
        for (int[] range : OPEN) {
            System.arraycopy(actual, range[0], expected, range[0], range[1]);
        }
        Assert.assertEquals(hex(expected), actualHex);
    }

    private static byte[] bytes(String hex) {
        byte[] b = new byte[hex.length() / 2];
        for (int i = 0; i < b.length; i++) {
            b[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
        }
        return b;
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X", b & 0xff));
        }
        return sb.toString();
    }
}

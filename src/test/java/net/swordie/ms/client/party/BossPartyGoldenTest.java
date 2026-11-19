package net.swordie.ms.client.party;

import net.swordie.ms.enums.WorldId;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Rule;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.ActivityPoints;
import net.swordie.ms.client.character.BroadcastMsg;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Assert;
import org.junit.Test;

import java.lang.reflect.Field;

/** The solo party of a boss entry, against the Easy Zakum entry. */
public class BossPartyGoldenTest {

    @Rule public StandInDatabase database = new StandInDatabase();

    private static final int CHAR_ID = 0x00D3D6DD;
    private static final int PARTY_ID = 0x000E2B63;
    private static final String KEY = "13883101_26/11/08/15/54_77374";

    private static final String CREATE =
            "D7001F632B0E0000000000FFC99A3BFFC99A3B000000000000000000000000DD"
            + "D6D300DDD6D30008004B616E616E617A7973100000000000003C0000002D0000"
            + "00020000000000000000000000000000000000008E0000002A0B000000000000"
            + "000000000000000001A854D1363E4CA495FFE38FBF93FF6155ACF07F984B8401"
            + "6800000000000000935F020080FFFF00C0FFF03FFC0FFF0302C052985B985B98"
            + "5E1E000000000000000000000000000000000000000000000000000000000000"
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
            + "00000000000000291E004B616E616E617A792773205061727479000065723D31"
            + "0000280000000000010001000000FFFFFFFFDDD6D3001D003133383833313031"
            + "5F32362F31312F30382F31352F35345F3737333734";

    private static final String LOAD =
            "D7001E01632B0E0000DDD6D300DDD6D30008004B616E616E617A797310000000"
            + "0000003C0000002D000000020000000000000000000000000000000000008E00"
            + "00002A0B000000000000000000000000000001A854D1363E4CA495FFE38FBF93"
            + "FF6155ACF07F984B84016800000000000000935F020080FFFF00C0FFF03FFC0F"
            + "FF0302C052985B985B985E1E0000000000000000000000000000000000000000"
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
            + "0000000000000000000000000000000000290000000000000000000000000000"
            + "000000000000DDD6D30000000000F8EBB0100000000000000000000000000000"
            + "000000000000FFC99A3BFFC99A3B000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000001E"
            + "004B616E616E617A792773205061727479000065723D31000028000000000001"
            + "0001000000FFFFFFFF1D0031333838333130315F32362F31312F30382F31352F"
            + "35345F3737333734";

    /** The world, channel, union level and look come from the client and account; the name field's padding is stale memory. */
    private static final int[][] CREATE_OPEN = {{61, 4}, {69, 4}, {84, 4}, {104, 480}, {604, 14}};
    private static final int[][] LOAD_OPEN = {{39, 4}, {47, 4}, {62, 4}, {82, 480}, {755, 14}};

    private static void setOnline(Char chr) {
        try {
            Field online = Char.class.getDeclaredField("online");
            online.setAccessible(true);
            online.setBoolean(chr, true);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Party party() {
        Char chr = MockUtil.createChar();
        chr.setId(CHAR_ID);
        setOnline(chr);
        chr.setUser(new User());
        chr.getAvatarData().getCharacterStat().setName("Kananazy");
        chr.getAvatarData().getCharacterStat().setJob(4211);
        chr.getAvatarData().getCharacterStat().setLevel(60);
        chr.getAvatarData().getCharacterStat().setPosMap(280030200);
        chr.setQuestManager(new QuestManager(chr));
        Quest points = new Quest();
        points.setQRKey(ActivityPoints.RECORD);
        points.setQrValue(ActivityPoints.value(2858, 2858, "202611081554"));
        chr.getQuestManager().getQuests().put(ActivityPoints.RECORD, points);
        Party party = new Party();
        party.setId(PARTY_ID);
        party.setName("Kananazy's Party");
        party.setAppliable(true);
        party.setKey(KEY);
        party.setWorld(new World(WorldId.Kronos, "Kronos", 0, "", 100, 100, 0, 0, false, WorldType.Reboot));
        party.addPartyMember(chr);
        return party;
    }

    private static void assertSame(String expectedHex, int[][] open, OutPacket packet) {
        byte[] expected = bytes(expectedHex);
        byte[] actual = bytes(PacketBytes.hex(packet).replace(" ", ""));
        Assert.assertEquals(expected.length, actual.length);
        for (int[] range : open) {
            System.arraycopy(actual, range[0], expected, range[0], range[1]);
        }
        Assert.assertEquals(PacketBytes.hex(packet).replace(" ", ""), hex(expected));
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

    @Test
    public void create() {
        Party party = party();
        assertSame(CREATE, CREATE_OPEN, WvsContext.partyResult(PartyResult.createNewParty(party)));
    }

    @Test
    public void load() {
        Party party = party();
        assertSame(LOAD, LOAD_OPEN, WvsContext.partyResult(PartyResult.loadParty(party, party.getPartyLeader().getChr())));
    }

    @Test
    public void instanceEnter() {
        PacketBytes.assertBytes("D7001D", WvsContext.partyResult(PartyResult.instanceEnter()));
    }

    @Test
    public void slideNoticeOffOnFieldEntry() {
        PacketBytes.assertBytes("E800 04 00", WvsContext.broadcastMsg(BroadcastMsg.slideNoticeOff()));
    }

    @Test
    public void inviteSent() {
        PacketBytes.assertBytes("D7 00 2F 00000000 0A00 4173797555 6E61756B69".replace(" ", ""),
                WvsContext.partyResult(PartyResult.inviteResult(0, "AsyuUnauki")));
    }

    @Test
    public void leaveWithoutParty() {
        Char chr = MockUtil.createChar();
        chr.setId(0x00CCDC84);
        PartyMember member = new PartyMember(chr);
        PacketBytes.assertBytes("D700 23 84DCCC00 00",
                WvsContext.partyResult(PartyResult.withdrawParty(null, member, false, false, chr)));
    }

    @Test
    public void memberLevel() {
        Char chr = MockUtil.createChar();
        chr.setId(0x00D3AC3B);
        chr.getAvatarData().getCharacterStat().setLevel(0x66);
        PacketBytes.assertBytes("D700 45 01 3BACD300 02000000 66000000", WvsContext.partyResult(PartyResult.changeLevelOrJob(chr)));
    }

    @Test
    public void answers() {
        Assert.assertEquals(PartyAnswer.ACCEPTED, PartyAnswer.fromVal(5));
        Assert.assertEquals(PartyAnswer.DECLINED, PartyAnswer.fromVal(4));
        Assert.assertTrue(PartyAnswer.isReplyType(47) && PartyAnswer.isReplyType(49) && !PartyAnswer.isReplyType(50));
    }

    @Test
    public void inviteDraftEndsWhenAnswered() {
        Party party = party();
        party.setUnannounced(true);
        party.addPendingInvite(7);
        party.addPendingInvite(8);
        party.dropInvite(7);
        Assert.assertFalse(party.isEmpty());
        party.dropInvite(8);
        Assert.assertTrue(party.isEmpty());
    }

    @Test
    public void joinRequestResults() {
        PacketBytes.assertBytes("D700 31 04000000 0300 416263", WvsContext.partyResult(PartyResult.joinRequestResult(4, "Abc")));
        PacketBytes.assertBytes("D700 2F 04000000 0300 416263", WvsContext.partyResult(PartyResult.inviteResult(4, "Abc")));
    }
}

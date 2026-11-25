package net.swordie.ms.client.party;

import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.Mockito;

import java.lang.reflect.Field;

/**
 * The Party window's Combat Power: each member entry carries the member's latest Combat Power in the long after
 * the union level. GMS v272 Khali.txt 21:42:30.358 (party created, the member at Lv. 203 with 60 Arcane Force) sends
 * 173323 there, the RecentAP of quest-ex 101635 at that moment (its MaxAP was 495076), and 0 in the long after it.
 * The name is scrubbed to one of the same length and the character id to a test id.
 */
public class PartyCombatPowerGoldenTest {

    @Rule public StandInDatabase database = new StandInDatabase();

    private static final int CHAR_ID = 9000001;
    private static final int PARTY_ID = 0x000167A7;
    private static final long COMBAT_POWER = 173323;

    private static final String CREATE =
            "D7001FA767010000000000FFC99A3BFFC99A3B00000000000000000000000041"
            + "548900415489000B0050617274796D656D626572343C000000000000CB000000"
            + "2D00000002000000010000000000003C00000000000000A12200000BA5020000"
            + "00000000000000000000000728F5C848A2FFF13FFF138FFE87FFD95D14F16399"
            + "0884039C0C000000000000C65A020080FFFF0040800095CCFFF03FFC0F0B0050"
            + "617274796D656D62657200000000000000000000000000000000000000000000"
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
            + "000000000000000000002B1E0050617274796D656D6265722773205061727479"
            + "0065720000280000000000010001000000FFFFFFFF415489001C003930303030"
            + "30315F32362F31312F32312F30342F34325F3736343639";

    /** World, channel and union level come from the login and account, the look from the avatar, and the name field's padding is stale memory. */
    private static final int[][] OPEN = {{64, 4}, {72, 4}, {87, 4}, {107, 480}, {608, 11}};
    private static final int COMBAT_POWER_AT = 91;

    private static Char member(long reportedCombatPower) {
        Char chr = Mockito.spy(MockUtil.createChar());
        chr.setId(CHAR_ID);
        try {
            Field online = Char.class.getDeclaredField("online");
            online.setAccessible(true);
            online.setBoolean(chr, true);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        chr.setUser(new User());
        chr.getAvatarData().getCharacterStat().setName("Partymember");
        chr.getAvatarData().getCharacterStat().setJob(15412);
        chr.getAvatarData().getCharacterStat().setLevel(203);
        chr.getAvatarData().getCharacterStat().setReportedCombatPower(reportedCombatPower);
        Mockito.doReturn(60).when(chr).getArcaneForce();
        return chr;
    }

    private static Party party(Char chr) {
        Party party = new Party();
        party.setId(PARTY_ID);
        party.setName("Partymember's Party");
        party.setAppliable(true);
        party.setKey("9000001_26/11/21/04/42_76469");
        party.setWorld(new World(WorldId.Kronos, "Kronos", 0, "", 100, 100, 0, 0, false, WorldType.Reboot));
        party.addPartyMember(chr);
        return party;
    }

    private static byte[] bytes(OutPacket packet) {
        return bytes(PacketBytes.hex(packet).replace(" ", ""));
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

    private static long longAt(byte[] b, int at) {
        long v = 0;
        for (int i = 7; i >= 0; i--) {
            v = (v << 8) | (b[at + i] & 0xff);
        }
        return v;
    }

    @Test
    public void createCarriesTheMembersCombatPower() {
        byte[] actual = bytes(WvsContext.partyResult(PartyResult.createNewParty(party(member(COMBAT_POWER)))));
        byte[] expected = bytes(CREATE);
        Assert.assertEquals(expected.length, actual.length);
        Assert.assertEquals(COMBAT_POWER, longAt(expected, COMBAT_POWER_AT));
        Assert.assertEquals(0, longAt(expected, COMBAT_POWER_AT + 8));
        for (int[] range : OPEN) {
            System.arraycopy(actual, range[0], expected, range[0], range[1]);
        }
        Assert.assertEquals(hex(expected), hex(actual));
    }

    @Test
    public void theCombatPowerFollowsTheMembersLatestReport() {
        Char chr = member(COMBAT_POWER);
        Party party = party(chr);
        chr.getAvatarData().getCharacterStat().setReportedCombatPower(495076);
        byte[] actual = bytes(WvsContext.partyResult(PartyResult.createNewParty(party)));
        Assert.assertEquals(495076, longAt(actual, COMBAT_POWER_AT));
        Assert.assertEquals(0, longAt(actual, COMBAT_POWER_AT + 8));
    }
}

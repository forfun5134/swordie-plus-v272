package net.swordie.ms.client.party;

import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.Login;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.LoginType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;

import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Map;

import static org.junit.Assert.assertEquals;

/**
 * A party member's world and world type (PARTY_RESULT member, 272 0x140efd650 +0x24/+0x28) as GMS v272 sends them:
 * Heroic 45 in gms-1112-v272-friend1112 272 End Bosses 18:34:48.168, Challenger-Heroic 52 in gms-1111-v272-1111-night
 * 2026-11-11 2234 Channel 1 23:25:21.875. GMS sends 9 for Quanah 40 (gms-1112-v272-friend1112c Quanah World Bosses
 * 21:50:17.405); ours stays the character login's third int (2 there), which 0x1432a66f0 checks it against.
 */
public class PartyMemberWorldTypeGoldenTest {

    @Rule public StandInDatabase database = new StandInDatabase();

    private static final String NAME = "Tester";
    private static final int WORLD_OFFSET = 4 + 4 + 2 + NAME.length() + 3 * 4;

    @After public void clear() { FeatureOverrides.clear(); }

    private static String worldAndType(World world) throws ReflectiveOperationException {
        Char chr = MockUtil.createChar();
        chr.setId(7);
        chr.setUser(new User());
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().getCharacterStat().setName(NAME);
        Field online = Char.class.getDeclaredField("online");
        online.setAccessible(true);
        online.setBoolean(chr, true);
        Party party = new Party();
        party.setId(1);
        party.setWorld(world);
        party.addPartyMember(chr);
        OutPacket out = new OutPacket();
        party.encodeMember(out, party.getPartyLeader());
        byte[] data = out.getData();
        return HexFormat.of().withUpperCase().formatHex(Arrays.copyOfRange(data, WORLD_OFFSET, WORLD_OFFSET + 8));
    }

    @Test public void heroic() throws ReflectiveOperationException {
        FeatureOverrides.setWorld(WorldId.Kronos.getVal(), Map.of());
        assertEquals("2D000000" + "02000000",
                worldAndType(new World(WorldId.Kronos, "Kronos", 0, "", 100, 100, 0, 0, false, WorldType.Reboot)));
    }

    @Test public void challengerHeroic() throws ReflectiveOperationException {
        FeatureOverrides.setWorld(WorldId.Challenger.getVal(), Map.of(Feature.CHALLENGER_WORLD, true));
        assertEquals("34000000" + "07000000",
                worldAndType(new World(WorldId.Challenger, "Challenger", 1, "", WorldType.Reboot)));
    }

    private static final int CHARACTER_LOGIN_RULE_SECTION = 2 + 1 + 2 + 1 + 4 + 2 + 4 + 4 + 4;

    private static void assertMatchesCharacterLogin(World world) throws ReflectiveOperationException {
        int memberType = ByteBuffer.wrap(HexFormat.of().parseHex(worldAndType(world))).order(ByteOrder.LITTLE_ENDIAN).getInt(4);
        byte[] login = Login.selectCharacterResult(LoginType.Success, (byte) 0, 8585, 7, world).getData();
        int ruleSection = ByteBuffer.wrap(login).order(ByteOrder.LITTLE_ENDIAN).getInt(CHARACTER_LOGIN_RULE_SECTION);
        assertEquals(world.getWorldId() + " " + world.getWorldType(), ruleSection, memberType);
    }

    @Test public void everyWorldKindMatchesTheCharacterLogin() throws ReflectiveOperationException {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        FeatureOverrides.setWorld(WorldId.Kronos.getVal(), Map.of());
        FeatureOverrides.setWorld(WorldId.Quanah.getVal(), Map.of());
        FeatureOverrides.setWorld(WorldId.Challenger.getVal(), Map.of(Feature.CHALLENGER_WORLD, true));
        assertMatchesCharacterLogin(new World(WorldId.Bera, "Bera", 0, "", 100, 100, 0, 0, false, WorldType.Normal));
        assertMatchesCharacterLogin(new World(WorldId.Kronos, "Kronos", 0, "", 100, 100, 0, 0, false, WorldType.Reboot));
        assertMatchesCharacterLogin(new World(WorldId.Challenger, "Challenger", 1, "", WorldType.Reboot));
        assertMatchesCharacterLogin(new World(WorldId.Quanah, "Quanah", 0, "", 100, 100, 0, 0, false, WorldType.Reboot));
    }
}

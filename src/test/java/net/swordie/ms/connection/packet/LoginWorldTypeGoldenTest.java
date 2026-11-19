package net.swordie.ms.connection.packet;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.QuickStart;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.LoginType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.HexFormat;
import java.util.Map;

import static org.junit.Assert.assertEquals;

/**
 * The world-type ints of SELECT_WORLD_RESULT and SELECT_CHARACTER_RESULT against GMS: Heroic (world 45) and
 * Challenger-Heroic (world 52) from v272 logs, an Interactive world (19) from build 271 logs, none in a v272 log.
 * Masked: the login clock, the address and port, and the per-login values.
 */
public class LoginWorldTypeGoldenTest {

    @Rule public StandInDatabase database = new StandInDatabase();

    private static final int HEADER = 2;
    private static final int[] WORLD_SELECT_MASK = {4, 12};
    private static final int[] CHARACTER_LOGIN_MASK = {4, 10, 26, 30, 42, 43, 51, 55, 59, 63};

    @Before public void worlds() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        FeatureOverrides.setWorld(WorldId.Kronos.getVal(), Map.of());
    }

    @After public void clear() { FeatureOverrides.clear(); }

    private static World heroic() {
        return new World(WorldId.Kronos, "Kronos", 0, "", 100, 100, 0, 0, false, WorldType.Reboot);
    }

    private static World interactive() {
        return new World(WorldId.Bera, "Bera", 0, "", 100, 100, 0, 0, false, WorldType.Normal);
    }

    private static World challengerHeroic() {
        FeatureOverrides.setWorld(WorldId.Challenger.getVal(), Map.of(Feature.CHALLENGER_WORLD, true));
        return new World(WorldId.Challenger, "Challenger", 1, "", WorldType.Reboot);
    }

    private static String masked(String hex, int[] ranges) {
        StringBuilder sb = new StringBuilder(hex);
        for (int i = 0; i < ranges.length; i += 2) {
            for (int b = ranges[i]; b < ranges[i + 1] && b * 2 < sb.length(); b++) {
                sb.replace(b * 2, b * 2 + 2, "..");
            }
        }
        return sb.toString();
    }

    private static void assertGms(String gms, byte[] ours, int[] mask) {
        String expected = gms.replace(" ", "");
        String actual = HexFormat.of().withUpperCase().formatHex(ours, HEADER, Math.min(ours.length, HEADER + expected.length() / 2));
        assertEquals(masked(expected, mask), masked(actual, mask));
    }

    private static byte[] worldSelect(World world) {
        return Login.selectWorldResult(null, new Account(null, 1), (byte) 0, world, 1, false,
                new QuickStart.Records(QuickStart.Entry.NONE, QuickStart.Entry.NONE)).getData();
    }

    private static byte[] characterLogin(World world, int charId) {
        return Login.selectCharacterResult(LoginType.Success, (byte) 0, 8585, charId, world).getData();
    }

    /** gms-1111-v272-fixed 2026-11-11 1621 Login 16:22:43.101, world 45. */
    @Test public void heroicWorldSelect() {
        assertGms("00 00 00 00 30 FD 14 EF 3B 72 DD 01 2D 00 00 00 00 00 00 00 02 00 00 00 02 00 00 00 02 00 00 00",
                worldSelect(heroic()), WORLD_SELECT_MASK);
    }

    /** gms-1111-v272-fixed 2026-11-11 1621 Login 16:22:51.941. */
    @Test public void heroicCharacterLogin() {
        assertGms("00 00 00 00 23 9B CC CF 89 21 3B D5 D3 00 02 00 00 00 02 00 00 00 02 00 00 00 3F 32 7C 09 00 00 00 00"
                        + " 00 00 14 E8 03 00 00 00 00 00 00 00 00 00 00 00 00 54 4A E1 BA 04 00 00 00 94 98 2B 71",
                characterLogin(heroic(), 0xD3D53B), CHARACTER_LOGIN_MASK);
    }

    /** gms-1115-v272-bowmaster 2026-11-15 1353 Login 13:54:00.701, world 52. */
    @Test public void challengerHeroicWorldSelect() {
        assertGms("00 00 00 00 70 32 86 D2 4B 75 DD 01 34 00 00 00 00 00 00 00 07 00 00 00 07 00 00 00 07 00 00 00",
                worldSelect(challengerHeroic()), WORLD_SELECT_MASK);
    }

    /** gms-1115-v272-bowmaster 2026-11-15 1353 Login 13:55:47.130. */
    @Test public void challengerHeroicCharacterLogin() {
        assertGms("00 00 00 00 2C EA A3 0A 89 21 EE F6 C7 00 07 00 00 00 07 00 00 00 07 00 00 00 41 3A 4E 1D 00 00 00 00"
                        + " 00 00 14 E8 03 00 00 00 04 00 00 00 00 00 00 00 00 02 BA 64 E8 04 00 00 00 1A 0C D9 A3",
                characterLogin(challengerHeroic(), 0xC7F6EE), CHARACTER_LOGIN_MASK);
    }

    /** Build 271: gms-1104-183035_8484-login 18:31:04.907, world 19 (Interactive); the world id is masked. */
    @Test public void interactiveWorldSelect() {
        assertGms("00 00 00 00 F0 26 01 B5 CD 6C DD 01 13 00 00 00 00 00 00 00 01 00 00 00 01 00 00 00 01 00 00 00",
                worldSelect(interactive()), new int[]{4, 16});
    }

    /** Build 271: gms-1104-183035_8484-login 18:31:42.853. */
    @Test public void interactiveCharacterLogin() {
        assertGms("00 00 00 00 23 A3 04 F8 89 21 82 1C 6E 04 01 00 00 00 01 00 00 00 01 00 00 00 3F B3 76 2E 00 00 00 00"
                        + " 00 00 14 E8 03 00 00 00 00 00 00 00 00 00 00 00 00 10 68 93 C7 04 00 00 00 18 8A 8E 2A",
                characterLogin(interactive(), 0x046E1C82), CHARACTER_LOGIN_MASK);
    }
}

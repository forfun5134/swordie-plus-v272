package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.world.field.instance.instancehelper.epic.EpicDungeon;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HexFormat;

import static org.junit.Assert.assertEquals;

/**
 * 272 Epic Dungeon reward windows as the client reads them. These opcodes is not known on GMS, so the bytes follow the
 * client's decoders (client-derived, not a GMS sample).
 * EPIC_DUNGEON_CLEAR_REWARD (Out 221): router 0x145f13cd0 case 0xdd -> 0x145f3d2d0 -> 0x14302f460: Decode4 key,
 * Decode8 EXP, items (Decode4 n, n x (Decode4 id, Decode4 qty)), Decode4 price 1, Decode4 price 2, then two tier
 * tables. Each is Decode4 n, then per tier: Decode4 value, two maps of Decode4 m, m x (Decode4 id, Decode4 qty)
 * (0x1405ba640 for the first table, the same reads inline for the second).
 * EPIC_DUNGEON_BONUS_REWARD (Out 222): case 0xde -> 0x145f3d4a0 -> 0x143027530: the same with one more Decode4 after
 * the items.
 * 0x14302fe30 keeps the first table at +0x3a8 and the second at +0x3b8; 0x143030cc0 shows +0x3a8 as (value - 1) x EXP
 * and +0x3b8 as item quantities (second map flat, first map x the clear quantity), so the EXP table comes first.
 */
public class EpicDungeonRewardWindowLayoutTest {

    private static final int SOL = EpicDungeon.SOL_ERDA;
    private static final int FRAGMENT = EpicDungeon.FRAGMENT_TRADABLE;
    private static final int KEY = 500021;
    private static final long EXP = 123_456_789_012L;
    private static final int[][] CLEAR = {{SOL, 20}, {FRAGMENT, 30}};
    private static final int[] COST = {0, 3_000, 6_000};
    private static final int[] EXP_MULT = {1, 2, 3};
    private static final int[][][] EXP_ITEMS = {{{FRAGMENT, 5}}, {{FRAGMENT, 10}}};
    private static final int[][][] ERDA_ITEMS = {{{SOL, 2}, {FRAGMENT, 5}}, {{SOL, 4}, {FRAGMENT, 10}}};

    private static String i(int v) {
        return HexFormat.of().formatHex(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array());
    }

    private static String l(long v) {
        return HexFormat.of().formatHex(ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(v).array());
    }

    private static String items(int[]... items) {
        StringBuilder sb = new StringBuilder(i(items.length));
        for (int[] item : items) {
            sb.append(i(item[0])).append(i(item[1]));
        }
        return sb.toString();
    }

    private static String tables() {
        return i(2)
                + i(2) + items() + items(new int[]{FRAGMENT, 5})
                + i(3) + items() + items(new int[]{FRAGMENT, 10})
                + i(2)
                + i(1) + items() + items(new int[]{SOL, 2}, new int[]{FRAGMENT, 5})
                + i(2) + items() + items(new int[]{SOL, 4}, new int[]{FRAGMENT, 10});
    }

    private static String hex(OutPacket packet) {
        return HexFormat.of().formatHex(packet.getData());
    }

    @Test
    public void clearWindowSendsTheExpTiersThenTheItemTiersWithTwoMapsEach() {
        OutPacket out = EpicDungeonPacket.rewardWindow(OutHeader.EPIC_DUNGEON_CLEAR_REWARD, KEY, EXP, CLEAR, false,
                COST, EXP_MULT, EXP_ITEMS, ERDA_ITEMS);
        assertEquals("dd00" + i(KEY) + l(EXP) + items(CLEAR) + i(3_000) + i(6_000) + tables(), hex(out));
    }

    @Test
    public void bonusWindowAddsTheRecordKeyBeforeThePrices() {
        OutPacket out = EpicDungeonPacket.rewardWindow(OutHeader.EPIC_DUNGEON_BONUS_REWARD, KEY, EXP, CLEAR, true,
                COST, EXP_MULT, EXP_ITEMS, ERDA_ITEMS);
        assertEquals("de00" + i(KEY) + l(EXP) + items(CLEAR) + i(KEY) + i(3_000) + i(6_000) + tables(), hex(out));
    }
}

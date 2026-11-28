package net.swordie.ms.handlers.item;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.EquipBaseStat;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.ScrollStat;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.EveryPath;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.HeroicRules;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.config.Configurator;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.Assert.assertEquals;

/**
 * Scrolls of each kind (plain, Chaos, recover, reset, cursed, none) on equipped and bag items, through the scroll
 * request on stand-ins: each yes/no, roll, missing item, the item's kind (a plain one or Zero's weapon, one per run) and
 * the job (Zero or not, one per run) are tried both ways (every path), and every call made goes into one digest.
 * Pinned before useUpgradeScroll was split.
 */
public class UpgradeScrollPinTest {

    private static final int PATHS_PER_REQUEST = 8192;
    private static final int PLAIN_WEAPON = 1302000;
    private static final int ZERO_JOB = 10112;
    private static final int SLOTS = 5;
    private static final long OTHER_STAT = 3;
    private static final int HALF = 50;

    private static List<Map<ScrollStat, Integer>> scrolls() {
        List<Map<ScrollStat, Integer>> all = new ArrayList<>();
        all.add(new EnumMap<>(ScrollStat.class));
        all.add(stats(ScrollStat.success, 60, ScrollStat.incSTR, 2, ScrollStat.incPAD, 1));
        all.add(stats(ScrollStat.success, 60, ScrollStat.randStat, 1));
        all.add(stats(ScrollStat.randStat, 1, ScrollStat.noNegative, 1, ScrollStat.incRandVol, 1));
        all.add(stats(ScrollStat.recover, 1, ScrollStat.success, 50));
        all.add(stats(ScrollStat.reset, 1));
        all.add(stats(ScrollStat.perfectReset, 1));
        all.add(stats(ScrollStat.success, 30, ScrollStat.cursed, 50, ScrollStat.incDEX, 3));
        return all;
    }

    private static Map<ScrollStat, Integer> stats(Object... pairs) {
        Map<ScrollStat, Integer> m = new EnumMap<>(ScrollStat.class);
        for (int i = 0; i < pairs.length; i += 2) {
            m.put((ScrollStat) pairs[i], (Integer) pairs[i + 1]);
        }
        return m;
    }

    private static List<byte[]> requests() {
        List<byte[]> all = new ArrayList<>();
        for (short second : new short[]{1, InvType.DEC.getVal()}) {
            for (short ePos : new short[]{-11, 5}) {
                ByteBuffer b = ByteBuffer.allocate(4 + 2 + 2 + 2 + 2 + 1).order(ByteOrder.LITTLE_ENDIAN);
                b.putInt(1234).putShort((short) 3).putShort(second).putShort(ePos).putShort((short) 0).put((byte) 0);
                all.add(b.array());
            }
        }
        return all;
    }

    static String pin() throws Exception {
        int zeroWeapon = IntStream.range(1_500_000, 1_600_000).filter(ItemConstants::isLongOrBigSword).findFirst()
                .orElseThrow();
        Map<ScrollStat, Integer>[] scroll = new Map[1];
        int[] chaosRolls = new int[1];
        Boolean[] kind = new Boolean[1];
        Boolean[] zero = new Boolean[1];
        EveryPath[] paths = new EveryPath[1];
        paths[0] = new EveryPath(invocation -> {
            String name = invocation.getMethod().getName();
            EveryPath p = paths[0];
            switch (name) {
                case "getScrollStats":
                    return new EnumMap<>(scroll[0]);
                case "getItemBySlot":
                    return p.decide() ? null : p.valueOf(Equip.class);
                case "getItemInfoByID":
                    return p.decide() ? null : p.valueOf(ItemInfo.class);
                case "getItemId":
                    if (kind[0] == null) {
                        kind[0] = p.decide();
                    }
                    return kind[0] ? zeroWeapon : PLAIN_WEAPON;
                case "getJob":
                    if (zero[0] == null) {
                        zero[0] = p.decide();
                    }
                    return (short) (zero[0] ? ZERO_JOB : 0);
                case "getTuc":
                case "getCuc":
                case "getIuc":
                    return (short) (p.decide() ? SLOTS : 0);
                case "getBaseStat":
                    if (invocation.getArgument(0) == EquipBaseStat.tuc) {
                        return p.decide() ? (long) SLOTS : 0L;
                    }
                    return OTHER_STAT;
                default:
                    return EveryPath.USUAL;
            }
        });
        Client client = Mockito.mock(Client.class, Mockito.withSettings().stubOnly().defaultAnswer(paths[0]));
        Char chr = (Char) paths[0].valueOf(Char.class);
        Mockito.doReturn(chr).when(client).getChr();
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        String dumpPath = System.getenv("SCROLL_PIN_DUMP");
        StringBuilder dump = dumpPath == null ? null : new StringBuilder();
        int runs = 0;
        try (MockedStatic<ItemData> items = Mockito.mockStatic(ItemData.class, paths[0]);
             MockedStatic<HeroicRules> rules = Mockito.mockStatic(HeroicRules.class, paths[0]);
             MockedStatic<GameConstants> game = Mockito.mockStatic(GameConstants.class, invocation ->
                     invocation.getMethod().getName().equals("rollScrollSuccess")
                             ? paths[0].answer(invocation) : invocation.callRealMethod());
             MockedStatic<Util> util = Mockito.mockStatic(Util.class, invocation -> {
                 String name = invocation.getMethod().getName();
                 if (name.equals("succeedProp")) {
                     if ((int) invocation.getArgument(0) == HALF) {
                         return chaosRolls[0]++ % 2 == 0;
                     }
                     return paths[0].answer(invocation);
                 }
                 if (name.equals("getRandom")) {
                     return 1;
                 }
                 return invocation.callRealMethod();
             })) {
            List<Map<ScrollStat, Integer>> kinds = scrolls();
            for (int k = 0; k < kinds.size(); k++) {
                scroll[0] = kinds.get(k);
                for (byte[] bytes : requests()) {
                    runs += paths[0].explore(k + " " + HexFormat.of().formatHex(bytes), PATHS_PER_REQUEST,
                            () -> {
                                chaosRolls[0] = 0;
                                kind[0] = null;
                                zero[0] = null;
                            },
                            () -> ItemUpgradeHandler.handleUserUpgradeItemUseRequest(client, new InPacket(bytes.clone())),
                            digest, dump);
                }
            }
        }
        if (dumpPath != null) {
            Files.writeString(Path.of(dumpPath), dump);
        }
        return runs + " " + HexFormat.of().formatHex(digest.digest());
    }

    @Test
    public void everyScrollPathCallsAsBefore() throws Exception {
        String logger = ItemUpgradeHandler.class.getName();
        Level level = LogManager.getLogger(logger).getLevel();
        // the paths where a stand-in item is missing end in the handler's logged "Scroll use failed"
        Configurator.setLevel(logger, Level.OFF);
        try {
            assertEquals(PIN, pin());
        } finally {
            Configurator.setLevel(logger, level);
        }
    }

    // the Item Burning Plus piece lookup on the paths that reach its refusal and the Winter Countdown settings in the
    // traced feature values
    private static final String PIN = "2360 1a73db8f66396374f0e4476f81c010a1e68daf640bbd8e129bd24d87bb79e0ea";
}

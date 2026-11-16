package net.swordie.ms.world.shop.cashshop;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.connection.OutPacket;
import org.apache.logging.log4j.LogManager;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The lists a Cash Shop opens with (resources/data/cashshop-lists-272.tsv, GMS v272
 * SET_CASH_SHOP): the packages, the best and new items the BEST &amp; NEW
 * page shows, the limited sale schedules and the limited goods (daily deals with a stock).
 */
public final class CashShopLists {
    private static final String FILE = "cashshop-lists-272.tsv";

    private record Package(int key, int[] serialNumbers) {
    }

    private record Best(int itemClass, int serialNumber) {
    }

    private record Schedule(int flag, long start, long end, String name) {
    }

    private record Limit(int serialNumber, List<Schedule> schedules) {
    }

    private record Goods(int itemId, int[] serialNumbers, int state, int originCount, int remainCount,
                         boolean flag, int conditionFlag, int dateStart, int dateEnd, int hourStart, int hourEnd,
                         int[] week, int backgroundType, String notice, int repeatMinutes) {
    }

    /** A Cash Shop event: its name, the record's 9 ints in read order (type first), flag and description. */
    public record Event(String name, int[] ints, boolean flag, String description) {
        public int type() {
            return ints[0];
        }
    }

    private static final List<Package> PACKAGES = new ArrayList<>();
    private static final List<Best> BEST = new ArrayList<>();
    private static final List<Limit> LIMITS = new ArrayList<>();
    private static final List<Goods> GOODS = new ArrayList<>();
    private static final List<Event> EVENTS = new ArrayList<>();

    static {
        try {
            for (String line : Files.readAllLines(Path.of(ServerConstants.RESOURCES_DIR, "data", FILE),
                    StandardCharsets.UTF_8)) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] c = line.split("\t", -1);
                switch (c[0]) {
                    case "package" -> PACKAGES.add(new Package(Integer.parseInt(c[1]),
                            Arrays.stream(c[2].split(",")).mapToInt(Integer::parseInt).toArray()));
                    case "best" -> BEST.add(new Best(Integer.parseInt(c[1]), Integer.parseInt(c[2])));
                    case "limit" -> {
                        List<Schedule> schedules = new ArrayList<>();
                        for (String s : c[2].split("\\|")) {
                            String[] f = s.split(";", 4);
                            schedules.add(new Schedule(Integer.parseInt(f[0]), Long.parseLong(f[1]),
                                    Long.parseLong(f[2]), f[3]));
                        }
                        LIMITS.add(new Limit(Integer.parseInt(c[1]), schedules));
                    }
                    case "goods" -> GOODS.add(new Goods(Integer.parseInt(c[1]), ints(c[2]), Integer.parseInt(c[3]),
                            Integer.parseInt(c[4]), Integer.parseInt(c[5]), !"0".equals(c[6]), Integer.parseInt(c[7]),
                            Integer.parseInt(c[8]), Integer.parseInt(c[9]), Integer.parseInt(c[10]),
                            Integer.parseInt(c[11]), ints(c[12]), Integer.parseInt(c[13]), c[14],
                            Integer.parseInt(c[15])));
                    case "event" -> EVENTS.add(new Event(c[1], ints(c[2]), !"0".equals(c[3]), c[4]));
                    default -> {
                    }
                }
            }
        } catch (IOException e) {
            LogManager.getLogger(CashShopLists.class).error("Could not read " + FILE, e);
        }
    }

    private CashShopLists() {
    }

    private static int[] ints(String csv) {
        return Arrays.stream(csv.split(",")).mapToInt(Integer::parseInt).toArray();
    }

    /** Packages: int n, n x (int key, int n, n x int serial number). */
    public static void encodePackages(OutPacket out) {
        out.encodeInt(PACKAGES.size());
        for (Package p : PACKAGES) {
            out.encodeInt(p.key());
            out.encodeInt(p.serialNumbers().length);
            for (int sn : p.serialNumbers()) {
                out.encodeInt(sn);
            }
        }
    }

    /** The best and new items: int n, n x (byte class, int serial number). */
    public static void encodeBest(OutPacket out) {
        out.encodeInt(BEST.size());
        for (Best b : BEST) {
            out.encodeByte(b.itemClass());
            out.encodeInt(b.serialNumber());
        }
    }

    /** Limited sales: int n, n x (int serial number, int n, n x (int flag, FILETIME start, FILETIME end, string name)). */
    public static void encodeLimits(OutPacket out) {
        out.encodeInt(LIMITS.size());
        for (Limit l : LIMITS) {
            out.encodeInt(l.serialNumber());
            out.encodeInt(l.schedules().size());
            for (Schedule s : l.schedules()) {
                out.encodeInt(s.flag());
                out.encodeLong(s.start());
                out.encodeLong(s.end());
                out.encodeString(s.name());
            }
        }
    }

    /** Limited goods: short n (0 = none), int n, n x the goods record (client 0x141396960). */
    public static void encodeGoods(OutPacket out) {
        out.encodeShort(GOODS.size());
        if (GOODS.isEmpty()) {
            return;
        }
        out.encodeInt(GOODS.size());
        for (Goods g : GOODS) {
            out.encodeInt(g.itemId());
            out.encodeInt(g.serialNumbers().length);
            for (int sn : g.serialNumbers()) {
                out.encodeInt(sn);
            }
            out.encodeInt(g.state());
            out.encodeInt(g.originCount());
            out.encodeInt(g.remainCount());
            out.encodeByte(g.flag());
            out.encodeInt(g.conditionFlag());
            out.encodeInt(g.dateStart());
            out.encodeInt(g.dateEnd());
            out.encodeInt(g.hourStart());
            out.encodeInt(g.hourEnd());
            for (int day : g.week()) {
                out.encodeInt(day);
            }
            out.encodeByte(g.backgroundType());
            out.encodeString(g.notice());
            out.encodeInt(g.repeatMinutes());
        }
    }

    public static List<Event> events() {
        return List.copyOf(EVENTS);
    }
}

package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.DailyGiftModule;
import net.swordie.ms.client.character.achievement.MapleAchievements;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.jobs.adventurer.magician.IceLightning;
import net.swordie.ms.connection.db.BackgroundWrites;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.drop.DropInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.tools.CastHarness;
import net.swordie.ms.util.FileTime;
import net.swordie.orm.connection.HikariCPDataSource;
import org.junit.Test;
import org.mockito.Mockito;
import org.mockito.MockedStatic;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

/**
 * One HEXA Frozen Orb hit of our 272 client that killed its ten targets on the driver, replayed with the mobs at 1 HP:
 * what the player and the others receive for the ten deaths.
 */
public class MultiKillReplayTest {

    private static final String REQUEST = "hexa-frozen-orb-2241002-hit-0";
    private static final int JOB_ARCH_MAGE_IL = 222;
    private static final int LEVEL = 265;
    private static final int DRIVER_MAP_MOB = 1110100;
    private static final int MOB_DROP = 4000012;
    private static final Path RECORDED = Path.of("src/test/resources/multikill-frozen-orb-272.tsv");
    private static final int SITE_FRAMES = 8;
    private static final double NANOS_PER_MS = 1e6;
    private static final long ACHIEVEMENT_CLOCK = 1_763_380_000_000L;
    private static final String MASKED_CLOCK = "@@@@@@@@";
    private static final int HEX_PER_BYTE = 2;
    private static final int INT_HEX = 4 * HEX_PER_BYTE;
    private static final int BIND_COUNT_AT = 5 * HEX_PER_BYTE;
    private static final int BIND_RECORD_INTS = 5;
    private static final String MASKED_INT = "########";
    /** The multikill missions a ten-kill hit adds to (Etc Achievement/AchievementData 620, 621, 622, 624). */
    private static final List<String> MULTIKILL_ROWS = List.of("achievement 620/0 of account 0",
            "achievement 621/0 of account 0", "achievement 622/0 of account 0", "achievement 624/0 of account 0");

    static String spec() throws Exception {
        String hex = Files.readString(Path.of("src/test/resources/attack-requests-fixes-272.tsv")).lines()
                .filter(l -> l.startsWith(REQUEST + "\t")).findFirst().orElseThrow().split("\t")[1];
        List<MobAttackInfo> targets = AttackDecodeFixesTest.decode(InHeader.USER_MELEE_ATTACK, hex, new int[1]).mobAttackInfo;
        String mobs = targets.stream().map(m -> m.mobId + ":" + DRIVER_MAP_MOB).collect(Collectors.joining(","));
        return String.join("\t", "attack:USER_MELEE_ATTACK", String.valueOf(JOB_ARCH_MAGE_IL), String.valueOf(LEVEL),
                String.valueOf(IceLightning.HEXA_FROZEN_ORB), "0", hex, mobs, "", "", "", "", "", "", "", "", "1");
    }

    /**
     * The mob's etc drop, certain. One item per death: a death's auto-loot walks a HashSet of the new drops, so with
     * several items the pickup order (and the slots) would change from run to run.
     */
    static void cacheDrops() throws ReflectiveOperationException {
        CastHarness.cacheDrops(DRIVER_MAP_MOB, Set.of(new DropInfo(MOB_DROP, GameConstants.MAX_DROP_CHANCE)));
    }

    /** What the handler sent, and the description of each write it gave the background writer. */
    record Replay(List<String> sent, List<String> background) {
    }

    /**
     * The death's database reads find nothing; each connection opened runs this first. The background writes run after
     * the handler, in order, on this thread (the database mock holds on this thread only). Util's clock stands still
     * from the attack on (the real time, so cooldowns stamped with either clock agree) and shows as {@link #MASKED_CLOCK}.
     */
    static Replay replay(Runnable onConnection) throws Exception {
        cacheDrops();
        FileTime unlocked = FileTime.fromEpochMillis(ACHIEVEMENT_CLOCK);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        List<String> described = new ArrayList<>();
        List<Runnable> queued = new ArrayList<>();
        CastHarness.freezeClockAtAttack(true);
        try (PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
             MockedStatic<HikariCPDataSource> db = mockStatic(HikariCPDataSource.class);
             MockedStatic<FileTime> clock = mockStatic(FileTime.class, Mockito.CALLS_REAL_METHODS);
             MockedStatic<BackgroundWrites> writer = mockStatic(BackgroundWrites.class)) {
            clock.when(FileTime::currentTime).thenReturn(unlocked);
            db.when(HikariCPDataSource::getConnection).thenAnswer(inv -> {
                onConnection.run();
                return mock(Connection.class, RETURNS_DEEP_STUBS);
            });
            writer.when(() -> BackgroundWrites.submit(anyString(), any())).thenAnswer(inv -> {
                described.add(inv.getArgument(0));
                queued.add(inv.getArgument(1));
                return null;
            });
            CastHarness.runLines(List.of(spec()), out);
            queued.forEach(Runnable::run);
        }
        String clockHex = String.format("%08x", Integer.reverseBytes((int) CastHarness.lastAttackClock()));
        CastHarness.freezeClockAtAttack(false);
        return new Replay(bytes.toString(StandardCharsets.UTF_8).lines()
                .filter(l -> l.startsWith("PKT\t") || l.startsWith("ERR\t"))
                .map(MultiKillReplayTest::maskBindTimes).map(l -> l.replace(clockHex, MASKED_CLOCK)).toList(), described);
    }

    /** A bind's time left is counted from the wall clock at encode time, so it stays out of the comparison. */
    static String maskBindTimes(String line) {
        String[] f = line.split("\t");
        if (!f[0].equals("PKT") || Integer.parseInt(f[3]) != OutHeader.MOB_BIND_REGISTER.getValue()) {
            return line;
        }
        StringBuilder hex = new StringBuilder(f[4]);
        int count = Integer.reverseBytes(Integer.parseUnsignedInt(hex.substring(BIND_COUNT_AT, BIND_COUNT_AT + INT_HEX), 16));
        int at = BIND_COUNT_AT + INT_HEX;
        for (int i = 0; i < count; i++) {
            int left = at + (BIND_RECORD_INTS - 1) * INT_HEX;
            hex.replace(left, left + INT_HEX, MASKED_INT);
            at += BIND_RECORD_INTS * INT_HEX;
        }
        f[4] = hex.toString();
        return String.join("\t", f);
    }

    @Test
    public void theTenDeathsSendWhatTheRecordedReplaySent() throws Exception {
        GameDataAssume.dats();
        GameDataAssume.wz();
        GameDataAssume.fields();
        GameDataAssume.mobs();
        Replay run = replay(() -> {
        });
        List<String> sent = run.sent();
        if (Boolean.getBoolean("replay.record")) {
            Files.write(RECORDED, sent, StandardCharsets.UTF_8);
        }
        assertEquals(Files.readAllLines(RECORDED, StandardCharsets.UTF_8), sent);
        assertEquals(MULTIKILL_ROWS, run.background());
    }

    private static String name(long op) {
        OutHeader h = op < 0 ? null : OutHeader.getOutHeaderByOp((int) op);
        return op < 0 ? "start" : h == null ? String.valueOf(op) : h.name();
    }

    private static String site() {
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (StackTraceElement e : new Throwable().getStackTrace()) {
            if (e.getClassName().startsWith("net.swordie.ms") && !e.getClassName().contains(".db.") && n++ < SITE_FRAMES) {
                sb.append(e.getClassName().replaceAll(".*[.]", "")).append('.').append(e.getMethodName()).append(':')
                        .append(e.getLineNumber()).append(' ');
            }
        }
        return sb.toString();
    }

    /**
     * `MultiKillReplayTest [runs]`: the handler time of each run (the first one cold), the gaps between its packets
     * (-Dgap.ms, default 5) and every database connection it opened, each held -Ddb.ms (default 0). -Dlogin=true reads
     * first what a login reads (the Daily Gift tables, the account's achievements), -Dlogin.ignored=true the auto-loot
     * ignore list too.
     */
    public static void main(String[] args) throws Exception {
        int runs = args.length > 0 ? Integer.parseInt(args[0]) : 1;
        long dbMs = Long.getLong("db.ms", 0);
        long gapMs = Long.getLong("gap.ms", 5);
        Map<String, Integer> sites = new ConcurrentSkipListMap<>();
        boolean login = Boolean.getBoolean("login");
        boolean loginIgnored = Boolean.getBoolean("login.ignored");
        CastHarness.beforeAttack(chr -> {
            if (login) {
                DailyGiftModule.reload();
                MapleAchievements.isComplete(chr, 0);
            }
            if (loginIgnored) {
                chr.getIgnoredItems();
            }
            sites.clear();
        });
        Runnable held = () -> {
            sites.merge(Thread.currentThread().getName() + " " + site(), 1, Integer::sum);
            try {
                Thread.sleep(dbMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };
        {
            for (int i = 0; i < runs; i++) {
                List<String> sent = replay(held).sent();
                System.out.printf("run %d: %.1f ms, %d packets%n", i, CastHarness.lastHandlerNanos() / NANOS_PER_MS, sent.size());
                sent.stream().filter(l -> l.startsWith("ERR\t")).forEach(System.out::println);
                sites.forEach((k, v) -> System.out.println("  db " + v + "x " + k));
                List<long[]> at = CastHarness.lastSendTimes();
                for (int k = 1; k < at.size(); k++) {
                    long gap = at.get(k)[1] - at.get(k - 1)[1];
                    if (gap >= gapMs * NANOS_PER_MS) {
                        System.out.printf("  gap %.1f ms after #%d %s before %s%n", gap / NANOS_PER_MS, k - 1,
                                name(at.get(k - 1)[0]), name(at.get(k)[0]));
                    }
                }
            }
        }
        System.exit(0);
    }
}

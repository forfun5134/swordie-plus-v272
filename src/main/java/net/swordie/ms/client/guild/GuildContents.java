package net.swordie.ms.client.guild;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.World;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Guild ranking (GUILD_CONTENT_RANK_RESULT 352, asked for with GUILD_CONTENT_RANK_REQUEST 493).
 * <p>
 * The client keeps four lists: 0 Flag Race, 1 weekly Honor EXP, 2 Culvert, 3 weekly mission. Each list entry is
 * int guildId, str name, int score + FILETIME (only counted when inside the week sent in the header), int rank,
 * byte details (int n, n x (int charId, int score, FILETIME)). The guild window shows the list 1/0/2 ranks, the
 * ranking popup lists the entries with a score, and the contents page reads the own guild's entry and its member
 * details. Weekly Honor EXP is the members' contribution this week, the weekly mission list the members' mission
 * points (GuildMission); Flag Race and Culvert stay empty. GUILD_CONTENTS_TABLE carries the contents page's
 * step tables and gauge maximums.
 */
public class GuildContents {

    public static final int FLAG_RACE = 0, WEEKLY_HONOR = 1, CULVERT = 2, WEEKLY_MISSION = 3, LISTS = 4;
    private static final int FULL = 1, OWN_GUILD = 5;
    private static final int MISSION_REFRESH = 10, BOSS_POINTS = 11, MISSION_POINTS = 12, BOSS_LIMIT = 13, MISSION_LIMIT = 14;
    private static final int NO_RECORD_TRAILER = 0;

    /** yyyymmdd as the client's date compare uses it. */
    public static int dateInt(LocalDate date) {
        return (date.getYear() * 100 + date.getMonthValue()) * 100 + date.getDayOfMonth();
    }

    /** The reset day (ResetClock: midnight in the reset time zone, which the client's clock also runs in). */
    public static LocalDate today() {
        return ResetClock.today();
    }

    public static int todayInt() {
        return dateInt(today());
    }

    /**
     * The check-in day: the reset day, which the client's clock (FileTime.clientZone) also turns with; the check-in
     * window compares members' check-in days with it.
     */
    public static LocalDate checkInDay() {
        return today();
    }

    public static int checkInDayInt() {
        return dateInt(checkInDay());
    }

    /** GMS v272 guild weeks start Thursday 00:00 UTC (the GUILD_CONTENT_RANK_RESULT week header). */
    public static final DayOfWeek WEEK_START = DayOfWeek.THURSDAY;

    public static LocalDate weekStartDate() {
        return ResetClock.weekStart(WEEK_START);
    }

    public static int currentWeekStart() {
        return dateInt(weekStartDate());
    }

    /**
     * The guild week a stored week key (yyyymmdd, 0 for none) falls in. Keys saved while guild weeks started Monday
     * read as the Thursday week holding that Monday, so a server running across the change neither resets nor
     * settles that week twice.
     */
    public static int weekOf(int key) {
        if (key <= 0) {
            return key;
        }
        LocalDate day = LocalDate.parse(Integer.toString(key), DateTimeFormatter.BASIC_ISO_DATE);
        return dateInt(ResetClock.weekStart(day, WEEK_START));
    }

    public static int getWeeklyHonor(Guild guild) {
        long sum = 0;
        for (GuildMember gm : guild.getMembers()) {
            sum += gm.getWeekCommitment();
        }
        return (int) Math.min(Integer.MAX_VALUE, sum);
    }

    private record Entry(Guild guild, int score, int rank) {
    }

    private static int guildScore(int list, Guild g) {
        return switch (list) {
            case WEEKLY_HONOR -> getWeeklyHonor(g);
            case WEEKLY_MISSION -> GuildMission.getWeekPoints(g);
            default -> 0;
        };
    }

    private static int memberScore(int list, GuildMember gm) {
        return switch (list) {
            case WEEKLY_HONOR -> gm.getWeekCommitment();
            case WEEKLY_MISSION -> gm.getMissionPoints();
            default -> 0;
        };
    }

    private static List<Entry> ranking(int list, java.util.Collection<Guild> all) {
        List<Entry> res = new ArrayList<>();
        if (list != WEEKLY_HONOR && list != WEEKLY_MISSION) {
            return res;
        }
        List<Guild> guilds = new ArrayList<>();
        List<Integer> scores = new ArrayList<>();
        for (Guild g : new ArrayList<>(all)) {
            if (g.getMembers().isEmpty()) {
                continue;
            }
            int score = guildScore(list, g);
            if (score > 0) {
                guilds.add(g);
                scores.add(score);
            }
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < guilds.size(); i++) {
            order.add(i);
        }
        order.sort(Comparator.comparingInt((Integer i) -> -scores.get(i)).thenComparingInt(i -> guilds.get(i).getId()));
        int rank = 0;
        for (int i : order) {
            res.add(new Entry(guilds.get(i), scores.get(i), ++rank));
        }
        return res;
    }

    private static void encodeWeek(OutPacket out) {
        LocalDate start = weekStartDate();
        out.encodeFT(FileTime.fromEpochMillis(ResetClock.startOfDay(start)));
        out.encodeFT(FileTime.fromEpochMillis(ResetClock.startOfDay(start.plusWeeks(1))));
    }

    private static void encodeEntry(OutPacket out, int list, Entry e, boolean details) {
        FileTime now = FileTime.currentTime();
        out.encodeInt(e.guild().getId());
        out.encodeString(e.guild().getName());
        encodeScore(out, e.score(), now, NO_RECORD_TRAILER);
        out.encodeInt(e.rank());
        out.encodeByte(details);
        if (details) {
            List<GuildMember> members = new ArrayList<>();
            for (GuildMember gm : e.guild().getMembers()) {
                if (memberScore(list, gm) > 0) {
                    members.add(gm);
                }
            }
            out.encodeInt(members.size());
            for (GuildMember gm : members) {
                out.encodeInt(gm.getCharID());
                encodeScore(out, memberScore(list, gm), now, gm.getCharID());
            }
        }
    }

    private static void encodeScore(OutPacket out, int score, FileTime time, int trailer) {
        out.encodeInt(score);
        out.encodeFT(time);
        out.encodeInt(trailer);
    }

    /**
     * Last week's results (the contents page's "last week" line). The first int is the guild's Noblesse SP: the
     * client keeps it (0x1431dd3c0 into 0x1495679e8) and its skill window allows that minus the four skills' levels
     * (0x1460a5d60). GMS sends no block for a guild without last week's results
     * and lists each content with its rank, top % and SP (49 SP = 10 + 29 + 10).
     */
    static void encodeMissionBlock(OutPacket out, Guild own) {
        boolean results = own != null && (own.getNoblesseSp() > 0 || own.getMissionLastPoints() > 0);
        out.encodeByte(results);
        if (!results) {
            return;
        }
        out.encodeInt(own.getNoblesseSp());
        out.encodeInt(1);
        out.encodeByte(WEEKLY_MISSION);
        out.encodeInt(own.getMissionLastPoints());
        out.encodeInt(0); // rank
        out.encodeByte(100); // top %
        out.encodeByte(0); // bonus SP
        out.encodeByte(GuildNoblesse.spForMissionPoints(own.getMissionLastPoints()));
        out.encodeInt(0); // member details
    }

    /** The whole ranking (type 1), with member details for the asking character's guild. */
    public static OutPacket fullRanking(World world, Guild own) {
        return fullRanking(world.getGuilds().values(), own);
    }

    public static OutPacket fullRanking(java.util.Collection<Guild> all, Guild own) {
        if (own != null) {
            GuildMission.settle(own);
        }
        OutPacket out = new OutPacket(OutHeader.GUILD_CONTENT_RANK_RESULT);
        out.encodeByte(FULL);
        encodeWeek(out);
        for (int list = 0; list < LISTS; list++) {
            List<Entry> entries = ranking(list, all);
            out.encodeInt(entries.size());
            for (Entry e : entries) {
                encodeEntry(out, list, e, own != null && e.guild().getId() == own.getId());
            }
        }
        encodeMissionBlock(out, own);
        return out;
    }

    /** Only the asking character's guild in each list (type 5, the contents page). */
    public static OutPacket ownRanking(World world, Guild own) {
        return ownRanking(world.getGuilds().values(), own);
    }

    public static OutPacket ownRanking(java.util.Collection<Guild> all, Guild own) {
        if (own != null) {
            GuildMission.settle(own);
        }
        OutPacket out = new OutPacket(OutHeader.GUILD_CONTENT_RANK_RESULT);
        out.encodeByte(OWN_GUILD);
        encodeWeek(out);
        out.encodeInt(own == null ? 0 : own.getId());
        for (int list = 0; list < LISTS; list++) {
            Entry mine = null;
            List<Entry> entries = own == null ? List.of() : ranking(list, all);
            for (Entry e : entries) {
                if (e.guild().getId() == own.getId()) {
                    mine = e;
                }
            }
            out.encodeByte(mine != null);
            if (mine != null) {
                encodeEntry(out, list, mine, true);
                out.encodeInt(mine.rank() * 100 / entries.size()); // top x%
            }
        }
        encodeMissionBlock(out, own);
        return out;
    }

    /** One row of resources/data/guild-contents-table.tsv (GMS v272's table, in packet order). */
    private record TableRow(String kind, int list, String from, int[] ranks, int[] tops, int[] scores, int[] value) {
    }

    private static final Supplier<List<TableRow>> TABLE = DataTable.cached("guild-contents-table", t -> {
        List<TableRow> rows = new ArrayList<>();
        for (var r : t.rows()) {
            rows.add(new TableRow(r.str("kind").trim(), r.i("list", -1), r.str("from").trim(), r.ints("ranks"),
                    r.ints("tops"), r.ints("scores"), r.ints("value")));
        }
        return List.copyOf(rows);
    });

    /**
     * GUILD_CONTENTS_TABLE, the contents page's table, as GMS v272 sends it (resources/data/guild-contents-table.tsv):
     * int per-member weekly cap, int n, n x (int list, int m, m x (FILETIME from, int a, a x (int rank, int SP), int b,
     * b x (int top%, int SP), int c, c x (int score, int SP), int gauge max)) for lists 0 (Flag Race), 2 (Culvert) and
     * 3 (weekly mission), then the weekly cap table (int n, n x (int, int), 2 ints, int n, n x (int, int)), 30 ints
     * (guild level EXP), two FILETIMEs and six ints.
     */
    public static OutPacket contentsTable() {
        OutPacket out = new OutPacket(OutHeader.GUILD_CONTENTS_TABLE);
        List<TableRow> rows = TABLE.get();
        Map<Integer, List<TableRow>> lists = new LinkedHashMap<>();
        for (TableRow row : rows) {
            if (row.kind().equals("content")) {
                lists.computeIfAbsent(row.list(), list -> new ArrayList<>()).add(row);
            }
        }
        boolean listsSent = false;
        for (TableRow row : rows) {
            switch (row.kind()) {
                case "content" -> {
                    if (!listsSent) {
                        encodeLists(out, lists);
                        listsSent = true;
                    }
                }
                case "pairs" -> {
                    out.encodeInt(row.value().length / 2);
                    encodeInts(out, row.value());
                }
                case "date" -> encodeDate(out, row.from());
                default -> encodeInts(out, row.value());
            }
        }
        return out;
    }

    private static void encodeLists(OutPacket out, Map<Integer, List<TableRow>> lists) {
        out.encodeInt(lists.size());
        for (Map.Entry<Integer, List<TableRow>> list : lists.entrySet()) {
            out.encodeInt(list.getKey());
            out.encodeInt(list.getValue().size());
            for (TableRow row : list.getValue()) {
                encodeDate(out, row.from());
                for (int[] pairs : new int[][]{row.ranks(), row.tops(), row.scores()}) {
                    out.encodeInt(pairs.length / 2);
                    encodeInts(out, pairs);
                }
                encodeInts(out, row.value());
            }
        }
    }

    private static void encodeInts(OutPacket out, int[] values) {
        for (int value : values) {
            out.encodeInt(value);
        }
    }

    /** A client date (yyyy-mm-dd) at 00:00; none is 1900-01-01. */
    private static void encodeDate(OutPacket out, String date) {
        out.encodeFT(date.isEmpty() ? FileTime.MIN_TIME()
                : FileTime.fromClientDate(LocalDate.parse(date).atStartOfDay()));
    }

    private static OutPacket message(int type, int amount, boolean withAmount) {
        OutPacket out = new OutPacket(OutHeader.GUILD_CONTENT_RANK_RESULT);
        out.encodeByte(type);
        if (withAmount) {
            out.encodeInt(amount);
        }
        return out;
    }

    /** Sent with each boss or mission point gain: the client clears its contents flag and refreshes the page. */
    public static OutPacket missionRefresh() {
        return message(MISSION_REFRESH, 0, false);
    }

    /** "You received Boss Points (+%d)" */
    public static OutPacket bossPointsMessage(int amount) {
        return message(BOSS_POINTS, amount, true);
    }

    /** "You received Weekly Mission Points (+%d)" */
    public static OutPacket missionPointsMessage(int amount) {
        return message(MISSION_POINTS, amount, true);
    }

    public static OutPacket bossLimitMessage() {
        return message(BOSS_LIMIT, 0, false);
    }

    public static OutPacket missionLimitMessage() {
        return message(MISSION_LIMIT, 0, false);
    }
}

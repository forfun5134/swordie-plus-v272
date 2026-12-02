package net.swordie.ms.client.character;

import net.swordie.ms.client.character.challenger.QuanahBossMissions;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.union.ChampionTrials;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.connection.packet.BossUiPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.client.party.PartyResult;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.ext.ServerHooks;
import net.swordie.ms.handlers.user.ClientRecordHandler;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.FieldData;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.field.instance.Instance;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * What the boss window's Enter button does for a boss and difficulty (resources/data/boss-ui-entries.tsv): the
 * entry checks, the activity points, the solo party, the notice when the boss's item is missing, the warp with its
 * clock and death count.
 */
public final class BossUiEntry {

    private static final Logger log = LogManager.getLogger(BossUiEntry.class);
    /** The wording of the missing-item notice; %s is the boss, the first %d the item shown, the second its name. */
    public enum NoticeText {
        MATERIAL("You don't seem to have the material required to summon %s. "
                + "I happen to have some in hand, so here you go.\\n\\n#e<Required Item>#n #i%d# #t%d#\r\n"),
        ITEM("You don't seem to have the item required to summon %s. "
                + "I happen to have some in hand, so here you go.\\n\\n#e<Required Item>#n #i%d# #t%d#\r\n"),
        MATERIALS("You don't have the materials needed to meet %s. "
                + "I'll give you what I happened to have on me.\\n\\n#e<Required Items>#n #i%d# #t%d#\r\n");

        private final String format;

        NoticeText(String format) {
            this.format = format;
        }
    }

    /** The notice on the way back from a boss the boss window moved the character to; GMS words it two ways. */
    public enum ReturnText {
        SLASH("You entered via the Boss UI/Maple Planner, so you'll be returned to your previous location."),
        OR("You entered via the Boss UI or Maple Planner, so you'll be returned to your previous location.");

        private final String text;

        ReturnText(String text) {
            this.text = text;
        }

        public String getText() {
            return text;
        }
    }

    private static final String PARTY_SIZE_TEXT = "Only up to %d party members can enter.";
    public static final String MISSING_ITEM_EVENT = "enterFail_enterItemCheck";
    /** GMS's record of the map a Move to Boss came from (mapR) and when (time, UTC). */
    public static final int RETURN_RECORD = 7265;
    private static final String RETURN_MAP_KEY = "mapR";
    private static final String RETURN_TIME_KEY = "time";
    private static final DateTimeFormatter RETURN_TIME = DateTimeFormatter.ofPattern("yy/MM/dd/HH/mm");

    private record Exit(int field, String script) {
    }

    private static final Supplier<Map<Exit, ReturnText>> EXITS = DataTable.cached("boss-ui-exits", t -> t.rows()
            .stream().collect(Collectors.toUnmodifiableMap(r -> new Exit(r.i("field"), r.str("script").trim()),
                    r -> ReturnText.valueOf(r.str("text").trim()))));

    private record Row(int boss, int difficulty, int field, int clock, int deaths, BossCooldown cooldown, int item,
                       int npc, String name, int notice, int points, int exit, NoticeText text, int fight,
                       int fightClock, int record, String recordValue, String property, int propertyValue,
                       int maxParty, String roomClocks) {
    }

    /** A request waiting for the client's answer to the missing-item notice. */
    public record Pending(int boss, int difficulty, int noticeId) {
    }

    private static final Supplier<List<Row>> ROWS = DataTable.cached("boss-ui-entries", t -> t.rows().stream()
            .map(r -> new Row(r.i("boss"), r.i("difficulty"), r.i("field"), r.i("clock", 0), r.i("deaths", 0),
                    cooldownOf(r.str("cooldown").trim()), r.i("item", 0), r.i("npc", 0), r.str("name").trim(),
                    r.i("notice", 0), r.i("ap", 0), r.i("exit", 0), noticeTextOf(r.str("text").trim()),
                    r.i("fight", 0), r.i("fight_clock", 0), r.i("record", 0), r.str("record_value").trim(), r.str("property").trim(),
                    r.i("property_value", 0), r.i("max_party", 0), r.str("room_clocks").trim())).toList());

    private record Button(int boss, int difficulty) {
    }

    private static final Supplier<Set<Button>> PRACTICE = DataTable.cached("boss-ui-practice", t -> t.rows().stream()
            .map(r -> new Button(r.i("boss"), r.i("difficulty"))).collect(java.util.stream.Collectors.toSet()));

    private BossUiEntry() {
    }

    public static BossUiPacket.Notice missingItemNotice(NoticeText text, String name, int item, int npc, int noticeId,
                                                        int boss, int difficulty, boolean practice) {
        return new BossUiPacket.Notice(String.format(text.format, name, item, item), npc, MISSING_ITEM_EVENT,
                noticeId, boss, difficulty, practice);
    }

    private static NoticeText noticeTextOf(String name) {
        return name.isEmpty() ? NoticeText.MATERIAL : NoticeText.valueOf(name);
    }

    private static BossCooldown cooldownOf(String name) {
        return name.isEmpty() ? null : BossCooldown.valueOf(name);
    }

    private static Row row(int boss, int difficulty) {
        return ROWS.get().stream().filter(r -> r.boss() == boss && r.difficulty() == difficulty).findFirst().orElse(null);
    }

    static boolean hasRow(int boss, int difficulty) {
        return row(boss, difficulty) != null;
    }

    /** @return the map the entry warps to, 0 without an entry */
    static int enterField(int boss, int difficulty) {
        Row row = row(boss, difficulty);
        return row == null ? 0 : row.field();
    }

    /** Opens the boss window for a boss on the character's client. */
    public static void open(Char chr, int boss) {
        List<BossUiPacket.Entry> entries = entries(chr, boss, BossUiAccess.getLevelMins(boss));
        if (entries.isEmpty()) {
            log.warn("The boss window has no entries for boss {}", boss);
            return;
        }
        chr.write(BossUiPacket.open(boss, entries));
    }

    static List<BossUiPacket.Entry> entries(Char chr, int boss, Map<Integer, Integer> levelMins) {
        List<BossUiPacket.Entry> entries = levelMins.entrySet().stream()
                .map(e -> entry(chr, boss, e.getKey(), e.getValue()))
                .collect(Collectors.toCollection(ArrayList::new));
        int championBase = ChampionTrials.championBaseDifficulty(boss, ChampionTrials.CHAMPION_DIFFICULTY);
        BossUiPacket.Entry champion = entries.isEmpty() ? null : ChampionTrials.championEntry(chr, boss,
                PRACTICE.get().contains(new Button(boss, championBase)));
        if (champion != null) {
            if (champion.state() == BossUiPacket.EntryState.ENTERABLE && !isAvailable(chr, boss, championBase)) {
                champion = new BossUiPacket.Entry(champion.difficulty(), BossUiPacket.EntryState.ALREADY_CLEARED,
                        champion.practice());
            }
            entries.add(champion);
        }
        return entries;
    }

    private static BossUiPacket.Entry entry(Char chr, int boss, int difficulty, int levelMin) {
        if (chr.getLevel() < levelMin) {
            return new BossUiPacket.Entry(difficulty, BossUiPacket.EntryState.LEVEL_TOO_LOW);
        }
        BossUiPacket.EntryState state = isAvailable(chr, boss, difficulty)
                ? BossUiPacket.EntryState.ENTERABLE
                : BossUiPacket.EntryState.ALREADY_CLEARED;
        return new BossUiPacket.Entry(difficulty, state, PRACTICE.get().contains(new Button(boss, difficulty)));
    }

    private static boolean isAvailable(Char chr, int boss, int difficulty) {
        Row row = row(boss, difficulty);
        if (row == null || row.cooldown() == null) {
            return true;
        }
        if (!CharacterBossClears.isHeroic(chr) && chr.getAccount() == null) {
            return true;
        }
        return CharacterBossClears.isAvailable(chr, row.cooldown())
                || ServerHooks.ignoresBossCooldown(chr, chr);
    }

    /** What the Enter button does for a boss and difficulty. */
    public enum Route {
        /** On the boss's entrance map with an entry of boss-ui-entries.tsv: its checks, then the boss's map. */
        ENTER,
        /** Away from the entrance map: Move to Boss, to the entrance map (GMS presses Enter only there). */
        MOVE,
        /** Nothing: BossParty.img names no map, or the character is at the entrance and no entry is known. */
        NONE
    }

    /** @return what Enter does for this boss and difficulty pressed on this map */
    public static Route route(int fieldId, int boss, int difficulty) {
        int[] window = BossUiAccess.getEntry(boss, difficulty);
        return route(fieldId, window == null ? 0 : window[0], hasRow(boss, difficulty));
    }

    /** @param entrance BossParty.img enterFieldID, 0 when it names none */
    static Route route(int fieldId, int entrance, boolean hasEntry) {
        if (entrance <= 0) {
            return Route.NONE;
        }
        if (fieldId != entrance) {
            return Route.MOVE;
        }
        return hasEntry ? Route.ENTER : Route.NONE;
    }

    /**
     * The Enter button of the boss window.
     * @param window BossParty.img {enterFieldID, levelMin, ...} of the boss and difficulty, null without one
     */
    public static void press(Char chr, int boss, int difficulty, boolean practice, int[] window) {
        Route route = route(chr.getFieldID(), window == null ? 0 : window[0], hasRow(boss, difficulty));
        log.info(String.format("[Boss] %s boss window Enter on map %d: boss %d, difficulty %d -> %s%s", chr.getName(),
                chr.getFieldID(), boss, difficulty, route,
                window == null ? "" : " (entrance map " + window[0] + ", level " + window[1] + ")"));
        if (route == Route.NONE) {
            chr.chatMessage("That boss can't be entered from the boss window yet.");
            refuse(chr);
            return;
        }
        if (chr.getLevel() < window[1]) {
            chr.chatMessage(String.format("You need to be level %d to enter.", window[1]));
            refuse(chr);
            return;
        }
        chr.setBossPractice(practice);
        if (practice) {
            chr.chatMessage("Practice Mode: this run gives no rewards, no clear and uses no entry.");
        }
        if (route == Route.ENTER) {
            enter(chr, boss, difficulty, window[1]);
            return;
        }
        if (!moveToBoss(chr, window[0])) {
            refuse(chr);
        }
    }

    /** Move to Boss: the boss window's map, remembering where the character came from. */
    public static boolean moveToBoss(Char chr, int mapId) {
        if (chr.getInstance() != null || chr.getHP() <= 0 || chr.isTalkingToNpc() || chr.getMiniRoom() != null) {
            return false;
        }
        rememberOrigin(chr);
        chr.warp(mapId);
        return true;
    }

    /** An Enter that moves nobody: the client takes no other Enter until it is answered. */
    public static void refuse(Char chr) {
        chr.write(BossUiPacket.requestAnswered());
        chr.dispose();
    }

    /** The Enter button: everything up to the warp, which waits for the client when its notice is shown. */
    public static void enter(Char chr, int boss, int difficulty) {
        enter(chr, boss, difficulty, BossUiAccess.getEntry(boss, difficulty)[1]);
    }

    /** @param level BossParty.img levelMin of the boss and difficulty */
    static void enter(Char chr, int boss, int difficulty, int level) {
        Row row = row(boss, difficulty);
        ScriptManagerImpl sm = chr.getScriptManager();
        chr.setBossUiPending(null);
        if (chr.getInstance() != null || chr.getHP() <= 0 || chr.isTalkingToNpc() || chr.getMiniRoom() != null) {
            refuse(chr);
            return;
        }
        Party party = chr.getParty();
        boolean solo = party == null;
        if (!solo && !sm.isPartyLeader()) {
            chr.chatMessage("Please have your party leader enter the boss.");
            refuse(chr);
            return;
        }
        if (solo) {
            party = sm.createSoloParty(false);
        }
        if (row.maxParty() > 0 && party.getMembers().size() > row.maxParty()) {
            chr.chatMessage(String.format(PARTY_SIZE_TEXT, row.maxParty()));
            if (solo) {
                party.disband(false);
            }
            refuse(chr);
            return;
        }
        if (!sm.checkParty(row.cooldown(), level)) {
            if (solo) {
                party.disband(false);
            }
            refuse(chr);
            return;
        }
        String noPasses = QuanahBossMissions.refusal(chr, boss, difficulty);
        if (noPasses != null) {
            chr.chatMessage(noPasses);
            if (solo) {
                party.disband(false);
            }
            refuse(chr);
            return;
        }
        if (row.points() > 0) {
            ActivityPoints.award(chr, row.points());
        }
        if (solo) {
            party.broadcast(WvsContext.partyResult(PartyResult.createNewParty(party)));
        }
        if (row.item() > 0 && !sm.hasItem(row.item()) && sm.canHold(row.item())) {
            chr.setBossUiPending(new Pending(boss, difficulty, row.notice()));
            chr.write(BossUiPacket.notice(missingItemNotice(row.text(), row.name(), row.item(), row.npc(), row.notice(),
                    boss, difficulty, chr.isBossPractice())));
            chr.write(BossUiPacket.result(row.notice()));
            return;
        }
        go(chr, row);
    }

    /** The client's answer to the missing-item notice: the item is handed over and the entry goes on. */
    public static void onNoticeAnswer(Char chr, String event, boolean ok) {
        Pending pending = chr.getBossUiPending();
        chr.setBossUiPending(null);
        if (pending == null || !ok || !MISSING_ITEM_EVENT.equals(event)) {
            chr.dispose();
            return;
        }
        Row row = row(pending.boss(), pending.difficulty());
        ScriptManagerImpl sm = chr.getScriptManager();
        if (row == null || chr.getInstance() != null || chr.getHP() <= 0 || sm.getParty() == null) {
            chr.dispose();
            return;
        }
        if (!sm.hasItem(row.item()) && sm.canHold(row.item())) {
            sm.giveItem(row.item());
        }
        go(chr, row);
    }

    private static void go(Char chr, Row row) {
        ScriptManagerImpl sm = chr.getScriptManager();
        Set<Char> entering = new HashSet<>(sm.getParty().getPartyMembersInSameField(chr));
        entering.add(chr);
        entering.forEach(c -> c.write(WvsContext.partyResult(PartyResult.instanceEnter())));
        if (row.record() > 0 && !row.recordValue().equals(sm.getQRValue(row.record()))) {
            sm.setQRValue(row.record(), row.recordValue());
        }
        if (row.cooldown() != null) {
            sm.setBossCooldown(row.cooldown());
        }
        if (!row.property().isEmpty()) {
            sm.setNextInstanceProperty(row.property(), row.propertyValue());
        }
        if (row.deaths() > 0) {
            entering.forEach(c -> c.prepareDeathCount(row.deaths()));
        }
        QuanahBossMissions.Mission mission = QuanahBossMissions.onEnter(chr, row.boss(), row.difficulty(),
                sm.getParty().getMembers().size() == 1);
        Runnable warp = () -> {
            sm.warpInstanceIn(row.field(), 0, true);
            QuanahBossMissions.track(chr, mission);
        };
        if (!row.roomClocks().isEmpty() && row.clock() > 0
                && FieldConstants.isBossWaitingRoom(FieldData.getFieldInfoById(row.field()))) {
            int seconds = roomSeconds(row);
            sm.setNextInstanceProperty(Instance.ENTRY_CLOCK_KEY, seconds);
            enterWaitingRoom(chr, seconds, roomFightClock(row, chr.isBossPractice()),
                    ScriptManagerImpl.waitingRoomShowsElapsedClock(row.field()), row.exit(), warp);
        } else {
            warp.run();
            sm.setInstanceTime(row.clock(), row.exit());
        }
        if (row.fight() > 0 && chr.getInstance() != null) {
            chr.getInstance().addProperty(ScriptManagerImpl.WR_FIGHT_MAP_KEY, row.fight());
            chr.getInstance().addProperty(ScriptManagerImpl.WR_FIGHT_CLOCK_KEY, row.fightClock());
            chr.getInstance().addProperty(ScriptManagerImpl.WR_FIGHT_NAME_KEY, row.name());
        }
        if (row.deaths() > 0 && chr.getInstance() != null) {
            chr.getInstance().getChars().stream().filter(c -> !entering.contains(c))
                    .forEach(c -> c.startDeathCount(row.deaths()));
        }
    }

    /**
     * A boss window entry into a waiting room as GMS v272 sends it: the room's clock before each member's warp
     * (Instance.ENTRY_CLOCK_KEY, set by the caller), then the fight clock and the room's clock after it, and the room's
     * clock again on the instance's next update.
     */
    static void enterWaitingRoom(Char chr, int seconds, int fightClock, boolean elapsed, int exit, Runnable warp) {
        warp.run();
        Instance instance = chr.getInstance();
        if (instance == null) {
            log.warn(String.format("[Boss] %s did not enter waiting room instance (clock %d)", chr.getName(), seconds));
            return;
        }
        if (exit != 0) {
            instance.setForcedReturn(exit);
        }
        instance.setWaitingRoomTimeout(seconds, fightClock, elapsed);
    }

    private static int roomSeconds(Row row) {
        return row.cooldown() == null ? row.clock() : row.cooldown().getLimit().fightSeconds(row.clock());
    }

    /** The fight clock a waiting room shows on entry: the row's own, else its boss-waiting-rooms.tsv fight clock. */
    private static int roomFightClock(Row row, boolean practice) {
        return row.fightClock() > 0 ? row.fightClock() : ScriptManagerImpl.waitingRoomFightClock(row.field(), practice);
    }

    /**
     * Move to Boss remembers the map it was pressed in, as GMS does in quest-ex 7265. A move on from one boss's map to
     * another keeps the first map, so the way out still leads back there.
     */
    public static void rememberOrigin(Char chr) {
        if (origin(chr) > 0 && BossUiAccess.isTeleportMap(chr.getFieldID())) {
            return;
        }
        String mapR = RETURN_MAP_KEY + "=" + chr.getFieldID();
        ClientRecordHandler.setQuestEx(chr, RETURN_RECORD, "");
        ClientRecordHandler.setQuestEx(chr, RETURN_RECORD, mapR);
        ClientRecordHandler.setQuestEx(chr, RETURN_RECORD, mapR + ";" + RETURN_TIME_KEY + "="
                + LocalDateTime.ofInstant(Instant.ofEpochMilli(ResetClock.millis()), ZoneOffset.UTC).format(RETURN_TIME));
    }

    /** @return the map the character pressed Move to Boss in, or 0 when the boss window didn't move it */
    public static int origin(Char chr) {
        String map = returnRecord(chr, RETURN_MAP_KEY);
        return map != null && map.matches("\\d+") ? Integer.parseInt(map) : 0;
    }

    private static String returnRecord(Char chr, String key) {
        Quest record = chr.getQuestManager() == null ? null : chr.getQuestManager().getQuestById(RETURN_RECORD);
        if (record == null) {
            return null;
        }
        for (String part : record.getQRValue().split(";")) {
            int eq = part.indexOf('=');
            if (eq > 0 && part.substring(0, eq).equals(key)) {
                return part.substring(eq + 1);
            }
        }
        return null;
    }

    /** The record keeps only the time of the last Move to Boss, as GMS writes it on the way back. */
    private static void forgetOrigin(Char chr) {
        String time = returnRecord(chr, RETURN_TIME_KEY);
        ClientRecordHandler.setQuestEx(chr, RETURN_RECORD, time == null ? "" : RETURN_TIME_KEY + "=" + time);
    }

    /**
     * A character the boss window moved that reaches a town another way than the boss's exit (a death, a log out, a
     * walk out) has left the boss: the way back is forgotten, so a later visit's exit is the map's own.
     */
    public static void onFieldEnter(Char chr) {
        int field = chr.getFieldID();
        if (origin(chr) <= 0 || BossUiAccess.isTeleportMap(field) || isExitField(field) || chr.getField() == null
                || chr.getField().getInfo() == null || !chr.getField().getInfo().isTown()) {
            return;
        }
        forgetOrigin(chr);
    }

    private static boolean isExitField(int field) {
        return EXITS.get().keySet().stream().anyMatch(e -> e.field() == field);
    }

    /** @return whether this portal or NPC script is one of the boss window's ways back (boss-ui-exits.tsv) */
    public static boolean isExit(int field, String script) {
        return EXITS.get().containsKey(new Exit(field, script));
    }

    /**
     * The way back from a boss the boss window moved the character to: the notice, the record keeps only its time, and
     * the character goes back to where it pressed Move to Boss.
     *
     * @return false when the boss window didn't move the character here
     */
    public static boolean leave(Char chr) {
        int origin = origin(chr);
        if (origin <= 0) {
            return false;
        }
        int field = chr.getFieldID();
        ReturnText text = EXITS.get().entrySet().stream().filter(e -> e.getKey().field() == field)
                .map(Map.Entry::getValue).findFirst().orElse(ReturnText.SLASH);
        ScriptManagerImpl sm = chr.getScriptManager();
        sm.systemMessage(text.getText());
        forgetOrigin(chr);
        if (chr.getInstance() != null) {
            sm.warpInstanceOut(origin, 0);
        } else {
            chr.warp(origin);
        }
        return true;
    }
}

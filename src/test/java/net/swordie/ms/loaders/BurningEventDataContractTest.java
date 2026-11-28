package net.swordie.ms.loaders;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import net.swordie.ms.loaders.containerclasses.SetItemInfo;
import net.swordie.ms.world.events.Track;
import org.junit.Assume;
import org.junit.Test;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * The v271.5 client data the burning-event profile (v271_burning_events_2026) is built on, checked against the
 * independent fixtures in src/test/resources/burning-events (official tables and the ids the compatibility manifest
 * resolved). It reads the real game data and fails instead of skipping without it: run it through the burning test
 * script, which links bin/test-wz and bin/test-dat.
 */
public class BurningEventDataContractTest {

    private static final int BEYOND_MAX_LEVEL = 280;
    private static final int BEYOND_ENROLL_MIN_LEVEL = 260;
    private static final int BEYOND_ENROLL_MAX_LEVEL = 278;
    private static final int BEYOND_ENTRY_QUEST = 102450;
    private static final int BEYOND_WINDOW_QUESTS = 20;
    private static final int BEYOND_LAST_WINDOW_QUEST = 103057;
    private static final int BEYOND_WINDOW_RECORD = 600524;
    private static final String FIXTURES = "/burning-events/";
    private static final int CHALLENGER_SET_FIRST = 1015;
    private static final int CHALLENGER_SET_LAST = 1019;
    private static final int CHALLENGER_SET_PIECES = 7;
    private static final int MAGICIAN_SET = 1016;
    private static final int IGNITIA_SET = 1112;
    private static final int IGNITIA_SET_PIECES = 8;
    private static final int TERA_BLINK_MISSIONS = 20;
    private static final int TERA_BLINK_AUTO_MISSION = 13;
    private static final int ITEM_BURNING_PROGRESS_RECORD = 102705;
    private static final int ITEM_BURNING_CREST_RECORD = 102706;
    private static final int FIRST_CREST_QUEST = 102723;
    private static final int LAST_CREST_QUEST = 102782;
    private static final String[] EQUIP_FOLDERS = {"Cap", "Coat", "Longcoat", "Pants", "Shoes", "Glove", "Cape",
            "Accessory", "Weapon"};
    private static final String[] CHALLENGER_FLAGS = {"tradeBlock", "noDrop", "notSale", "exceptUpgrade",
            "exceptToadsHammer", "exceptTransmission", "fixedPotential", "undecomposable", "unsyntesizable",
            "timeLimited", "notExtend", "exUpgradeChangeBlock"};

    private static final String ZERO_IGNITIA_NPC_RULE = "item.ignitia_zero_npc";
    private static final String IGNITIA_SEASON_RULE = "item.ignitia_season";

    private static final Map<String, WzFile> WZ = new HashMap<>();

    private static boolean gameDataLoaded;

    private static void gameData() {
        if (gameDataLoaded) {
            return;
        }
        if (!Files.isRegularFile(Path.of(ServerConstants.DAT_DIR, "strings", "items.dat"))
                || !Files.isDirectory(Path.of(ServerConstants.WZ_DIR))) {
            Assume.assumeTrue("No game data in " + ServerConstants.WZ_DIR + " / " + ServerConstants.DAT_DIR
                    + ": this contract has to run against the real v271.5 data", false);
        }
        StringData.loadItemStrings();
        StringData.loadQuestStrings();
        StringData.loadMapStrings();
        StringData.loadNpcStrings();
        EtcData.loadSetItemInfos(new File(ServerConstants.DAT_DIR, "setItemInfos.dat"), true);
        assertFalse("item strings", StringData.getItemStrings().isEmpty());
        assertFalse("quest strings", StringData.getQuestStrings().isEmpty());
        gameDataLoaded = true;
    }

    private static List<Map<String, String>> fixture(String name) {
        var rows = new ArrayList<Map<String, String>>();
        var stream = BurningEventDataContractTest.class.getResourceAsStream(FIXTURES + name);
        assertNotNull("fixture " + name, stream);
        try (var in = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String[] header = null;
            String line;
            while ((line = in.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] cells = line.split("\t", -1);
                if (header == null) {
                    header = cells;
                    continue;
                }
                assertEquals(name + ": " + line, header.length, cells.length);
                var row = new HashMap<String, String>();
                for (int i = 0; i < header.length; i++) {
                    row.put(header[i], cells[i]);
                }
                rows.add(row);
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        assertFalse("fixture " + name + " has rows", rows.isEmpty());
        return rows;
    }

    private static WzFile wz(String name) {
        return WZ.computeIfAbsent(name, n -> new WzFile(ServerConstants.WZ_DIR + "/" + n));
    }

    private static WzObject<?, ?> node(String wz, String path) {
        return wz(wz).getChildByPath(path);
    }

    private static String value(String wz, String path) {
        WzObject<?, ?> n = node(wz, path);
        assertNotNull(wz + " " + path, n);
        Object v = ((WzProperty<?>) n).getValue();
        assertNotNull(wz + " " + path + " has a value", v);
        return v.toString();
    }

    private static int intValue(String wz, String path) {
        return Integer.parseInt(value(wz, path));
    }

    private static String questName(int id) {
        return StringData.getQuestStringById(id);
    }

    @Test
    public void beyondFollowsThe2723Window() {
        BurningEventData shipped = BurningEventData.load();
        assertEquals(BEYOND_MAX_LEVEL, Integer.parseInt(shipped.rule("beyond.max_level")));
        assertEquals(BEYOND_ENROLL_MIN_LEVEL, Integer.parseInt(shipped.rule("beyond.enroll_min_level")));
        assertEquals(BEYOND_ENROLL_MAX_LEVEL, Integer.parseInt(shipped.rule("beyond.enroll_max_level")));
        assertEquals(BEYOND_ENTRY_QUEST, Integer.parseInt(shipped.rule("beyond.entry_quest")));
        assertEquals("startlevel", shipped.rule("beyond.entry_key"));
        List<Integer> steps = new ArrayList<>();
        for (String range : shipped.rule("beyond.window_quests").split(",")) {
            String[] ends = range.split("-");
            for (int q = Integer.parseInt(ends[0]); q <= Integer.parseInt(ends[ends.length - 1]); q++) {
                steps.add(q);
            }
        }
        assertEquals(BEYOND_WINDOW_QUESTS, steps.size());
        assertEquals(BEYOND_LAST_WINDOW_QUEST, (int) steps.get(steps.size() - 1));
        assertEquals(BEYOND_WINDOW_RECORD, Integer.parseInt(shipped.rule("beyond.window_record")));
    }

    @Test
    public void stepRewardsAreNotInTheProfile() {
        BurningEventData shipped = BurningEventData.load();
        for (Track track : List.of(Track.HYPER_MAX, Track.BEYOND)) {
            assertTrue(track + " is available", shipped.available(track));
            assertTrue(track + " has no reward rows", shipped.rows(BurningEventData.Table.REWARDS, track).isEmpty());
        }
    }

    @Test
    public void beyondWindowQuestsAreTheClientsLevelSteps() {
        gameData();
        BurningEventData shipped = BurningEventData.load();
        String steps = "UIWindowEvent.img/burningBeyond/step/";
        assertEquals("the start step", Integer.parseInt(shipped.rule("beyond.window_start_quest")),
                intValue("UI.wz", steps + "0/questID"));
        List<Integer> listed = new ArrayList<>();
        for (String range : shipped.rule("beyond.window_quests").split(",")) {
            String[] ends = range.split("-");
            for (int q = Integer.parseInt(ends[0]); q <= Integer.parseInt(ends[1]); q++) {
                listed.add(q);
            }
        }
        List<Integer> client = new ArrayList<>();
        for (int step = 1; node("UI.wz", steps + step) != null; step++) {
            client.add(intValue("UI.wz", steps + step + "/questID"));
        }
        assertEquals(listed, client);
    }

    @Test
    public void clientValuesMatchTheManifest() {
        gameData();
        for (var row : fixture("client-values.tsv")) {
            assertEquals(row.get("manifest") + " " + row.get("wz") + " " + row.get("path"), row.get("expected"),
                    value(row.get("wz"), row.get("path")));
        }
    }

    @Test
    public void resolvedIdsExistWithTheirNames() {
        gameData();
        for (var row : fixture("client-ids.tsv")) {
            int id = Integer.parseInt(row.get("id"));
            String where = row.get("manifest") + " " + row.get("kind") + " " + id;
            String name = switch (row.get("kind")) {
                case "item", "equip" -> StringData.getItemStringById(id);
                case "quest" -> questName(id);
                case "map" -> StringData.getMapStringById(id);
                case "npc" -> StringData.getNpcStringById(id);
                default -> throw new AssertionError("kind " + row.get("kind"));
            };
            assertEquals(where, row.get("name"), name);
            if (row.get("kind").equals("equip")) {
                assertNotNull(where + " equip info", ItemData.getEquipInfoById(id));
            }
        }
    }

    @Test
    public void everyShippedTeraRewardIsResolvedAndTradableOnlyAsItsDataSays() {
        gameData();
        Set<Integer> resolved = new HashSet<>();
        for (var row : fixture("client-ids.tsv")) {
            resolved.add(Integer.parseInt(row.get("id")));
        }
        BurningEventData shipped = BurningEventData.load();
        int checked = 0;
        for (var row : shipped.rows(BurningEventData.Table.REWARDS, Track.TERA_BLINK)) {
            int item = row.i("item");
            String where = row.manifest() + " " + row.str("milestone") + " " + item;
            assertTrue(where + " is in the resolved ids", resolved.contains(item));
            boolean blocked = ItemConstants.isEquip(item) ? ItemData.getEquipInfoById(item).isTradeBlock()
                    : ItemData.getItemInfoByID(item).isTradeBlock();
            // UNTRADABLE only where the data says so; WORLD hands the item out with its own (tradable) flags
            assertEquals(where, blocked ? "UNTRADABLE" : "WORLD", row.str("trade"));
            checked++;
        }
        assertEquals("elixirs, pet, pet food, medal, two necklaces, chair, effect", 8, checked);
    }

    @Test
    public void teraBlinkHasTwentyChainedMissionsWithMissionThirteenEquipment() {
        gameData();
        var rows = fixture("tera-blink-missions.tsv");
        int missions = 0;
        for (var row : rows) {
            int mission = Integer.parseInt(row.get("mission"));
            int quest = Integer.parseInt(row.get("quest"));
            String check = "Check.img/" + quest;
            assertEquals("T mission " + mission, row.get("name"), questName(quest));
            assertEquals("T mission " + mission + " lvmin", Integer.parseInt(row.get("lvmin")),
                    intValue("Quest.wz", check + "/0/lvmin"));
            assertEquals("T mission " + mission + " follows its prerequisite", Integer.parseInt(row.get("after")),
                    intValue("Quest.wz", check + "/0/quest/0/id"));
            assertEquals(2, intValue("Quest.wz", check + "/0/quest/0/state"));
            String objective = row.get("objective");
            if (objective.startsWith("jobLevelDemand=")) {
                assertEquals("T mission " + mission, objective.substring("jobLevelDemand=".length()),
                        value("Quest.wz", check + "/1/jobLevelDemand"));
            } else if (objective.equals("-")) {
                assertTrue("T mission " + mission + " has no data objective",
                        node("Quest.wz", check + "/1/infoex") == null);
            } else {
                assertEquals("T mission " + mission, objective, value("Quest.wz", check + "/1/infoex/0/exVariable"));
            }
            if (mission > 0) {
                missions++;
            }
            if (mission == TERA_BLINK_AUTO_MISSION) {
                assertEquals("[Hyper Blink] Learn About Equipment Enhancement!", questName(quest));
            }
        }
        assertEquals(TERA_BLINK_MISSIONS, missions);
    }

    @Test
    public void itemBurningStagesMatchTheSummerTable() {
        gameData();
        var rows = fixture("item-burning-stages.tsv");
        assertEquals(8, rows.size());
        for (var row : rows) {
            String stage = "I stage " + row.get("stage");
            int levelQuest = Integer.parseInt(row.get("level_quest"));
            assertEquals(stage, "[Item Burning Plus] Reach Lv. " + row.get("level"), questName(levelQuest));
            assertEquals(stage, Integer.parseInt(row.get("level")),
                    intValue("Quest.wz", "Check.img/" + levelQuest + "/0/lvmin"));
            assertEquals(stage, ITEM_BURNING_PROGRESS_RECORD,
                    intValue("Quest.wz", "Check.img/" + levelQuest + "/0/infoNumber"));
            int bossQuest = Integer.parseInt(row.get("boss_quest"));
            assertEquals(stage, "[Item Burning Plus] Defeat " + row.get("boss") + " (" + row.get("difficulty")
                    + ") by Yourself", questName(bossQuest));
            int crest = Integer.parseInt(row.get("crest"));
            if (crest == 0) {
                assertEquals(stage, "-", row.get("crest_quest"));
                continue;
            }
            String check = "Check.img/" + row.get("crest_quest") + "/0";
            assertEquals(stage, ITEM_BURNING_CREST_RECORD, intValue("Quest.wz", check + "/infoNumber"));
            assertEquals(stage, "crest", value("Quest.wz", check + "/infoex/0/exVariable"));
            assertEquals(stage, crest, intValue("Quest.wz", check + "/infoex/0/value"));
            assertEquals(stage + " needs the previous perk", Integer.parseInt(row.get("perk_quest")),
                    intValue("Quest.wz", check + "/quest/0/id"));
        }
    }

    @Test
    public void everyCrestQuestIsInTheCrestTable() {
        gameData();
        Set<Integer> listed = new TreeSet<>();
        for (var row : fixture("challenge-crests.tsv")) {
            String boss = row.get("boss") + " (" + row.get("difficulty") + ")";
            int kill = Integer.parseInt(row.get("kill_quest"));
            int display = Integer.parseInt(row.get("display_quest"));
            assertEquals("[Item Burning Plus] Challenge Crest - Defeat " + boss + " by Yourself", questName(kill));
            assertEquals("[Item Burning Plus] Challenge Crest - " + boss, questName(display));
            assertEquals(boss, kill, intValue("Quest.wz", "Check.img/" + display + "/0/quest/0/id"));
            assertTrue(boss + " crest", Integer.parseInt(row.get("crest")) > 0);
            listed.add(kill);
            listed.add(display);
        }
        for (int q = FIRST_CREST_QUEST; q <= LAST_CREST_QUEST; q++) {
            assertTrue("crest quest " + q + " (" + questName(q) + ") is in the table", listed.contains(q));
        }
    }

    @Test
    public void zerosIgnitiaGoesThroughTheMapleAdministratorsScript() throws IOException {
        gameData();
        BurningEventData shipped = BurningEventData.load();
        assertTrue(shipped.available(Track.ITEM_BURNING_PLUS));
        int npc = Integer.parseInt(shipped.rule(ZERO_IGNITIA_NPC_RULE));
        assertEquals("Maple Administrator", StringData.getNpcStringById(npc));
        String script = value("Npc.wz", npc + ".img/info/script/0/script");
        String text = Files.readString(Path.of(ServerConstants.SCRIPT_DIR, "npc", script + ".py"));
        assertTrue(script + " offers Zero's Ignitia", text.contains("zeroIgnitiaOffer")
                && text.contains("applyZeroIgnitia") && text.contains("restoreIgnitia"));
    }

    @Test
    public void ignitiaSeasonIsTheClientsSeason() {
        gameData();
        assertEquals("the season the client checks in the Ignitia record",
                value("Etc.wz", "GL_ItemBurningChallenge.img/data/quest/season/1"),
                BurningEventData.load().rule(IGNITIA_SEASON_RULE));
    }

    @Test
    public void ignitiaSetMatchesTheOfficialTable() {
        gameData();
        String data = "GL_ItemBurningChallenge.img/data/itemBurningChallenge";
        Map<String, String> keys = new HashMap<>();
        for (WzObject<?, ?> info : node("Etc.wz", data + "/effectInfo")) {
            keys.put(info.getName(), value("Etc.wz", data + "/effectInfo/" + info.getName() + "/key"));
        }
        Set<String> client = new HashSet<>();
        for (WzObject<?, ?> pieces : node("Etc.wz", data + "/setEffect")) {
            for (WzObject<?, ?> stat : pieces) {
                String path = data + "/setEffect/" + pieces.getName() + "/" + stat.getName() + "/0";
                client.add(pieces.getName() + " " + keys.get(stat.getName()) + " " + value("Etc.wz", path));
            }
        }
        Set<String> official = new HashSet<>();
        Map<Integer, Integer> attack = new HashMap<>();
        for (var row : fixture("ignitia-set.tsv")) {
            official.add(row.get("pieces") + " " + row.get("key") + " " + row.get("value"));
            if (row.get("key").equals("incPADMAD")) {
                attack.put(Integer.parseInt(row.get("pieces")), Integer.parseInt(row.get("value")));
            }
        }
        assertEquals(official, client);
        SetItemInfo set = EtcData.getSetItemInfoById(IGNITIA_SET);
        assertNotNull("Ignitia set loaded", set);
        for (int pieces = 1; pieces <= IGNITIA_SET_PIECES; pieces++) {
            assertTrue("Ignitia " + pieces + "-set in the loader", set.getEffectStats().containsKey(pieces));
            assertEquals("Ignitia " + pieces + "-set attack", (int) attack.get(pieces),
                    intValue("Etc.wz", "SetItemInfo.img/" + IGNITIA_SET + "/Effect/" + pieces + "/incPAD"));
        }
    }

    @Test
    public void challengerSetsTopOutAtSevenPieces() {
        gameData();
        for (int id = CHALLENGER_SET_FIRST; id <= CHALLENGER_SET_LAST; id++) {
            SetItemInfo set = EtcData.getSetItemInfoById(id);
            assertNotNull("set " + id, set);
            int most = set.getEffectStats().keySet().stream().mapToInt(Integer::intValue).max().orElse(0);
            assertEquals("set " + id + " largest effect", CHALLENGER_SET_PIECES, most);
            assertFalse("set " + id + " (" + value("Etc.wz", "SetItemInfo.img/" + id + "/setItemName")
                    + ") has no 8-piece effect", node("Etc.wz", "SetItemInfo.img/" + id + "/Effect/8") != null);
        }
    }

    @Test
    public void challengerEquipmentCarriesItsRestrictions() {
        gameData();
        int checked = 0;
        for (int set = CHALLENGER_SET_FIRST; set <= CHALLENGER_SET_LAST; set++) {
            for (WzObject<?, ?> entry : node("Etc.wz", "SetItemInfo.img/" + set + "/ItemID")) {
                int item = ((WzProperty<?>) entry).getIntValue();
                EquipItemInfo info = ItemData.getEquipInfoById(item);
                assertNotNull("equip " + item, info);
                assertEquals("equip " + item + " set", set, info.getSetItemID());
                assertTrue("equip " + item + " untradable", info.isTradeBlock());
                assertTrue("equip " + item + " fixed potential", info.isFixedPotential());
                String path = equipInfoPath(item);
                for (String flag : CHALLENGER_FLAGS) {
                    assertEquals("equip " + item + " " + flag, "1", value("Character.wz", path + "/" + flag));
                }
                checked++;
            }
        }
        assertTrue("challenger pieces checked: " + checked, checked >= 5 * CHALLENGER_SET_PIECES);
    }

    /**
     * The Challenger Set (Magician) effects GMS screenshots show (I-37, a later season's tooltip: the set data is
     * shared): 2 All Stats +20, Max HP/MP +1000, ATT/MATT +20; 3 Max HP/MP +1500, ATT/MATT +20, IED 10%; 4 All Stats +30,
     * Max HP/MP +1500, ATT/MATT +20, Boss 10%; 5 ATT/MATT +25, DEF +200, Boss 10%; 6 ATT/MATT +30, IED 10%;
     * 7 ATT/MATT +30, Boss 10%. Seven pieces show seven of seven with the weapon still to choose.
     */
    @Test
    public void challengerMagicianSetMatchesTheOwnersScreenshots() {
        gameData();
        SetItemInfo set = EtcData.getSetItemInfoById(MAGICIAN_SET);
        assertNotNull(set);
        int[][] expected = {
                // pieces, all stats, max HP/MP, ATT/MATT, DEF, IED, boss
                {2, 20, 1000, 20, 0, 0, 0},
                {3, 0, 1500, 20, 0, 10, 0},
                {4, 30, 1500, 20, 0, 0, 10},
                {5, 0, 0, 25, 200, 0, 10},
                {6, 0, 0, 30, 0, 10, 0},
                {7, 0, 0, 30, 0, 0, 10}};
        for (int[] row : expected) {
            Map<BaseStat, Integer> effect = set.getEffectStats().get(row[0]);
            assertNotNull("effect " + row[0], effect);
            String where = "Magician set " + row[0] + " pieces " + effect;
            for (BaseStat stat : List.of(BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk)) {
                assertEquals(where + " " + stat, row[1], (int) effect.getOrDefault(stat, 0));
            }
            assertEquals(where, row[2], (int) effect.getOrDefault(BaseStat.mhp, 0));
            assertEquals(where, row[2], (int) effect.getOrDefault(BaseStat.mmp, 0));
            assertEquals(where, row[3], (int) effect.getOrDefault(BaseStat.pad, 0));
            assertEquals(where, row[3], (int) effect.getOrDefault(BaseStat.mad, 0));
            assertEquals(where, row[4], (int) effect.getOrDefault(BaseStat.pdd, 0));
            assertEquals(where, row[6], (int) effect.getOrDefault(BaseStat.bd, 0));
            assertEquals(where + " ied", row[5] > 0, effect.containsKey(BaseStat.ied)
                    || set.getNonAddEffectStats().getOrDefault(row[0], Map.of()).containsKey(BaseStat.ied));
        }
        assertFalse(set.getEffectStats().containsKey(8));
    }

    private static String equipInfoPath(int item) {
        for (String folder : EQUIP_FOLDERS) {
            String path = folder + "/0" + item + ".img/info";
            if (node("Character.wz", path) != null) {
                return path;
            }
        }
        throw new AssertionError("no Character.wz node for " + item);
    }
}

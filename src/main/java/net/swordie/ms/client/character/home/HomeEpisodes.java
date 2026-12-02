package net.swordie.ms.client.character.home;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.field.Field;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import net.swordie.ms.handlers.executors.EventManager;

/**
 * The [Home] story episodes ("Tales from Home"), as Quest.wz v272 lays them out: each episode is an opening quest and
 * then a chain of quests that carries the story, the item hand-ins and the objectives (Check items, records,
 * npcSpeech talks; scripts/quest/q&lt;id&gt;s/e.py with placeholder lines, as GMS's scenes aren't known).
 * <ul>
 *     <li>Episode 1: 500764 Town Meeting (Caretaker spot at 20 furniture; ends at Kenneth once 64620 dir=1), then
 *     64620 (Ethan, 64620 start=1; the forest visit sets 64621 end=1), 64621 Salad x10, 64622 Meat x10 (Jeffrey),
 *     64623 Super Expensive Makeup Kit x10 (Ethan), 64624 back to the town square (64624 end=1), 64619 Jeffrey's Gift
 *     (the Cozy Mushroom House Blueprints) and 64625 the housewarming party (Caretaker spot).</li>
 *     <li>Episode 2: 500765 The Postcard (Lv. 200, housing &gt;= 15, EP1=1; ends at Amy 9400944 once 64627 enter=1 in
 *     Lith Harbor), then 64627 Tru, 64628 Severed Antenna x50, 64629 and 64630 Little Richie (the Slimes), 64631
 *     Commerci (64631 enter=1), 64632 the talks there, 64633 back home (64633 chk=1; Caretaker spot).</li>
 *     <li>Episode 3: 501024 Unquenched Thirst (auto-start at the Caretaker spot, housing &gt;= 25, EP2=1), then 65433
 *     to 65444: the juice from Little Richie, Sunrise Dew x10 and El Nath Mountain Ice x10, Amy's cafe, the flyers in
 *     Henesys and Kerning City, the interviews, Apple x5 and Lemon x5, and My Neighbor Jenny.</li>
 * </ul>
 * Inferred (not known): which step sets the next quest's "start" record (here the step before it, as the Check
 * data orders them), where the Lith Harbor / Gold Beach / Commerci Amy (9400944, in no map's life) and the
 * cafe applicants stand, and the Slime count. The rewards follow the MapleStory Wiki's sources for the building
 * customizations (completing 64624, 64633 and 65445) and QuestInfo's blueprints (given by those quests' scripts).
 */
public final class HomeEpisodes {
    private static final Logger log = LogManager.getLogger(HomeEpisodes.class);

    public static final int TOWN_MEETING = 500764;
    public static final int THE_POSTCARD = 500765;
    public static final int UNQUENCHED_THIRST = 501024;

    // Episode 1
    private static final int SOURCE_OF_DISTURBANCE = 64620;
    private static final int VEGETARIAN_WEREWOLF = 64621;
    private static final int GOES_TO_TOWN = 64624;
    private static final int JEFFREYS_GIFT = 64619;
    private static final int HOUSEWARMING = 64625;
    // Episode 2
    private static final int TRU_FACTS = 64627;
    private static final int LAST_RESORT = 64630;
    private static final int COMMERCI = 64631;
    private static final int LOOK_ABOUT_TOWN = 64632;
    private static final int GIFT_FROM_PARENTS = 64633;
    // Episode 3
    private static final int FAMOUS_JUICE = 65433;
    private static final int AMYS_FIRST_CAFE = 65435;
    private static final int STAFFING_ISSUES = 65436;
    private static final int BARISTAS_WANTED = 65437;
    private static final int INTERVIEWS = 65438;
    private static final int CLOSED_FOR_BUSINESS = 65443;
    private static final int MY_NEIGHBOR_JENNY = 65444;
    /** Auto-start at the Caretaker spot once 65443 is done: the Beach Townhouse blueprint (QuestInfo 2). */
    private static final int FIRST_AND_LAST_PAYCHECK = 65445;

    public static final int KENNETHS_HOUSE = 871000001;
    private static final int TOWN_SQUARE = 871000000;
    private static final int FOREST = 871000002;
    private static final int CAFE = 871000003;
    private static final int LITH_HARBOR = 104000000;
    private static final int GOLD_BEACH = 120040000;
    private static final int COMMERCI_TOWN = 865000000;
    private static final int HENESYS = 100000000;
    private static final int KERNING_CITY = 103000000;
    private static final int CAFE_FLYER = 2631793;
    /** "Home : Gold Beach Resort", returning to Gold Beach Resort: where 64630's Slimes are fought here. */
    public static final int SLIME_BEACH = 871000021;

    private static final int SQUARE_Y = 318;
    private static final int FOUNTAIN_X = -380;
    private static final int CAFE_Y = 283;
    private static final int CAFE_SWANSON_X = -60;
    private static final int CAFE_HALLOWKITTY_X = 10;
    private static final int CAFE_JENNY_X = 60;
    private static final int BEACH_Y = 116;
    private static final int BEACH_AMY_X = -250;
    private static final int SLIME_FIRST_X = -1100;
    private static final int SLIME_SPACING = 200;
    private static final int AMY_TRAVELLING = 9400944;
    private static final int JENNY = 9401153;
    private static final int SWANSON = 9401158;
    private static final int HALLOWKITTY = 9401159;
    /** Gold Beach's seaside Slimes (Mob.wz 3401000-3401010), ten of them (count inferred). */
    public static final int[] SLIMES = IntStream.rangeClosed(3401000, 3401009).toArray();

    private HomeEpisodes() {
    }

    /**
     * The records the episodes' steps keep keys in (Check infoex, Npc.wz conditions, the Jenny tab): sent at login
     * when they hold any (GmsRecordIds), as the client checks hand-ins and NPC conditions against what it was sent.
     * GMS sends none of them to a character not on an episode.
     */
    private static final Set<Integer> STEP_RECORDS = Set.of(TOWN_MEETING, THE_POSTCARD,
            UNQUENCHED_THIRST, JEFFREYS_GIFT, SOURCE_OF_DISTURBANCE, VEGETARIAN_WEREWOLF, GOES_TO_TOWN, HOUSEWARMING,
            TRU_FACTS, LAST_RESORT, COMMERCI, GIFT_FROM_PARENTS, FAMOUS_JUICE, BARISTAS_WANTED);

    public static boolean isStepRecord(int record) {
        return STEP_RECORDS.contains(record);
    }

    private record Rewards(String flag, int[] templates, int[] parts) {
    }

    private static final Rewards EP1 = new Rewards("EP1", new int[0], new int[]{2670008, 2670035, 2670016});
    private static final int[] EP2_PARTS = {2670020, 2670026, 2670040, 2670028, 2670030};
    private static final int[] EP3_PARTS = {2670088, 2670094, 2670097, 2670100, 2670103};
    private static final Rewards EP2 = new Rewards("EP2", new int[0], EP2_PARTS);
    private static final Rewards EP3 = new Rewards("EP3", new int[0], EP3_PARTS);

    /** The record 64612 keys the episodes set (EP1, EP2, EP3), which Home.updateCountRecord keeps. */
    static List<String> flags() {
        return List.of(EP1.flag(), EP2.flag(), EP3.flag());
    }

    private static void set(Char chr, int record, String key) {
        if (!"1".equals(chr.getScriptManager().getQRValue(record, key))) {
            chr.getScriptManager().setQRValue(record, key, "1");
        }
    }

    /**
     * A map step's key, sent again on every entry even when the server has it: the client may not (a record it
     * wasn't sent at login, before GmsRecordIds sent these).
     */
    private static void put(Char chr, int record, String key) {
        chr.getScriptManager().setQRValue(record, key, "1");
    }

    /** After a quest is completed the first time: the next step's record, or the episode's rewards. */
    public static void onQuestCompleted(Char chr, int questId) {
        switch (questId) {
            case TOWN_MEETING -> set(chr, SOURCE_OF_DISTURBANCE, "start"); // Ethan in Kenneth's House (Npc.wz)
            case GOES_TO_TOWN -> {
                parts(chr, EP1); // MapleStory Wiki (Home): "Completing the quest [Home] Jeffrey Goes to Town"
                set(chr, JEFFREYS_GIFT, "start");
                set(chr, HOUSEWARMING, "start");
                set(chr, TOWN_MEETING, "end"); // Jeffrey (9400925) in the square, disguised (Npc.wz condition2)
            }
            case HOUSEWARMING -> {
                set(chr, HOUSEWARMING, "wolf"); // Jeffrey without his disguise (Npc.wz condition3)
                reward(chr, EP1, questId);
            }
            case THE_POSTCARD -> set(chr, TRU_FACTS, "start");
            case GIFT_FROM_PARENTS -> reward(chr, EP2, questId); // wiki: "Completing ... A Gift from Mom and Dad"
            case AMYS_FIRST_CAFE -> set(chr, UNQUENCHED_THIRST, "obj"); // the cafe in the square (Map.wz obj)
            case FIRST_AND_LAST_PAYCHECK -> reward(chr, EP3, questId); // wiki: "... The First and Last Paycheck"
            case MY_NEIGHBOR_JENNY, UNQUENCHED_THIRST -> { // "Jenny is now available as a caretaker" (65444)
                if (!done(chr, MY_NEIGHBOR_JENNY)) {
                    break; // (501024 too: a character who met Jenny before the opening quest could be handed in)
                }
                var sm = chr.getScriptManager();
                if (!chr.getQuestManager().hasQuestCompleted(Home.JENNY_QUEST)) {
                    sm.completeQuestNoRewards(Home.JENNY_QUEST);
                }
                sm.setQRValue(Home.JENNY_TAB_RECORD, "man", "1");
                String stats = sm.getQRValue(Home.JENNY_STATS);
                if (stats == null || stats.isEmpty()) {
                    sm.setQRValue(Home.JENNY_STATS, "s1=0;s2=0;s3=0;s4=0;s5=0;askR=0;bonusTalk=0");
                }
            }
            default -> {
            }
        }
    }

    private static void parts(Char chr, Rewards r) {
        for (int part : r.parts()) {
            Home.unlockPart(chr, part); // nothing for a part already owned
        }
    }

    private static void reward(Char chr, Rewards r, int questId) {
        chr.getScriptManager().setQRValue(Home.COUNT_RECORD, r.flag(), "1");
        parts(chr, r);
        Home.updateCountRecord(chr);
        Home.refreshMenu(chr);
        log.info(String.format("[Home] %s finished %s (%d)", chr.getName(), r.flag(), questId));
    }

    private static boolean started(Char chr, int quest) {
        return chr.getQuestManager().hasQuestInProgress(quest);
    }

    private static boolean done(Char chr, int quest) {
        return chr.getQuestManager().hasQuestCompleted(quest);
    }

    /** The episodes' map steps, and the NPCs that stand in no map's life. */
    public static void onFieldEnter(Char chr, int fieldId) {
        var sm = chr.getScriptManager();
        int x = chr.getPosition() == null ? 0 : chr.getPosition().getX();
        int y = chr.getPosition() == null ? 0 : chr.getPosition().getY();
        switch (fieldId) {
            case KENNETHS_HOUSE -> {
                if (started(chr, TOWN_MEETING)) {
                    put(chr, SOURCE_OF_DISTURBANCE, "dir");
                }
                if (started(chr, SOURCE_OF_DISTURBANCE)) {
                    put(chr, SOURCE_OF_DISTURBANCE, "start"); // Ethan stays shown (Npc.wz condition2)
                }
            }
            case FOREST -> {
                if (started(chr, SOURCE_OF_DISTURBANCE)) {
                    put(chr, VEGETARIAN_WEREWOLF, "end"); // "Go to the forest"
                }
            }
            case TOWN_SQUARE -> {
                if (done(chr, AMYS_FIRST_CAFE)) {
                    // the square's cafe building (Map.wz 871000000 obj, tags "cafe") shows on 501024 obj=1
                    put(chr, UNQUENCHED_THIRST, "obj");
                }
                if ((started(chr, FAMOUS_JUICE) || done(chr, FAMOUS_JUICE)) && !done(chr, STAFFING_ISSUES)) {
                    // the square's Alvin (9401149, takes the juice) and Amy (9401148, 65434 to 65436) show on 65433
                    // start=1 (Npc.wz conditions) until 65436; starting or completing 65433 sends its record without it
                    put(chr, FAMOUS_JUICE, "start");
                }
                if (started(chr, GOES_TO_TOWN)) {
                    put(chr, GOES_TO_TOWN, "end"); // "Return to town square"
                }
                if (done(chr, CLOSED_FOR_BUSINESS) && !done(chr, MY_NEIGHBOR_JENNY)) {
                    sm.spawnNpcIfAbsent(JENNY, FOUNTAIN_X, SQUARE_Y); // "relaxing by the fountain" (fountain portal -418, 318)
                }
            }
            case CAFE -> {
                if (done(chr, BARISTAS_WANTED) && !done(chr, INTERVIEWS)) {
                    sm.spawnNpcIfAbsent(SWANSON, CAFE_SWANSON_X, CAFE_Y);
                    sm.spawnNpcIfAbsent(HALLOWKITTY, CAFE_HALLOWKITTY_X, CAFE_Y);
                    sm.spawnNpcIfAbsent(JENNY, CAFE_JENNY_X, CAFE_Y);
                }
            }
            case LITH_HARBOR -> {
                if (started(chr, THE_POSTCARD)) {
                    put(chr, TRU_FACTS, "enter"); // "Go to Lith Harbor"
                }
                if (started(chr, THE_POSTCARD) || done(chr, THE_POSTCARD) && !started(chr, TRU_FACTS)
                        && !done(chr, TRU_FACTS)) {
                    sm.spawnNpcIfAbsent(AMY_TRAVELLING, x + 60, y);
                }
            }
            case GOLD_BEACH -> {
                if (done(chr, LAST_RESORT) && !done(chr, COMMERCI) && !started(chr, COMMERCI)) {
                    sm.spawnNpcIfAbsent(AMY_TRAVELLING, BEACH_AMY_X, BEACH_Y); // by Little Richie (-331, 116)
                }
            }
            case COMMERCI_TOWN -> {
                if (started(chr, COMMERCI)) {
                    put(chr, COMMERCI, "enter"); // "Go to Commerci"
                }
                if (started(chr, COMMERCI) || done(chr, COMMERCI) && !started(chr, LOOK_ABOUT_TOWN)
                        && !done(chr, LOOK_ABOUT_TOWN)) {
                    sm.spawnNpcIfAbsent(AMY_TRAVELLING, x + 60, y);
                }
            }
            case Home.HOME_FIELD -> {
                if (started(chr, GIFT_FROM_PARENTS)) {
                    put(chr, GIFT_FROM_PARENTS, "chk"); // "Go back home."
                }
            }
            case HENESYS, KERNING_CITY -> {
                // the Cafe Hiring Flyer's Item.wz reqQuestOnProgress names 65436, so the client may refuse it during
                // 65437: arriving in town with the flyer posts it as well (consume_2631793 does the same on use)
                if (started(chr, BARISTAS_WANTED) && chr.hasItem(CAFE_FLYER)) {
                    put(chr, BARISTAS_WANTED, fieldId == HENESYS ? "chk1" : "chk2");
                }
            }
            case SLIME_BEACH -> {
                if (!started(chr, LAST_RESORT) || "1".equals(sm.getQRValue(LAST_RESORT, "chk"))) {
                    // nothing to fight (done, or not on the quest): the field has no way out but its forced return
                    leaveSlimeBeach(chr, chr.getField());
                } else if (chr.getField().getAliveMobCount() == 0) {
                    for (int i = 0; i < SLIMES.length; i++) {
                        sm.spawnMob(SLIMES[i], SLIME_FIRST_X + i * SLIME_SPACING, BEACH_Y);
                    }
                }
            }
            default -> {
            }
        }
    }

    /** 64630's Slimes: the last one down sets chk=1 for whoever is on the quest there. */
    public static void onMobDeath(Field field, Mob mob) {
        if (field == null || field.getId() != SLIME_BEACH) {
            return;
        }
        // the dying Slime may still count as alive here (it leaves the field after this hook): leave it out
        boolean othersLeft = field.getMobs().stream().anyMatch(m -> m != mob && m.isAlive());
        if (othersLeft) {
            return;
        }
        for (Char chr : field.getChars()) {
            if (started(chr, LAST_RESORT) && !"1".equals(chr.getScriptManager().getQRValue(LAST_RESORT, "chk"))) {
                chr.getScriptManager().setQRValue(LAST_RESORT, "chk", "1");
                chr.chatMessage("You defeated the Slimes. Report back to Little Richie.");
            }
        }
        // the field has no way out but its forced return: back to Gold Beach Resort, by Little Richie
        for (Char chr : new ArrayList<>(field.getChars())) {
            leaveSlimeBeach(chr, field);
        }
    }

    /** Back to Gold Beach Resort two seconds later (not from inside the death or field-entry handling). */
    private static void leaveSlimeBeach(Char chr, Field field) {
        EventManager.addEvent(() -> {
            if (chr.getField() == field) {
                chr.getScriptManager().warp(GOLD_BEACH, 0);
            }
        }, 2, TimeUnit.SECONDS);
    }
}

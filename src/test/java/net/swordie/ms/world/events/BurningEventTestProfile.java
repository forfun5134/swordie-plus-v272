package net.swordie.ms.world.events;

import net.swordie.ms.loaders.BurningEventData;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * A rule profile written to a folder, shaped as 271.5's (Tera Blink's EXP rule, the 8-stage Item Burning Plus): Hyper,
 * Beyond and Tera Blink have only resolved rows, Item Burning Plus has an unresolved stage and no crest table, so it
 * stays unavailable ({@link #writeWithItem} resolves it too).
 */
public final class BurningEventTestProfile {

    /** A stand-in for Zero's story prerequisite (the shipped profile's is quest 40914, H-02). */
    public static final int ZERO_PREREQUISITE_QUEST = 99_000_001;
    public static final int ITEM_PREREQUISITE_QUEST = 1466;

    private BurningEventTestProfile() {
    }

    public static BurningEventData write(Path dir) throws IOException {
        return write(dir, false);
    }

    /** @return the profile with Item Burning Plus available as well */
    public static BurningEventData writeWithItem(Path dir) throws IOException {
        return write(dir, true);
    }

    private static BurningEventData write(Path dir, boolean item) throws IOException {
        String itemStatus = item ? "RESOLVED" : "PARTIAL";
        table(dir, "rules", "key\tvalue\tstatus\tmanifest",
                "hyper.bonus_levels\t4\tRESOLVED\tH-03",
                "hyper.min_level\t10\tRESOLVED\tH-03",
                "hyper.zero_min_level\t100\tRESOLVED\tH-03",
                "hyper.max_level\t260\tRESOLVED\tH-03",
                "hyper.existing_min_level\t200\tRESOLVED\tH-01",
                "hyper.existing_max_level\t258\tRESOLVED\tH-01",
                "hyper.new_min_level\t1\tRESOLVED\tH-01;H-03",
                "hyper.new_max_level\t258\tRESOLVED\tH-01;P-06",
                "beyond.bonus_levels\t1\tRESOLVED\tB-02",
                "beyond.min_level\t260\tRESOLVED\tB-02",
                "beyond.max_level\t270\tRESOLVED\tB-02",
                "beyond.enroll_min_level\t260\tRESOLVED\tB-02",
                "beyond.enroll_max_level\t268\tRESOLVED\tB-02",
                "all.zero_prerequisite_quest\t" + ZERO_PREREQUISITE_QUEST + "\tRESOLVED\tH-02",
                "burn.limit_scope\tLOGIN\tRESOLVED\tV-02",
                "burn.max_characters\t1\tRESOLVED\tV-02",
                "tera.entry_minutes\t40\tRESOLVED\tT-03",
                "tera.mission_exp_rate\t1\tRESOLVED\tT-03",
                "tera.mission_rule\tEXP\tRESOLVED\tV-03",
                "item.stage_profile\tEIGHT\tRESOLVED\tV-04",
                "hyper.entry_quest\t101242\tCONFLICT_RESOLVED\tH-10",
                "beyond.entry_quest\t102703\tCONFLICT_RESOLVED\tB-01;B-20",
                "tera.entry_quest\t102425\tCONFLICT_RESOLVED\tT-01",
                "item.entry_quest\t102707\tCONFLICT_RESOLVED\tI-02;I-20",
                "hyper.list_icon\t54\tCONFLICT_RESOLVED\tH-10",
                "hyper.list_background\t5\tCONFLICT_RESOLVED\tH-10",
                "beyond.list_icon\t102\tCONFLICT_RESOLVED\tB-01;B-20",
                "beyond.list_background\t96\tCONFLICT_RESOLVED\tB-01;B-20",
                "tera.list_icon\t54\tCONFLICT_RESOLVED\tL-01",
                "tera.list_background\t5\tCONFLICT_RESOLVED\tL-01",
                "item.list_icon\t54\tCONFLICT_RESOLVED\tL-01",
                "item.list_background\t5\tCONFLICT_RESOLVED\tL-01",
                "beyond.window_quests\t102688-102697\tCONFLICT_RESOLVED\tB-20",
                "item.min_level\t200\t" + itemStatus + "\tI-01",
                "item.prerequisite_quest\t" + ITEM_PREREQUISITE_QUEST + "\t" + itemStatus + "\tI-01",
                "item.box\t" + ITEM_BOX + "\t" + itemStatus + "\tI-10",
                "item.equipment_sets\t1015;1016;1017;1018;1019\tRESOLVED\tI-31;I-32",
                "item.slots\t9;1;5;8;7;6;51;11\tRESOLVED\tI-30",
                "item.zero_overlay\t11\t" + itemStatus + "\tI-39");
        table(dir, "rewards", "track\tmilestone\tworld_scope\titem\tquantity\texpiry\ttrade\tpolicy\tstatus\tmanifest",
                "HYPER\t220\tREGULAR\t2439178\t1\tPERMANENT\tUNTRADABLE\t-\tRESOLVED\tH-33",
                "BEYOND\t270\tREGULAR\t3700807\t1\tPERMANENT\tUNTRADABLE\t-\tCONFLICT_RESOLVED\tB-13",
                "TERA\tcomplete\tREGULAR\t2000005\t1000\tPERMANENT\tUNTRADABLE\t-\tRESOLVED\tT-30");
        table(dir, "tera", "mission\tquest\texp\titems\tstatus\tmanifest",
                "1\t102429\t1000\t-\tRESOLVED\tT-11");
        table(dir, "stages", "stage\tworld_scope\ttarget\tstatus\tmanifest",
                "1\tREGULAR\tlevel:200;boss:Zakum/Chaos\t" + itemStatus + "\tI-20");
        if (item) {
            table(dir, "crests", "boss\tdifficulty\tcrest\tstatus\tmanifest",
                    "Zakum\tChaos\t1\tRESOLVED\tI-40");
            itemEquipment(dir);
        }
        return BurningEventData.read(dir, BurningEventData.PROFILE_ID);
    }

    /** The reward items of {@link #writeForClaims} (real v271.5 ids). */
    public static final int NODESTONE = 2631527;
    public static final int RING_COUPON = 2632789;
    public static final int SELECTION_BOX = 2637922;
    public static final int SELECTOR = 2630437;
    public static final int CHU_CHU_SYMBOL = 1712002;
    public static final int LACHELEIN_SYMBOL = 1712003;
    public static final int SOL_ERDA = 2637338;
    public static final int FRAGMENT = 4009548;
    public static final int SYMBOL_LEVEL = 7;

    /**
     * The profile with Item Burning Plus and reward milestones: Hyper create, 200, 210, 220, 225 (a choice of two),
     * 230 (withheld); Beyond 261, 262 and 270 (withheld).
     */
    public static BurningEventData writeForClaims(Path dir) throws IOException {
        write(dir, true);
        Path rules = dir.resolve(BurningEventData.PROFILE_ID + "-rules.tsv");
        Files.writeString(rules, Files.readString(rules) + String.join("\n",
                "hyper.milestones\tcreate;200;210;220;225;230\tRESOLVED\tH-11",
                "hyper.withheld_milestones\t230\tRESOLVED\tH-35",
                "beyond.milestones\t261;262;270\tRESOLVED\tB-10",
                "beyond.withheld_milestones\t270\tRESOLVED\tB-13") + "\n", StandardCharsets.UTF_8);
        table(dir, "rewards", "track\tmilestone\tworld_scope\titem\tquantity\texpiry\ttrade\tpolicy\tstatus\tmanifest",
                "HYPER\tcreate\tREGULAR\t" + RING_COUPON + "\t1\tRUN\tUNTRADABLE\t-\tRESOLVED\tH-22",
                "HYPER\t200\tREGULAR\t" + NODESTONE + "\t20\tRUN\tUNTRADABLE\t-\tRESOLVED\tH-31",
                "HYPER\t210\tREGULAR\t" + CHU_CHU_SYMBOL + "\t1\tPERMANENT\tUNTRADABLE\tSYMBOL_LEVEL:" + SYMBOL_LEVEL
                        + "\tRESOLVED\tH-31",
                "HYPER\t210\tREGULAR\t" + NODESTONE + "\t20\tRUN\tUNTRADABLE\t-\tRESOLVED\tH-31",
                "HYPER\t220\tREGULAR\t" + LACHELEIN_SYMBOL + "\t1\tPERMANENT\tUNTRADABLE\tSYMBOL_LEVEL:" + SYMBOL_LEVEL
                        + "\tRESOLVED\tH-33",
                "HYPER\t220\tREGULAR\t" + SELECTION_BOX + "\t1\tDAYS:7\tUNTRADABLE\t-\tRESOLVED\tH-33",
                "HYPER\t225\tREGULAR\t" + NODESTONE + "\t20\tRUN\tUNTRADABLE\tCHOICE\tRESOLVED\tH-34",
                "HYPER\t225\tREGULAR\t" + SELECTOR + "\t150\tRUN\tUNTRADABLE\tCHOICE\tRESOLVED\tH-36",
                "BEYOND\t261\tREGULAR\t" + SOL_ERDA + "\t1\tRUN\tUNTRADABLE\t-\tRESOLVED\tB-10",
                "BEYOND\t262\tREGULAR\t" + FRAGMENT + "\t20\tPERMANENT\tUNTRADABLE\t-\tRESOLVED\tB-10",
                "TERA\tcomplete\tREGULAR\t2000005\t1000\tPERMANENT\tUNTRADABLE\t-\tRESOLVED\tT-30");
        return BurningEventData.read(dir, BurningEventData.PROFILE_ID);
    }

    /** The Tera Blink items of {@link #writeForTera} (real v271.5 ids). */
    public static final int POWER_ELIXIR = 2000068;
    public static final int TERA_CHAIR = 3019187;
    public static final int TERA_PET = 5002680;
    public static final int TERA_EFFECT = 5010321;
    public static final int ORDINARY_NECKLACE = 1122444;
    public static final int SPARKLING_NECKLACE = 1122445;
    public static final int TERA_MISSIONS = 20;
    public static final int FIRST_MISSION_QUEST = 102428;
    /** a mission's test EXP: small, so no mission levels a character up unless a test means it to */
    public static final long MISSION_EXP = 7;

    /**
     * The profile with Tera Blink's 20 missions and the welcome quest at a made-up EXP each ({@link #MISSION_EXP},
     * test values only), mission 1 handing out Power Elixirs and mission 3 the pet as they start, and the completion
     * paying a chair and a cash effect.
     */
    public static BurningEventData writeForTera(Path dir) throws IOException {
        writeForClaims(dir);
        Path rules = dir.resolve(BurningEventData.PROFILE_ID + "-rules.tsv");
        Files.writeString(rules, Files.readString(rules) + String.join("\n",
                "tera.heroic_auto_mission\t13\tRESOLVED\tT-12",
                "tera.mission_quests\t102428-102448\tRESOLVED\tT-10;T-11",
                "tera.potion_item\t" + POWER_ELIXIR + "\tRESOLVED\tT-30",
                "tera.milestones\tcomplete\tRESOLVED\tT-32",
                "tera.withheld_milestones\t-\tRESOLVED\tT-32") + "\n", StandardCharsets.UTF_8);
        String[] missions = new String[TERA_MISSIONS + 2];
        missions[0] = "mission\tquest\texp\titems\tstatus\tmanifest";
        for (int m = 0; m <= TERA_MISSIONS; m++) {
            missions[m + 1] = m + "\t" + (FIRST_MISSION_QUEST + m) + "\t" + MISSION_EXP + "\t"
                    + (m == 1 ? Integer.toString(POWER_ELIXIR) : m == 3 ? Integer.toString(TERA_PET)
                    : m == 14 ? Integer.toString(ORDINARY_NECKLACE) : m == 15 ? Integer.toString(SPARKLING_NECKLACE)
                    : "-")
                    + "\tRESOLVED\tT-11";
        }
        table(dir, "tera", missions);
        Path rewards = dir.resolve(BurningEventData.PROFILE_ID + "-rewards.tsv");
        Files.writeString(rewards, Files.readString(rewards).replace(
                "TERA\tcomplete\tREGULAR\t2000005\t1000\tPERMANENT\tUNTRADABLE\t-\tRESOLVED\tT-30\n", "")
                + String.join("\n",
                "TERA\tstart:1\tREGULAR\t" + POWER_ELIXIR + "\t10\tPERMANENT\tUNTRADABLE\t-\tRESOLVED\tT-30",
                "TERA\tstart:3\tREGULAR\t" + TERA_PET + "\t1\tPERMANENT\tWORLD\t-\tRESOLVED\tT-31",
                "TERA\tstart:14\tREGULAR\t" + ORDINARY_NECKLACE + "\t1\tPERMANENT\tUNTRADABLE\t-\tRESOLVED\tT-34",
                "TERA\tstart:15\tREGULAR\t" + SPARKLING_NECKLACE + "\t1\tPERMANENT\tUNTRADABLE\t-\tRESOLVED\tT-34",
                "TERA\tcomplete\tREGULAR\t" + TERA_CHAIR + "\t1\tPERMANENT\tWORLD\t-\tRESOLVED\tT-32",
                "TERA\tcomplete\tREGULAR\t" + TERA_EFFECT + "\t1\tPERMANENT\tWORLD\t-\tRESOLVED\tT-32") + "\n",
                StandardCharsets.UTF_8);
        return BurningEventData.read(dir, BurningEventData.PROFILE_ID);
    }

    /** The Item Burning Box and Challenger data of {@link #writeForItem} (real v271.5 ids). */
    public static final int ITEM_BOX = 2638966;
    public static final int WARRIOR_SET = 1015;
    public static final int MAGICIAN_SET = 1016;
    public static final int ITEM_STAGES = 8;
    /** test values only: the issued pieces' stars, and the stars each later stage sets (stage n: 15 + n, from 2) */
    public static final int ISSUED_STARS = 15;
    public static final int WEAPON_STARS_AT_2 = 17;
    /** test values: the issued potential and the stage-2 weapon bonus potential (Unique and Epic lines) */
    public static final int[] ISSUED_POTENTIAL = {30041, 30041, 20041};
    public static final int[] STAGE_2_WEAPON_BONUS = {20041, 20041, 20041};
    public static final int HEROIC_STR = 10;
    public static final int INTERACTIVE_STR = 20;
    public static final int MAGICIAN_INT = 30;
    public static final int INTERACTIVE_STAGE_1_SCROLL_STR = 5;

    /**
     * The profile of {@link #writeForClaims}, whose Item Burning Plus rows ({@link #writeWithItem} on) are all resolved
     * at made-up test values: the box, the five Challenger sets, the eight body parts, Zero's Lapis and Lazuli, eight
     * stages, one crest row and the equipment of every stage (Heroic and Interactive bonus stats differ, a Magician
     * gets INT, Interactive stage 1 adds scroll STR, stage 2 gives the weapon a bonus potential, stars rise per stage).
     */
    public static BurningEventData writeForItem(Path dir) throws IOException {
        return writeForClaims(dir);
    }

    /** The Challenger Key and the Ignitia data of {@link #writeForMissions} (real v271.5 ids, as shipped). */
    public static final int CHALLENGER_KEY = 2340001;
    public static final int IGNITIA_RECORD = 68980;
    public static final int IGNITIA_SET = 1112;
    public static final int CREST_RECORD = 102706;
    public static final int KEYS_PER_STAGE = 2;
    public static final int KEY_STAGES = 4;
    /** a stand-in for Zero's Ignitia NPC (the shipped profile's is the Maple Administrator, I-34) */
    public static final int ZERO_IGNITIA_NPC = 99_000_002;

    /**
     * The profile of {@link #writeForItem} with the shipped mission data: the eight stages' level, solo boss and
     * crest targets, the crest table, two Challenger Keys for each of the first four stages and Ignitia.
     *
     * @param zeroNpc whether Zero's Ignitia NPC is known ({@link #ZERO_IGNITIA_NPC})
     */
    public static BurningEventData writeForMissions(Path dir, boolean zeroNpc) throws IOException {
        writeForItem(dir);
        Path shipped = Path.of("resources", "data", "burning-events");
        Files.copy(shipped.resolve(BurningEventData.PROFILE_ID + "-stages.tsv"),
                dir.resolve(BurningEventData.PROFILE_ID + "-stages.tsv"), StandardCopyOption.REPLACE_EXISTING);
        Files.copy(shipped.resolve(BurningEventData.PROFILE_ID + "-crests.tsv"),
                dir.resolve(BurningEventData.PROFILE_ID + "-crests.tsv"), StandardCopyOption.REPLACE_EXISTING);
        Path rules = dir.resolve(BurningEventData.PROFILE_ID + "-rules.tsv");
        List<String> extra = new ArrayList<>(List.of(
                "item.keys_per_stage\t" + KEYS_PER_STAGE + "\tRESOLVED\tI-51",
                "item.key_stages\t" + KEY_STAGES + "\tRESOLVED\tI-51",
                "item.key_item\t" + CHALLENGER_KEY + "\tCONFLICT_RESOLVED\tI-50",
                "item.crest_week_start\tTHURSDAY 00:00 UTC\tRESOLVED\tP-02",
                "item.crest_record\t" + CREST_RECORD + "\tCONFLICT_RESOLVED\tI-43",
                "item.crest_key\tcrest\tCONFLICT_RESOLVED\tI-43",
                "item.ignitia_record\t" + IGNITIA_RECORD + "\tCONFLICT_RESOLVED\tI-61",
                "item.ignitia_season\t2606\tCONFLICT_RESOLVED\tI-61",
                "item.ignitia_flag\tp\tCONFLICT_RESOLVED\tI-63",
                "item.ignitia_set\t" + IGNITIA_SET + "\tRESOLVED\tI-60",
                "item.ignitia_excluded_sets\t1015;1016;1017;1018;1019;886;887;888;889;890\tRESOLVED\tI-62"));
        if (zeroNpc) {
            extra.add("item.ignitia_zero_npc\t" + ZERO_IGNITIA_NPC + "\tRESOLVED\tI-34");
        }
        Files.writeString(rules, Files.readString(rules) + String.join("\n", extra) + "\n", StandardCharsets.UTF_8);
        return BurningEventData.read(dir, BurningEventData.PROFILE_ID);
    }

    private static void itemEquipment(Path dir) throws IOException {
        String[] stages = new String[ITEM_STAGES + 1];
        stages[0] = "stage\tworld_scope\ttarget\tstatus\tmanifest";
        for (int stage = 1; stage <= ITEM_STAGES; stage++) {
            stages[stage] = stage + "\tREGULAR\tlevel:200\tRESOLVED\tI-2" + (stage - 1);
        }
        table(dir, "stages", stages);
        String bonus = Arrays.stream(STAGE_2_WEAPON_BONUS).mapToObj(Integer::toString)
                .collect(Collectors.joining(","));
        String potential = Arrays.stream(ISSUED_POTENTIAL).mapToObj(Integer::toString)
                .collect(Collectors.joining(","));
        List<String> equipment = new ArrayList<>(List.of(
                "stage\tworld_scope\tjobs\tslots\tperk\tvalue\tstatus\tmanifest",
                "0\tREGULAR\tALL\tALL\tSTAR_FORCE\t" + ISSUED_STARS + "\tRESOLVED\tI-29",
                "0\tREGULAR\tALL\tARMOR\tPOTENTIAL\t" + potential + "\tRESOLVED\tI-29",
                "0\tHEROIC\tALL\tALL\tBONUS_STATS\tSTR:" + HEROIC_STR + ",ATT:5\tRESOLVED\tI-29",
                "0\tINTERACTIVE\tALL\tALL\tBONUS_STATS\tSTR:" + INTERACTIVE_STR + ",ATT:6\tRESOLVED\tI-29",
                "0\tREGULAR\tJOB:2\tALL\tBONUS_STATS\tINT:" + MAGICIAN_INT + "\tRESOLVED\tI-29",
                "1\tINTERACTIVE\tALL\tALL\tSCROLL_STATS\tSTR:" + INTERACTIVE_STAGE_1_SCROLL_STR + "\tRESOLVED\tI-20",
                "2\tREGULAR\tALL\tALL\tSTAR_FORCE\t" + WEAPON_STARS_AT_2 + "\tRESOLVED\tI-21",
                "2\tREGULAR\tALL\tWEAPON\tBONUS_POTENTIAL\t" + bonus + "\tRESOLVED\tI-21"));
        for (int stage = 3; stage <= ITEM_STAGES; stage++) {
            equipment.add(stage + "\tREGULAR\tALL\tARMOR\tSTAR_FORCE\t" + (ISSUED_STARS + stage)
                    + "\tRESOLVED\tI-2" + (stage - 1));
        }
        table(dir, "equipment", equipment.toArray(String[]::new));
    }

    private static void table(Path dir, String table, String... lines) throws IOException {
        Files.writeString(dir.resolve(BurningEventData.PROFILE_ID + "-" + table + ".tsv"),
                String.join("\n", lines) + "\n", StandardCharsets.UTF_8);
    }
}

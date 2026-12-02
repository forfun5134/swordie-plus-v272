package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.EquipDropFilter;
import net.swordie.ms.client.character.items.GiftBoxes;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.SetBoxes;
import net.swordie.ms.client.character.modules.InventoryModule;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.container.Tuple;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * The Challenger World gear of the Event List's "A Gift for the Future" (resources/data/challenger-gear.tsv), once per
 * account, as GMS v272 gives it: record 600983 ib2=e, the armor and weapon in one update, ib2=1, the totems, pocket
 * item and secondary in another, then (after the closing line) one gain effect per update.
 */
public final class ChallengerGear {

    private static final Logger log = LogManager.getLogger();
    static final int RECORD = 600983;
    static final String KEY = "ib2";
    private static final String LEDGER_KIND = "challenger_gear";
    private static final int UNIQUE_TIER = 3;
    private static final int TIER_OPTIONS = 10000;
    private static final int HP_PERCENT_OFFSET = 45;
    private static final int ALL_STAT_PERCENT_OFFSET = 86;
    private static final int ATTACK_PERCENT_EPIC = 20051;
    private static final int MAGIC_ATTACK_PERCENT_EPIC = 20052;
    private static final int KANNA_CHALLENGER_FAN = 1552151;
    private static final int LYNN_CHALLENGER_SCEPTER = 1252128;
    private static final int SIA_CHALLENGER_LIGHT = 1253028;
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
    private static final DateTimeFormatter UNTIL = DateTimeFormatter.ofPattern("M/d/yyyy (EEE) hh:mm a", Locale.US);
    private static AccountLedger ledger = AccountLedger.DATABASE;

    record Row(int row, int batch, String kind, String items, int stars, String potential, String until, int guide) {
        LocalDateTime untilTime() {
            return until.isEmpty() ? null : LocalDateTime.parse(until, STAMP);
        }
    }

    private static final Supplier<List<Row>> ROWS = DataTable.cached("challenger-gear", t -> t.rows().stream()
            .map(r -> new Row(r.i("row"), r.i("batch"), r.str("kind"), r.str("items"), r.i("stars"),
                    r.str("potential"), r.str("until"), r.i("guide"))).toList());

    private ChallengerGear() {
    }

    static List<Row> rows() {
        return ROWS.get();
    }

    private static int accountId(Char chr) {
        return chr.getAccount() == null ? 0 : chr.getAccount().getId();
    }

    public static boolean claimed(Char chr) {
        return ledger.has(accountId(chr), LEDGER_KIND, KEY, SwordieCoinRewards.EVER);
    }

    /** The piece of a row the character gets, 0 when its class has none. */
    static int itemOf(Char chr, Row row) {
        if ("weapon".equals(row.kind())) {
            int job = chr.getJob();
            if (JobConstants.isZero(job)) {
                return 0;
            }
            if (JobConstants.isKanna(job)) {
                return KANNA_CHALLENGER_FAN;
            }
            if (JobConstants.isLynn(job) || JobConstants.isBeastTamer(job)) {
                return LYNN_CHALLENGER_SCEPTER;
            }
            if (JobConstants.isSiaAstelle(job)) {
                return SIA_CHALLENGER_LIGHT;
            }
        }
        String part = "weapon".equals(row.kind()) ? "weapon" : "secondary";
        if (row.items().startsWith("sets:")) {
            for (String set : row.items().substring("sets:".length()).split(",")) {
                List<Integer> ids = SetBoxes.candidates(chr,
                        new SetBoxes.SetBox(0, "job", set.trim(), part, 0, "", 0, ""));
                if (!ids.isEmpty()) {
                    return ids.get(0);
                }
            }
            return 0;
        }
        if (row.items().startsWith("set:") || row.items().startsWith("name:")) {
            String set = row.items().substring(row.items().indexOf(':') + 1);
            List<Integer> ids = SetBoxes.candidates(chr, new SetBoxes.SetBox(0, "job", set, part, 0, "", 0, ""));
            return ids.isEmpty() ? 0 : ids.get(0);
        }
        for (String id : row.items().split(",")) {
            int itemId = Integer.parseInt(id.trim());
            if (!ItemConstants.isEquip(itemId) || EquipDropFilter.isUsableBy(itemId, chr)) {
                return itemId;
            }
        }
        return 0;
    }

    private static BaseStat mainStat(int job) {
        return JobConstants.getMainStatByJob(job);
    }

    static List<Integer> lines(int job, String potential) {
        List<Integer> out = new ArrayList<>();
        if (potential.isEmpty()) {
            return out;
        }
        GiftBoxes.PotentialStat stat = GiftBoxes.mainPotential(job);
        for (String token : potential.split(",")) {
            switch (token.trim()) {
                case "stat" -> {
                    if (JobConstants.isDemonAvenger(job)) {
                        out.add(UNIQUE_TIER * TIER_OPTIONS + HP_PERCENT_OFFSET);
                    } else if (JobConstants.isXenon(job)) {
                        out.add(UNIQUE_TIER * TIER_OPTIONS + ALL_STAT_PERCENT_OFFSET);
                    } else if (stat != null) {
                        out.add(stat.option(UNIQUE_TIER));
                    }
                }
                case "att" -> out.add(mainStat(job) == BaseStat.inte ? MAGIC_ATTACK_PERCENT_EPIC : ATTACK_PERCENT_EPIC);
                default -> out.add(Integer.parseInt(token.trim()));
            }
        }
        return out;
    }

    private static Item make(Char chr, Row row, int itemId, FeatureValues settings) {
        Item item = ItemData.getItemDeepCopy(itemId);
        if (item == null) {
            log.error("Challenger gear {} (row {}) is not in the item data", itemId, row.row());
            return null;
        }
        if (item instanceof Equip equip) {
            if (ItemConstants.canEquipHaveFlame(equip)) {
                equip.randomizeFlameStats(true, settings);
            }
            if (row.stars() > 0) {
                equip.setChuc((short) row.stars());
            }
            List<Integer> lines = lines(chr.getJob(), row.potential());
            for (int i = 0; i < lines.size(); i++) {
                equip.setOptionBase(i, lines.get(i));
            }
        }
        FileTime until = expiry(row);
        if (until != null) {
            item.setDateExpire(until);
        }
        return item;
    }

    static FileTime expiry(Row row) {
        LocalDateTime until = row.untilTime();
        return until == null ? null : FileTime.fromClientDate(until);
    }

    static String untilText() {
        LocalDateTime until = rows().stream().map(Row::untilTime).filter(t -> t != null).findFirst().orElse(null);
        return until == null ? "" : until.format(UNTIL);
    }

    private static String statName(int job) {
        if (JobConstants.isDemonAvenger(job)) {
            return "Max HP";
        }
        if (JobConstants.isXenon(job)) {
            return "All Stat";
        }
        GiftBoxes.PotentialStat stat = GiftBoxes.mainPotential(job);
        return stat == null ? "main" : stat.name();
    }

    /** The Equipment Guide the NPC shows before asking. */
    public static String guideText(Char chr) {
        int job = chr.getJob();
        StringBuilder armor = new StringBuilder();
        rows().stream().filter(r -> "armor".equals(r.kind())).sorted(Comparator.comparingInt(Row::guide))
                .forEach(r -> armor.append(String.format(" #i%d:#", itemOf(chr, r))));
        int weapon = rows().stream().filter(r -> "weapon".equals(r.kind())).findFirst().map(r -> itemOf(chr, r))
                .orElse(0);
        StringBuilder sb = new StringBuilder();
        sb.append("#e[Equipment Guide]#n\r\n#r* All items are usable until ").append(untilText()).append(" UTC.#k\r\n\r\n");
        sb.append("#b#e- 7 Challenger Armor Items#n#k\r\n ").append(armor).append("\r\n");
        sb.append("  - Star Force 18-Star, 4 lines of Bonus Stats (shoulder excluded)\r\n");
        sb.append("  - Potential (Unique): 2 lines of ").append(statName(job)).append(" % stat\r\n\r\n");
        sb.append("#b#e- 1 Challenger Weapon#n#k\r\n");
        sb.append(String.format("  #i%d:# #t%d:#\r\n", weapon, weapon));
        sb.append("  - Star Force 18-Star, 4 lines of Bonus Stats\r\n");
        sb.append("  - Potential (Unique): Boss Damage %, Ignore Defense %, ")
                .append(mainStat(job) == BaseStat.inte ? "Magic ATT %" : "Attack Power %").append("\r\n\r\n");
        sb.append("#b#e- 3 types of Ride or Die Totems#n#k\r\n");
        sb.append("  #i1202335:# #t1202335#: All Stats +22, Attack Power & Magic ATT +12\r\n");
        sb.append("  #i1202336:# #t1202336#: All Stats +20, Attack Power & Magic ATT +10\r\n");
        sb.append("  #i1202337:# #t1202337#: All Stats +20, Attack Power & Magic ATT +10\r\n");
        sb.append("  - 3-piece set effect: Attack Power & Magic ATT +15\r\n\r\n");
        for (Row r : rows()) {
            int id = itemOf(chr, r);
            if ("pocket".equals(r.kind()) && id != 0) {
                sb.append(String.format("#b#e- %s#n#k\r\n  #i%d:# #t%d#\r\n\r\n", StringData.getItemStringById(id), id,
                        id));
            } else if ("secondary".equals(r.kind()) && id != 0) {
                sb.append(String.format("#b#e- Princess No Secondary Weapon#n#k\r\n  #i%d:# #t%d#\r\n\r\n", id, id));
            }
        }
        String text = sb.toString();
        return text.endsWith("\r\n\r\n") ? text.substring(0, text.length() - 4) : text;
    }

    /** The account's Quanah World Leap character (Hyper Burning MAX of Challenger World), the one the gift is for. */
    public static boolean isLeapCharacter(Char chr) {
        return chr.getAvatarData().getCharacterStat().getBurningType() == BurningModule.TYPE_HYPER_CHALLENGER;
    }

    /**
     * @return false when it was claimed on the account already, the character isn't the account's Quanah World Leap
     * character or the items don't fit (nothing given then)
     */
    public static boolean claim(Char chr) {
        if (claimed(chr) || !isLeapCharacter(chr)) {
            return false;
        }
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        List<List<Item>> batches = List.of(new ArrayList<>(), new ArrayList<>());
        for (Row row : rows()) {
            int itemId = itemOf(chr, row);
            if (itemId == 0) {
                continue;
            }
            Item item = make(chr, row, itemId, settings);
            if (item == null) {
                return false;
            }
            batches.get(row.batch() - 1).add(item);
        }
        return grant(chr, batches);
    }

    /**
     * Records the claim, then gives the two updates. A claim that can't be saved gives nothing, so a database failure
     * can't let the account claim twice.
     */
    static boolean grant(Char chr, List<List<Item>> batches) {
        List<Item> all = new ArrayList<>(batches.get(0));
        all.addAll(batches.get(1));
        if (!InventoryModule.canHold(chr, all)) {
            return false;
        }
        if (!ledger.write(accountId(chr), LEDGER_KIND, KEY, SwordieCoinRewards.EVER, 1)) {
            log.error("Challenger gear of character {} not given: its claim could not be saved", chr.getId());
            return false;
        }
        ScriptManagerImpl sm = chr.getScriptManager();
        sm.setQRValue(RECORD, KEY, "e");
        if (!give(chr, batches.get(0))) {
            log.error("Challenger gear of character {} claimed but not given: the first update did not fit", chr.getId());
            return false;
        }
        sm.setQRValue(RECORD, KEY, "1");
        if (!give(chr, batches.get(1))) {
            log.error("Challenger gear of character {}: the second update did not fit", chr.getId());
        }
        for (List<Item> batch : batches) {
            List<Tuple<Integer, Integer>> shown = batch.stream().map(i -> new Tuple<>(i.getItemId(), 1)).toList();
            ScriptManagerImpl.writeStepEffect(chr, UserPacket.effect(Effect.gainQuestItem(new ArrayList<>(shown))));
        }
        return true;
    }

    static synchronized AccountLedger useLedger(AccountLedger next) {
        AccountLedger old = ledger;
        ledger = next;
        return old;
    }

    private static boolean give(Char chr, List<Item> items) {
        chr.write(WvsContext.inventoryOperation(false, false, new ArrayList<>()));
        return InventoryModule.addItems(chr, items, true);
    }
}

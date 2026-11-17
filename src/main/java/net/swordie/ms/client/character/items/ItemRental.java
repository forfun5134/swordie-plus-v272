package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.RewardPointWallet;
import net.swordie.ms.client.character.modules.InventoryModule;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.ItemRentalPacket;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.util.container.Tuple;
import net.swordie.ms.world.eventlist.EventList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Arthur's Equipment Rental (Event List, Challenger World group; window UIMake 140063): each item of
 * resources/data/item-rental-272.tsv can be rented three times a week (the count goes back up every Thursday), for
 * two days, the first time for mesos and then for Maple Points, as GMS answers the window's request.
 */
public final class ItemRental {

    private static final Logger log = LogManager.getLogger();
    public static final int WINDOW = 140063;
    public static final int INTRO_RECORD = 68430;
    public static final int INTRO_FIELD = 693005906;
    private static final int EVENT_CATEGORY = 1;
    private static final int EVENT_ID = 1064;
    static final int RENTALS_PER_WEEK = 3;
    static final int RENTAL_DAYS = 2;
    private static final String KEY_REMAIN = "Remain";
    private static final String KEY_REGISTERED = "RegisterDateTime";
    private static final String KEY_END = "EndDateTime";
    private static final String KEY_WEEK = "lastPlayWeek";
    private static final String KEY_RETURN_MAP = "rMap";
    private static final String KEY_TYPE = "rent_type";
    private static final String KEY_DEBUG = "debug";
    static final String NEVER = "00/01/01/00/00";
    static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yy/MM/dd/HH/mm");
    private static final DateTimeFormatter EVENT_DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
    private static final String RENTED = "Equipment rented! Check your Equip tab.";
    private static final String EQUIP_FULL = "Your Equip inventory is full. Please empty at least one slot in your Equip tab and try again.";

    record Rental(int row, int item, int quest, long mesoHeroic, long mesoInteractive, int mpFirst, int mpSecond) {
    }

    /** What a rental costs: mesos or Maple Points. */
    record Price(long mesos, int maplePoints) {
    }

    private static final Supplier<List<Rental>> RENTALS = DataTable.cached("item-rental-272", t -> t.rows().stream()
            .map(r -> new Rental(r.i("row"), r.i("item"), r.i("quest"), r.l("meso_heroic"), r.l("meso_interactive"),
                    r.i("mp_first"), r.i("mp_second"))).toList());

    private ItemRental() {
    }

    static List<Rental> rentals() {
        return RENTALS.get();
    }

    static Rental rental(int row) {
        return rentals().stream().filter(r -> r.row() == row).findFirst().orElse(null);
    }

    static LocalDateTime clientNow() {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(ResetClock.millis()), FileTime.clientZone());
    }

    /** Thursdays passed since the first Thursday of the event (GMS: 0 on its first week, gms-1115-v272-bowmaster 15:09:25.245). */
    static int week(LocalDateTime now) {
        EventList.Entry entry = EventList.find(EVENT_CATEGORY, EVENT_ID);
        if (entry == null || entry.start().isBlank()) {
            return 0;
        }
        LocalDateTime firstThursday = LocalDateTime.parse(entry.start(), EVENT_DATE).truncatedTo(ChronoUnit.DAYS)
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.THURSDAY));
        return now.isBefore(firstThursday) ? 0 : (int) (ChronoUnit.DAYS.between(firstThursday, now) / 7);
    }

    /** The price of the next rental: mesos the first time in a week, then Maple Points; null when none are left. */
    static Price price(Rental rental, int remain, boolean heroic) {
        return switch (remain) {
            case RENTALS_PER_WEEK -> new Price(heroic ? rental.mesoHeroic() : rental.mesoInteractive(), 0);
            case RENTALS_PER_WEEK - 1 -> new Price(0, rental.mpFirst());
            case RENTALS_PER_WEEK - 2 -> new Price(0, rental.mpSecond());
            default -> null;
        };
    }

    private static Quest record(Char chr, int questId) {
        QuestManager qm = chr.getQuestManager();
        Quest quest = qm.getQuestById(questId);
        return quest == null ? qm.newExRecord(questId) : quest;
    }

    private static void put(Char chr, Quest quest, Map<String, String> values) {
        chr.getScriptManager().setQuestEx(quest.getQRKey(), values);
    }

    private static int remain(Quest quest) {
        String value = quest.getProperty(KEY_REMAIN);
        if (value == null || value.isEmpty()) {
            return RENTALS_PER_WEEK;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return RENTALS_PER_WEEK;
        }
    }

    /** A new week (from Thursday on) gives every item its rentals back; the intro record keeps the week. */
    static void newWeek(Char chr, LocalDateTime now) {
        int week = week(now);
        Quest intro = record(chr, INTRO_RECORD);
        if (intOf(intro.getProperty(KEY_WEEK)) == week) {
            return;
        }
        QuestManager qm = chr.getQuestManager();
        for (Rental rental : rentals()) {
            Quest quest = qm.getQuestById(rental.quest());
            if (quest != null && remain(quest) != RENTALS_PER_WEEK) {
                put(chr, quest, Map.of(KEY_REMAIN, String.valueOf(RENTALS_PER_WEEK)));
            }
        }
        put(chr, intro, Map.of(KEY_WEEK, String.valueOf(week)));
    }

    /** Opens the rental window, the week's rentals given back first. */
    public static void open(Char chr) {
        newWeek(chr, clientNow());
        chr.write(FieldPacket.openUI(WINDOW));
    }

    private static int intOf(String value) {
        try {
            return value == null || value.isEmpty() ? -1 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Whether the item's last rental is still running (its end not reached). */
    static boolean running(Quest quest, LocalDateTime now) {
        String end = quest.getProperty(KEY_END);
        if (end == null || end.isEmpty() || NEVER.equals(end)) {
            return false;
        }
        try {
            return now.isBefore(LocalDateTime.parse(end, DATE));
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** The window's request for a row: records first, the window freed, then the rental itself when it can be paid. */
    public static void onRequest(Char chr, int row) {
        Rental rental = rental(row);
        if (rental == null) {
            log.warn("{} asked to rent row {} of Arthur's Equipment Rental: no such row", chr.getName(), row);
            chr.write(ItemRentalPacket.result());
            return;
        }
        LocalDateTime now = clientNow();
        newWeek(chr, now);
        Quest quest = record(chr, rental.quest());
        int remain = remain(quest);
        if (quest.getProperty(KEY_REMAIN) == null || quest.getProperty(KEY_REMAIN).isEmpty()) {
            Map<String, String> fresh = new LinkedHashMap<>();
            fresh.put(KEY_REMAIN, String.valueOf(RENTALS_PER_WEEK));
            fresh.put(KEY_REGISTERED, NEVER);
            put(chr, quest, fresh);
            put(chr, quest, Map.of(KEY_END, NEVER));
        }
        Map<String, String> type = new LinkedHashMap<>();
        type.put(KEY_TYPE, String.valueOf(rental.quest()));
        type.put(KEY_DEBUG, "0");
        put(chr, record(chr, INTRO_RECORD), type);
        chr.write(ItemRentalPacket.result());
        rent(chr, rental, quest, remain, now);
    }

    private static void rent(Char chr, Rental rental, Quest quest, int remain, LocalDateTime now) {
        Price price = price(rental, remain, RewardPointWallet.heroic(chr));
        if (price == null || running(quest, now) || chr.getMoney() < price.mesos() || chr.getNX() < price.maplePoints()) {
            return;
        }
        Item item = ItemData.getItemDeepCopy(rental.item());
        if (item == null) {
            log.error("Arthur's Equipment Rental item {} is not in the item data", rental.item());
            return;
        }
        LocalDateTime end = now.plusDays(RENTAL_DAYS);
        item.setDateExpire(FileTime.fromClientDate(end));
        if (!InventoryModule.canHold(chr, List.of(item))) {
            chr.write(WvsContext.message(MessagePacket.systemMessage(EQUIP_FULL)));
            return;
        }
        if (price.mesos() > 0) {
            chr.deductMoney(price.mesos());
        }
        if (price.maplePoints() > 0) {
            chr.getAccount().deductNXPrepaid(price.maplePoints());
            chr.write(WvsContext.setMaplePoints(chr.getNX()));
        }
        chr.write(WvsContext.inventoryOperation(false, false, new ArrayList<>()));
        if (!InventoryModule.addItems(chr, List.of(item), false)) {
            log.error("Arthur's Equipment Rental item {} of {} did not fit after the check", rental.item(), chr.getId());
            refund(chr, price);
            return;
        }
        if (price.mesos() > 0) {
            chr.write(WvsContext.message(MessagePacket.incMoneyMessage(-price.mesos())));
        }
        put(chr, quest, Map.of(KEY_REMAIN, String.valueOf(remain - 1)));
        put(chr, quest, Map.of(KEY_REGISTERED, now.format(DATE)));
        put(chr, quest, Map.of(KEY_END, end.format(DATE)));
        chr.write(WvsContext.message(MessagePacket.systemMessage(RENTED)));
        ScriptManagerImpl.writeStepEffect(chr, UserPacket.effect(Effect.gainQuestItem(
                new ArrayList<>(List.of(new Tuple<>(rental.item(), 1))))));
    }

    private static void refund(Char chr, Price price) {
        if (price.mesos() > 0) {
            chr.addMoney(price.mesos());
        }
        if (price.maplePoints() > 0) {
            chr.getAccount().addNXPrepaid(price.maplePoints());
            chr.write(WvsContext.setMaplePoints(chr.getNX()));
        }
    }

    /** The intro's record: the week and the map the intro returns to (GMS: lastPlayWeek=0;rMap=450001000). */
    public static void startIntro(Char chr) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put(KEY_WEEK, String.valueOf(week(clientNow())));
        values.put(KEY_RETURN_MAP, String.valueOf(chr.getFieldID()));
        put(chr, record(chr, INTRO_RECORD), values);
    }

    /** The intro's end: its record completes before the warp back (GMS 15:10:06.716). */
    public static void finishIntro(Char chr) {
        chr.getScriptManager().completeQuestNoRewards(INTRO_RECORD);
    }
}

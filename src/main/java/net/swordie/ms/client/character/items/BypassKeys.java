package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.item.InventoryHandler;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.util.FileTime;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Bypass Keys (Cash 5502000-5502015, docs/bypass-keys.md): a key dragged onto an equip slot lets that slot take gear
 * up to the key's {@code minusLevel} levels above the character, for {@code addTime} seconds (more keys of the same
 * level add time, up to {@code maxDays}).
 * <p>
 * The client keeps the keys in quest-ex records 12300-12320 (read by 0x145ab3860 into CharacterData+0x1384, looked up
 * by 0x14077c890): each property is {@code <equip slot>=<yyMMddHHmm expiry on the client's clock><2-digit level>}.
 * It checks a new key against them (0x1459c64e0) before it sends the use request, and uses them for its own level
 * check when equipping. This server keeps every slot in the first record. Contributed by irohn (from GitLab).
 * <p>
 * {@link #use} and {@link #expire} only work out the result and change the record; {@link #sendUseResult} and
 * {@link #sendExpiry} tell the client.
 */
public final class BypassKeys {

    /** The first of the client's bypass key records (table 0x1478ed530: 12300-12320). */
    public static final int RECORD = 12300;
    private static final String PROPERTY_SEPARATOR = ";";
    private static final String VALUE_SEPARATOR = "=";
    private static final int KEY_AND_VALUE = 2;
    private static final DateTimeFormatter EXPIRY = DateTimeFormatter.ofPattern("yyMMddHHmm");
    private static final int EXPIRY_LENGTH = 10;
    private static final int LEVEL_DIGITS = 2;
    private static final String LEVEL_FORMAT = "%0" + LEVEL_DIGITS + "d";
    private static final DateTimeFormatter SHOWN_EXPIRY = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private BypassKeys() {
    }

    /** One slot's key: the levels it takes off and when it runs out (client clock). */
    public record SlotKey(int level, LocalDateTime expiry) {
        boolean isActive(LocalDateTime now) {
            return level > 0 && expiry.isAfter(now);
        }

        String encode() {
            return expiry.format(EXPIRY) + String.format(LEVEL_FORMAT, level);
        }

        static SlotKey decode(String value) {
            if (value == null || value.length() != EXPIRY_LENGTH + LEVEL_DIGITS) {
                return null;
            }
            try {
                return new SlotKey(Integer.parseInt(value.substring(EXPIRY_LENGTH)),
                        LocalDateTime.parse(value.substring(0, EXPIRY_LENGTH), EXPIRY));
            } catch (NumberFormatException | DateTimeParseException e) {
                return null;
            }
        }
    }

    /** Why a key can't go on a slot: the client's own checks (0x1459c64e0), so only a modified client gets these. */
    public enum Refusal {
        WRONG_SLOT("This Bypass Key can't be used on that slot."),
        EMPRESS_MIGHT("Characters with Empress's Might can't use Bypass Keys."),
        OTHER_LEVEL("A Bypass Key of another level is already on that slot."),
        TOO_LONG("A slot can't hold a Bypass Key for more than %d days.");

        private final String message;

        Refusal(String message) {
            this.message = message;
        }

        public String message(ItemInfo info) {
            return String.format(message, info.getMaxDays());
        }
    }

    /** What using a key did: refused, or the slot's key now. */
    public record UseResult(Refusal refusal, SlotKey key) {
        public boolean isApplied() {
            return refusal == null;
        }
    }

    /** What field entry found: whether run-out keys left the record, and the equip slots whose gear must come off. */
    public record ExpiryResult(boolean recordChanged, List<Integer> takeOff) {
        static final ExpiryResult NONE = new ExpiryResult(false, List.of());
    }

    public static boolean isBypassKey(ItemInfo info) {
        return info != null && info.getMinusLevel() > 0 && !info.getSelectedSlots().isEmpty();
    }

    // ---- the record ----

    /** The slots' keys as the record holds them (slot -> key); unreadable entries are left out. */
    public static Map<Integer, SlotKey> parse(String qrValue) {
        Map<Integer, SlotKey> keys = new TreeMap<>();
        if (qrValue == null) {
            return keys;
        }
        for (String prop : qrValue.split(PROPERTY_SEPARATOR)) {
            String[] kv = prop.split(VALUE_SEPARATOR);
            if (kv.length != KEY_AND_VALUE) {
                continue;
            }
            SlotKey key = SlotKey.decode(kv[1].trim());
            try {
                int slot = Integer.parseInt(kv[0].trim());
                if (key != null) {
                    keys.put(slot, key);
                }
            } catch (NumberFormatException ignored) {
                // not a slot
            }
        }
        return keys;
    }

    public static String encode(Map<Integer, SlotKey> keys) {
        StringBuilder sb = new StringBuilder();
        keys.forEach((slot, key) -> sb.append(slot).append(VALUE_SEPARATOR).append(key.encode())
                .append(PROPERTY_SEPARATOR));
        return sb.toString();
    }

    private static Map<Integer, SlotKey> keysOf(Char chr) {
        Quest q = chr.getQuestManager().getQuestById(RECORD);
        return parse(q == null ? null : q.getQRValue());
    }

    private static void store(Char chr, Map<Integer, SlotKey> keys) {
        QuestManager qm = chr.getQuestManager();
        Quest q = qm.getQuestById(RECORD);
        if (q == null) {
            q = QuestData.createQuestFromId(RECORD);
            qm.addQuest(q);
        }
        q.setQrValue(encode(keys));
    }

    // ---- logic ----

    /**
     * The levels a key takes off the level requirement of {@code itemId} on equip slot {@code position} (either
     * sign), as the client counts them (0x14077c890): an overall on the top slot takes the better of top and bottom.
     */
    public static int levelBonus(Char chr, int position, int itemId) {
        int slot = Math.abs(position);
        Map<Integer, SlotKey> keys = keysOf(chr);
        LocalDateTime now = FileTime.clientNow();
        int bonus = activeLevel(keys.get(slot), now);
        if (slot == BodyPart.Top.getVal() && ItemConstants.isOverall(itemId)) {
            bonus = Math.max(bonus, activeLevel(keys.get(BodyPart.Bottom.getVal()), now));
        }
        return bonus;
    }

    private static int activeLevel(SlotKey key, LocalDateTime now) {
        return key != null && key.isActive(now) ? key.level() : 0;
    }

    /**
     * A key used on equip slot {@code slot}: checks it as the client does and, when it fits, puts it on the slot (a key
     * of the same level adds its time) in the record. The key item is taken by {@link #sendUseResult}.
     */
    public static UseResult use(Char chr, ItemInfo info, int slot) {
        Refusal refusal = refusal(chr, info, slot);
        if (refusal != null) {
            return new UseResult(refusal, null);
        }
        Map<Integer, SlotKey> keys = keysOf(chr);
        SlotKey key = applied(keys.get(slot), info, FileTime.clientNow());
        keys.put(slot, key);
        store(chr, keys);
        return new UseResult(null, key);
    }

    /** Why the key can't go on this slot, or null. */
    static Refusal refusal(Char chr, ItemInfo info, int slot) {
        if (!isBypassKey(info) || !info.getSelectedSlots().contains(slot)) {
            return Refusal.WRONG_SLOT;
        }
        for (int skill : SkillConstants.EMPRESS_MIGHT_SKILLS) {
            if (chr.hasSkill(skill)) {
                return Refusal.EMPRESS_MIGHT;
            }
        }
        return refusal(keysOf(chr).get(slot), info, FileTime.clientNow());
    }

    /** The checks against the slot's current key. */
    static Refusal refusal(SlotKey current, ItemInfo info, LocalDateTime now) {
        if (current != null && current.isActive(now) && current.level() != info.getMinusLevel()) {
            return Refusal.OTHER_LEVEL;
        }
        if (applied(current, info, now).expiry().isAfter(now.plusDays(info.getMaxDays()))) {
            return Refusal.TOO_LONG;
        }
        return null;
    }

    /** The slot's key after this one: its time is added to what is left of the same level's key. */
    static SlotKey applied(SlotKey current, ItemInfo info, LocalDateTime now) {
        LocalDateTime from = current != null && current.isActive(now) ? current.expiry() : now;
        return new SlotKey(info.getMinusLevel(), from.plusSeconds(info.getAddTime()));
    }

    /**
     * Field entry: takes run-out keys off the record and finds the gear their slots can't hold any more (it goes back
     * to the Equip inventory in {@link #sendExpiry}).
     */
    public static ExpiryResult expire(Char chr) {
        Map<Integer, SlotKey> keys = keysOf(chr);
        LocalDateTime now = FileTime.clientNow();
        if (!keys.values().removeIf(k -> !k.isActive(now))) {
            return ExpiryResult.NONE;
        }
        store(chr, keys);
        List<Integer> takeOff = new ArrayList<>();
        for (Item worn : chr.getEquippedInventory().getItems()) {
            if (worn instanceof Equip equip && !equip.isCash()) {
                int position = Math.abs(worn.getBagIndex());
                if (chr.getLevel() + levelBonus(chr, position, equip.getItemId()) < equip.getRequiredLevel()) {
                    takeOff.add(position);
                }
            }
        }
        return new ExpiryResult(true, takeOff);
    }

    // ---- replies ----

    private static void sendRecord(Char chr) {
        Quest q = chr.getQuestManager().getQuestById(RECORD);
        if (q != null) {
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
        }
    }

    /** Tells the client what {@link #use} did, and takes the key item when it was applied. */
    public static void sendUseResult(Char chr, Item item, ItemInfo info, UseResult result) {
        if (!result.isApplied()) {
            chr.chatMessage(result.refusal().message(info));
            chr.dispose();
            return;
        }
        chr.consumeItem(item);
        sendRecord(chr);
        chr.chatMessage(String.format("Bypass Key applied: this slot takes gear up to %d levels above yours until %s.",
                result.key().level(), result.key().expiry().format(SHOWN_EXPIRY)));
        chr.dispose();
    }

    /** Sends the record after {@link #expire} and moves the gear it found back to the Equip inventory. */
    public static void sendExpiry(Char chr, ExpiryResult result) {
        if (!result.recordChanged()) {
            return;
        }
        sendRecord(chr);
        for (int position : result.takeOff()) {
            Item worn = chr.getEquippedInventory().getItemBySlot(-position);
            if (worn == null) {
                continue;
            }
            String name = StringData.getItemStringById(worn.getItemId());
            int free = chr.getEquipInventory().getFirstOpenSlot();
            if (free <= 0 || chr.getEquipInventory().isFull()) {
                chr.chatMessage(String.format("A Bypass Key ran out: make room in your Equip inventory to take off %s.",
                        name));
                continue;
            }
            InventoryHandler.moveSlot(chr, InvType.EQUIP, (short) -position, (short) free, (short) 1);
            chr.chatMessage(String.format("A Bypass Key ran out: %s went back to your Equip inventory.", name));
        }
    }
}

package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.SymbolType;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Arcane and Sacred Symbols ({@link GameConstants#AUTO_MERGE_SYMBOLS}): a symbol that comes into the inventory from any
 * source (looted by hand, by pet or by auto-loot, a quest reward, a shop, storage, ...) while the same symbol is
 * equipped is merged into the equipped one right away, which is then levelled up as far as its growth and the
 * player's mesos allow (the same meso cost as levelling it by hand). A copy of a symbol that is already equipped at
 * max level turns to dust. Items given back (a cancelled trade) are left alone.
 * <p>
 * If the equipped symbol is waiting for a level up the player can't pay for, the new symbol stays in the inventory
 * (merging it then would waste its growth, as a symbol's growth can't go past what its next level needs).
 */
public final class SymbolAutoMergeModule {
    private static final Logger log = LogManager.getLogger();

    /** When the "not enough mesos" message was last sent, per character, so auto-loot doesn't spam it */
    private static final CharState.Key<Long> LAST_MESO_WARNING = CharState.key();
    private static final long MESO_WARNING_INTERVAL_MS = 60_000;

    private SymbolAutoMergeModule() {
    }

    /** A symbol's older ids (symbol-areas.tsv alias) count as the same symbol. */
    private static int symbolKey(int itemId) {
        return SymbolAreas.key(itemId);
    }

    private static Equip findEquipped(Char chr, int itemId) {
        int key = symbolKey(itemId);
        for (Item item : chr.getEquippedInventory().getItems()) {
            if (item instanceof Equip && symbolKey(item.getItemId()) == key) {
                return (Equip) item;
            }
        }
        return null;
    }

    private static int maxLevel(int itemId) {
        return SymbolType.byItemId(itemId) == SymbolType.Arcane ? ItemConstants.MAX_ARCANE_SYMBOL_LEVEL
                : ItemConstants.MAX_AUTH_SYMBOL_LEVEL;
    }

    /** @return whether the item is a symbol that has just been merged or turned to dust (it left the inventory) */
    public static boolean isGone(Char chr, Item item) {
        return item instanceof Equip && ItemConstants.isSymbol(item.getItemId())
                && chr.getEquipInventory().getItemBySlot(item.getBagIndex()) != item;
    }

    private static String name(int itemId) {
        String n = StringData.getItemStringById(itemId);
        return n == null || n.isEmpty() ? "symbol" : n;
    }

    /**
     * Called right after an item went into the inventory (Char#addItemToInventory).
     *
     * @param settings the character's world's settings, read before the item went in
     * @return whether the item is gone (merged or turned to dust)
     */
    public static boolean onObtained(Char chr, Item item, FeatureValues settings) {
        if (item instanceof Equip) {
            noticeIfSlotShut(chr, item.getItemId());
        }
        if (!settings.on(ServerFeatures.Feature.AUTO_MERGE_SYMBOLS)) {
            return false;
        }
        if (!(item instanceof Equip)) {
            return mergeCoupons(chr, item);
        }
        return mergeIntoWorn(chr, item);
    }

    /**
     * A Sacred Symbol coupon (symbol-areas.tsv) whose symbol is worn is used right away, the way "Combine with
     * Equipped Symbol" at the Maple Administrator does it. A coupon that can't be used (symbol not worn, no room for
     * the symbol) stays in the inventory.
     *
     * @return whether the coupons were all used
     */
    private static boolean mergeCoupons(Char chr, Item item) {
        int symbolId = SymbolAreas.symbolOfCoupon(item.getItemId());
        if (symbolId == 0 || findEquipped(chr, symbolId) == null || ItemData.getItemDeepCopy(symbolId) == null) {
            return false;
        }
        for (int i = 0; i < item.getQuantity(); i++) {
            if (!chr.hasItem(item.getItemId()) || !chr.canHold(symbolId, 1)) {
                return false;
            }
            chr.consumeItem(item.getItemId(), 1);
            combineCoupon(chr, symbolId);
        }
        return true;
    }

    /**
     * Gives the symbol of a used coupon and merges it into the equipped symbol of its kind. A symbol that can't merge
     * (no such symbol equipped, or its level up not affordable) stays in the inventory.
     *
     * @return whether the symbol was merged or turned to dust
     */
    public static boolean combineCoupon(Char chr, int symbolId) {
        Item symbol = ItemData.getItemDeepCopy(symbolId);
        if (symbol == null) {
            log.warn("Symbol coupon of character {} names symbol {}, which has no item data", chr.getId(), symbolId);
            return false;
        }
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        chr.addItemToInventory(symbol);
        if (isGone(chr, symbol)) {
            return true;
        }
        return !settings.on(ServerFeatures.Feature.AUTO_MERGE_SYMBOLS) && mergeIntoWorn(chr, symbol);
    }

    private static boolean mergeIntoWorn(Char chr, Item item) {
        if (!(item instanceof Equip) || !ItemConstants.isSymbol(item.getItemId())) {
            return false;
        }
        Equip looted = (Equip) item;
        if (chr.getEquipInventory().getItemBySlot(looted.getBagIndex()) != looted) {
            return false; // not (or no longer) in the inventory
        }
        Equip worn = findEquipped(chr, looted.getItemId());
        if (worn == null) {
            return false;
        }
        String symbolName = name(worn.getItemId());
        if (worn.getSymbolLevel() >= maxLevel(worn.getItemId())) {
            chr.consumeItem(looted);
            chr.chatMessage(ChatType.SystemNotice, "Your " + symbolName + " is already at max level, so the new one "
                    + "turned to dust.");
            return true;
        }
        int levels = levelUp(chr, worn); // growth it already had (e.g. merged by hand earlier)
        if (worn.getSymbolLevel() < maxLevel(worn.getItemId()) && worn.hasSymbolExpForLevelUp()) {
            // waiting for a level up the player can't pay for: keep the looted one for later
            finish(chr, worn, symbolName, levels);
            warnMesos(chr, worn, symbolName);
            return false;
        }
        if (worn.getSymbolLevel() >= maxLevel(worn.getItemId())) {
            chr.consumeItem(looted);
            finish(chr, worn, symbolName, levels);
            chr.chatMessage(ChatType.SystemNotice, "Your " + symbolName + " is now at max level, so the new one turned "
                    + "to dust.");
            return true;
        }
        chr.consumeItem(looted);
        int before = worn.getSymbolLevel();
        worn.absorbSymbol(looted, chr.getJob());
        levels += worn.getSymbolLevel() - before + levelUp(chr, worn);
        finish(chr, worn, symbolName, levels);
        if (worn.getSymbolLevel() < maxLevel(worn.getItemId()) && worn.hasSymbolExpForLevelUp()) {
            warnMesos(chr, worn, symbolName);
        }
        return true;
    }

    /**
     * Levels the symbol up while it has the growth for it and the player has the mesos (the same cost as by hand).
     *
     * @return the levels gained
     */
    private static int levelUp(Char chr, Equip symbol) {
        int levels = 0;
        while (symbol.getSymbolLevel() < maxLevel(symbol.getItemId()) && symbol.hasSymbolExpForLevelUp()) {
            int req = ItemConstants.getRequiredSymbolExp(symbol.getSymbolLevel(), symbol.getItemId());
            long cost = ItemConstants.getSymbolMoneyReqByLevel(symbol.getSymbolLevel(), symbol.getItemId());
            if (chr.getMoney() < cost) {
                break;
            }
            chr.deductMoney(cost, ProgressionLog.Sink.FEES);
            int level = symbol.getSymbolLevel() + 1;
            int left = level >= maxLevel(symbol.getItemId()) ? 0 : symbol.getSymbolExp() - req;
            symbol.initSymbolStats(level, left, chr.getJob());
            levels++;
        }
        return levels;
    }

    private static void finish(Char chr, Equip symbol, String symbolName, int levels) {
        symbol.updateSymbolToChar(chr);
        if (levels > 0) {
            chr.chatMessage(ChatType.SystemNotice, String.format("Your %s absorbed the new symbol and grew "
                            + "to level %d%s.", symbolName, symbol.getSymbolLevel(),
                    symbol.getSymbolLevel() >= maxLevel(symbol.getItemId()) ? " (max level)" : ""));
        }
    }

    /** Which symbols' shut-slot notice each character has had since the server started */
    private static final CharState.Key<Set<Integer>> SLOT_NOTICED = CharState.key();

    /**
     * Tells the player once which quest opens the first slot of a symbol's kind, when none is open yet (Etc.wz
     * SymbolInfo.img addLine: the client won't equip a symbol without an open slot of its kind and asks nothing).
     */
    private static void noticeIfSlotShut(Char chr, int itemId) {
        if (chr.getQuestManager() == null || SymbolAreas.byItem(itemId) == null
                || SymbolAreas.openSlots(chr.getQuestManager(), itemId) > 0
                || !CharState.kept(chr.getId()).computeIfAbsent(SLOT_NOTICED, ConcurrentHashMap::newKeySet).add(itemId)) {
            return;
        }
        String opener = ItemConstants.isArcaneSymbol(itemId) ? "the 5th job quest Record of Power"
                : ItemConstants.isGrandSymbol(itemId) ? "the Tallahart quest The Battle to Come" : "the quest A Divine Power";
        chr.chatMessage(ChatType.SystemNotice, "The " + name(itemId) + " can't be equipped yet: symbol slots open with "
                + opener + ".");
    }

    private static void warnMesos(Char chr, Equip symbol, String symbolName) {
        long now = System.currentTimeMillis();
        Long last = CharState.kept(chr.getId()).get(LAST_MESO_WARNING);
        if (last != null && now - last < MESO_WARNING_INTERVAL_MS) {
            return;
        }
        CharState.kept(chr.getId()).put(LAST_MESO_WARNING, now);
        long cost = ItemConstants.getSymbolMoneyReqByLevel(symbol.getSymbolLevel(), symbol.getItemId());
        chr.chatMessage(ChatType.SystemNotice, String.format("Your %s is ready for level %d, which costs %,d mesos. "
                        + "New symbols stay in your inventory until you have the mesos.", symbolName,
                symbol.getSymbolLevel() + 1, cost));
    }
}

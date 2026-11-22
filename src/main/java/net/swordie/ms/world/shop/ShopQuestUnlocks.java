package net.swordie.ms.world.shop;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.loaders.DataTable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * NPC shop rows sold only once a character of the same world has completed a quest, and only to characters of a level
 * (resources/data/shop-quest-unlocks.tsv).
 */
public final class ShopQuestUnlocks {

    private record Unlock(int quest, int level) {
    }

    private static final Supplier<Map<Long, Unlock>> UNLOCKS = DataTable.cached("shop-quest-unlocks", t -> {
        Map<Long, Unlock> map = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            map.put(key(r.i("shop"), r.i("item")), new Unlock(r.i("quest"), r.i("level")));
        }
        return Map.copyOf(map);
    });

    private ShopQuestUnlocks() {
    }

    private static long key(int shopId, int itemId) {
        return (long) shopId << 32 | (itemId & 0xffffffffL);
    }

    static boolean hasUnlocks(int shopId) {
        return UNLOCKS.get().keySet().stream().anyMatch(k -> (int) (k >>> 32) == shopId);
    }

    /** Whether the character is offered the shop's row: always, unless the table names a quest and level for it. */
    static boolean offered(int shopId, NpcShopItem item, Char chr) {
        Unlock unlock = UNLOCKS.get().get(key(shopId, item.getItemID()));
        return unlock == null || chr.getLevel() >= unlock.level() && completedInWorld(chr, unlock.quest());
    }

    private static boolean completedInWorld(Char chr, int questId) {
        if (chr.getQuestManager().hasQuestCompleted(questId)) {
            return true;
        }
        Account account = chr.getAccount();
        if (account == null) {
            return false;
        }
        for (Char other : account.getCharacters()) {
            if (other.getId() != chr.getId() && other.getQuestManager().hasQuestCompleted(questId)) {
                return true;
            }
        }
        return false;
    }
}

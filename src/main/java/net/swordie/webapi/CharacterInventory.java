package net.swordie.webapi;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ClientErrorException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.util.FileTime;
import net.swordie.orm.dao.ItemDao;
import net.swordie.orm.dao.SworDaoFactory;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class CharacterInventory {

    public static final int MAX_EXPIRE_DAYS = 3650;
    private static final ItemDao itemDao = (ItemDao) SworDaoFactory.getByClass(Item.class);

    public record Give(int itemId, int quantity, Integer expireDays) {
    }

    private CharacterInventory() {
    }

    public static InvType type(String name) {
        for (InvType type : InvType.values()) {
            if (type.name().toLowerCase(Locale.ROOT).equals(name)) {
                return type;
            }
        }
        throw new BadRequestException("Inventory must be one of equipped, equip, consume, install, etc, cash, dec.");
    }

    public static String name(InvType type) {
        return type.name().toLowerCase(Locale.ROOT);
    }

    public static Map<String, Object> read(Char chr) {
        Map<String, Object> res = new LinkedHashMap<>();
        for (InvType type : InvType.values()) {
            Inventory inventory = chr.getInventoryByType(type);
            if (inventory == null) {
                continue;
            }
            List<Item> items = new ArrayList<>(inventory.getItems());
            items.sort(Comparator.comparingInt(Item::getBagIndex));
            List<Map<String, Object>> list = new ArrayList<>();
            for (Item item : items) {
                list.add(describe(item));
            }
            Map<String, Object> inv = new LinkedHashMap<>();
            inv.put("slots", inventory.getSlots());
            inv.put("items", list);
            res.put(name(type), inv);
        }
        return res;
    }

    public static Map<String, Object> describe(Item item) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("slot", item.getBagIndex());
        res.put("itemId", item.getItemId());
        res.put("quantity", item.getQuantity());
        res.put("cash", item.isCash());
        res.put("expires", item.hasExpireDate() ? item.getDateExpire().toLocalDateTime().toString() : null);
        if (item instanceof Equip equip) {
            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("str", equip.getiStr());
            stats.put("dex", equip.getiDex());
            stats.put("int", equip.getiInt());
            stats.put("luk", equip.getiLuk());
            stats.put("maxHp", equip.getiMaxHp());
            stats.put("maxMp", equip.getiMaxMp());
            stats.put("attack", equip.getiPad());
            stats.put("magicAttack", equip.getiMad());
            stats.put("starForce", equip.getChuc());
            stats.put("upgradeSlots", equip.getTuc());
            stats.put("potentialGrade", equip.getGrade());
            stats.put("bonusPotentialGrade", equip.getBonusGrade());
            res.put("equip", stats);
        }
        return res;
    }

    public static Give parseGive(Map<String, Object> body) {
        if (body == null) {
            throw new BadRequestException("Send {\"itemId\": ..., \"quantity\": ...} as JSON.");
        }
        int itemId = whole(body.get("itemId"), "itemId", 1, Integer.MAX_VALUE);
        int quantity = body.get("quantity") == null ? 1 : whole(body.get("quantity"), "quantity", 1, Integer.MAX_VALUE);
        Integer expireDays = body.get("expireDays") == null ? null
                : whole(body.get("expireDays"), "expireDays", 1, MAX_EXPIRE_DAYS);
        if (ItemConstants.isHair(itemId) || ItemConstants.isFace(itemId) || !exists(itemId)) {
            throw new BadRequestException("There's no item " + itemId + ".");
        }
        int cap = maxQuantity(itemId);
        if (quantity > cap) {
            throw new BadRequestException("At most " + cap + " of item " + itemId + " at once.");
        }
        return new Give(itemId, quantity, expireDays);
    }

    private static int whole(Object value, String field, int min, int max) {
        if (!(value instanceof Number n) || n.doubleValue() != Math.rint(n.doubleValue())
                || n.doubleValue() < min || n.doubleValue() > max) {
            throw new BadRequestException(field + " must be a whole number from " + min + " to " + max + ".");
        }
        return n.intValue();
    }

    private static boolean exists(int itemId) {
        return ItemConstants.isEquip(itemId) ? ItemData.getEquipInfoById(itemId) != null
                : ItemData.getItemInfoByID(itemId) != null;
    }

    public static int maxQuantity(int itemId) {
        InvType type = ItemConstants.getInvTypeByItemID(itemId);
        return type != null && type.isStackable(itemId) ? Math.max(1, ServerConstants.WEB_GIVE_MAX_QUANTITY) : 1;
    }

    private static Item create(Give give, int quantity) {
        Item item = ItemData.getItemDeepCopy(give.itemId());
        if (item == null) {
            throw new BadRequestException("There's no item " + give.itemId() + ".");
        }
        item.setQuantity(quantity);
        if (give.expireDays() != null) {
            item.setDateExpire(FileTime.fromDate(LocalDateTime.now().plusDays(give.expireDays())));
        }
        return item;
    }

    public static Map<String, Object> giveOnline(Char chr, Give give) {
        Item item = create(give, give.quantity());
        if (!chr.canHold(item)) {
            throw new ClientErrorException("There's no room for that in the inventory.", Response.Status.CONFLICT);
        }
        chr.addItemToInventory(item);
        return given(give, item);
    }

    public static Map<String, Object> giveOffline(Char chr, Give give) {
        InvType type = ItemConstants.getInvTypeByItemID(give.itemId());
        Inventory inventory = type == null ? null : chr.getInventoryByType(type);
        if (inventory == null) {
            throw new BadRequestException("Item " + give.itemId() + " has no inventory to go in.");
        }
        ItemInfo info = ItemConstants.isEquip(give.itemId()) ? null : ItemData.getItemInfoByID(give.itemId());
        int perSlot = info == null || !type.isStackable(give.itemId()) ? 1 : Math.max(1, info.getSlotMax());
        List<Item> stacks = new ArrayList<>();
        for (int left = give.quantity(); left > 0; left -= perSlot) {
            stacks.add(create(give, Math.min(left, perSlot)));
        }
        if (inventory.getEmptySlots() < stacks.size()) {
            throw new ClientErrorException("There's no room for that in the inventory.", Response.Status.CONFLICT);
        }
        for (Item stack : stacks) {
            stack.setBagIndex(inventory.getFirstOpenSlot());
            inventory.addItem(stack);
            itemDao.saveOrUpdate(stack);
        }
        return given(give, stacks.get(0));
    }

    private static Map<String, Object> given(Give give, Item item) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("itemId", give.itemId());
        res.put("quantity", give.quantity());
        res.put("inventory", name(item.getInvType() == null ? InvType.EQUIP : item.getInvType()));
        res.put("slot", item.getBagIndex());
        res.put("expires", item.hasExpireDate() ? item.getDateExpire().toLocalDateTime().toString() : null);
        return res;
    }

    public static Item find(Char chr, InvType type, int slot) {
        if (type == InvType.EQUIPPED) {
            throw new BadRequestException("Worn items can't be removed here: remove them from the equip inventory.");
        }
        Inventory inventory = chr.getInventoryByType(type);
        Item item = inventory == null ? null : inventory.getItemBySlot(slot);
        if (item == null) {
            throw new NotFoundException("There's no item in " + name(type) + " slot " + slot + ".");
        }
        return item;
    }

    public static Item findById(Char chr, int itemId) {
        InvType type = ItemConstants.getInvTypeByItemID(itemId);
        Inventory inventory = type == null ? null : chr.getInventoryByType(type);
        Item item = inventory == null ? null : inventory.getItemByItemID(itemId);
        if (item == null) {
            throw new NotFoundException("The character has no item " + itemId + ".");
        }
        return item;
    }

    public static Map<String, Object> removeOnline(Char chr, Item item, int quantity) {
        Map<String, Object> res = removed(item, quantity);
        chr.consumeItem(item, quantity);
        return res;
    }

    public static Map<String, Object> removeOffline(Item item, int quantity) {
        Map<String, Object> res = removed(item, quantity);
        if (quantity >= item.getQuantity()) {
            Inventory inventory = item.getInventory();
            if (inventory != null) {
                inventory.removeItem(item, false);
            }
            itemDao.delete(List.of(item));
        } else {
            item.setQuantity(item.getQuantity() - quantity);
            itemDao.saveOrUpdate(item);
        }
        return res;
    }

    private static Map<String, Object> removed(Item item, int quantity) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("itemId", item.getItemId());
        res.put("inventory", name(item.getInvType()));
        res.put("slot", item.getBagIndex());
        res.put("removed", Math.min(quantity, item.getQuantity()));
        res.put("left", Math.max(0, item.getQuantity() - quantity));
        return res;
    }
}

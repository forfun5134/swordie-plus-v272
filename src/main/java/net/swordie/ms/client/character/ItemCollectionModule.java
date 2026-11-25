package net.swordie.ms.client.character;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.DataTable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The Collection window's Maple Memorabilia sets (ITEM_COLLECTION_LIST): the table GMS v272 sends at every login,
 * the same bytes for every account, kept in resources/data/item-collection-sets-272.tsv and item-collection-272.tsv.
 * The client (0x1460b8c30) reads groups, each group's sets, each set's items; without it the window is empty.
 */
public final class ItemCollectionModule {
    private static final byte ENTRY_PRESENT = 1;

    private record Item(int item, int value, int slot, int order, int count, int link, int link2) {
    }

    private record CollectionSet(int id, int index, int record, int record2, int reward, int rewardCount,
                                 List<Item> items) {
    }

    private record Group(int id, int[] values, List<CollectionSet> sets) {
    }

    private static final Supplier<Map<Integer, List<Item>>> ITEMS = DataTable.cached("item-collection-272",
            ItemCollectionModule::items);
    private static final Supplier<List<Group>> GROUPS = DataTable.cached("item-collection-sets-272",
            ItemCollectionModule::groups);

    private ItemCollectionModule() {
    }

    private static int key(int group, int set) {
        return group << 16 | set;
    }

    private static Map<Integer, List<Item>> items(DataTable t) {
        Map<Integer, List<Item>> bySet = new LinkedHashMap<>();
        for (var r : t.rows()) {
            bySet.computeIfAbsent(key(r.i("group"), r.i("set")), k -> new ArrayList<>()).add(new Item(r.i("item"),
                    r.i("value"), r.i("slot"), r.i("order"), r.i("count"), r.i("link"), r.i("link2")));
        }
        return bySet;
    }

    private static List<Group> groups(DataTable t) {
        Map<Integer, Group> groups = new LinkedHashMap<>();
        for (var r : t.rows()) {
            int id = r.i("group");
            Group g = groups.computeIfAbsent(id, k -> new Group(k, new int[]{r.i("group_key"), r.i("group_record"),
                    r.i("group_value"), r.i("medal"), r.i("group_mode"), r.i("group_extra")}, new ArrayList<>()));
            g.sets().add(new CollectionSet(r.i("set"), r.i("set_index"), r.i("record"), r.i("record2"),
                    r.i("reward"), r.i("reward_count"), ITEMS.get().getOrDefault(key(id, r.i("set")), List.of())));
        }
        return List.copyOf(groups.values());
    }

    public static void onLogin(Char chr) {
        chr.write(listPacket());
    }

    public static OutPacket listPacket() {
        OutPacket out = new OutPacket(OutHeader.ITEM_COLLECTION_LIST);
        List<Group> groups = GROUPS.get();
        out.encodeShort(groups.size());
        for (Group g : groups) {
            out.encodeShort(g.id());
            out.encodeShort(g.sets().size());
            for (int v : g.values()) {
                out.encodeInt(v);
            }
            for (CollectionSet set : g.sets()) {
                out.encodeShort(set.id());
                out.encodeShort(set.items().size());
                out.encodeShort(set.index());
                out.encodeInt(set.record());
                out.encodeInt(set.record2());
                out.encodeInt(set.reward());
                out.encodeShort(set.rewardCount());
                for (Item i : set.items()) {
                    out.encodeByte(ENTRY_PRESENT);
                    out.encodeInt(i.item());
                    out.encodeInt(i.value());
                    out.encodeShort(i.slot());
                    out.encodeShort(i.order());
                    out.encodeShort(i.count());
                    out.encodeShort(i.link());
                    out.encodeShort(i.link2());
                }
            }
        }
        return out;
    }
}

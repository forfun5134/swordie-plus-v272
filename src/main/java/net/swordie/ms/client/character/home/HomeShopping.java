package net.swordie.ms.client.character.home;

import net.swordie.ms.loaders.DataTable;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * The Home window's Shopping and Collection tabs: the arguments of SetShoppingInfo (controller RPC 55) and
 * SetCollectionInfo (61), laid out as GMS 272.3 sends them (packet capture 2026-11-22, docs/home-shopping.md). Counts
 * are zigzag varints, names UTF-16 with a 16-bit length, keys ASCII with a zigzag varint length. Data:
 * resources/data/home-shopping-272.tsv and home-collections-272.tsv.
 */
public final class HomeShopping {

    public record Pack(String key, String category, int minutes, String name, int[] items) {
    }

    public record Reward(int needed, int itemId, int count) {
    }

    public record Collection(String name, int record, int flag, List<Reward> rewards, int[] items) {
    }

    /** the Collection tab's order in GMS */
    private static final String[] COLLECTION_ORDER = {"Henesys", "Ethnic", "Antique", "LithCafe", "Halloween", "Boss",
            "Special", "Christmas", "NewYear"};

    public static final Supplier<List<Pack>> PACKS = DataTable.cached("home-shopping-272", t -> {
        List<Pack> packs = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            packs.add(new Pack(r.str("key"), r.str("category"), r.i("minutes"), r.str("name"), r.ints("items")));
        }
        return packs;
    });

    public static final Supplier<List<Collection>> COLLECTIONS = DataTable.cached("home-collections-272", t -> {
        List<Collection> list = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            List<Reward> rewards = new ArrayList<>();
            for (String reward : r.str("rewards").split(",")) {
                if (!reward.isBlank()) {
                    String[] p = reward.trim().split(":");
                    rewards.add(new Reward(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])));
                }
            }
            list.add(new Collection(r.str("name"), r.i("record"), r.i("flag"), rewards, r.ints("items")));
        }
        return list;
    });

    private HomeShopping() {
    }

    public static Pack pack(String key) {
        return PACKS.get().stream().filter(p -> p.key().equals(key)).findFirst().orElse(null);
    }

    /** SetShoppingInfo: every pack with its duration and items. */
    public static byte[] shoppingInfoArgs() {
        Out out = new Out();
        List<Pack> packs = PACKS.get();
        out.count(packs.size());
        for (Pack p : packs) {
            out.wide(p.name());
            out.ascii(p.category());
            out.ascii(p.key());
            out.int32(p.minutes());
            out.byte8(0);
            out.count(p.items().length);
            for (int item : p.items()) {
                out.int32(item);
            }
        }
        return out.bytes();
    }

    /**
     * SetCollectionInfo: every collection (items, rewards, record, a flag), the tab order, the number of collection
     * items in all (GMS: 295, the sum of the lists), then the registered furnishings per collection (wide name, then
     * the item ids; only collections with any, GMS 272.3 capture SenaMeushi-first-rebuild 2026-11-23) and a list that
     * was empty in every capture.
     */
    public static byte[] collectionInfoArgs() {
        return collectionInfoArgs(List.of());
    }

    /** As above with the Home's registered furnishings (in the order they came in). */
    public static byte[] collectionInfoArgs(java.util.Collection<Integer> collected) {
        Out out = new Out();
        List<Collection> list = COLLECTIONS.get();
        out.count(list.size());
        int total = 0;
        for (Collection c : list) {
            out.wide(c.name());
            out.count(c.items().length);
            for (int item : c.items()) {
                out.int32(item);
            }
            total += c.items().length;
            out.count(c.rewards().size());
            for (Reward r : c.rewards()) {
                out.int32(r.needed());
                out.int32(r.itemId());
                out.int32(r.count());
                out.int32(0);
            }
            out.int32(c.record());
            out.byte8(c.flag());
        }
        out.count(COLLECTION_ORDER.length);
        for (String name : COLLECTION_ORDER) {
            out.wide(name);
        }
        out.int32(total);
        java.util.Map<String, List<Integer>> byCollection = new java.util.LinkedHashMap<>();
        for (int item : collected) {
            Collection c = collectionOf(item);
            if (c != null) {
                byCollection.computeIfAbsent(c.name(), k -> new ArrayList<>()).add(item);
            }
        }
        out.count(byCollection.size());
        for (var e : byCollection.entrySet()) {
            out.wide(e.getKey());
            out.count(e.getValue().size());
            for (int item : e.getValue()) {
                out.int32(item);
            }
        }
        out.count(0);
        return out.bytes();
    }

    /** The collection a furnishing belongs to, or null. */
    public static Collection collectionOf(int itemId) {
        for (Collection c : COLLECTIONS.get()) {
            for (int item : c.items()) {
                if (item == itemId) {
                    return c;
                }
            }
        }
        return null;
    }

    public static Collection collection(String name) {
        return COLLECTIONS.get().stream().filter(c -> c.name().equals(name)).findFirst().orElse(null);
    }

    /** Controller RPC 63, a furnishing newly registered in a collection: the collection's wide name, the item id. */
    public static byte[] collectionAddedArgs(String collection, int itemId) {
        Out out = new Out();
        out.wide(collection);
        out.int32(itemId);
        return out.bytes();
    }

    private static final class Out {
        private final ByteArrayOutputStream b = new ByteArrayOutputStream();

        void byte8(int v) {
            b.write(v);
        }

        void int32(int v) {
            for (int i = 0; i < 4; i++) {
                b.write(v >>> (8 * i));
            }
        }

        /** zigzag varint */
        void count(int n) {
            long v = ((long) n << 1) ^ (n >> 31);
            do {
                int c = (int) (v & 0x7f);
                v >>>= 7;
                b.write(v != 0 ? c | 0x80 : c);
            } while (v != 0);
        }

        void wide(String s) {
            b.write(s.length());
            b.write(s.length() >>> 8);
            byte[] w = s.getBytes(StandardCharsets.UTF_16LE);
            b.write(w, 0, w.length);
        }

        void ascii(String s) {
            byte[] a = s.getBytes(StandardCharsets.US_ASCII);
            count(a.length);
            b.write(a, 0, a.length);
        }

        byte[] bytes() {
            return b.toByteArray();
        }
    }
}

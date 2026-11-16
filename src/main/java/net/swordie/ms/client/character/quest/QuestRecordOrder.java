package net.swordie.ms.client.character.quest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The key order GMS sends a key=value quest record in: its hash table's buckets in order (djb2 string hash, 31 buckets up
 * to 25 keys, 67 above), a bucket's newest key first, older keys as the record already had them. Checked against every
 * successive record of the v272 logs (4,027 of 4,030 changes; the rest are the table's growth past 25 keys).
 */
public final class QuestRecordOrder {

    private static final int SMALL_TABLE = 31;
    private static final int LARGE_TABLE = 67;
    private static final int SMALL_TABLE_MAX_KEYS = 25;
    private static final int HASH_SEED = 5381;
    private static final int HASH_FACTOR = 33;

    private QuestRecordOrder() {
    }

    /**
     * @param prior the keys in the order the record had them before
     * @param keys  every key now, those not in prior in the order they were added
     */
    public static List<String> order(List<String> prior, List<String> keys) {
        int buckets = keys.size() <= SMALL_TABLE_MAX_KEYS ? SMALL_TABLE : LARGE_TABLE;
        Map<String, Integer> priorAt = new HashMap<>();
        for (int i = 0; i < prior.size(); i++) {
            priorAt.putIfAbsent(prior.get(i), i);
        }
        Map<String, Integer> addedAt = new HashMap<>();
        for (int i = 0; i < keys.size(); i++) {
            if (!priorAt.containsKey(keys.get(i))) {
                addedAt.put(keys.get(i), i);
            }
        }
        List<String> ordered = new ArrayList<>(keys);
        ordered.sort((a, b) -> {
            int byBucket = Integer.compare(bucket(a, buckets), bucket(b, buckets));
            if (byBucket != 0) {
                return byBucket;
            }
            boolean aNew = addedAt.containsKey(a);
            boolean bNew = addedAt.containsKey(b);
            if (aNew != bNew) {
                return aNew ? -1 : 1;
            }
            return aNew ? Integer.compare(addedAt.get(b), addedAt.get(a)) : Integer.compare(priorAt.get(a), priorAt.get(b));
        });
        return ordered;
    }

    static int bucket(String key, int buckets) {
        int hash = HASH_SEED;
        for (int i = 0; i < key.length(); i++) {
            hash = hash * HASH_FACTOR + key.charAt(i);
        }
        return Integer.remainderUnsigned(hash, buckets);
    }

    /** The keys of a key=value;key=value record, in its order. */
    public static List<String> keysOf(String record) {
        List<String> keys = new ArrayList<>();
        if (record == null) {
            return keys;
        }
        for (String pair : record.split(";")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                keys.add(pair.substring(0, eq));
            }
        }
        return keys;
    }
}

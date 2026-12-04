package net.swordie.ms.client.character.quest

import java.util.ArrayList

/**
 * The key order GMS sends a key=value quest record in: its hash table's buckets in order (djb2 string hash, 31 buckets
 * up to 25 keys, 67 above), a bucket's newest key first, older keys as the record already had them. Matches
 * GMS v272 (but for the table's growth past 25 keys).
 */
object QuestRecordOrder {

    private const val SMALL_TABLE = 31
    private const val LARGE_TABLE = 67
    private const val SMALL_TABLE_MAX_KEYS = 25
    private const val HASH_SEED = 5381
    private const val HASH_FACTOR = 33

    /**
     * @param prior the keys in the order the record had them before
     * @param keys  every key now, those not in prior in the order they were added
     */
    @JvmStatic
    fun order(prior: List<String>, keys: List<String>): List<String> {
        val buckets = if (keys.size <= SMALL_TABLE_MAX_KEYS) SMALL_TABLE else LARGE_TABLE
        val priorAt = HashMap<String, Int>()
        for (i in prior.indices) {
            priorAt.putIfAbsent(prior[i], i)
        }
        val addedAt = HashMap<String, Int>()
        for (i in keys.indices) {
            if (!priorAt.containsKey(keys[i])) {
                addedAt[keys[i]] = i
            }
        }
        val ordered = ArrayList(keys)
        ordered.sortWith { a, b ->
            val byBucket = bucket(a, buckets).compareTo(bucket(b, buckets))
            if (byBucket != 0) {
                return@sortWith byBucket
            }
            val aNew = addedAt.containsKey(a)
            val bNew = addedAt.containsKey(b)
            if (aNew != bNew) {
                return@sortWith if (aNew) -1 else 1
            }
            if (aNew) addedAt.getValue(b).compareTo(addedAt.getValue(a)) else
                priorAt.getValue(a).compareTo(priorAt.getValue(b))
        }
        return ordered
    }

    internal fun bucket(key: String, buckets: Int): Int {
        var hash = HASH_SEED
        for (i in key.indices) {
            hash = hash * HASH_FACTOR + key[i].code
        }
        return Integer.remainderUnsigned(hash, buckets)
    }

    /** The keys of a key=value;key=value record, in its order. */
    @JvmStatic
    fun keysOf(record: String?): List<String> {
        val keys = ArrayList<String>()
        if (record == null) {
            return keys
        }
        for (pair in record.split(";")) {
            val eq = pair.indexOf('=')
            if (eq > 0) {
                keys.add(pair.substring(0, eq))
            }
        }
        return keys
    }
}

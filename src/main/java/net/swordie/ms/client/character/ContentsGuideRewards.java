package net.swordie.ms.client.character;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.ContentPacket;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.EtcData;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Supplier;

/**
 * The Maple Guide's boss reward preview (resources/data/contents-guide-rewards.tsv, a boss by its mob id: the row number
 * changes between versions of Etc.wz): the client keeps every item sent
 * for a boss without checking the job, so the list is built per job. GMS sends it after the login SET_FIELD and before
 * every level-up stat change.
 */
public final class ContentsGuideRewards {

    private static final SortedMap<Integer, int[]> EMPTY = Collections.emptySortedMap();

    /** ContentsGuide.img/special categories GMS names, each with an empty boss list. */
    static final SortedMap<String, SortedMap<Integer, int[]>> SPECIAL_CATEGORIES = Collections.unmodifiableSortedMap(
            new TreeMap<>(Map.of("arcane", EMPTY, "competition", EMPTY, "growth", EMPTY, "story", EMPTY)));

    private record Row(int key, int mob, int[] jobs, int[] items) {
        boolean matches(int job) {
            return jobs.length == 0 || Arrays.stream(jobs).anyMatch(j -> j == job);
        }
    }

    private static final Supplier<List<Row>> ROWS = DataTable.cached("contents-guide-rewards",
            t -> t.rows().stream().map(r -> new Row(r.i("key"), r.i("mob"), r.ints("jobs"), r.ints("items"))).toList());

    private ContentsGuideRewards() {
    }

    /** The row a boss has in the Etc.wz the server runs on; the table's own key when that data can't be read. */
    private static int keyOf(Row row, Map<Integer, Integer> rowOfMob) {
        return rowOfMob.isEmpty() ? row.key() : rowOfMob.getOrDefault(row.mob(), -1);
    }

    /** Boss key -> its items, sorted by id; keys with no items are left out. */
    static SortedMap<Integer, int[]> forJob(int job) {
        SortedMap<Integer, TreeSet<Integer>> items = new TreeMap<>();
        Map<Integer, Integer> rowOfMob = EtcData.getContentsGuideBossRows();
        for (Row row : ROWS.get()) {
            int key = keyOf(row, rowOfMob);
            if (key >= 0 && row.matches(job)) {
                TreeSet<Integer> list = items.computeIfAbsent(key, k -> new TreeSet<>());
                Arrays.stream(row.items()).forEach(list::add);
            }
        }
        SortedMap<Integer, int[]> rewards = new TreeMap<>();
        items.forEach((key, list) -> {
            if (!list.isEmpty()) {
                rewards.put(key, list.stream().mapToInt(Integer::intValue).toArray());
            }
        });
        return Collections.unmodifiableSortedMap(rewards);
    }

    public static OutPacket packet(int job) {
        return ContentPacket.contentsGuideRewardList(forJob(job), SPECIAL_CATEGORIES);
    }

    public static void send(Char chr) {
        chr.write(packet(chr.getJob()));
    }
}

package net.swordie.ms.client.character.union;

import net.swordie.ms.loaders.DataTable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * A Champion Raid stage as on GMS: five missions in a set order, each filled by points up to its goal (an equal share
 * of the stage's score span). A hunt keeps the stage's monsters alive at fixed spawn points, each killed one coming
 * back at its own point; a boss mission is one War Master or Draco Lord whose damage fills half the mission and whose
 * death the rest (resources/data/champion-raid-stages.tsv, champion-raid-spawns.tsv).
 */
public final class ChampionRaidStage {

    /** The mission kind CHAMPION_RAID_FIELD type 1 carries. */
    public enum Kind {
        HUNT(1), BOSS(3);

        private final int val;

        Kind(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }
    }

    public record Spawn(String name, int x, int y) {
    }

    /** One monster of a hunt wave: where it comes in and whether it is a brute. */
    public record WaveMob(Spawn spawn, boolean brute) {
    }

    /** A scout is worth this share of the mission, a brute ten times as much (2 / 20 of stage 1's 400). */
    static final int SCOUT_SHARE = 200;
    static final int BRUTE_SHARE = 20;
    /** A killed hunt monster comes back at the first raid tick this long after its death. */
    public static final long RESPAWN_MS = 2000;

    private final int stage;
    private final int span;
    private final List<Kind> missions;
    private final int scouts;
    private final int brutes;
    private final List<Spawn> hunt;
    private final List<Spawn> boss;

    public ChampionRaidStage(int stage, int span, List<Kind> missions, int scouts, int brutes, List<Spawn> hunt,
                             List<Spawn> boss) {
        this.stage = stage;
        this.span = span;
        this.missions = List.copyOf(missions);
        this.scouts = scouts;
        this.brutes = brutes;
        this.hunt = List.copyOf(hunt);
        this.boss = List.copyOf(boss);
    }

    private static final Supplier<Map<Integer, List<Spawn>[]>> SPAWNS = DataTable.cached("champion-raid-spawns", t -> {
        Map<Integer, List<Spawn>[]> res = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            @SuppressWarnings("unchecked")
            List<Spawn>[] lists = res.computeIfAbsent(r.i("stage"), k -> new List[]{new ArrayList<>(), new ArrayList<>()});
            String name = r.str("name");
            lists[name.startsWith("M3_") ? 1 : 0].add(new Spawn(name, r.i("x"), r.i("y")));
        }
        return res;
    });

    private static final Supplier<Map<Integer, ChampionRaidStage>> STAGES = DataTable.cached("champion-raid-stages",
            t -> {
                Map<Integer, ChampionRaidStage> res = new HashMap<>();
                for (DataTable.Row r : t.rows()) {
                    int stage = r.i("stage");
                    List<Kind> kinds = Arrays.stream(r.str("missions").split(","))
                            .map(s -> Kind.valueOf(s.trim().toUpperCase())).toList();
                    List<Spawn>[] spawns = SPAWNS.get().get(stage);
                    res.put(stage, new ChampionRaidStage(stage, r.i("span"), kinds, r.i("scouts"), r.i("brutes"),
                            spawns == null ? List.of() : spawns[0], spawns == null ? List.of() : spawns[1]));
                }
                return res;
            });

    /** The stage (0-5), or null when the table has no row for it. */
    public static ChampionRaidStage of(int stage) {
        return STAGES.get().get(stage);
    }

    public int stage() {
        return stage;
    }

    public int missionCount() {
        return missions.size();
    }

    public Kind kind(int mission) {
        return missions.get(mission);
    }

    /** The score the stage's last mission ends at. */
    public int endScore(int startScore) {
        return startScore + span;
    }

    /** The score that completes this mission. */
    public int goal(int startScore, int mission) {
        return startScore + span / missions.size() * (mission + 1);
    }

    /** The points one mission is worth. */
    public int step() {
        return span / missions.size();
    }

    /** Which of the stage's boss variants this mission's boss is (the first boss mission 0, the next 1, ...). */
    public int bossIndex(int mission) {
        int n = 0;
        for (int i = 0; i < mission; i++) {
            if (missions.get(i) == Kind.BOSS) {
                n++;
            }
        }
        return n;
    }

    public List<Spawn> huntSpawns() {
        return hunt;
    }

    public List<Spawn> bossSpawns() {
        return boss;
    }

    /** Hunt monsters kept alive in this stage. */
    public int huntSize() {
        return scouts + brutes;
    }

    /** Points for a hunt kill, never past the goal. */
    public int huntScore(int score, int goal, boolean brute) {
        return Math.min(goal, score + step() / (brute ? BRUTE_SHARE : SCOUT_SHARE));
    }

    /** The score while the boss has lost this much of its HP: the boss's damage fills half the mission. */
    public int bossScore(int missionStart, long lost, long maxHp) {
        if (maxHp <= 0) {
            return missionStart;
        }
        long half = step() / 2;
        return missionStart + (int) Math.min(half, half * Math.max(0, lost) / maxHp);
    }

    /**
     * A hunt wave as on GMS: the spawn points shuffled, the scouts dealt out over them in turn, then a brute at each
     * of the first points.
     */
    public List<WaveMob> wave(List<Spawn> shuffled) {
        List<WaveMob> res = new ArrayList<>();
        if (shuffled.isEmpty()) {
            return res;
        }
        for (int i = 0; i < scouts; i++) {
            res.add(new WaveMob(shuffled.get(i % shuffled.size()), false));
        }
        for (int i = 0; i < brutes; i++) {
            res.add(new WaveMob(shuffled.get(i % shuffled.size()), true));
        }
        return res;
    }

    public static List<Spawn> shuffled(List<Spawn> spawns) {
        List<Spawn> res = new ArrayList<>(spawns);
        Collections.shuffle(res);
        return res;
    }

    /** Hunt monsters killed and waiting to come back at their spawn point. */
    public static final class Respawns {
        public record Death(Spawn spawn, int templateId, long at) {
        }

        private final List<Death> pending = new ArrayList<>();

        public synchronized void add(Spawn spawn, int templateId, long at) {
            pending.add(new Death(spawn, templateId, at));
        }

        /** The deaths at least RESPAWN_MS old, taken out of the queue. */
        public synchronized List<Death> due(long now) {
            List<Death> res = new ArrayList<>();
            pending.removeIf(d -> {
                if (now - d.at() >= RESPAWN_MS) {
                    res.add(d);
                    return true;
                }
                return false;
            });
            return res;
        }

        public synchronized void clear() {
            pending.clear();
        }

        public synchronized int size() {
            return pending.size();
        }
    }
}

package net.swordie.ms.client.character.events;

import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.function.Supplier;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;

import static net.swordie.ms.client.character.events.SpecterBlast.ALPHA;
import static net.swordie.ms.client.character.events.SpecterBlast.IOTA;
import static net.swordie.ms.client.character.events.SpecterBlast.LAMBDA;
import static net.swordie.ms.client.character.events.SpecterBlast.OMEGA;

/**
 * The Specter bosses' AI as GMS's server drives it (a GMS run with every boss fighting): the client
 * only runs a boss's behaviour tree after the server sets its blackboard (MOB_REQUEST_RESULT sub 21: named timers
 * "skill1".."skill5" (type 6), a flag (type 1) and the pattern block (type 3)); every second the server orders the boss
 * to face its target (sub 0); in its cycle a boss with a guard casts mob skill 140 (MOB_SKILL_DELAY, a skill-use
 * answer, MOB_STAT_SET, the reset 5 s later). Each boss's bodies and timings are GMS's; only the mob, its
 * target, positions and the counters are filled in.
 */
public final class SpecterBossAi {

    enum Kind {
        REQUEST(OutHeader.MOB_REQUEST_RESULT), DELAY(OutHeader.MOB_SKILL_DELAY), STAT_SET(OutHeader.MOB_STAT_SET),
        STAT_RESET(OutHeader.MOB_STAT_RESET);

        final OutHeader header;

        Kind(OutHeader header) {
            this.header = header;
        }
    }

    /** What a step's GMS body gets filled with. */
    enum Fill {
        RAW, FLAG, SKILL_USE
    }

    record Step(int offsetMs, Kind kind, Fill fill, String hex) {
        byte[] body() {
            return HexFormat.of().parseHex(hex);
        }
    }

    record Boss(int periodMs, List<Step> steps) {
    }

    /** resources/data/specter-boss-ai.tsv: each boss's cycle and steps, in file order. */
    private static final Supplier<Map<Integer, Boss>> BOSSES = DataTable.cached("specter-boss-ai", t -> {
        Map<Integer, Integer> periods = new LinkedHashMap<>();
        Map<Integer, List<Step>> steps = new LinkedHashMap<>();
        for (DataTable.Row r : t.rows()) {
            int mob = r.i("mob");
            periods.put(mob, r.i("period"));
            steps.computeIfAbsent(mob, k -> new ArrayList<>()).add(new Step(r.i("offset"), Kind.valueOf(r.str("kind")),
                    Fill.valueOf(r.str("fill")), r.str("body")));
        }
        Map<Integer, Boss> res = new HashMap<>();
        periods.forEach((mob, period) -> res.put(mob, new Boss(period, List.copyOf(steps.get(mob)))));
        return Map.copyOf(res);
    });

    static Boss boss(int templateId) {
        return BOSSES.get().get(templateId);
    }

    /** GMS: a move order every second (sub 0: template, target, 0, mode 0, the boss's position, 0, the facing). */
    static final long MOVE_MS = 1000;
    private static final int MOVE_ORDER = 0;

    private static final Map<Integer, List<ScheduledFuture<?>>> RUNNING = new ConcurrentHashMap<>();

    private SpecterBossAi() {
    }

    public static boolean isBoss(int templateId) {
        return BOSSES.get().containsKey(templateId);
    }

    /** Starts the boss's AI (Specter Blast rooms, on spawn). */
    public static void start(Field field, Mob mob) {
        Boss boss = boss(mob.getTemplateId());
        if (boss == null || RUNNING.containsKey(mob.getObjectId())) {
            return;
        }
        State state = new State();
        List<ScheduledFuture<?>> tasks = new ArrayList<>();
        RUNNING.put(mob.getObjectId(), tasks);
        tasks.add(EventManager.addFixedRateEvent(() -> {
            if (!alive(field, mob)) {
                stop(mob);
                return;
            }
            Char target = target(field, mob);
            field.broadcastPacket(moveOrder(mob, target));
        }, 0, MOVE_MS));
        tasks.add(EventManager.addFixedRateEvent(() -> {
            if (!alive(field, mob)) {
                stop(mob);
                return;
            }
            state.cycle++;
            for (Step step : boss.steps()) {
                EventManager.addEvent(() -> {
                    if (alive(field, mob)) {
                        field.broadcastPacket(packet(mob, step, state));
                    }
                }, step.offsetMs());
            }
        }, 0, boss.periodMs()));
    }

    public static void stop(Mob mob) {
        List<ScheduledFuture<?>> tasks = RUNNING.remove(mob.getObjectId());
        if (tasks != null) {
            tasks.forEach(t -> t.cancel(false));
        }
    }

    static final class State {
        int cycle;
        int skillUses;
        int statChanges;
    }

    private static boolean alive(Field field, Mob mob) {
        return !mob.isDead() && mob.getField() == field && field.getMobs().contains(mob);
    }

    /** The nearest character in the room (GMS targets the player the boss fights). */
    static Char target(Field field, Mob mob) {
        Char best = null;
        long bestDist = Long.MAX_VALUE;
        Position p = mob.getPosition();
        for (Char c : field.getCharsReadOnly()) {
            long dx = c.getPosition().getX() - p.getX();
            long dy = c.getPosition().getY() - p.getY();
            long dist = dx * dx + dy * dy;
            if (dist < bestDist) {
                bestDist = dist;
                best = c;
            }
        }
        return best;
    }

    static OutPacket moveOrder(Mob mob, Char target) {
        Position p = mob.getPosition();
        float dx = 0.5f;
        float dy = 0.5f;
        if (target != null) {
            double x = target.getPosition().getX() - p.getX();
            double y = target.getPosition().getY() - p.getY();
            double len = Math.hypot(x, y);
            if (len > 0) {
                dx = (float) (x / len);
                dy = (float) (y / len);
            }
        }
        OutPacket out = new OutPacket(OutHeader.MOB_REQUEST_RESULT);
        out.encodeInt(mob.getObjectId());
        out.encodeInt(MOVE_ORDER);
        out.encodeInt(mob.getTemplateId());
        out.encodeInt(target == null ? 0 : target.getId());
        out.encodeInt(0);
        out.encodeInt(0);
        out.encodeInt(p.getX());
        out.encodeInt(p.getY());
        out.encodeByte(0);
        out.encodeInt(Float.floatToIntBits(dx));
        out.encodeInt(Float.floatToIntBits(dy));
        return out;
    }

    static OutPacket packet(Mob mob, Step step, State state) {
        byte[] body = step.body();
        ByteBuffer b = ByteBuffer.wrap(body).order(ByteOrder.LITTLE_ENDIAN);
        switch (step.fill()) {
            case FLAG -> body[body.length - 1] = (byte) (state.cycle % 2); // GMS alternates 1, 0, 1 ...
            case SKILL_USE -> {
                // sub 2: 4 skill index, 1 action, 1 effect, 4 x, 4 y, 4 request number
                b.putInt(10, mob.getPosition().getX());
                b.putInt(14, mob.getPosition().getY());
                b.putInt(18, ++state.skillUses);
            }
            default -> {
            }
        }
        if (step.kind() == Kind.STAT_SET || step.kind() == Kind.STAT_RESET) {
            body[body.length - 1] = (byte) ++state.statChanges; // the mob's stat change counter
        }
        OutPacket out = new OutPacket(step.kind().header.getValue());
        out.encodeInt(mob.getObjectId());
        out.encodeArr(body);
        return out;
    }
}

package net.swordie.ms.handlers;

import net.swordie.ms.life.mob.MobPatternDriver;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.handlers.PatternHotfixHandler.Rush;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.life.modules.MobModule;
import net.swordie.ms.life.DeathType;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelperFactory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * In 1351 (mob request; the v271 client's CMob sends it with a subtype). Subtype 0x0e is the pattern selector asking
 * to use a pattern (0x141fd62a0): the client doesn't run it until the server answers with Out 1827 subtype 0x0e
 * (0x141fd9050 -> runner 0x1428b42e0), which every client in the field gets. Subtype 0x12 is a run event the client
 * waits on: 9 at an autoFlip action (0x1428975f0) and 10 at a teleport command (targetPosClientSet) are answered with
 * Out 956 (facing / destination); without the answer the mob never turns and never teleports. Subtype 0x02 asks to
 * use a skill of the mob's list (272 0x142346020, mobs the client moves itself: Qiongqi, Kaling); the mob doesn't
 * use it until MobModule.useRequestedSkill answers. Subtype 0x01 asks such a mob's attack and 0x06 reports its skill
 * move arrived; MobModule answers both. Others are logged.
 */
public class MobPatternHandler {
    private static final Logger log = LogManager.getLogger(MobPatternHandler.class);
    private static final int USE_PATTERN = 0x0e;
    private static final int USE_SKILL = 0x02;
    // 272 0x142346020: 4 mob, 4 subtype, 4 skill action, 4 facing left, 4 skill, 4 level, 4 action length (ms, 0x14234a8d0), 4 request number
    private static final int USE_SKILL_BODY = 32;
    private static final int ATTACK = 0x01;
    // 272 0x1423449d0, 0x1423468b0: 4 mob, 4 subtype, 4 action, 4 facing left, 8, 4 (1530 or 2190 in GMS), 1, 8 point, 4 request number
    private static final int ATTACK_BODY = 41;
    private static final int SKILL_MOVE_ARRIVED = 0x06;
    // 272 0x1423456f0: 4 mob, 4 subtype, 4 request number (mob +0x1cb0), 4 level, 8 point
    private static final int SKILL_MOVE_ARRIVED_BODY = 24;
    private static final int RUN_EVENT = 0x12;
    private static final int EVENT_FLIP = 9;
    private static final int EVENT_TELEPORT = 10;
    // teleport command targetInfo offset: land this far from the target, on the mob's side
    private static final int TELEPORT_GAP = 60;
    // 4 mob, 4 subtype, 4 key, 4 seq, 4 pattern id, 1 flag, 8 mob position, 1, 8 target position
    private static final int USE_BODY = 38;
    private static final int RUN_END_BODY = 13;
    private static final int RUN_DATA_EMPTY_LENGTH = 176;
    // 272 0x141eaa580 (Baldrix's skillAfter4): hits the user within slot 0 of the mob's position moved by point 0
    private static final Set<Integer> ZONE_HIT_PATTERNS = Set.of(104100005, 104101005);
    // 272 0x1404069f0: the zone these runs leave lasts to their deadline 0; 0x141ebabb0 checks it has passed
    // Godslayer Baldrix's skill13 zone (106000006, 106001006) is built like phase 1's: timeless, a mobZone and x ms
    private static final Set<Integer> ZONE_TIMER_PATTERNS = Set.of(104100003, 104101003, 106000006, 106001006);
    private static final int PATTERNS_PER_CATEGORY = 100000;
    // Specter A: the only charges confirmed for GMS
    private static final int SPECTER_A_CATEGORY = 1010;
    private static final Set<Integer> GMS_RUSH_CATEGORIES = Set.of(SPECTER_A_CATEGORY);
    private static final int DEBRIS_CATEGORY = 1002, DEBRIS_PATTERN = 4;
    private static final int DEBRIS_BOX_RANGE = 0, DEBRIS_AREA_RANGE = 1;
    private static final int MAX_DEBRIS_POINTS = 100;
    private static final int LOTUS_MINE_OFFSET = 7;
    private static final int LOG_PER_SUBTYPE = 200;
    // test.patternLogPerMob: use requests logged per mob template (0 = none)
    private static final int LOG_PER_MOB = net.swordie.ms.ServerSettings.getInt("test.patternLogPerMob", 100000);
    private static final Map<Integer, AtomicInteger> logged = new ConcurrentHashMap<>();
    private static final Map<Integer, AtomicInteger> loggedStarts = new ConcurrentHashMap<>();
    // mob object id and run number -> {pattern id, start time}, for the subtype 0x12 log
    private static final Map<Long, long[]> runs = Collections.synchronizedMap(
            new LinkedHashMap<>(64, 0.75f, false) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<Long, long[]> e) {
                    return size() > 256;
                }
            });
    private static final AtomicInteger runEvents = new AtomicInteger();
    // test.patternSummons=false: SkillData/summon of non-tool patterns spawns nothing
    private static final boolean SUMMONS =
            net.swordie.ms.ServerSettings.getBoolean("test.patternSummons", true);

    /** 4 mob object id; GMS answers the sender with the mob's HP tag and HP indicator (GMS v272). */
    @Handler(op = InHeader.MOB_HP_DISPLAY_REQUEST)
    public static void handleMobHpDisplayRequest(Char chr, InPacket inPacket) {
        Field field = chr.getField();
        if (field != null && field.getLifeByObjectID(inPacket.decodeInt()) instanceof Mob mob && mob.getHp() > 0) {
            mob.sendHpDisplayTo(chr);
        }
    }

    @Handler(op = InHeader.MOB_REQUEST)
    public static void handleMobRequest(Char chr, InPacket inPacket) {
        Field field = chr.getField();
        byte[] data = inPacket.decodeArr(inPacket.getUnreadAmount());
        if (field == null || data.length < 8) {
            return;
        }
        ByteBuffer b = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        // the client puts a prefix of varying length (6-12 bytes) in front of the body. A use request has a
        // fixed 38-byte body, so try the tail first; otherwise look for a mob of this field followed by a small subtype
        Mob mob = null;
        int tail = data.length - USE_BODY;
        if (tail >= 0 && b.getInt(tail + 4) == USE_PATTERN && field.getLifeByObjectID(b.getInt(tail)) instanceof Mob m) {
            mob = m;
            b.position(tail + 4);
        }
        int skillTail = data.length - USE_SKILL_BODY;
        if (mob == null && skillTail >= 0 && b.getInt(skillTail + 4) == USE_SKILL
                && field.getLifeByObjectID(b.getInt(skillTail)) instanceof Mob m) {
            mob = m;
            b.position(skillTail + 4);
        }
        for (int off = 0; mob == null && off <= 16 && off + 8 <= data.length; off++) {
            int s = b.getInt(off + 4);
            if (s >= 0 && s < 0x40 && field.getLifeByObjectID(b.getInt(off)) instanceof Mob m) {
                mob = m;
                b.position(off + 4);
            }
        }
        if (mob == null) {
            logOnce(-1, "no mob id found", data);
            return;
        }
        int sub = b.getInt();
        if (sub == RUN_EVENT) {
            logRunEvent(chr, mob, b, data);
            return;
        }
        logOnce(sub, "mob " + mob.getTemplateId(), data);
        if (sub == USE_SKILL && b.remaining() == USE_SKILL_BODY - 8) {
            b.getInt();
            boolean left = b.getInt() != 0;
            int skillId = b.getInt();
            int slv = b.getInt();
            b.getInt();
            MobModule.useRequestedSkill(chr, mob, skillId, slv, left, b.getInt());
            return;
        }
        if (sub == ATTACK && b.remaining() == ATTACK_BODY - 8) {
            int action = b.getInt();
            boolean left = b.getInt() != 0;
            MobModule.answerAttackRequest(chr, mob, action, left, b.getInt(b.limit() - 4));
            return;
        }
        if (sub == SKILL_MOVE_ARRIVED && b.remaining() == SKILL_MOVE_ARRIVED_BODY - 8) {
            MobModule.answerSkillMoveArrival(chr, mob, b.getInt());
            return;
        }
        if (sub != USE_PATTERN || b.remaining() < 4 + 4 + 4 + 1 + 17) {
            return;
        }
        int key = b.getInt();
        int seq = b.getInt();
        int patternId = b.getInt();
        int flag = b.get() & 0xFF;
        byte[] where = runWhere(mob, b);
        ByteBuffer w = ByteBuffer.wrap(where).order(ByteOrder.LITTLE_ENDIAN);
        PatternHotfixHandler.PatternInfo info = PatternHotfixHandler.pattern(patternId);
        int groups = info == null ? 0 : info.actionCount();
        int commands = info == null ? 0 : info.commandCount();
        List<Integer> slots = legacySlots(patternId, info);
        List<int[]> points = legacyPoints(mob.getPosition(), patternId, info);
        List<Integer> deadlines = legacyDeadlines(patternId, info);
        if (points.isEmpty() && patternId / 100000 == 8000 && patternId % 1000 == 3) {
            // Princess No's skill4 -> skillAfter4 vanish: with no point the client put her at 0,0, under her floor
            // (every later request reported her there). One point: the floor under the target spot (a guess)
            int tx = w.getInt(9), ty = w.getInt(13);
            net.swordie.ms.world.field.Foothold fh = field.findFootHoldBelow(new Position(tx, ty - 30));
            points = List.of(new int[]{tx, fh != null ? fh.getYFromX(tx) : ty});
        }
        RunTarget target = info == null ? RunTarget.NONE
                : chargeTarget(field, chr, mob, patternId, info.rush(), w.get(8) != 0);
        if (target != RunTarget.NONE) {
            mob.setPosition(new Position(target.x(), target.y()));
        }
        runs.put(runKey(mob, seq), new long[]{patternId, System.currentTimeMillis()});
        InstanceHelper helper = InstanceHelperFactory.getHelperByInstance(field.getInstance());
        if (helper != null && info != null) {
            helper.onPatternStarting(mob, info);
        }
        long expected = MobPatternDriver.runStarted(chr, mob, info, seq);
        boolean tool = info != null && info.tool();
        List<MobPatternDriver.SelectorState> states = MobPatternDriver.selectorStates(mob, info);
        RunObjects objects = helper == null || info == null ? RunObjects.NONE : helper.patternObjects(mob, info);
        field.broadcastPacket(startPattern(mob, key, seq, patternId, flag, where, groups, commands, slots, points,
                deadlines, objects, target, tool, states));
        String summoned = info == null || tool ? "" : summon(field, mob, info);
        if (helper != null && info != null) {
            helper.onPatternStarted(mob, info);
        }
        if (loggedStarts.computeIfAbsent(mob.getTemplateId(), k -> new AtomicInteger()).getAndIncrement() < LOG_PER_MOB) {
            String format = info == null ? "unknown" : info.tool() ? "tool" : "legacy";
            String pts = points.isEmpty() ? "" : ", " + points.size() + " points " + points.stream()
                    .map(p -> p[0] + "," + p[1]).collect(java.util.stream.Collectors.joining(" "));
            if (!objects.names().isEmpty()) {
                pts += ", objects " + objects.names();
            }
            if (!deadlines.isEmpty()) {
                pts += ", deadlines " + deadlines;
            }
            if (target != RunTarget.NONE) {
                pts += String.format(", rush to %d,%d from foothold %d", target.x(), target.y(), target.foothold());
            }
            log.info(String.format("[Patterns] %s asks %d to use %d (key %d, seq %d, flag %d): run %d started, "
                            + "%s, %d action groups, %d commands, slots %s%s%s, 1827 body %d bytes, next queue in %d ms",
                    chr.getName(), mob.getTemplateId(), patternId, key, seq, flag, seq, format, groups, commands,
                    slots, pts, summoned, startPatternLength(groups, commands, slots.size(), points.size(),
                            deadlines.size(), objects.names(), tool, states.size()), expected));
        }
    }

    /** A pattern run ended on the client; GMS answers each with the same 13 bytes and only then is the run released. */
    @Handler(op = InHeader.MOB_PATTERN_RUN_END_REQUEST)
    public static void handleRunEnd(Char chr, InPacket inPacket) {
        Field field = chr.getField();
        if (field == null || inPacket.getUnreadAmount() != RUN_END_BODY) {
            return;
        }
        int mobId = inPacket.decodeInt();
        int run = inPacket.decodeInt();
        int state = inPacket.decodeInt();
        byte tail = inPacket.decodeByte();
        if (field.getLifeByObjectID(mobId) instanceof Mob mob && MobPatternDriver.acceptRunEnd(mob, run)) {
            field.broadcastPacket(MobPatternDriver.runEnd(mobId, run, state, tail));
        }
    }

    /**
     * Run +0x98 for a pattern without tool data (builder 0x141f39440). Lotus 1000 patterns 000-002 of every
     * difficulty: callback 0x141f6ef40 starts only when the list has exactly SkillData/x entries; entry i is laser i
     * (started i * z ms in), its range moved by value * y - s. Values 0..x-1: the consecutive sweep the data
     * describes. Lotus 1007 pattern 000: callback 0x141f62d70 runs z2 waves of z strikes; entry wave * z + i is an
     * index into SkillData/point (a wave starts every attackDelay ms). Random points, distinct within a wave.
     * Baldrix's zone hit ({@link #ZONE_HIT_PATTERNS}): SkillData/mobZone/radius. Everything else: empty.
     */
    static List<Integer> legacySlots(int patternId, PatternHotfixHandler.PatternInfo info) {
        if (info == null || info.tool()) {
            return List.of();
        }
        if (ZONE_HIT_PATTERNS.contains(patternId)) {
            return info.mobZone() == null ? List.of() : List.of(info.mobZone().radius());
        }
        int category = patternId / 100000;
        List<Integer> out = new ArrayList<>();
        if (category == 1000 && patternId % 1000 <= 2 && info.skillX() > 0 && info.skillX() <= 100) {
            for (int i = 0; i < info.skillX(); i++) {
                out.add(i);
            }
        } else if (category == 1007 && patternId % 1000 == 0) {
            int perWave = info.skill("z"), waves = info.skill("z2"), points = info.pointCount();
            if (perWave <= 0 || waves <= 0 || perWave > points || perWave * waves > 200) {
                return List.of();
            }
            List<Integer> all = new ArrayList<>();
            for (int i = 0; i < points; i++) {
                all.add(i);
            }
            for (int w = 0; w < waves; w++) {
                java.util.Collections.shuffle(all);
                out.addAll(all.subList(0, perWave));
            }
        }
        return out;
    }

    /**
     * Run +0xe0 (8-byte points: x, y) for a pattern without tool data. Lotus 1002 pattern 004 (phase 2 field, type
     * 369 only): callback 0x141f6c0d0 places min(SkillData/x, list size) obstacles at these points, two every
     * SkillData/y ms, each a random look of SkillData/s; GMS spreads them from the mob ({@link #debrisPoints}) around
     * a center up to range 0 away from it. Baldrix's zone hit ({@link #ZONE_HIT_PATTERNS}):
     * SkillData/mobZone/offset. Everything else: empty.
     */
    static List<int[]> legacyPoints(Position mobAt, int patternId, PatternHotfixHandler.PatternInfo info) {
        if (info != null && !info.tool() && ZONE_HIT_PATTERNS.contains(patternId)) {
            PatternHotfixHandler.MobZone zone = info.mobZone();
            return zone == null ? List.of() : List.<int[]>of(new int[]{zone.offsetX(), zone.offsetY()});
        }
        if (info == null || info.tool() || patternId / PATTERNS_PER_CATEGORY != DEBRIS_CATEGORY
                || patternId % 1000 != DEBRIS_PATTERN || mobAt == null) {
            return List.of();
        }
        int[] box = info.range(DEBRIS_BOX_RANGE);
        if (box == null) {
            return List.of();
        }
        int center = mobAt.getX() + Util.getRandom(box[0], box[2]);
        return debrisPoints(center, info);
    }

    /**
     * GMS's debris drops (Hard): pairs
     * outward from center, a range 0 box apart and then SkillData/z further each, left first, all at range 1's top;
     * a drop whose box misses range 1 takes the other side's spot, and the list ends when both miss.
     */
    static List<int[]> debrisPoints(int center, PatternHotfixHandler.PatternInfo info) {
        int[] box = info.range(DEBRIS_BOX_RANGE), area = info.range(DEBRIS_AREA_RANGE);
        int step = info.skill("z");
        if (box == null || area == null || step <= 0) {
            return List.of();
        }
        List<int[]> out = new ArrayList<>();
        for (int k = 0; out.size() < MAX_DEBRIS_POINTS; k++) {
            int left = center + box[0] - step * k, right = center + box[2] + step * k;
            boolean leftIn = left + box[2] >= area[0] && left + box[0] <= area[2];
            boolean rightIn = right + box[2] >= area[0] && right + box[0] <= area[2];
            if (!leftIn && !rightIn) {
                break;
            }
            out.add(new int[]{leftIn ? left : right, area[1]});
            out.add(new int[]{rightIn ? right : left, area[1]});
        }
        return out;
    }

    /**
     * Run +0x108 (ms left, the client adds its tick) for a pattern without tool data: Baldrix's zones
     * ({@link #ZONE_TIMER_PATTERNS}) stay SkillData/x ms. Without it the timeless run never ends on the client.
     * Everything else: empty.
     */
    static List<Integer> legacyDeadlines(int patternId, PatternHotfixHandler.PatternInfo info) {
        if (info == null || info.tool() || !ZONE_TIMER_PATTERNS.contains(patternId) || info.skillX() <= 0) {
            return List.of();
        }
        return List.of(info.skillX());
    }

    /**
     * SkillData/summon of a pattern without tool data: the client only plays the effect, the mobs come from the
     * server. count mobs per entry at distinct positions from its list; not while that many of it are alive. With
     * summon/randomCount, only that many entries (picked at random) come out. onlyViewMob props without a Mob.wz
     * removeAfter leave when the pattern ends (Info/lifeTime). Lotus's mines blow up after their Mob.wz removeAfter
     * (GMS: leave type 2 about 5.3 s after they came); other
     * bosses' summons have it is not known on GMS yet.
     */
    public static boolean isLotusMine(int templateId) {
        for (int base : BossConstants.LOTUS_V265_MOB_BASE) {
            if (templateId == base + LOTUS_MINE_OFFSET) {
                return true;
            }
        }
        return false;
    }

    private static String summon(Field field, Mob boss, PatternHotfixHandler.PatternInfo info) {
        if (!SUMMONS || info.summons().isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        List<PatternHotfixHandler.Summon> entries = new ArrayList<>(info.summons());
        int pick = info.summonRandomCount();
        if (pick > 0 && pick < entries.size()) {
            java.util.Collections.shuffle(entries);
            entries = entries.subList(0, pick);
        }
        for (PatternHotfixHandler.Summon s : entries) {
            if (field.getAliveMobCount(s.mobId()) >= s.count()) {
                sb.append(", summon ").append(s.mobId()).append(" skipped (alive)");
                continue;
            }
            List<int[]> spots = new ArrayList<>(s.positions());
            java.util.Collections.shuffle(spots);
            int n = 0;
            for (int i = 0; i < s.count(); i++) {
                int[] at = spots.isEmpty() ? new int[]{boss.getPosition().getX(), boss.getPosition().getY()}
                        : spots.get(i % spots.size());
                Mob m = field.spawnMob(s.mobId(), at[0], at[1], false, 0);
                if (m != null) {
                    n++;
                    long fuse = isLotusMine(m.getTemplateId()) ? m.selfDestructionDelayMs() : 0;
                    if (fuse > 0) {
                        EventManager.addEvent(() -> {
                            if (m.getField() == field && field.getMobs().contains(m)) {
                                m.selfDestruct(DeathType.EXPLODE);
                            }
                        }, fuse);
                    }
                    if (s.onlyView() && info.lifeTimeMs() > 0 && m.getMobInfo().getRemoveAfter() <= 0) {
                        net.swordie.ms.handlers.executors.EventManager.addEvent(() -> {
                            if (m.isAlive() && m.getField() == field) {
                                m.expire();
                            }
                        }, info.lifeTimeMs());
                    }
                }
            }
            sb.append(", summoned ").append(n).append(" x ").append(s.mobId());
        }
        return sb.toString();
    }

    /** Subtype 0x12: run id, event, argument, then event data (mob position, facing, ...). Events 9/10 answered. */
    private static void logRunEvent(Char chr, Mob mob, ByteBuffer b, byte[] data) {
        if (b.remaining() < 12) {
            return;
        }
        int runId = b.getInt();
        int event = b.getInt();
        int arg = b.getInt();
        // the client's own mob position: the server's copy can lag behind rushes the client ran itself
        Position at = b.remaining() >= 8 ? new Position(b.getInt(), b.getInt()) : mob.getPosition();
        String reply = answerRunEvent(chr, mob, at, runId, event, arg);
        int n = runEvents.incrementAndGet();
        if (n > 40 && n % 100 != 0) {
            return;
        }
        String pos = at == null ? "" : String.format(", pos %d,%d", at.getX(), at.getY());
        String facing = b.remaining() >= 4 ? ", facing " + b.getInt() : "";
        long[] run = runs.get(runKey(mob, runId));
        String which = run == null ? "unknown run" : String.format("pattern %d, %d ms after start", run[0],
                System.currentTimeMillis() - run[1]);
        log.info(String.format("[Patterns] run event (#%d) from %s, mob %d: run %d (%s), event %d, arg %d%s%s%s; "
                        + "%d bytes: %s", n, chr.getName(), mob.getTemplateId(), runId, which, event, arg, pos, facing,
                reply, data.length, Util.readableByteArray(data)));
    }

    private static long runKey(Mob mob, int run) {
        return ((long) mob.getObjectId() << 32) | (run & 0xFFFFFFFFL);
    }

    /** Out 956 for events 9 (face the player; arg = action group) and 10 (teleport next to the player; arg = key). */
    private static String answerRunEvent(Char chr, Mob mob, Position from, int runId, int event, int arg) {
        if (event != EVENT_FLIP && event != EVENT_TELEPORT) {
            return "";
        }
        Position target = chr.getPosition();
        if (target == null || from == null) {
            return "";
        }
        OutPacket out = new OutPacket(OutHeader.MOB_PATTERN_EVENT_RESULT);
        out.encodeInt(mob.getObjectId());
        out.encodeInt(runId);
        out.encodeInt(event);
        String reply;
        if (event == EVENT_FLIP) {
            int left = target.getX() < from.getX() ? 1 : 0;
            out.encodeInt(left);
            out.encodeInt(arg);
            reply = ", answered facing " + left;
        } else {
            int x = target.getX() + (from.getX() < target.getX() ? -TELEPORT_GAP : TELEPORT_GAP);
            int y = target.getY();
            // land on the ground under that spot (or under the player), never past a wall or in the air
            var fh = chr.getField().findFootHoldBelow(new Position(x, y - 50));
            if (fh == null || fh.getX1() == fh.getX2()) {
                x = target.getX();
                fh = chr.getField().findFootHoldBelow(new Position(x, y - 50));
            }
            if (fh != null && fh.getX1() != fh.getX2()) {
                x = Math.max(Math.min(fh.getX1(), fh.getX2()), Math.min(Math.max(fh.getX1(), fh.getX2()), x));
                y = fh.getYFromX(x);
            }
            int left = target.getX() < x ? 1 : 0;
            out.encodeInt(x);
            out.encodeInt(y);
            out.encodeInt(arg);
            out.encodeInt(1);
            out.encodeInt(left);
            mob.setPosition(new Position(x, y));
            reply = String.format(", answered teleport to %d,%d facing %d", x, y, left);
        }
        chr.getField().broadcastPacket(out);
        return reply;
    }

    /**
     * The request's mob position, facing byte (1 = left) and target position, which the run start repeats as sent.
     */
    static byte[] runWhere(Mob mob, ByteBuffer request) {
        byte[] where = new byte[17];
        request.get(where);
        ByteBuffer w = ByteBuffer.wrap(where).order(ByteOrder.LITTLE_ENDIAN);
        if (w.getInt(0) == 0 && w.getInt(4) == 0 && mob.getPosition() != null) {
            // the client leaves the mob's own spot at 0,0; GMS answers with where the mob stands (Akechi -62,55,
            // Lotus 0,-16). Echoed as 0,0 the runner starts the pattern there: Princess No dropped under her floor
            // (811000500 is at y -205) and took hits only there
            w.putInt(0, mob.getPosition().getX());
            w.putInt(4, mob.getPosition().getY());
        }
        return where;
    }

    /**
     * Where a charge (SkillData/rush) of this request takes the mob, or NONE. Only for categories GMS
     * runs ({@link #GMS_RUSH_CATEGORIES}) and only when the requester controls the mob. The charge starts from
     * where the server has the mob, not from the requested position (GMS's requested x is 0-17 px from its own on
     * a Specter A start without a charge).
     */
    static RunTarget chargeTarget(Field field, Char requester, Mob mob, int patternId, Rush rush,
                                  boolean facingLeft) {
        if (!GMS_RUSH_CATEGORIES.contains(patternId / PATTERNS_PER_CATEGORY) || mob.getPosition() == null
                || field.getLifeToControllers().get(mob) != requester) {
            return RunTarget.NONE;
        }
        return rushTarget(field, rush, mob.getPosition(), facingLeft);
    }

    /**
     * Run +68 and +70: where a rush pattern takes the mob and the foothold it starts from. GMS v272 (Specter A
     * 101000001/101000002): distance px from the mob's x, the way it
     * faces for direction 1 and the other way for 2, along its floor; the run's own position is that spot too, and
     * the server has the mob there from then on. Without it the client charged the mob to 0,0. NONE off the floor.
     */
    static RunTarget rushTarget(Field field, Rush rush, Position from, boolean facingLeft) {
        if (rush == null || !rush.moves()) {
            return RunTarget.NONE;
        }
        int want = from.getX() + (rush.goesLeft(facingLeft) ? -rush.distance() : rush.distance());
        Foothold fh = field.findFootHoldBelow(from);
        double[] spot = fh == null ? null : field.spotAlong(fh.getId(), want);
        if (spot == null) {
            return RunTarget.NONE;
        }
        return new RunTarget((int) spot[0], (int) Math.round(spot[1]), fh.getId());
    }

    /** Run +68 (a point) and +70 (a foothold id) of a start reply. */
    public record RunTarget(int x, int y, int foothold) {
        public static final RunTarget NONE = new RunTarget(0, 0, 0);
    }

    /**
     * Out 1860 subtype 0x0e, as 0x142347360 reads it: header (the run is the request's run number), the 17-byte
     * position block (0x140d521b0), the run data (0x140d55710) and, only for patterns made with the tool (0x140d52d70),
     * the selector's state (0x142c676b0: per pattern its cooltime left and the shared delay left). Run data: the
     * Action groups' subAction choices (0 each; a command whose baseActionIndex has no choice here is skipped) and the
     * Command enable flags (1 each); every other list empty, except the slots and points for patterns without tool
     * data, the map objects the run acts on, with their stamp, and a rush's target.
     */
    public static OutPacket startPattern(Mob mob, int key, int runId, int patternId, int flag, byte[] where,
                                         int groups, int commands, List<Integer> slots, List<int[]> points,
                                         List<Integer> deadlines, RunObjects objects, RunTarget target,
                                         boolean tool, List<MobPatternDriver.SelectorState> states) {
        OutPacket out = new OutPacket(OutHeader.MOB_REQUEST_RESULT);
        out.encodeInt(mob.getObjectId());
        out.encodeInt(USE_PATTERN);
        out.encodeInt(key);
        out.encodeInt(runId);
        out.encodeInt(patternId);
        // GMS: where the server has the mob (Princess No -160,-205; Lotus 0,-16 / 515,97). The run starts from here;
        // 0,0 put her under her floor and Lotus's later phases' attacks off the boss
        Position at = mob.getPosition();
        out.encodeInt(at == null ? 0 : at.getX());
        out.encodeInt(at == null ? 0 : at.getY());
        out.encodeInt(flag);
        out.encodeArr(where);
        encodeRunData(out, groups, commands, slots, points, deadlines, objects, target);
        if (tool) {
            encodeSelectorStates(out, states);
        }
        return out;
    }

    static void encodeSelectorStates(OutPacket out, List<MobPatternDriver.SelectorState> states) {
        out.encodeInt(states.size());
        for (MobPatternDriver.SelectorState e : states) {
            out.encodeInt(e.key());
            out.encodeInt(e.cooltimeLeftMs());
            out.encodeInt(e.sharedDelayLeftMs());
        }
    }

    /** Body length of a start reply after the opcode: 49 header, run data, for tool patterns 4 + 12 per state. */
    public static int startPatternLength(int groups, int commands, int slots, int points, int deadlines,
                                         List<String> objects, boolean tool, int states) {
        return 49 + runDataLength(groups, commands, slots, points, deadlines, objects) + (tool ? 4 + 12 * states : 0);
    }

    /**
     * Run data length: 176 with every list empty, + 4 per Action group, Command, slot and deadline, + 8 per point,
     * + 2 and the name per object.
     */
    public static int runDataLength(int groups, int commands, int slots, int points, int deadlines,
                                    List<String> objects) {
        int names = objects.stream().mapToInt(n -> 2 + n.length()).sum();
        return RUN_DATA_EMPTY_LENGTH + 4 * groups + 4 * commands + 4 * slots + 4 * deadlines + 8 * points + names;
    }

    /** The map objects a run acts on (Limbo's platforms) and the server tick they were picked at. */
    public record RunObjects(List<String> names, int stamp) {
        public static final RunObjects NONE = new RunObjects(List.of(), 0);
    }

    /** Run data in 0x140d55710's read order; counts are ints, empty lists still take their count. */
    static void encodeRunData(OutPacket out, int groups, int commands, List<Integer> slots, List<int[]> points,
                              List<Integer> deadlines, RunObjects objects, RunTarget target) {
        out.encodeInt(target.x()); // +68
        out.encodeInt(target.y());
        out.encodeInt(target.foothold()); // +70
        zeros(out, 2); // +78 ints, +90 8-byte entries
        out.encodeInt(points.size()); // +f0 8-byte entries
        for (int[] p : points) {
            out.encodeInt(p[0]);
            out.encodeInt(p[1]);
        }
        out.encodeInt(slots.size()); // +a8 ints
        for (int v : slots) {
            out.encodeInt(v);
        }
        zeros(out, 4); // +c0 +d8 vectors, +120 +130 maps
        out.encodeInt(0); // +160
        out.encodeInt(deadlines.size()); // +108 deadlines
        deadlines.forEach(out::encodeInt);
        out.encodeInt(objects.names().size()); // +168 strings
        objects.names().forEach(out::encodeString);
        out.encodeInt(objects.stamp()); // +180
        out.encodeInt(0); // +184
        zeros(out, 5); // +1a0 records, +1b8 pairs, +1d8 +1f0 ints, +208 int lists
        zeros(out, 5); // +220 block (0x140d55a10): three vectors, two ints
        encodeActionData(out, groups, commands);
        zeros(out, 2); // +1d0 +1d4
    }

    /** The +270 block, as 0x140cee340 reads it. */
    private static void encodeActionData(OutPacket out, int groups, int commands) {
        zeros(out, 2); // +0 +4
        out.encodeLong(0); // +b0
        out.encodeInt(groups); // +8 subAction choice per Action group
        zeros(out, groups);
        zeros(out, 3); // +20 +38 vectors, +b8 8-byte entries
        out.encodeInt(commands); // +50 Command enable flags
        for (int i = 0; i < commands; i++) {
            out.encodeInt(1);
        }
        zeros(out, 3); // +68 +80 vectors, +98 records
        zeros(out, 4); // four string maps, the third at +f0 (0x140b27640) and the fourth at +100
    }

    private static void zeros(OutPacket out, int ints) {
        for (int i = 0; i < ints; i++) {
            out.encodeInt(0);
        }
    }

    private static void logOnce(int sub, String what, byte[] data) {
        if (logged.computeIfAbsent(sub, k -> new AtomicInteger()).getAndIncrement() < LOG_PER_SUBTYPE) {
            log.info(String.format("[Patterns] In 1351 subtype %s (%s), %d bytes: %s",
                    sub < 0 ? "?" : "0x" + Integer.toHexString(sub), what, data.length, Util.readableByteArray(data)));
        }
    }
}

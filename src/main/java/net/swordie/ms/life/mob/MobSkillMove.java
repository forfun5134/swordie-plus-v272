package net.swordie.ms.life.mob;

import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.random.RandomGenerator;

/**
 * Skills of a mob the client moves itself (Mob.wz info/moveAbility 1: Qiongqi, Kaling) that carry a positionList: the
 * mob flies to one of the points. GMS's Qiongqi 274 level 2 always went to a point at the far end from where it stood
 * (Bosses 20261023.txt 17:19:19-17:21:31, 7 of 7), landing on the floor under it: (-430,-258) and (1654,-258) to y
 * -212, (1654,91) to y 106 on 410008040's footholds.
 */
public final class MobSkillMove {

    private static final List<Position> NONE = List.of();
    // "template/skill index" -> the skill's positionList
    private static final Map<String, List<Position>> positionLists = new ConcurrentHashMap<>();

    private MobSkillMove() {
    }

    // mobs whose client sends MOB_REQUEST attacks (sub 1) in GMS logs: Qiongqi (Bosses 20261023.txt) and 9834626
    // (Nightmare Paradise), counted as client-moved even where Mob.wz can't be read
    private static final Set<Integer> SELF_MOVED_TEMPLATES = Set.of(8880900, 9834626);
    private static final Map<Integer, Integer> moveAbilities = new ConcurrentHashMap<>();

    /**
     * Whether the client moves this mob itself and asks for its attacks (Mob.wz info/moveAbility 1: the Qiongqi and
     * Kaling tiers, 8880830/8880837; or a mob seen asking), and it isn't driven by patterns (info/patternSys: Lotus,
     * Malefic, Baldrix): only those get MOB_REQUEST attack answers.
     */
    public static boolean isClientMoved(Mob mob) {
        int templateId = mob.getTemplateId();
        if (mob.getPatternState() != null || MobPatternDriver.patternSys(templateId).length > 0) {
            return false;
        }
        return SELF_MOVED_TEMPLATES.contains(templateId) || moveAbility(templateId) == 1;
    }

    // an attack whose Mob.wz animation can't be read (inferred: below every GMS length, so GMS's pace stays answered)
    private static final int DEFAULT_ATTACK_MS = 1000;

    /**
     * How long the mob's attack at this index runs: its Mob.wz attack(N+1) animation. Qiongqi's are 1530, 1530 and
     * 2190 ms, the lengths its client reports in the requests; GMS's client never asked again sooner (Bosses
     * 20261023.txt, 22 requests: 1.585 s at the least after a 1530 attack, 2.241 s after a 2190 one).
     */
    public static int attackLength(int templateId, int attackIdx) {
        int len = MobPatternDriver.animLength(templateId, "attack" + (attackIdx + 1));
        return len > 0 ? len : DEFAULT_ATTACK_MS;
    }

    static int moveAbility(int templateId) {
        return moveAbilities.computeIfAbsent(templateId, k -> MobPatternDriver.readMob(templateId, 0,
                MobSkillMove::moveAbilityOf));
    }

    static int moveAbilityOf(WzObject<?, ?> image) {
        return image.getChildByPath("info/moveAbility") instanceof WzProperty<?> value ? value.getIntValue() : 0;
    }

    /** A skill move sent to the client and not reported arrived yet: its request number, target and skill action. */
    public record Pending(int requestNo, Position target, int action) {
    }

    /** The positionList of the skill at this index of the template's Mob.wz skill list; empty if it has none. */
    public static List<Position> positionList(int templateId, int skillIdx) {
        return positionLists.computeIfAbsent(templateId + "/" + skillIdx,
                k -> MobPatternDriver.readMob(templateId, NONE, image -> positionListOf(image, skillIdx)));
    }

    static List<Position> positionListOf(WzObject<?, ?> image, int skillIdx) {
        WzObject<?, ?> list = image.getChildByPath("info/skill/" + skillIdx + "/positionList");
        if (list == null) {
            return NONE;
        }
        List<Position> points = new ArrayList<>();
        for (WzObject<?, ?> point : list) {
            if (point instanceof WzProperty<?> p && p.getValue() instanceof Point v) {
                points.add(new Position(v.x, v.y));
            }
        }
        return List.copyOf(points);
    }

    /** One of the points farthest from the mob along x (ties picked at random), or null if there are none. */
    public static Position farthest(List<Position> points, Position from, RandomGenerator random) {
        int far = -1;
        List<Position> picks = new ArrayList<>();
        for (Position p : points) {
            int dx = Math.abs(p.getX() - from.getX());
            if (dx > far) {
                far = dx;
                picks.clear();
            }
            if (dx == far) {
                picks.add(p);
            }
        }
        return picks.isEmpty() ? null : picks.get(random.nextInt(picks.size()));
    }

    /** The point on the floor under it, or the point itself if there is none. */
    public static Position onFloor(Field field, Position point) {
        Foothold fh = field == null ? null : field.findFootHoldBelow(point);
        return fh == null || fh.isWall() ? point : new Position(point.getX(), fh.getYFromX(point.getX()));
    }
}

package net.swordie.ms.life.mob.boss.darknell;

import net.swordie.ms.connection.Encodable;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

/**
 * One elite boss attack in Darknell's WILL_USE_SKILL list, in the order the 272 client's entry reader 0x1404056f0 reads it.
 * The per-pattern values come from resources/data/darknell-elite-patterns.tsv.
 */
public class DarknellElitePattern implements Encodable {

    public enum Kind {
        AT_TARGET(1), FROM_EDGES(2), SCATTERED(3);

        private final int val;

        Kind(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }

        public static Kind getByVal(int val) {
            for (Kind kind : values()) {
                if (kind.val == val) {
                    return kind;
                }
            }
            return null;
        }
    }

    public record Edge(int x, int y, int side) {
    }

    public record Template(int pattern, Kind kind, int durationMs, int hitDelayMs, int areaCount, int mobAttack,
                           int side, int arg1, int arg2, int arg3, int arg4, int arg5, int arg6, int arg7, int flip,
                           Rect area, List<Edge> edges) {
    }

    private static final int RANDOM_BIT = -1;

    private static final Supplier<Map<Integer, Template>> TEMPLATES = DataTable.cached("darknell-elite-patterns",
            DarknellElitePattern::readTemplates);

    private final Template template;
    private final int mobObjectId;
    private final int targetId;
    private final int side;
    private final int flip;
    private final Position pos;
    private final List<Position> areas;

    public DarknellElitePattern(Template template, int mobObjectId, int targetId, int side, int flip, Position pos,
                                List<Position> areas) {
        this.template = template;
        this.mobObjectId = mobObjectId;
        this.targetId = targetId;
        this.side = side;
        this.flip = flip;
        this.pos = pos;
        this.areas = areas;
    }

    public static Map<Integer, Template> templates() {
        return TEMPLATES.get();
    }

    /** A pattern with its random parts drawn: the side and facing bits the table leaves open, and the floor areas. */
    public static DarknellElitePattern roll(Template template, int mobObjectId, int targetId, Position targetPos,
                                            Supplier<Position> randomGround) {
        Position pos = template.kind() == Kind.AT_TARGET ? targetPos : new Position(0, 0);
        List<Position> areas = new ArrayList<>();
        if (template.kind() == Kind.SCATTERED) {
            for (int i = 0; i < template.areaCount(); i++) {
                areas.add(randomGround.get());
            }
        }
        return new DarknellElitePattern(template, mobObjectId, targetId, pick(template.side()), pick(template.flip()),
                pos, areas);
    }

    private static int pick(int value) {
        return value == RANDOM_BIT ? (Util.getRandomBool() ? 1 : 0) : value;
    }

    private static Map<Integer, Template> readTemplates(DataTable table) {
        Map<Integer, Template> res = new TreeMap<>();
        for (DataTable.Row row : table.rows()) {
            Kind kind = Kind.getByVal(row.i("kind"));
            if (kind == null) {
                throw new IllegalStateException("darknell-elite-patterns line " + row.line() + ": unknown kind " + row.str("kind"));
            }
            List<Edge> edges = new ArrayList<>();
            String edgeCell = row.str("edges").trim();
            if (!edgeCell.isEmpty()) {
                for (String part : edgeCell.split(",")) {
                    String[] xyz = part.trim().split(":");
                    edges.add(new Edge(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2])));
                }
            }
            Rect area = new Rect(row.i("ltX"), row.i("ltY"), row.i("rbX"), row.i("rbY"));
            res.put(row.i("pattern"), new Template(row.i("pattern"), kind, row.i("durationMs"), row.i("hitDelayMs"),
                    row.i("areaCount"), row.i("mobAttack"), row.i("side"), row.i("arg1"), row.i("arg2"), row.i("arg3"),
                    row.i("arg4"), row.i("arg5"), row.i("arg6"), row.i("arg7"), row.i("flip"), area,
                    Collections.unmodifiableList(edges)));
        }
        return Collections.unmodifiableMap(res);
    }

    @Override
    public void encode(OutPacket outPacket) {
        outPacket.encodeShort(template.pattern());
        outPacket.encodeShort(template.kind().getVal());
        outPacket.encodeInt(template.durationMs());
        outPacket.encodeInt(template.hitDelayMs());
        outPacket.encodeInt(template.areaCount());
        outPacket.encodeInt(template.mobAttack());
        outPacket.encodeInt(mobObjectId);
        outPacket.encodeInt(targetId);
        outPacket.encodeInt(side);
        outPacket.encodeInt(template.arg1());
        outPacket.encodeInt(template.arg2());
        outPacket.encodeInt(template.arg3());
        outPacket.encodeShort(template.arg4());
        outPacket.encodeShort(template.arg5());
        outPacket.encodeShort(template.arg6());
        outPacket.encodeByte(template.arg7());
        outPacket.encodeByte(flip);
        outPacket.encodeRectInt(template.area());
        outPacket.encodePositionInt(pos);
        outPacket.encodeShort(areas.size());
        for (Position area : areas) {
            outPacket.encodePositionInt(area);
        }
        outPacket.encodeShort(template.edges().size());
        for (Edge edge : template.edges()) {
            outPacket.encodeInt(edge.x());
            outPacket.encodeInt(edge.y());
            outPacket.encodeInt(edge.side());
        }
    }
}

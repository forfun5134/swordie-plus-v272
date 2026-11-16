package net.swordie.ms.world.eventlist;

import net.swordie.ms.connection.OutPacket;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * An Event List condition record as the v272 client reads it (0x1410b9fe0): sets of conditions, each closed by 0, then 0,
 * then the expression tree (0x14057d9b0). The data writes it as JSON, {"sets":[[[type, fields...]]], "expr": node};
 * an empty cell is the empty record.
 */
public final class EventListConditions {

    private static final byte[] NONE = {0, 0, 0, 0, 0};

    /** Fields per condition type: 1 quest state (0x1410b8420), 2-5 a quest record (0x1410b8710 ...). */
    private static final Map<Integer, String> CONDITION_FIELDS = Map.of(1, "441", 2, "4SSS", 3, "4SSS", 4, "4SSS", 5, "4SSS");

    /**
     * Fields per expression node type, as the node readers of the factory 0x140586ea0 take them: 1 byte, 4 int, 8 long,
     * S string, I int list, N child nodes, E an optional node, V a typed value, X a record slot.
     */
    private static final Map<Integer, String> NODE_FIELDS = nodeFields();

    private EventListConditions() {
    }

    private static Map<Integer, String> nodeFields() {
        var fields = new HashMap<Integer, String>();
        for (int type : new int[]{0, 1, 28, 29, 30, 31, 32, 33, 34, 35, 36, 37, 38, 39, 40, 41, 42, 43, 72, 73, 74, 75, 76, 77}) {
            fields.put(type, "N");
        }
        fields.put(2, "44S41");
        fields.put(3, "4SS");
        for (int type : new int[]{4, 5, 20, 21}) {
            fields.put(type, "4SS1S");
        }
        for (int type : new int[]{6, 7, 12}) {
            fields.put(type, "SI");
        }
        fields.put(8, "SS");
        fields.put(19, "SS");
        fields.put(9, "88");
        for (int type : new int[]{10, 11, 22, 23}) {
            fields.put(type, "S4S4S");
        }
        fields.put(13, "S4S");
        fields.put(14, "SXX");
        for (int type : new int[]{15, 24, 27, 47, 48, 49, 52, 62}) {
            fields.put(type, "");
        }
        fields.put(16, "S");
        fields.put(25, "S");
        for (int type : new int[]{17, 18, 26}) {
            fields.put(type, "S4");
        }
        for (int type : new int[]{44, 45, 53}) {
            fields.put(type, "V");
        }
        fields.put(46, "41");
        for (int type : new int[]{50, 57, 60, 78, 79}) {
            fields.put(type, "4");
        }
        fields.put(51, "S44");
        fields.put(54, "4S");
        for (int type : new int[]{55, 56, 58, 59}) {
            fields.put(type, "4S1");
        }
        fields.put(61, "44");
        fields.put(63, "SN");
        fields.put(65, "4S4S414");
        fields.put(66, "EEE");
        fields.put(67, "EE");
        fields.put(68, "1");
        fields.put(69, "S4N");
        fields.put(70, "SE");
        fields.put(71, "SSE");
        return Map.copyOf(fields);
    }

    /** @return the record's bytes; throws IllegalArgumentException for text the client could not read */
    public static byte[] encode(String json) {
        if (json == null || json.isBlank()) {
            return NONE.clone();
        }
        JSONObject record;
        try {
            record = (JSONObject) new JSONParser().parse(json);
        } catch (ParseException | ClassCastException e) {
            throw new IllegalArgumentException("not a condition record: " + json, e);
        }
        var out = new OutPacket();
        JSONArray sets = (JSONArray) record.get("sets");
        if (sets != null) {
            for (Object set : sets) {
                for (Object condition : (JSONArray) set) {
                    var fields = (JSONArray) condition;
                    int type = number(fields.get(0)).intValue();
                    String layout = CONDITION_FIELDS.get(type);
                    if (layout == null) {
                        throw new IllegalArgumentException("unknown condition type " + type);
                    }
                    out.encodeInt(type);
                    fields(out, layout, fields.subList(1, fields.size()));
                }
                out.encodeInt(0);
            }
        }
        out.encodeInt(0);
        Object expr = record.get("expr");
        out.encodeByte(expr != null);
        if (expr != null) {
            optionalNode(out, expr);
        }
        return out.getData();
    }

    private static void optionalNode(OutPacket out, Object node) {
        out.encodeByte(node != null);
        if (node != null) {
            node(out, (JSONArray) node);
        }
    }

    private static void node(OutPacket out, JSONArray node) {
        int type = number(node.get(0)).intValue();
        String layout = NODE_FIELDS.get(type);
        if (layout == null) {
            throw new IllegalArgumentException("unknown expression node type " + type);
        }
        out.encodeInt(type);
        fields(out, layout, node.subList(1, node.size()));
    }

    @SuppressWarnings("unchecked")
    private static void fields(OutPacket out, String layout, List<Object> values) {
        if (values.size() != layout.length()) {
            throw new IllegalArgumentException("expected " + layout.length() + " fields (" + layout + "), got " + values);
        }
        for (int i = 0; i < layout.length(); i++) {
            Object v = values.get(i);
            switch (layout.charAt(i)) {
                case '1' -> out.encodeByte(number(v).intValue());
                case '4' -> out.encodeInt(number(v).intValue());
                case '8' -> out.encodeLong(number(v).longValue());
                case 'S' -> out.encodeString((String) v);
                case 'I' -> {
                    var ints = (List<Object>) v;
                    out.encodeInt(ints.size());
                    ints.forEach(n -> out.encodeInt(number(n).intValue()));
                }
                case 'N' -> {
                    var children = (List<Object>) v;
                    out.encodeShort(children.size());
                    children.forEach(child -> node(out, (JSONArray) child));
                }
                case 'E' -> optionalNode(out, v);
                case 'V' -> value(out, (List<Object>) v);
                case 'X' -> slot(out, (List<Object>) v);
                default -> throw new IllegalStateException(layout);
            }
        }
    }

    /** A typed value (0x14057d2d0): 0 none, 1 byte, 2 int, 3 string. */
    private static void value(OutPacket out, List<Object> value) {
        int kind = number(value.get(0)).intValue();
        out.encodeInt(kind);
        switch (kind) {
            case 0 -> {
            }
            case 1 -> out.encodeByte(number(value.get(1)).intValue());
            case 2 -> out.encodeInt(number(value.get(1)).intValue());
            case 3 -> out.encodeString((String) value.get(1));
            default -> throw new IllegalArgumentException("unknown value kind " + kind);
        }
    }

    /** A record slot of node 14 (0x140581210): its kind, and for kind 1 a record (0x1413b2920). */
    private static void slot(OutPacket out, List<Object> slot) {
        int kind = number(slot.get(0)).intValue();
        out.encodeInt(kind);
        if (kind == 1) {
            record(out, (JSONObject) slot.get(1));
        }
    }

    /** A record: its int, long, string and record fields, each a list of [name, value]. */
    @SuppressWarnings("unchecked")
    private static void record(OutPacket out, JSONObject record) {
        for (String part : new String[]{"i", "l", "s", "o"}) {
            var pairs = (List<Object>) record.getOrDefault(part, new JSONArray());
            out.encodeInt(pairs.size());
            for (Object p : pairs) {
                var pair = (List<Object>) p;
                out.encodeString((String) pair.get(0));
                switch (part) {
                    case "i" -> out.encodeInt(number(pair.get(1)).intValue());
                    case "l" -> out.encodeLong(number(pair.get(1)).longValue());
                    case "s" -> out.encodeString((String) pair.get(1));
                    default -> record(out, (JSONObject) pair.get(1));
                }
            }
        }
    }

    private static Number number(Object v) {
        if (!(v instanceof Number n)) {
            throw new IllegalArgumentException("not a number: " + v);
        }
        return n;
    }
}

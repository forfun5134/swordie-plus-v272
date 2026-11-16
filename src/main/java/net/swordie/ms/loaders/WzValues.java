package net.swordie.ms.loaders;

import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** Plain values read from WZ nodes for the loaders that walk Skill.wz/Etc.wz themselves. */
public final class WzValues {
    private static final int SALE_HOUR_DIGITS = 10;
    private static final int SALE_MINUTE_DIGITS = 12;
    private static final DateTimeFormatter SALE_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    private WzValues() {
    }

    /** The node's int (a number or a numeric string), or def when it has none. */
    public static int intOf(WzObject<?, ?> node, int def) {
        if (node instanceof WzProperty<?> prop) {
            Object v = prop.getValue();
            if (v instanceof Number n) {
                return n.intValue();
            }
            Integer parsed = v == null ? null : parseInt(v.toString().trim());
            return parsed == null ? def : parsed;
        }
        return def;
    }

    /** The node's number (a number or a numeric string), or 0. */
    public static double doubleOf(WzObject<?, ?> node) {
        if (node instanceof WzProperty<?> prop) {
            Object v = prop.getValue();
            if (v instanceof Number n) {
                return n.doubleValue();
            }
            if (v != null && isDecimal(v.toString().trim())) {
                return Double.parseDouble(v.toString().trim());
            }
        }
        return 0;
    }

    public static String stringOf(WzObject<?, ?> node) {
        return node instanceof WzProperty<?> prop && prop.getValue() != null ? prop.getValue().toString() : "";
    }

    /** The ints of the node's children, in order (empty for no node). */
    public static int[] intList(WzObject<?, ?> node) {
        if (node == null) {
            return new int[0];
        }
        List<Integer> res = new ArrayList<>();
        for (WzObject<?, ?> c : node) {
            res.add(intOf(c, 0));
        }
        return res.stream().mapToInt(Integer::intValue).toArray();
    }

    /** The numbers of a '/' list, such as a commodity's gameWorld. */
    public static int[] slashInts(String s) {
        return s == null || s.isBlank() ? new int[0]
                : Arrays.stream(s.split("/")).map(String::trim).map(WzValues::parseInt).filter(Objects::nonNull)
                .mapToInt(Integer::intValue).toArray();
    }

    /**
     * A commodity's termStart or termEnd ("2023100414" or "20261007/235900") as epoch millis; 0 for none. GMS writes
     * them in UTC.
     */
    public static long saleTime(String s) {
        String digits = s == null ? "" : s.replace("/", "").trim();
        if (digits.length() < SALE_HOUR_DIGITS || !digits.chars().allMatch(Character::isDigit)) {
            return 0;
        }
        try {
            String minutes = digits.length() >= SALE_MINUTE_DIGITS
                    ? digits.substring(SALE_HOUR_DIGITS, SALE_MINUTE_DIGITS) : "00";
            return LocalDateTime.parse(digits.substring(0, SALE_HOUR_DIGITS) + minutes, SALE_TIME)
                    .toInstant(ZoneOffset.UTC).toEpochMilli();
        } catch (DateTimeParseException e) {
            return 0;
        }
    }

    /** The node's name as an id (a level, a job, a skill), or null for names like "info". */
    public static Integer idOf(WzObject<?, ?> node) {
        return node == null ? null : parseInt(node.getName());
    }

    /** An optional sign and up to 9 digits as an int, else null. */
    static Integer parseInt(String s) {
        if (s == null || s.isEmpty()) {
            return null;
        }
        int start = s.charAt(0) == '-' || s.charAt(0) == '+' ? 1 : 0;
        if (start == s.length() || s.length() - start > 9) {
            return null;
        }
        for (int i = start; i < s.length(); i++) {
            if (!Character.isDigit(s.charAt(i))) {
                return null;
            }
        }
        return Integer.parseInt(s);
    }

    static boolean isDecimal(String s) {
        return s != null && s.matches("[-+]?(\\d+\\.?\\d*|\\.\\d+)([eE][-+]?\\d+)?");
    }
}

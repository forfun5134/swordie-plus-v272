package net.swordie.ms.client.character.skills.temp;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Reads a local buff set block the way the v271 client does (decoder 0x1413fb800) and fails on the first field that
 * does not fit: mask, generic values, the head fields, key list, 1 1 1 4, the early fields, the group list, the Indie
 * section, the late fields. The explicit fields come from v271-local-stat-fields.tsv, the generic order from
 * resources/v271-cts-local.tsv.
 */
public final class V271LocalStatsReader {

    public static final int MASK_BYTES = V271LocalStats.MASK_INTS * Integer.BYTES;
    /** delay, six flags, int, count, terminator. */
    public static final int SET_TAIL_BYTES = 2 + 6 + 4 + 1 + 4;
    private static final Path FIELDS = Path.of("src/test/resources/v271-local-stat-fields.tsv");
    private static final Path STATS = Path.of("resources/v271-cts-local.tsv");
    private static final int SECOND_POSITION_COLUMN = 5;
    private static final int INDIE_LAST = 90;
    private static final int GROUP_FIRST = 200;
    private static final int GROUP_COUNT = 9;
    private static final int GROUP_BASE_BYTES = 4 + 4 + 1 + 4;
    private static final int MAX_LIST = 1000;
    public static final int RESET_HEAD_BYTES = 4;
    private static final int INDIE_WITHOUT_RESET_SECTION = 47;
    private static final int RESET_POSE = 567;
    private static final int RESET_BYTE_STAT = 816;
    private static final int[] RESET_INT_STATS = {524, 1090, 1092};
    private static final int MOUNT = 202;
    private static final int MOUNT_EXPIRE = 206;
    /** One explicit field group of the client: the stat's mask index, where it is read and what is read. */
    public record Fields(int index, String part, String[] tokens) {
    }

    public static final class Malformed extends RuntimeException {
        Malformed(String message) {
            super(message);
        }
    }

    private static final List<Fields> FIELD_ROWS = loadFields();
    private static final List<Integer> GENERIC = loadGenericOrder();

    private V271LocalStatsReader() {
    }

    static List<String[]> rows(Path file) {
        try {
            List<String[]> rows = new ArrayList<>();
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (!line.isBlank() && !line.startsWith("#")) {
                    rows.add(line.split("\t", -1));
                }
            }
            return rows;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static List<Fields> loadFields() {
        List<Fields> res = new ArrayList<>();
        for (String[] p : rows(FIELDS)) {
            res.add(new Fields(Integer.parseInt(p[0]), p[1], p[2].isBlank() ? new String[0] : p[2].split(" ")));
        }
        return res;
    }

    private static List<Integer> loadGenericOrder() {
        Map<Integer, Integer> indexAt = new TreeMap<>();
        for (String[] p : rows(STATS)) {
            if (p.length > 2 && !p[2].isEmpty()) {
                indexAt.putIfAbsent(Integer.parseInt(p[2]), Integer.parseInt(p[1]));
            }
            if (p.length > SECOND_POSITION_COLUMN && !p[SECOND_POSITION_COLUMN].isEmpty()) {
                indexAt.putIfAbsent(Integer.parseInt(p[SECOND_POSITION_COLUMN]), Integer.parseInt(p[1]));
            }
        }
        return new ArrayList<>(indexAt.values());
    }

    public static List<Fields> fields() {
        return FIELD_ROWS;
    }

    /** The mask indices that have a generic value, in the order the values are read. */
    public static List<Integer> genericOrder() {
        return GENERIC;
    }

    public static BitSet mask(byte[] block) {
        if (block.length < MASK_BYTES) {
            throw new Malformed("no mask: " + block.length + " bytes");
        }
        return BitSet.valueOf(ByteBuffer.wrap(block, 0, MASK_BYTES).order(ByteOrder.LITTLE_ENDIAN).slice());
    }

    /** @return the bytes the client reads for the set block (mask to the last late field) */
    public static int readSetBlock(byte[] block) {
        return readSetBlock(block, new TreeMap<>());
    }

    /** The skill ids of each Indie stat's options in a set block, by Indie index, in the order they are sent. */
    public static Map<Integer, List<Integer>> indieSkills(byte[] block) {
        Map<Integer, List<Integer>> skills = new TreeMap<>();
        readSetBlock(block, skills);
        return skills;
    }

    private static int readSetBlock(byte[] block, Map<Integer, List<Integer>> indieSkills) {
        BitSet mask = mask(block);
        ByteBuffer in = ByteBuffer.wrap(block).order(ByteOrder.LITTLE_ENDIAN);
        in.position(MASK_BYTES);
        try {
            boolean wide = mask.intersects(V271LocalStats.WIDE_SET);
            for (int index : GENERIC) {
                if (mask.get(index)) {
                    skip(in, (wide ? Integer.BYTES : Short.BYTES) + Integer.BYTES + Integer.BYTES);
                }
            }
            readPart(in, mask, "head");
            int keys = in.getShort();
            skip(in, keys * (Integer.BYTES + 1));
            skip(in, 1 + 1 + 1 + Integer.BYTES);
            readPart(in, mask, "early");
            readGroups(in);
            readIndie(in, mask, indieSkills);
            readPart(in, mask, "late");
        } catch (BufferUnderflowException | IllegalArgumentException e) {
            throw new Malformed("the client reads past the end at " + in.position() + " of " + block.length);
        }
        return in.position();
    }

    /** Checks a whole TEMPORARY_STAT_SET body: the set block, then exactly the closing fields. */
    public static void checkSetPacket(byte[] body) {
        int read = readSetBlock(body);
        int tail = SET_TAIL_BYTES + (mask(body).intersects(V271LocalStats.MOVING_SET) ? 1 : 0);
        if (body.length - read != tail) {
            throw new Malformed((body.length - read) + " bytes follow the set block, the client reads " + tail);
        }
    }

    /**
     * Checks a whole TEMPORARY_STAT_RESET body as the client reads it (handler 0x145b47fb0): four bytes, the mask, the
     * Indie section when an Indie stat other than index 47 goes, then one field each for a moving stat, the pose stat,
     * index 816, three stats that carry an int, and the mount groups, and the closing int.
     */
    public static void checkResetPacket(byte[] body) {
        if (body.length < RESET_HEAD_BYTES + MASK_BYTES) {
            throw new Malformed("no mask: " + body.length + " bytes");
        }
        BitSet mask = mask(Arrays.copyOfRange(body, RESET_HEAD_BYTES, RESET_HEAD_BYTES + MASK_BYTES));
        ByteBuffer in = ByteBuffer.wrap(body).order(ByteOrder.LITTLE_ENDIAN);
        in.position(RESET_HEAD_BYTES + MASK_BYTES);
        try {
            BitSet indie = mask.get(0, INDIE_LAST + 1);
            indie.clear(INDIE_WITHOUT_RESET_SECTION);
            if (!indie.isEmpty()) {
                int n = count(in, "Indie stat");
                for (int i = 0; i < n; i++) {
                    skip(in, Integer.BYTES);
                    readIndieOptions(in);
                }
            }
            skip(in, mask.intersects(V271LocalStats.MOVING_SET) ? 1 : 0);
            skip(in, mask.get(RESET_POSE) ? 1 : 0);
            skip(in, mask.get(RESET_BYTE_STAT) ? 1 : 0);
            for (int index : RESET_INT_STATS) {
                skip(in, mask.get(index) ? Integer.BYTES : 0);
            }
            skip(in, mask.get(MOUNT) || mask.get(MOUNT_EXPIRE) ? 1 : 0);
        } catch (BufferUnderflowException | IllegalArgumentException e) {
            throw new Malformed("the client reads past the end at " + in.position() + " of " + body.length);
        }
        if (in.remaining() != Integer.BYTES) {
            throw new Malformed(in.remaining() + " bytes follow the reset block, the client reads " + Integer.BYTES);
        }
    }

    static void skip(ByteBuffer in, int bytes) {
        if (bytes < 0) {
            throw new Malformed("negative length at " + in.position());
        }
        in.position(in.position() + bytes);
    }

    static int count(ByteBuffer in, String what) {
        int n = in.getInt();
        if (n < 0 || n > MAX_LIST) {
            throw new Malformed(what + " count " + n + " at " + (in.position() - Integer.BYTES));
        }
        return n;
    }

    private static void readPart(ByteBuffer in, BitSet mask, String part) {
        for (Fields f : FIELD_ROWS) {
            if (!f.part.equals(part) || !mask.get(f.index)) {
                continue;
            }
            for (String token : f.tokens) {
                switch (token) {
                    case "1" -> skip(in, 1);
                    case "2" -> skip(in, Short.BYTES);
                    case "4" -> skip(in, Integer.BYTES);
                    case "4x21" -> skip(in, 21 * Integer.BYTES);
                    case "list4" -> skip(in, count(in, "list of " + f.index) * Integer.BYTES);
                    case "until0" -> {
                        while (in.getInt() >= 1) {
                            continue;
                        }
                    }
                    case "c" -> {
                        while ((in.get() & 0x80) != 0) {
                            continue;
                        }
                    }
                    default -> throw new IllegalStateException("field token " + token);
                }
            }
        }
    }

    static void readGroups(ByteBuffer in) {
        int n = in.getInt();
        if (n < 0 || n > GROUP_COUNT) {
            throw new Malformed("group count " + n + " at " + (in.position() - Integer.BYTES));
        }
        for (int i = 0; i < n; i++) {
            int id = in.getInt();
            skip(in, GROUP_BASE_BYTES);
            switch (id) {
                case 0, 1, 5, 6 -> skip(in, Short.BYTES);
                case 3 -> skip(in, 1 + Integer.BYTES + Short.BYTES);
                case 4, 8 -> skip(in, 4 * Integer.BYTES);
                case 2, 7 -> {
                }
                default -> throw new Malformed("group id " + id);
            }
        }
    }

    private static void readIndie(ByteBuffer in, BitSet mask, Map<Integer, List<Integer>> skills) {
        int n = in.getInt();
        int want = mask.get(0, INDIE_LAST + 1).cardinality();
        if (n != want) {
            throw new Malformed("Indie count " + n + ", the mask has " + want);
        }
        for (int index = mask.nextSetBit(0); index >= 0 && index <= INDIE_LAST; index = mask.nextSetBit(index + 1)) {
            int sent = in.getInt();
            if (sent != index) {
                throw new Malformed("Indie index " + sent + " where the mask has " + index);
            }
            skills.put(index, readIndieOptions(in));
        }
    }

    /** @return the skill id of each option */
    static List<Integer> readIndieOptions(ByteBuffer in) {
        int options = count(in, "Indie option");
        List<Integer> skills = new ArrayList<>();
        for (int o = 0; o < options; o++) {
            skills.add(in.getInt());
            skip(in, 5 * Integer.BYTES);
            skip(in, count(in, "Indie value") * 2 * Integer.BYTES);
            skip(in, count(in, "Indie value") * 2 * Integer.BYTES);
            int keyed = count(in, "Indie keyed list");
            for (int k = 0; k < keyed; k++) {
                skip(in, Integer.BYTES);
                skip(in, count(in, "Indie keyed entry") * (Long.BYTES + Integer.BYTES));
            }
        }
        return skills;
    }

    public static boolean isGroupIndex(int index) {
        return index >= GROUP_FIRST && index < GROUP_FIRST + GROUP_COUNT;
    }
}

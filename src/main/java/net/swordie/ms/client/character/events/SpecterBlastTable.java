package net.swordie.ms.client.character.events;

import net.swordie.ms.loaders.DataTable;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;

/**
 * The RP champion table GMS sends once at login (Out 700, the same for every account), kept as GMS sends it
 * in resources/data/rp-event-table.hex (GMS 272.3). Read with the client's own layout (0x1410958e0, every
 * byte accounted for): the champions' stats by level come from here, so the RP tail matches GMS.
 */
final class SpecterBlastTable {
    private static final Logger log = LogManager.getLogger(SpecterBlastTable.class);
    static final String FILE = "rp-event-table.hex";
    /** ints of a stat block (0x1410911d0): 19 stats, then maxExp */
    static final int STAT_INTS = 20;
    /** ints of a look row after its gender byte: face, hair, one more, 66 equips */
    private static final int LOOK_INTS = 69;

    private static volatile byte[] body;
    private static volatile Map<Integer, Map<Integer, int[]>> stats;

    private SpecterBlastTable() {
    }

    /** GMS's packet body (no opcode), or null if the file is missing. */
    static byte[] body() {
        byte[] b = body;
        if (b == null) {
            load(DataTable.DIR.resolve(FILE));
            b = body;
        }
        return b;
    }

    /** JOB_CODE or RPDungeonStat id -> level -> the 20-int stat block; empty if the file is missing. */
    static Map<Integer, Map<Integer, int[]>> stats() {
        Map<Integer, Map<Integer, int[]>> s = stats;
        if (s == null) {
            load(DataTable.DIR.resolve(FILE));
            s = stats;
        }
        return s;
    }

    static synchronized void load(Path file) {
        if (body != null) {
            return;
        }
        try {
            String hex = Files.readString(file).replaceAll("\\s", "");
            byte[] b = HexFormat.of().parseHex(hex);
            stats = parse(b);
            body = b;
        } catch (IOException | RuntimeException e) {
            log.warn("[SpecterBlast] " + file + " not read: the champions use their WZ rows (" + e + ")");
            stats = Map.of();
            body = new byte[0];
        }
    }

    static Map<Integer, Map<Integer, int[]>> parse(byte[] b) {
        ByteBuffer in = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
        Map<Integer, Map<Integer, int[]>> res = new HashMap<>();
        int entries = in.getInt();
        for (int e = 0; e < entries; e++) {
            int key = in.getInt();
            skipString(in);
            Map<Integer, int[]> byLevel = new HashMap<>();
            int levels = in.getInt();
            for (int i = 0; i < levels; i++) {
                int level = in.getInt();
                int[] row = new int[STAT_INTS];
                for (int k = 0; k < STAT_INTS; k++) {
                    row[k] = in.getInt();
                }
                byLevel.put(level, row);
            }
            res.put(key, byLevel);
            skip(in, in.getInt() * 8);       // +0xe8
            skip(in, 16);                    // +0xf8, +0xfc
            skip(in, in.getInt() * 8);       // +0x100
            int looks = in.getInt();         // +0x110
            for (int i = 0; i < looks; i++) {
                in.getInt();
                int genders = in.getInt();
                skip(in, genders * (1 + LOOK_INTS * 4));
            }
            skip(in, STAT_INTS * 4 * 2 + 8); // +0x120, +0x170, +0x1c0
            skip(in, in.getInt() * 4);       // +0x1c8
        }
        return res;
    }

    private static void skipString(ByteBuffer in) {
        skip(in, in.getShort());
    }

    private static void skip(ByteBuffer in, int n) {
        in.position(in.position() + n);
    }
}

package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.Util;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Server-wide tables GMS sends with every login, sent as GMS's own bytes (resources/data/gms-login-tables.tsv). */
public final class GmsLoginTables {
    private static final Logger log = LogManager.getLogger(GmsLoginTables.class);
    private static final Supplier<List<Table>> TABLES = DataTable.cached("gms-login-tables", GmsLoginTables::build);

    private record Table(OutHeader header, LoginContextPackets.Slot slot, byte[] body) {
    }

    private GmsLoginTables() {
    }

    private static List<Table> build(DataTable data) {
        List<Table> tables = new ArrayList<>();
        for (DataTable.Row row : data.rows()) {
            try {
                tables.add(new Table(OutHeader.valueOf(row.str("name")),
                        LoginContextPackets.Slot.valueOf(row.str("slot")), Util.getByteArrayByString(row.str("hex"))));
            } catch (IllegalArgumentException e) {
                log.error("gms-login-tables line {}: unknown name or slot {} / {}", row.line(), row.str("name"),
                        row.str("slot"));
            }
        }
        return tables;
    }

    /** The tables that go at this place in the login, in file order. */
    public static List<OutPacket> packets(LoginContextPackets.Slot slot) {
        List<OutPacket> packets = new ArrayList<>();
        for (Table t : TABLES.get()) {
            if (t.slot() == slot) {
                OutPacket out = new OutPacket(t.header());
                out.encodeArr(t.body());
                packets.add(out);
            }
        }
        return packets;
    }

    /** One table of PROBABILITY_TABLES: two row lists (cumulative and per-column shares) and the totals. */
    public record ProbabilityTable(int columns, int rows, List<int[]> first, List<int[]> second, int[] totals) {
    }

    private static final Supplier<Map<String, ProbabilityTable>> PROBABILITY_TABLES =
            DataTable.cached("gms-login-tables", data -> decodeProbabilityTables(build(data)));

    /** @return GMS's PROBABILITY_TABLES (Out 298) by name, decoded in the client's order (0x1460b7830) */
    public static Map<String, ProbabilityTable> probabilityTables() {
        return PROBABILITY_TABLES.get();
    }

    private static Map<String, ProbabilityTable> decodeProbabilityTables(List<Table> all) {
        Map<String, ProbabilityTable> tables = new LinkedHashMap<>();
        for (Table t : all) {
            if (t.header() != OutHeader.PROBABILITY_TABLES) {
                continue;
            }
            ByteBuffer in = ByteBuffer.wrap(t.body()).order(ByteOrder.LITTLE_ENDIAN);
            for (int n = in.getInt(); n > 0; n--) {
                byte[] name = new byte[in.getShort()];
                in.get(name);
                int columns = in.getInt();
                int rows = in.getInt();
                List<int[]> first = readRows(in);
                List<int[]> second = readRows(in);
                tables.put(new String(name, StandardCharsets.US_ASCII),
                        new ProbabilityTable(columns, rows, first, second, readInts(in)));
            }
        }
        return tables;
    }

    private static List<int[]> readRows(ByteBuffer in) {
        List<int[]> rows = new ArrayList<>();
        for (int n = in.getInt(); n > 0; n--) {
            rows.add(readInts(in));
        }
        return rows;
    }

    private static int[] readInts(ByteBuffer in) {
        int[] values = new int[in.getInt()];
        for (int i = 0; i < values.length; i++) {
            values[i] = in.getInt();
        }
        return values;
    }

    /**
     * @return the % chance of each flame tier 3..7 for a flame of this info/createType (GMS's optionVarProb, the
     * per-column rows); a type GMS gives no row (none of ours) rolls like Powerful (6) below 7 and Eternal (7) from 7 up
     */
    public static int[] flameTierOdds(int createType) {
        ProbabilityTable table = probabilityTables().get("optionVarProb");
        int type = createType;
        if (table == null || type < 0 || type >= table.second().size() || sum(table.second().get(type)) == 0) {
            type = createType >= 7 ? 7 : 6;
        }
        return table.second().get(type).clone();
    }

    private static int sum(int[] values) {
        int sum = 0;
        for (int v : values) {
            sum += v;
        }
        return sum;
    }
}

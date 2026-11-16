package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.Util;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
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
}

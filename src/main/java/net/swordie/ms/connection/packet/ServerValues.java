package net.swordie.ms.connection.packet;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import org.apache.logging.log4j.LogManager;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * SERVER_VALUE and SERVER_ENVIRONMENT: key/value switches the client keeps in two maps and looks up with a default
 * (client 0x1404ded00 for ints, 0x1404dee30 for strings). An entry's condition decides whether the client stores it:
 * "All" is stored, "AllServer" and "Project|X|..." with X other than "Client" are not. The list is GMS's
 * (resources/data/server-values-272.tsv) plus the switches this server turns off (OVERRIDES).
 */
public class ServerValues {

    private static final String ALL = "All";
    private static final String VALUES_FILE = "server-values-272.tsv";
    /** Environment keys GMS sends that this server can't answer: 10029 is the custom illustration service's address. */
    private static final Set<Integer> UNANSWERED_ENV_KEYS = Set.of(10029);

    /** {key, value}: what this server sets on top of GMS's list (default on, 0 turns that content off) */
    private static final int[][] OVERRIDES = {
            // content switches 1000 + n (n = 0..318), default on; 0 turns that content off
            {1000, 0}, {1001, 0}, {1002, 0}, {1010, 0}, {1022, 0}, {1063, 0}, {1064, 0}, {1181, 0}, {1191, 0},
            {10016, 0},  // familiar block, default 1 (on shows the "can't use" notice instead of the familiar UI)
            {278, 0},    // default 1
            {344, 0},    // default 1
            {438, 1},    // on/off, default off
            {446, 1},    // on/off read by the damage calculation, default off
            {784, 0},    // on/off, default on
            {850, 0},    // on/off, default on
            {10076, 15}, // default 0
    };

    private record Entry(int index, int key, int value, String text, String condition) {
    }

    private static final List<Entry> VALUES = new ArrayList<>();
    private static final List<Entry> ENVIRONMENT = new ArrayList<>();

    static {
        try {
            for (String line : Files.readAllLines(Path.of(ServerConstants.RESOURCES_DIR, "data", VALUES_FILE),
                    StandardCharsets.UTF_8)) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] c = line.split("	", -1);
                if (c[0].equals("value")) {
                    VALUES.add(new Entry(Integer.parseInt(c[1]), Integer.parseInt(c[2]), Integer.parseInt(c[3]), "", c[4]));
                } else if (!UNANSWERED_ENV_KEYS.contains(Integer.parseInt(c[2]))) {
                    ENVIRONMENT.add(new Entry(Integer.parseInt(c[1]), Integer.parseInt(c[2]), 0, c[3], c[4]));
                }
            }
        } catch (IOException e) {
            LogManager.getLogger(ServerValues.class).error("Could not read " + VALUES_FILE, e);
        }
        int next = VALUES.stream().mapToInt(Entry::index).max().orElse(0) + 1;
        Set<Integer> sent = new HashSet<>();
        for (Entry e : VALUES) {
            sent.add(e.key());
        }
        for (int[] kv : OVERRIDES) {
            if (sent.add(kv[0])) {
                VALUES.add(new Entry(next++, kv[0], kv[1], "", ALL));
            }
        }
    }

    public static OutPacket serverValues() {
        OutPacket outPacket = new OutPacket(OutHeader.SERVER_VALUE);
        outPacket.encodeInt(VALUES.size());
        for (Entry e : VALUES) {
            outPacket.encodeInt(e.index());
            outPacket.encodeInt(e.key());
            outPacket.encodeInt(e.value());
            outPacket.encodeString(e.condition());
        }
        return outPacket;
    }

    public static OutPacket serverEnvironment() {
        OutPacket outPacket = new OutPacket(OutHeader.SERVER_ENVIRONMENT);
        outPacket.encodeInt(ENVIRONMENT.size());
        for (Entry e : ENVIRONMENT) {
            outPacket.encodeInt(e.index());
            outPacket.encodeInt(e.key());
            outPacket.encodeString(e.text());
            outPacket.encodeString(e.condition());
        }
        return outPacket;
    }
}

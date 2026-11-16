package net.swordie.ms.connection.netty;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.handlers.header.OutHeader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Puts a login's packets in the order GMS sends them (resources/data/login-order.tsv). A packet whose name is listed
 * takes the place of that name's nth send; one that isn't listed stays right behind the packet before it.
 */
public final class LoginOrder {
    private static final Logger log = LogManager.getLogger(LoginOrder.class);
    private static final String ORDER_FILE = "login-order.tsv";

    private static volatile Map<String, List<Integer>> places;

    private LoginOrder() {
    }

    private static Map<String, List<Integer>> places() {
        Map<String, List<Integer>> loaded = places;
        if (loaded == null) {
            loaded = load(Path.of(ServerConstants.RESOURCES_DIR, "data", ORDER_FILE));
            places = loaded;
        }
        return loaded;
    }

    static Map<String, List<Integer>> load(Path file) {
        Map<String, List<Integer>> result = new HashMap<>();
        try {
            int place = 0;
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                result.computeIfAbsent(line.strip(), k -> new ArrayList<>()).add(place++);
            }
        } catch (IOException e) {
            log.error("Could not read the login order " + file, e);
        }
        return result;
    }

    public static List<Packet> sort(List<Packet> packets) {
        return sort(packets, places());
    }

    static List<Packet> sort(List<Packet> packets, Map<String, List<Integer>> order) {
        Map<String, Integer> sent = new HashMap<>();
        int[] place = new int[packets.size()];
        int previous = 0;
        for (int i = 0; i < packets.size(); i++) {
            OutHeader header = OutHeader.getOutHeaderByOp(packets.get(i).getHeader());
            List<Integer> slots = header == null ? null : order.get(header.name());
            if (slots == null) {
                place[i] = previous;
            } else {
                int nth = sent.merge(header.name(), 1, Integer::sum) - 1;
                place[i] = slots.get(Math.min(nth, slots.size() - 1));
            }
            previous = place[i];
        }
        List<Integer> index = new ArrayList<>();
        for (int i = 0; i < packets.size(); i++) {
            index.add(i);
        }
        index.sort(Comparator.<Integer>comparingInt(i -> place[i]).thenComparingInt(i -> i));
        List<Packet> sorted = new ArrayList<>(packets.size());
        for (int i : index) {
            sorted.add(packets.get(i));
        }
        return sorted;
    }
}

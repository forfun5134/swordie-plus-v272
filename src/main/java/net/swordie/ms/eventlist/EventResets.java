package net.swordie.ms.eventlist;

import net.swordie.ms.ServerConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/** When a GM restarted an event for everyone (loadins/EventResets.json: event name -> millis); offline players too. */
public final class EventResets {
    private static final Logger log = LogManager.getLogger(EventResets.class);
    static final Path FILE = Path.of(ServerConstants.LOADINS_DIR + "/EventResets.json");
    private static volatile Map<String, Long> resets;

    private EventResets() {}

    /** @return when the event was restarted for everyone (millis), 0 if never */
    public static long of(String event) {
        return map().getOrDefault(event, 0L);
    }

    public static synchronized void restartAll(String event) {
        Map<String, Long> m = new TreeMap<>(map());
        m.put(event, System.currentTimeMillis());
        resets = m;
        try {
            Files.writeString(FILE, JSONObject.toJSONString(m) + "\n", StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("EventResets.json could not be written", e);
        }
    }

    private static Map<String, Long> map() {
        if (resets == null) {
            synchronized (EventResets.class) {
                if (resets == null) {
                    Map<String, Long> m = new HashMap<>();
                    try {
                        if (Files.exists(FILE)) {
                            JSONObject root = (JSONObject) new JSONParser().parse(Files.readString(FILE, StandardCharsets.UTF_8));
                            for (Object k : root.keySet()) {
                                if (root.get(k) instanceof Number n) {
                                    m.put(k.toString(), n.longValue());
                                }
                            }
                        }
                    } catch (Exception e) {
                        log.error("EventResets.json could not be read", e);
                    }
                    resets = m;
                }
            }
        }
        return resets;
    }

    /** @return a record's millis key, 0 if it has none */
    static long millis(String value) {
        try {
            return value == null || value.isEmpty() ? 0 : Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}

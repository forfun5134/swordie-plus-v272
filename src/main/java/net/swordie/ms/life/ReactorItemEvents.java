package net.swordie.ms.life;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.loaders.ReactorData;
import net.swordie.ms.loaders.containerclasses.ReactorInfo;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelperFactory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.awt.Point;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * The official "drop an item on it" reactors (Reactor.wz state events of type 100, e.g. Surl's water tank) in
 * normal maps. An item dropped in a reactor's area that its current state waits for is taken, the reactor moves on to
 * the event's state, and its action script runs (the script can check {@code reactor.getState()}). A type 101 event
 * takes it back to an earlier state when nothing more is dropped within the state's timeOut.
 * <p>
 * Maps of an instance with an instance helper (party quests, bosses) are left alone: the helper handles its own drops.
 * Data: dat/reactorItemEvents.tsv, generated from the installed Reactor.wz when missing.
 */
public final class ReactorItemEvents {

    private static final Logger log = LogManager.getLogger(ReactorItemEvents.class);
    private static final Path FILE = Paths.get(ServerConstants.DAT_DIR, "reactorItemEvents.tsv");

    /** One item event of a reactor state; timeoutMs/back: the state's timeout and where it goes then (-1 none). */
    record Ev(int state, int item, int count, int next, int ltX, int ltY, int rbX, int rbY, int timeoutMs, int back) {
    }

    /** Reactors another handler already takes items for (SeasonalEvents: the Haunted Mansion's Candle Chests). */
    private static final Set<Integer> HANDLED_ELSEWHERE = Set.of(2292008);
    /** How long an item lies on the reactor before it is taken. */
    private static final int TAKE_DELAY_MS = 1200;
    /**
     * Reactors GMS takes the item from later: the Papulatus portal (2201004) after 3.0-3.9 s (GMS v272, two Normal
     * runs and a Chaos run, from the drop appearing to it leaving).
     */
    private static final Map<Integer, Integer> SLOW_TAKE_DELAY_MS = Map.of(2201004, 3500);
    /** Reactor.wz state event types: an item dropped on the reactor, and the state's timeout return. */
    private static final int ITEM_EVENT = 100;
    private static final int TIMEOUT_EVENT = 101;

    private static volatile Map<Integer, List<Ev>> table;
    private static final Map<Reactor, ScheduledFuture<?>> timeouts = new ConcurrentHashMap<>();

    private ReactorItemEvents() {
    }

    private static Map<Integer, List<Ev>> table() {
        Map<Integer, List<Ev>> t = table;
        if (t != null) {
            return t;
        }
        synchronized (ReactorItemEvents.class) {
            if (table != null) {
                return table;
            }
            Map<Integer, List<Ev>> res = new HashMap<>();
            try {
                if (Files.exists(FILE)) {
                    for (String line : Files.readAllLines(FILE, StandardCharsets.UTF_8)) {
                        if (line.isBlank() || line.startsWith("#")) {
                            continue;
                        }
                        String[] f = line.split("\t");
                        if (f.length < 11) {
                            continue;
                        }
                        int[] v = new int[11];
                        for (int i = 0; i < 11; i++) {
                            v[i] = Integer.parseInt(f[i].trim());
                        }
                        res.computeIfAbsent(v[0], k -> new ArrayList<>())
                                .add(new Ev(v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9], v[10]));
                    }
                } else {
                    WzFile file = new WzFile(ServerConstants.WZ_DIR + "/Reactor.wz");
                    try {
                        res = readWz(file);
                    } finally {
                        file.clear();
                    }
                    if (res.isEmpty()) {
                        throw new IllegalStateException("No item-drop events found in Reactor.wz; cache not written");
                    }
                    // Keep the loaded events usable even if this installation cannot write its cache.
                    try {
                        saveTable(FILE, res);
                        log.info("[ReactorItemEvents] Generated {} for {} reactor templates", FILE, res.size());
                    } catch (IOException e) {
                        log.warn("[ReactorItemEvents] Events loaded, but couldn't save " + FILE, e);
                    }
                }
            } catch (Exception e) {
                log.error("[ReactorItemEvents] Couldn't load item-drop events from " + FILE + " or Reactor.wz", e);
                res = Collections.emptyMap();
            }
            table = res;
            return res;
        }
    }

    /** Extract the client's state transitions, including linked reactor templates and drain-only states. */
    static Map<Integer, List<Ev>> readWz(WzObject<?, ?> root) {
        Map<Integer, List<Ev>> events = new HashMap<>();
        Map<Integer, Integer> links = new HashMap<>();
        for (WzObject<?, ?> image : root) {
            String name = image.getName().replace(".img", "");
            if (!name.matches("\\d+")) {
                continue;
            }
            int id = Integer.parseInt(name);
            int link = number(image.getChild("info"), "link", -1);
            if (link >= 0) {
                links.put(id, link);
            }
            List<Ev> rows = new ArrayList<>();
            for (WzObject<?, ?> state : image) {
                if (!state.getName().matches("\\d+")) {
                    continue;
                }
                WzObject<?, ?> stateEvents = state.getChild("event");
                if (stateEvents == null) {
                    continue;
                }
                int stateId = Integer.parseInt(state.getName());
                int timeout = number(stateEvents, "timeOut", number(state, "timeOut", 0));
                int back = -1;
                for (WzObject<?, ?> event : stateEvents) {
                    if (number(event, "type", -1) == TIMEOUT_EVENT) {
                        back = number(event, "state", -1);
                    }
                }
                boolean itemEvent = false;
                for (WzObject<?, ?> event : stateEvents) {
                    if (number(event, "type", -1) != ITEM_EVENT) {
                        continue;
                    }
                    int item = number(event, "0", 0);
                    int next = number(event, "state", -1);
                    if (item <= 0 || next < 0) {
                        continue;
                    }
                    Point lt = point(event, "lt");
                    Point rb = point(event, "rb");
                    rows.add(new Ev(stateId, item, number(event, "1", 1), next,
                            lt.x, lt.y, rb.x, rb.y, timeout, back));
                    itemEvent = true;
                }
                // The timeout belongs to the state entered, even if it accepts no more items.
                if (!itemEvent && timeout > 0 && back >= 0) {
                    rows.add(new Ev(stateId, 0, 0, stateId, 0, 0, 0, 0, timeout, back));
                }
            }
            if (!rows.isEmpty()) {
                events.put(id, rows);
            }
            image.clear();
        }
        for (int id : links.keySet()) {
            int linked = id;
            Set<Integer> visited = new HashSet<>();
            while (!events.containsKey(linked) && visited.add(linked) && links.containsKey(linked)) {
                linked = links.get(linked);
            }
            if (!events.containsKey(id) && events.containsKey(linked)) {
                events.put(id, events.get(linked));
            }
        }
        return events;
    }

    private static int number(WzObject<?, ?> node, String name, int fallback) {
        WzObject<?, ?> value = node == null ? null : node.getChild(name);
        return value instanceof WzProperty<?> p ? p.getIntValue() : fallback;
    }

    private static Point point(WzObject<?, ?> node, String name) {
        WzObject<?, ?> value = node.getChild(name);
        return value instanceof WzProperty<?> p && p.getValue() instanceof Point point ? point : new Point();
    }

    static void saveTable(Path path, Map<Integer, List<Ev>> events) throws IOException {
        List<String> rows = new ArrayList<>();
        rows.add("# template\tstate\titem\tcount\tnext\tltX\tltY\trbX\trbY\ttimeoutMs\tback");
        for (int id : new TreeSet<>(events.keySet())) {
            for (Ev e : events.get(id)) {
                rows.add(String.format("%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d",
                        id, e.state(), e.item(), e.count(), e.next(), e.ltX(), e.ltY(), e.rbX(), e.rbY(),
                        e.timeoutMs(), e.back()));
            }
        }
        Path parent = path.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, "reactorItemEvents-", ".tmp");
        try {
            Files.write(temporary, rows, StandardCharsets.UTF_8);
            Files.move(temporary, path.toAbsolutePath(), StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    /**
     * Called for every item a player drops (Events#onItemDropped) in a map that isn't part of an instance.
     *
     * @return whether a reactor took the item
     */
    public static boolean onItemDropped(Char chr, Item item, int quantity, Position position, Drop drop) {
        Match m = drop == null ? null : match(chr, item, quantity, position);
        if (m == null) {
            return false;
        }
        Field field = chr.getField();
        Reactor r = m.reactor();
        Ev e = m.event();
        // a moment later, once it has landed (as SeasonalEvents does), unless someone picked it up again
        EventManager.addEvent(() -> {
            try {
                if (field.getLifeByObjectID(drop.getObjectId()) != drop || r.getState() != e.state()
                        || r.getField() != field || !drop.tryClaim()) {
                    return;
                }
                take(chr, field, r, e, drop);
            } catch (Exception ex) {
                log.error("[ReactorItemEvents] item " + e.item() + " on reactor " + r.getTemplateId(), ex);
            }
        }, takeDelayMs(r.getTemplateId()));
        return true;
    }

    static int takeDelayMs(int templateId) {
        return SLOW_TAKE_DELAY_MS.getOrDefault(templateId, TAKE_DELAY_MS);
    }

    private record Match(Reactor reactor, Ev event) {}

    private static Match match(Char chr, Item item, int quantity, Position position) {
        Field field = chr == null ? null : chr.getField();
        if (field == null || InstanceHelperFactory.getHelperByInstance(field.getInstance()) != null || item == null
                || position == null) {
            return null;
        }
        Map<Integer, List<Ev>> t = table();
        if (t.isEmpty()) {
            return null;
        }
        for (Reactor r : new ArrayList<>(field.getReactors())) {
            List<Ev> evs = t.get(r.getTemplateId());
            if (evs == null || HANDLED_ELSEWHERE.contains(r.getTemplateId())) {
                continue;
            }
            for (Ev e : evs) {
                if (e.state() == r.getState() && e.item() == item.getItemId() && quantity >= Math.max(1, e.count())
                        && inArea(r, e, position)) {
                    return new Match(r, e);
                }
            }
        }
        return null;
    }

    /** Whether the drop landed in the event's area around the reactor (lt/rb relative to it). */
    private static boolean inArea(Reactor r, Ev e, Position p) {
        int x = r.getPosition().getX();
        int y = r.getPosition().getY();
        if (e.rbX() - e.ltX() < 10 || e.rbY() - e.ltY() < 10) {
            // a point rather than an area: anywhere close to the reactor
            return Math.abs(p.getX() - x) <= 90 && Math.abs(p.getY() - y) <= 120;
        }
        // the item lands on the ground below where it was dropped: some room up and down
        return p.getX() >= x + e.ltX() && p.getX() <= x + e.rbX()
                && p.getY() >= y + e.ltY() - 40 && p.getY() <= y + e.rbY() + 40;
    }

    private static synchronized void take(Char chr, Field field, Reactor r, Ev e, Drop drop) {
        field.removeDrop(drop.getObjectId(), 0, false, -1);
        byte next = (byte) e.next();
        r.setState(next);
        r.broadcastChangeState();
        ScheduledFuture<?> old = timeouts.remove(r);
        if (old != null) {
            old.cancel(false);
        }
        // the new state's timeout: back to an earlier state when nothing more comes
        for (Ev n : table().getOrDefault(r.getTemplateId(), List.of())) {
            if (n.state() == next && n.timeoutMs() > 0 && n.back() >= 0) {
                byte back = (byte) n.back();
                timeouts.put(r, EventManager.addEvent(() -> {
                    timeouts.remove(r);
                    if (r.getField() == field && r.getState() == next) {
                        r.setState(back);
                        r.broadcastChangeState();
                    }
                }, n.timeoutMs(), TimeUnit.MILLISECONDS));
                break;
            }
        }
        String action = action(r.getTemplateId());
        if (action != null) {
            chr.getScriptManager().startScript(r.getTemplateId(), r.getObjectId(), action, ScriptType.Reactor);
        }
    }

    /** The reactor's action script: its own, else that of the reactor it links to. */
    private static String action(int templateId) {
        ReactorInfo ri = ReactorData.getReactorInfoByID(templateId);
        String a = ri == null || ri.getAction() == null ? "" : ri.getAction();
        if (a.isBlank() && ri != null && ri.getLink() > 0) {
            ReactorInfo linked = ReactorData.getReactorInfoByID(ri.getLink());
            a = linked == null || linked.getAction() == null ? "" : linked.getAction();
        }
        return a.isBlank() ? null : a;
    }
}

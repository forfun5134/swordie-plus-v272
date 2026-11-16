package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public final class ActorClientModel {

    public static final int USER_CONTROLLER = 0x825ad512;
    public static final int KANNA_CONTROLLER = 0xa5c63793;
    public static final int LYNN_CONTROLLER = 0x243ff351;
    public static final int HAKU = 0xf21a3e0f;
    public static final int ONI = 0x4c2eee9c;
    public static final int TENGU = 0x1663d3c8;
    public static final int OROCHI = 0xad0d008a;

    private static final int NET_OWNER = 16;
    private static final int RPC_CALLS = 9;
    private static final int OBJECT_STREAM = 0x0B;
    private static final int MODE_CHANGE = 3;
    private static final int MODE_DESTROY = 4;
    private static final int RPC_HEAD = 6;
    private static final Map<Integer, Map<Integer, Integer>> WIDTHS = widths();

    private final String name;
    private final int self;
    private final Map<Integer, Map<Integer, Integer>> objects = new HashMap<>();
    private final List<String> faults = new ArrayList<>();
    private int creates;
    private int changes;
    private int calls;
    private int destroys;

    public ActorClientModel(String name, int self) {
        this.name = name;
        this.self = self;
    }

    private static Map<Integer, Map<Integer, Integer>> widths() {
        Map<Integer, Map<Integer, Integer>> all = new HashMap<>();
        Map<Integer, Integer> base = new HashMap<>();
        put(base, 8, 1, 8, 9, 16);
        put(base, 4, 10, 11, 12, 13);
        put(base, 1, 14, 15, 17, 18, 19);
        Map<Integer, Integer> user = new HashMap<>(base);
        put(user, 4, 20);
        all.put(USER_CONTROLLER, user);
        Map<Integer, Integer> lynn = new HashMap<>(base);
        put(lynn, 4, 20, 23, 24, 25, 27, 28, 32, 33, 34);
        put(lynn, 1, 21);
        put(lynn, 2, 22);
        put(lynn, 8, 26, 29, 30, 31);
        put(lynn, 3, 35);
        all.put(LYNN_CONTROLLER, lynn);
        int[] byType = {HAKU, HAKU, ONI, TENGU, OROCHI, KANNA_CONTROLLER};
        for (int hash : byType) {
            all.put(hash, new HashMap<>());
        }
        try {
            for (String line : Files.readAllLines(Path.of("resources", "data", "kanna-actors.tsv"))) {
                String[] cells = line.split("\t");
                if (line.startsWith("#") || cells.length < 3 || !cells[0].matches("\\d+")) {
                    continue;
                }
                int slot = Integer.parseInt(cells[1].trim());
                if (slot != 0) {
                    all.get(byType[Integer.parseInt(cells[0].trim())]).put(slot, cells[2].trim().length() / 2);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        for (int hash : new int[]{HAKU, ONI, TENGU, OROCHI}) {
            Map<Integer, Integer> shikigami = all.get(hash);
            put(shikigami, 8, 1, 8, 16, 60, 62);
            put(shikigami, 4, 12, 45, 63, 65);
            put(shikigami, 1, 17, 18, 19, 64, 69);
            put(shikigami, 3, 66);
        }
        Map<Integer, Integer> controller = all.get(KANNA_CONTROLLER);
        put(controller, 8, 1, 16, 20, 21, 22, 23, 24);
        put(controller, 1, 17, 18, 19, 25);
        return all;
    }

    private static void put(Map<Integer, Integer> widths, int width, int... slots) {
        for (int slot : slots) {
            widths.put(slot, width);
        }
    }

    public void receive(OutPacket packet) {
        ByteBuffer in = ByteBuffer.wrap(packet.getData()).order(ByteOrder.LITTLE_ENDIAN);
        int op = in.getShort();
        if (op == OutHeader.SET_FIELD.getValue()) {
            objects.clear();
            in.getInt();
            readObjects(self, in, "SET_FIELD", true);
        } else if (op == OutHeader.USER_ENTER_FIELD.getValue()) {
            int owner = in.getInt();
            objects.remove(owner);
            readObjects(owner, in, "USER_ENTER_FIELD", true);
        } else if (op == OutHeader.USER_LEAVE_FIELD.getValue()) {
            objects.remove(in.getInt());
        } else if (op == OutHeader.USER_ACTOR_REPLICATION.getValue()) {
            int owner = in.getInt();
            int kind = in.get();
            if (kind == RPC_CALLS) {
                readCalls(owner, in);
            } else if (kind == OBJECT_STREAM) {
                readObjects(owner, in, "stream", false);
            } else {
                fault("stream kind " + kind);
            }
        }
    }

    private void readCalls(int owner, ByteBuffer in) {
        while (in.remaining() >= 2 + RPC_HEAD) {
            int length = in.getShort() & 0xFFFF;
            int id = in.getInt();
            int rpc = in.getShort() & 0xFFFF;
            in.position(in.position() + length - RPC_HEAD);
            calls++;
            if (!has(owner, id)) {
                fault("call " + rpc + " on object " + Integer.toHexString(id) + " of " + owner
                        + ", which this client was never given");
            }
        }
    }

    private void readObjects(int owner, ByteBuffer in, String where, boolean closed) {
        while (in.remaining() >= Integer.BYTES) {
            int id = in.getInt();
            if (id == 0) {
                return;
            }
            int hash = in.getInt();
            int mode = in.get();
            if (mode == MODE_DESTROY) {
                in.get();
                destroys++;
                Map<Integer, Integer> mine = objects.get(owner);
                if (mine != null) {
                    mine.remove(id);
                }
                continue;
            }
            if (mode != MODE_CHANGE) {
                fault(where + ": mode " + mode);
                return;
            }
            while (in.get() != 0) {
                in.getInt();
            }
            Map<Integer, Integer> widths = WIDTHS.get(hash);
            Set<Integer> slots = new TreeSet<>();
            for (int slot = in.getShort(); slot != 0; slot = in.getShort()) {
                Integer width = widths == null ? null : widths.get(slot);
                if (width == null) {
                    fault(where + ": slot " + slot + " of class " + Integer.toHexString(hash) + " has no width");
                    return;
                }
                in.position(in.position() + width);
                slots.add(slot);
            }
            if (in.getShort() != 0 || in.get() != 0) {
                fault(where + ": object " + Integer.toHexString(id) + " does not end with 00 00 00");
                return;
            }
            if (has(owner, id)) {
                changes++;
                continue;
            }
            creates++;
            if (widths == null) {
                fault(where + ": class " + Integer.toHexString(hash) + " is unknown, the client reads a null object");
            } else if (!slots.contains(NET_OWNER)) {
                fault(where + ": object " + Integer.toHexString(id) + " of " + owner + " is built from a change"
                        + " (slots " + slots + "): a default actor");
            }
            objects.computeIfAbsent(owner, k -> new HashMap<>()).put(id, hash);
        }
        if (closed) {
            fault(where + ": no closing 0");
        }
    }

    private void fault(String text) {
        faults.add(name + ": " + text);
    }

    public boolean has(int owner, int id) {
        Map<Integer, Integer> mine = objects.get(owner);
        return mine != null && mine.containsKey(id);
    }

    public Set<Integer> idsOf(int owner) {
        Map<Integer, Integer> mine = objects.get(owner);
        return mine == null ? Set.of() : new TreeSet<>(mine.keySet());
    }

    public Set<Integer> classesOf(int owner) {
        Map<Integer, Integer> mine = objects.get(owner);
        return mine == null ? Set.of() : new HashSet<>(mine.values());
    }

    public List<String> faults() {
        return faults;
    }

    public int creates() {
        return creates;
    }

    public int changes() {
        return changes;
    }

    public int calls() {
        return calls;
    }

    public int destroys() {
        return destroys;
    }
}

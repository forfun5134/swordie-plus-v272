package net.swordie.ms.client.character;

import net.swordie.ms.connection.OutPacket;

import java.util.List;

/** A MONSTER_PARK_RESULT: int type, then a window to open or the answer to the window's Enter. */
public class MonsterParkResult {

    public enum Type {
        Window(1),
        Enter(2),
        ;

        private final int val;

        Type(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }
    }

    /** The windows a Window result opens. */
    public enum WindowType {
        MonsterPark(1),
        Extreme(2),
        ;

        private final int val;

        WindowType(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }
    }

    /** Enter: fine, no dialog; anything else shows the message from Spiegelmann. */
    private static final int ENTER_OK = 1, ENTER_REFUSED = 0;

    private final Type type;
    private WindowType window;
    private int gate, freeClears, ticketClears;
    private boolean entered;
    private String message = "";

    private MonsterParkResult(Type type) {
        this.type = type;
    }

    /** The Monster Park window for one gate, with the free and ticket clears left. */
    public static MonsterParkResult window(int gate, int freeClears, int ticketClears) {
        MonsterParkResult r = new MonsterParkResult(Type.Window);
        r.window = WindowType.MonsterPark;
        r.gate = gate;
        r.freeClears = freeClears;
        r.ticketClears = ticketClears;
        return r;
    }

    /** The Monster Park Extreme window (names of this week's clears come from quest-ex 502345). */
    public static MonsterParkResult extremeWindow() {
        MonsterParkResult r = new MonsterParkResult(Type.Window);
        r.window = WindowType.Extreme;
        return r;
    }

    /** Answers the window's Enter (703); it also lets the window send again. */
    public static MonsterParkResult entered() {
        MonsterParkResult r = new MonsterParkResult(Type.Enter);
        r.entered = true;
        return r;
    }

    /** Refuses the window's Enter with this message. */
    public static MonsterParkResult refused(String message) {
        MonsterParkResult r = new MonsterParkResult(Type.Enter);
        r.message = message == null ? "" : message;
        return r;
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(type.getVal());
        switch (type) {
            case Window -> {
                outPacket.encodeInt(window.getVal());
                if (window == WindowType.MonsterPark) {
                    encodeGate(outPacket);
                }
            }
            case Enter -> {
                outPacket.encodeInt(entered ? ENTER_OK : ENTER_REFUSED);
                outPacket.encodeString(message);
            }
        }
    }

    /**
     * int gate, 6 ints (free and ticket clears, an int new in v271 (0x1426cf440, meaning unknown), the two ticket
     * items, the Maple Point price), int n, n x (int gate, int index, S name, S map mark, int min level, int max level,
     * int story quest).
     */
    private void encodeGate(OutPacket outPacket) {
        outPacket.encodeInt(gate);
        outPacket.encodeInt(freeClears);
        outPacket.encodeInt(ticketClears);
        outPacket.encodeInt(0); // meaning unknown
        outPacket.encodeInt(MonsterPark.FREE_TICKET);
        outPacket.encodeInt(MonsterPark.CASH_TICKET);
        outPacket.encodeInt(0); // the Maple Point price: none
        List<MonsterPark.Dungeon> dungeons = MonsterPark.getDungeons(gate);
        outPacket.encodeInt(dungeons.size());
        for (int i = 0; i < dungeons.size(); i++) {
            MonsterPark.Dungeon d = dungeons.get(i);
            outPacket.encodeInt(gate);
            outPacket.encodeInt(i);
            outPacket.encodeString(d.name());
            outPacket.encodeString(d.mapMark());
            outPacket.encodeInt(d.minLevel());
            outPacket.encodeInt(d.maxLevel());
            outPacket.encodeInt(d.quest());
        }
    }
}

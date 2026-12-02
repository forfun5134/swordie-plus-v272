package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.DataTable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** The boss window (client 0x145b06db0, 0x145b06f20, 0x145b06fc0): its state, the request result and its message box. */
public final class BossUiPacket {

    /** What the window shows for a difficulty button. */
    public enum EntryState {
        ENTERABLE(7),
        LEVEL_TOO_LOW(8),
        /** 272 0x142f37750 / 0x142f37690: disabled with SID_BOSSENTER_FAILTYPE_CLEARCOUNTCHECK; practice stays enabled. */
        ALREADY_CLEARED(13),
        /** v272: the Champion and Genesis Mission buttons of a character that can't take them (shown greyed). */
        CONDITIONS_NOT_MET(59);

        private final int val;

        EntryState(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }
    }

    public record Entry(int difficulty, EntryState state, boolean practice) {
        public Entry(int difficulty, EntryState state) {
            this(difficulty, state, false);
        }
    }

    /** The message box: the NPC speaking, its text and the answer event the client sends back. */
    public record Notice(String text, int npcId, String event, int noticeId, int boss, int difficulty,
                         boolean practice) {
    }

    /**
     * The Enter button's block (client 272 0x14040fe50: 4 1 4 1 4 1 1 1 1). The client sends it alone as the request,
     * reads it inside the message box and sends it back inside the answer.
     */
    public record Request(int boss, boolean practice, int difficulty) {
        public static Request decode(InPacket inPacket) {
            int boss = inPacket.decodeInt();
            boolean practice = inPacket.decodeByte() != 0;
            inPacket.decodeInt();
            inPacket.decodeByte();
            int difficulty = inPacket.decodeInt();
            inPacket.decodeArr(REQUEST_CLOSING_BYTES);
            return new Request(boss, practice, difficulty);
        }

        public void encode(OutPacket outPacket) {
            outPacket.encodeInt(boss);
            outPacket.encodeByte(practice);
            outPacket.encodeInt(0);
            outPacket.encodeByte(0);
            outPacket.encodeInt(difficulty);
            outPacket.encodeArr(new byte[REQUEST_CLOSING_BYTES]);
        }
    }

    /** The message box's answer (client 272 0x1404104e0): S event, the request, 4 notice, 4 boss, 4 difficulty, 4 answer. */
    public record NoticeAnswer(String event, Request request, int noticeId, boolean ok) {
        public static NoticeAnswer decode(InPacket inPacket) {
            String event = inPacket.decodeString();
            Request request = Request.decode(inPacket);
            int noticeId = inPacket.decodeInt();
            inPacket.decodeInt();
            inPacket.decodeInt();
            return new NoticeAnswer(event, request, noticeId, inPacket.decodeInt() != 0);
        }

        public void encode(OutPacket outPacket) {
            outPacket.encodeString(event);
            request.encode(outPacket);
            outPacket.encodeInt(noticeId);
            outPacket.encodeInt(request.boss());
            outPacket.encodeInt(request.difficulty());
            outPacket.encodeInt(ok ? 1 : 0);
        }
    }

    private record Group(int key, int[] ints) {
    }

    private record Record(int key, int a, int b, String name, String value, String op) {
    }

    private record Tables(List<Group> mapA, List<Group> mapB, List<Group> listA, List<Group> listB,
                          List<Record> records) {
    }

    private static final int NOTICE_TYPE = 2;
    private static final int NOTICE_STYLE = 1;
    private static final int NOTICE_KIND = 4;
    private static final int NOTICE_FLAG = 1;
    private static final int REQUEST_CLOSING_BYTES = 4;
    // 272 0x146088fb0 cmp byte [rbx+0x309],0: no Enter while it is set, 0x1460890b2 sets it on send; BOSS_UI_RESULT 0x146089a10
    // clears it for every code at 0x146089ae1 mov [rax+0x309],dil (edi zeroed at 0x146089a22); 0 matches no message (2, 0x44, 0x45, 0xE)
    private static final int REQUEST_ANSWERED = 0;

    private static final Supplier<Tables> TABLES = DataTable.cached("boss-ui-tables", t -> {
        var tables = new Tables(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(),
                new ArrayList<>(), new ArrayList<>());
        for (var r : t.rows()) {
            switch (r.str("kind")) {
                case "mapA" -> tables.mapA().add(new Group(r.i("key"), r.ints("ints")));
                case "mapB" -> tables.mapB().add(new Group(r.i("key"), r.ints("ints")));
                case "listA" -> tables.listA().add(new Group(r.i("key"), r.ints("ints")));
                case "listB" -> tables.listB().add(new Group(r.i("key"), r.ints("ints")));
                case "record" -> {
                    String[] text = r.str("text").split(",", -1);
                    int[] ints = r.ints("ints");
                    tables.records().add(new Record(r.i("key"), ints[0], ints[1], text[0], text[1], text[2]));
                }
                default -> throw new IllegalStateException("boss-ui-tables.tsv line " + r.line() + ": kind " + r.str("kind"));
            }
        }
        return tables;
    });

    /** A count the v272 client reads (0x14040fc40) in each entry for lists the window leaves empty. */
    private static final int NO_ROWS = 0;

    private BossUiPacket() {
    }

    public static OutPacket open(int boss, List<Entry> entries) {
        OutPacket outPacket = new OutPacket(OutHeader.BOSS_UI_OPEN);
        outPacket.encodeInt(boss);
        outPacket.encodeByte(0);
        outPacket.encodeInt(entries.size());
        for (Entry entry : entries) {
            outPacket.encodeInt(entry.difficulty());
            outPacket.encodeInt(entry.state().getVal());
            outPacket.encodeInt(0);
            outPacket.encodeByte(entry.practice());
            outPacket.encodeInt(entry.practice() ? EntryState.ENTERABLE.getVal() : 0);
            outPacket.encodeInt(NO_ROWS);
            outPacket.encodeByte(0);
            outPacket.encodeInt(NO_ROWS);
            outPacket.encodeInt(NO_ROWS);
        }
        Tables tables = TABLES.get();
        encodePairs(outPacket, tables.mapA());
        encodePairs(outPacket, tables.mapB());
        encodeLists(outPacket, tables.listA());
        encodeLists(outPacket, tables.listB());
        outPacket.encodeInt(tables.records().size());
        for (Record r : tables.records()) {
            outPacket.encodeInt(r.key());
            outPacket.encodeInt(r.a());
            outPacket.encodeInt(r.b());
            outPacket.encodeString(r.name());
            outPacket.encodeString(r.value());
            outPacket.encodeString(r.op());
        }
        outPacket.encodeInt(entries.size());
        for (Entry entry : entries) {
            outPacket.encodeInt(entry.difficulty());
            outPacket.encodeInt(0);
        }
        outPacket.encodeByte(0);
        return outPacket;
    }

    private static void encodePairs(OutPacket outPacket, List<Group> groups) {
        outPacket.encodeInt(groups.size());
        for (Group g : groups) {
            outPacket.encodeInt(g.key());
            outPacket.encodeInt(g.ints().length / 2);
            for (int v : g.ints()) {
                outPacket.encodeInt(v);
            }
        }
    }

    private static void encodeLists(OutPacket outPacket, List<Group> groups) {
        outPacket.encodeInt(groups.size());
        for (Group g : groups) {
            outPacket.encodeInt(g.key());
            outPacket.encodeInt(g.ints().length);
            for (int v : g.ints()) {
                outPacket.encodeInt(v);
            }
        }
    }

    /** The boss window's Enter answered without a move: the window takes the next Enter (no message). */
    public static OutPacket requestAnswered() {
        return result(REQUEST_ANSWERED);
    }

    public static OutPacket result(int code) {
        OutPacket outPacket = new OutPacket(OutHeader.BOSS_UI_RESULT);
        outPacket.encodeInt(code);
        return outPacket;
    }

    public static OutPacket notice(Notice notice) {
        OutPacket outPacket = new OutPacket(OutHeader.BOSS_UI_NOTICE);
        outPacket.encodeInt(NOTICE_TYPE);
        outPacket.encodeInt(NOTICE_STYLE);
        outPacket.encodeString(notice.text());
        outPacket.encodeInt(NOTICE_KIND);
        outPacket.encodeInt(notice.npcId());
        outPacket.encodeString(notice.event());
        outPacket.encodeInt(0);
        outPacket.encodeByte(NOTICE_FLAG);
        new Request(notice.boss(), notice.practice(), notice.difficulty()).encode(outPacket);
        outPacket.encodeInt(notice.noticeId());
        outPacket.encodeInt(notice.boss());
        outPacket.encodeInt(notice.difficulty());
        outPacket.encodeInt(0);
        return outPacket;
    }
}

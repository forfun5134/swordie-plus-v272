package net.swordie.ms.client.character;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The Skill Alarm window's six slots, kept in a server-only record and sent with the character data. */
public final class SkillAlarms {

    private static final Logger log = LogManager.getLogger();

    public static final int RECORD = 89999902;
    public static final int SLOTS = 6;
    public static final int NO_SEQUENCE = -1;
    public static final int MOVE_ENTRIES = 2;

    private static final String SLOT_SEPARATOR = ";";
    private static final String FIELD_SEPARATOR = ",";

    public enum RequestType {
        ASSIGN(0),
        TOGGLE(1),
        REMOVE(2),
        MOVE(3);

        private final int val;

        RequestType(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }

        public static RequestType getByVal(int val) {
            for (RequestType type : values()) {
                if (type.val == val) {
                    return type;
                }
            }
            return null;
        }
    }

    public record Slot(int skillId, boolean enabled, int sequenceKey) {
        public static Slot empty() {
            return new Slot(0, false, NO_SEQUENCE);
        }

        public boolean valid() {
            return skillId >= 0 && sequenceKey >= NO_SEQUENCE && sequenceKey < SkillSequences.MAX_ROWS
                    && (sequenceKey == NO_SEQUENCE || skillId == 0)
                    && (skillId != 0 || sequenceKey != NO_SEQUENCE || !enabled);
        }
    }

    public record Change(int index, Slot slot) {
    }

    public record Request(RequestType type, List<Change> changes) {
        public Request {
            changes = List.copyOf(changes);
        }
    }

    public record Store(List<Slot> slots) {
        public Store {
            slots = List.copyOf(slots);
            if (slots.size() != SLOTS || slots.stream().anyMatch(s -> !s.valid())) {
                throw new IllegalArgumentException("Invalid Skill Alarm slots");
            }
        }

        public static Store empty() {
            return new Store(Collections.nCopies(SLOTS, Slot.empty()));
        }

        public void encode(OutPacket out) {
            slots.forEach(s -> out.encodeInt(s.skillId()));
            slots.forEach(s -> out.encodeByte(s.enabled()));
            slots.forEach(s -> out.encodeInt(s.sequenceKey()));
        }
    }

    private SkillAlarms() {
    }

    static Store apply(Store old, Request request) {
        List<Slot> slots = new ArrayList<>(old.slots());
        for (Change change : request.changes()) {
            slots.set(change.index(), change.slot());
        }
        return new Store(slots);
    }

    public static Store load(Char chr) {
        var qm = chr.getQuestManager();
        return fromText(qm == null ? null : qm.getHiddenRecord(RECORD));
    }

    /** Saves both halves of a move together, before the client hears back. */
    public static void handle(Char chr, Request request) {
        var qm = chr.getQuestManager();
        synchronized (qm) {
            qm.setHiddenRecord(RECORD, toText(apply(load(chr), request)));
        }
        chr.write(result(request));
    }

    public static OutPacket result(Request request) {
        OutPacket out = new OutPacket(OutHeader.SKILL_ALARM_RESULT);
        boolean remove = request.type() == RequestType.REMOVE;
        out.encodeInt(request.type().getVal());
        for (Change change : request.changes()) {
            Slot slot = change.slot();
            if (!remove) {
                out.encodeInt(slot.skillId());
            }
            out.encodeInt(change.index());
            if (!remove) {
                out.encodeByte(slot.enabled());
                out.encodeInt(slot.sequenceKey());
            }
        }
        return out;
    }

    static String toText(Store store) {
        List<String> entries = new ArrayList<>(SLOTS);
        for (Slot s : store.slots()) {
            entries.add(String.join(FIELD_SEPARATOR, String.valueOf(s.skillId()), s.enabled() ? "1" : "0",
                    String.valueOf(s.sequenceKey())));
        }
        return String.join(SLOT_SEPARATOR, entries);
    }

    static Store fromText(String text) {
        if (text == null || text.isBlank()) {
            return Store.empty();
        }
        String[] entries = text.split(SLOT_SEPARATOR, -1);
        if (entries.length != SLOTS) {
            log.warn("Skill Alarm record has {} slots, not {}: {}", entries.length, SLOTS, text);
            return Store.empty();
        }
        List<Slot> slots = new ArrayList<>(SLOTS);
        for (String entry : entries) {
            Slot saved = parseSlot(entry);
            slots.add(saved == null ? Slot.empty() : saved);
        }
        return new Store(slots);
    }

    private static Slot parseSlot(String entry) {
        String[] fields = entry.split(FIELD_SEPARATOR, -1);
        if (fields.length != 3) {
            log.warn("Skill Alarm slot unreadable: {}", entry);
            return null;
        }
        try {
            int flag = Integer.parseInt(fields[1]);
            Slot slot = new Slot(Integer.parseInt(fields[0]), flag == 1, Integer.parseInt(fields[2]));
            if ((flag == 0 || flag == 1) && slot.valid()) {
                return slot;
            }
        } catch (NumberFormatException e) {
            log.warn("Skill Alarm slot unreadable: {}", entry, e);
            return null;
        }
        log.warn("Skill Alarm slot out of range: {}", entry);
        return null;
    }
}

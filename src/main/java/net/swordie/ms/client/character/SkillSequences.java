package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The Skills tab of the Sequence window. Every change sends In 433 (0x141c37ad0) with the whole store, and the client
 * reads it back from Out 636 (0x1459cb5f0) at login. Kept per character in a server-only quest record: the text is a
 * few hundred bytes and the record's column is unbounded, so no table of its own.
 */
public final class SkillSequences {

    private static final Logger log = LogManager.getLogger();

    public static final int RECORD = 89999901;
    public static final int MAX_ROWS = 10;
    public static final int SKILLS_PER_ROW = 15;
    public static final int MAX_NAME_LENGTH = 64;
    public static final int TAIL_BYTES = 3;

    private static final String ROW_SEPARATOR = ";";
    private static final String FIELD_SEPARATOR = ",";
    private static final String NAME_SEPARATOR = "|";
    private static final String NAME_SEPARATOR_PATTERN = Pattern.quote(NAME_SEPARATOR);
    private static final String TAIL_KEY = "t";

    public static final int RUN_SKILLS = 12;
    public static final int RUN_SKILLS_AND_ITEMS = 13;
    public static final int RUN_START_BYTES = 1 + 2 * Integer.BYTES;

    public record Row(String name, List<Integer> skills) {
        public Row {
            skills = List.copyOf(skills);
        }
    }

    /** @param tail the three bytes after the rows, in the order they're sent */
    public record Store(List<Row> rows, List<Integer> tail) {
        public Store {
            rows = List.copyOf(rows);
            tail = List.copyOf(tail);
        }

        public static Store empty() {
            return new Store(List.of(), List.of(0, 0, 0));
        }

        public void encode(OutPacket out) {
            out.encodeByte(rows.size());
            for (Row row : rows) {
                out.encodeString(row.name());
                row.skills().forEach(out::encodeInt);
            }
            tail.forEach(out::encodeByte);
        }
    }

    /**
     * In 443: the client starts casting a sequence (tab 12 is the Skills tab, 13 the tab that also takes items) or
     * stops one. GMS answers nothing; each cast of the sequence comes as its own skill-use request.
     */
    public record Run(boolean start, int tab, int row) {
        public static final Run STOP = new Run(false, 0, 0);
    }

    private SkillSequences() {
    }

    public static Optional<Run> run(int size, int flag, int tab, int row) {
        if (size == 1) {
            return flag == 0 ? Optional.of(Run.STOP) : Optional.empty();
        }
        if (size != RUN_START_BYTES || flag != 1) {
            return Optional.empty();
        }
        boolean known = tab == RUN_SKILLS ? row < MAX_ROWS : tab == RUN_SKILLS_AND_ITEMS;
        return known && row >= 0 ? Optional.of(new Run(true, tab, row)) : Optional.empty();
    }

    /** @return the store, or empty when the packet doesn't fit the layout (logged) */
    public static Optional<Store> decode(InPacket in) {
        if (in.getUnreadAmount() < 1) {
            return Optional.empty();
        }
        int count = in.decodeByte() & 0xFF;
        if (count > MAX_ROWS) {
            return Optional.empty();
        }
        List<Row> rows = new ArrayList<>(count);
        int skillBytes = SKILLS_PER_ROW * Integer.BYTES;
        for (int i = 0; i < count; i++) {
            if (in.getUnreadAmount() < Short.BYTES) {
                return Optional.empty();
            }
            int length = in.decodeShort() & 0xFFFF;
            if (length > MAX_NAME_LENGTH || in.getUnreadAmount() < length + skillBytes + TAIL_BYTES) {
                return Optional.empty();
            }
            String name = in.decodeString(length);
            List<Integer> skills = new ArrayList<>(SKILLS_PER_ROW);
            for (int s = 0; s < SKILLS_PER_ROW; s++) {
                skills.add(in.decodeInt());
            }
            rows.add(new Row(name, skills));
        }
        if (in.getUnreadAmount() != TAIL_BYTES) {
            return Optional.empty();
        }
        List<Integer> tail = new ArrayList<>(TAIL_BYTES);
        for (int i = 0; i < TAIL_BYTES; i++) {
            tail.add(in.decodeByte() & 0xFF);
        }
        return Optional.of(new Store(rows, tail));
    }

    public static void save(Char chr, Store store) {
        chr.getQuestManager().setHiddenRecord(RECORD, toText(store));
    }

    public static Store load(Char chr) {
        QuestManager qm = chr.getQuestManager();
        String text = qm == null ? null : qm.getHiddenRecord(RECORD);
        if (text == null || text.isEmpty()) {
            return Store.empty();
        }
        try {
            return fromText(text);
        } catch (RuntimeException e) {
            log.error(String.format("Skill sequences of character %d unreadable: %s", chr.getId(), text), e);
            return Store.empty();
        }
    }

    static String toText(Store store) {
        StringBuilder sb = new StringBuilder(TAIL_KEY).append(NAME_SEPARATOR);
        sb.append(join(store.tail()));
        for (Row row : store.rows()) {
            sb.append(ROW_SEPARATOR)
                    .append(URLEncoder.encode(row.name(), StandardCharsets.UTF_8))
                    .append(NAME_SEPARATOR)
                    .append(join(row.skills()));
        }
        return sb.toString();
    }

    static Store fromText(String text) {
        String[] parts = text.split(ROW_SEPARATOR, -1);
        String[] head = parts[0].split(NAME_SEPARATOR_PATTERN, -1);
        if (head.length != 2 || !TAIL_KEY.equals(head[0])) {
            throw new IllegalArgumentException("no tail");
        }
        List<Row> rows = new ArrayList<>();
        for (int i = 1; i < parts.length; i++) {
            String[] fields = parts[i].split(NAME_SEPARATOR_PATTERN, -1);
            if (fields.length != 2) {
                throw new IllegalArgumentException("bad row " + i);
            }
            rows.add(new Row(URLDecoder.decode(fields[0], StandardCharsets.UTF_8), ints(fields[1])));
        }
        return new Store(rows, ints(head[1]));
    }

    private static String join(List<Integer> values) {
        List<String> text = new ArrayList<>(values.size());
        values.forEach(v -> text.add(String.valueOf(v)));
        return String.join(FIELD_SEPARATOR, text);
    }

    private static List<Integer> ints(String text) {
        List<Integer> values = new ArrayList<>();
        for (String s : text.split(FIELD_SEPARATOR)) {
            values.add(Integer.parseInt(s));
        }
        return values;
    }
}

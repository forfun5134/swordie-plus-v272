package net.swordie.ms.client.character;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class CharDataGrammar {

    static final int MASK_BYTES = 100;
    static final Path FILE = Path.of("src/test/resources/v272-chardata.tsv");
    static final Path V271_FILE = Path.of("src/test/resources/v271-chardata.tsv");

    private static final Pattern INT = Pattern.compile("([1248])(?:=([a-z_][a-z0-9_]*))?(?![0-9{\\[])");
    private static final Pattern NUMBER = Pattern.compile("-?\\d+");
    private static final Pattern RULE = Pattern.compile("@([a-z_][a-z0-9_]*)");
    private static final Pattern FLAG_NAME = Pattern.compile("\\?(?:=([a-z_][a-z0-9_]*))?");
    private static final Pattern SECTION_FLAG = Pattern.compile("f(\\d+(?:\\|\\d+)*)(?=\\{)");
    private static final Pattern TERM = Pattern.compile(
            "\\s*(!?)([a-z_][a-z0-9_]*)(?:/(\\d+))?\\s*(?:(in|is)\\s+([-\\d,$a-z_ ]+)|(==|!=|<=|>=|<|>|&)\\s*(-?\\d+))?\\s*");

    enum Kind { INT, BYTES, STR, REPEAT, COUNT, FLAG, SLOTS, INDEXED, CALL, MASK, IF, SECTION_FLAG }

    static final class Node {
        Kind kind;
        int width;
        String name;
        List<Node> body = List.of();
        List<Node> other = List.of();
        int[] widths = new int[0];
        boolean repeatLast;
        int[] flags = new int[0];
        List<Term> terms = List.of();
    }

    static final class Term {
        boolean negate;
        String var;
        int divisor;
        String predicate;
        List<Object> items;
        String op;
        long number;
    }

    static final class Section {
        final String name;
        final int[] flags;
        final List<Node> body;

        Section(String name, int[] flags, List<Node> body) {
            this.name = name;
            this.flags = flags;
            this.body = body;
        }
    }

    static final class Span {
        final String name;
        final int start;
        final int end;
        final boolean read;

        Span(String name, int start, int end, boolean read) {
            this.name = name;
            this.start = start;
            this.end = end;
            this.read = read;
        }
    }

    static final class Bad extends RuntimeException {
        Bad(String message) {
            super(message);
        }
    }

    final List<Section> sections = new ArrayList<>();
    final Map<String, List<Node>> rules = new LinkedHashMap<>();
    final Map<String, long[][]> sets = new HashMap<>();
    final Map<String, IntPredicate> predicates = new HashMap<>();

    static CharDataGrammar load() throws IOException {
        return load(FILE);
    }

    static CharDataGrammar load(Path file) throws IOException {
        CharDataGrammar g = new CharDataGrammar();
        g.predicates.put("master", CharEncoder::needsMasterLevelV271);
        int lineNo = 0;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            lineNo++;
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] cols = line.split("\t");
            String name = cols[0];
            if (name.startsWith("$")) {
                g.sets.put(name, ranges(cols[1]));
                continue;
            }
            List<Node> body;
            try {
                body = new Parser(cols[2]).parse();
            } catch (RuntimeException e) {
                throw new IllegalStateException(file + ":" + lineNo + " " + name + ": " + e.getMessage(), e);
            }
            if (name.startsWith("@")) {
                g.rules.put(name.substring(1), body);
            } else {
                g.sections.add(new Section(name, flags(cols[1]), body));
            }
        }
        return g;
    }

    private static int[] flags(String text) {
        if (text.equals("-") || text.isEmpty()) {
            return null;
        }
        String[] parts = text.split("\\|");
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            out[i] = Integer.parseInt(parts[i].replace("F", ""));
        }
        return out;
    }

    private static long[] range(String part) {
        int dash = part.indexOf('-', 1);
        if (dash > 0) {
            return new long[]{Long.parseLong(part.substring(0, dash)), Long.parseLong(part.substring(dash + 1))};
        }
        long v = Long.parseLong(part);
        return new long[]{v, v};
    }

    private static long[][] ranges(String text) {
        String[] parts = text.replace(" ", "").split(",");
        long[][] out = new long[parts.length][];
        for (int i = 0; i < parts.length; i++) {
            out[i] = range(parts[i]);
        }
        return out;
    }

    private static final class Parser {
        private final String t;
        private int o;

        Parser(String text) {
            this.t = text;
        }

        List<Node> parse() {
            List<Node> nodes = seq();
            skipSpaces();
            if (o != t.length()) {
                throw new Bad("unexpected text at " + o);
            }
            return nodes;
        }

        private void skipSpaces() {
            while (o < t.length() && t.charAt(o) == ' ') {
                o++;
            }
        }

        private List<Node> seq() {
            List<Node> out = new ArrayList<>();
            while (true) {
                skipSpaces();
                if (o >= t.length() || t.charAt(o) == '}') {
                    return out;
                }
                out.add(node());
            }
        }

        private List<Node> block() {
            skipSpaces();
            expect('{');
            List<Node> body = seq();
            expect('}');
            return body;
        }

        private void expect(char c) {
            if (o >= t.length() || t.charAt(o) != c) {
                throw new Bad(c + " expected at " + o);
            }
            o++;
        }

        private List<Node> orElse() {
            if (t.startsWith(":{", o)) {
                o++;
                return block();
            }
            return List.of();
        }

        private int number() {
            Matcher m = NUMBER.matcher(t);
            if (!m.find(o) || m.start() != o) {
                throw new Bad("number expected at " + o);
            }
            o = m.end();
            return Integer.parseInt(m.group());
        }

        private Matcher at(Pattern p) {
            Matcher m = p.matcher(t);
            m.region(o, t.length());
            return m.lookingAt() ? m : null;
        }

        private Node node() {
            Node n = new Node();
            Matcher m = at(INT);
            if (m != null) {
                o = m.end();
                n.kind = Kind.INT;
                n.width = Integer.parseInt(m.group(1));
                n.name = m.group(2);
                return n;
            }
            char c = t.charAt(o);
            char next = o + 1 < t.length() ? t.charAt(o + 1) : ' ';
            if (c == 'B') {
                o++;
                n.kind = Kind.BYTES;
                n.width = number();
                return n;
            }
            if (c == 'S') {
                o++;
                n.kind = Kind.STR;
                return n;
            }
            if (c == '*') {
                o++;
                n.kind = Kind.REPEAT;
                n.width = number();
                n.body = block();
                return n;
            }
            if (c == 'n' && "124".indexOf(next) >= 0) {
                o += 2;
                n.kind = Kind.COUNT;
                n.width = next - '0';
                n.body = block();
                return n;
            }
            if (c == '?') {
                m = at(FLAG_NAME);
                o = m.end();
                n.kind = Kind.FLAG;
                n.name = m.group(1);
                n.body = block();
                n.other = orElse();
                return n;
            }
            if (c == 'z' && "12".indexOf(next) >= 0) {
                o += 2;
                n.kind = Kind.SLOTS;
                n.width = next - '0';
                n.body = block();
                return n;
            }
            if (c == 'm' && next == '4') {
                o += 2;
                n.kind = Kind.INDEXED;
                n.body = block();
                return n;
            }
            if (c == '@') {
                m = at(RULE);
                o = m.end();
                n.kind = Kind.CALL;
                n.name = m.group(1);
                return n;
            }
            if (c == 'k' && "48".indexOf(next) >= 0) {
                o += 2;
                expect('[');
                int end = t.indexOf(']', o);
                String[] parts = t.substring(o, end).split(",");
                o = end + 1;
                n.kind = Kind.MASK;
                n.width = next - '0';
                n.repeatLast = parts[parts.length - 1].endsWith("+");
                n.widths = new int[parts.length];
                for (int i = 0; i < parts.length; i++) {
                    n.widths[i] = Integer.parseInt(parts[i].replace("+", ""));
                }
                return n;
            }
            if (t.startsWith("if(", o)) {
                int end = t.indexOf(')', o);
                n.kind = Kind.IF;
                n.terms = terms(t.substring(o + 3, end));
                o = end + 1;
                n.body = block();
                n.other = orElse();
                return n;
            }
            m = at(SECTION_FLAG);
            if (m != null) {
                o = m.end();
                n.kind = Kind.SECTION_FLAG;
                n.flags = flags(m.group(1));
                n.body = block();
                n.other = orElse();
                return n;
            }
            throw new Bad("unknown token at " + o);
        }

        private static List<Term> terms(String text) {
            List<Term> out = new ArrayList<>();
            for (String part : text.split("\\|\\|")) {
                Matcher m = TERM.matcher(part);
                if (!m.matches()) {
                    throw new Bad("bad condition " + part);
                }
                Term term = new Term();
                term.negate = !m.group(1).isEmpty();
                term.var = m.group(2);
                term.divisor = m.group(3) == null ? 0 : Integer.parseInt(m.group(3));
                if ("is".equals(m.group(4))) {
                    term.predicate = m.group(5).trim();
                } else if ("in".equals(m.group(4))) {
                    term.items = new ArrayList<>();
                    for (String item : m.group(5).replace(" ", "").split(",")) {
                        term.items.add(item.startsWith("$") ? item : range(item));
                    }
                } else if (m.group(6) != null) {
                    term.op = m.group(6);
                    term.number = Long.parseLong(m.group(7));
                }
                out.add(term);
            }
            return out;
        }
    }

    final class Walk {
        final byte[] b;
        int o;
        byte[] mask;
        final Map<String, Long> vars = new HashMap<>();
        final List<Span> trace = new ArrayList<>();
        int items;

        Walk(byte[] data, int start) {
            this.b = data;
            this.o = start;
        }

        private void need(long n) {
            if (n < 0 || o + n > b.length) {
                throw new Bad("underrun at " + o + " (+" + n + " of " + b.length + ")");
            }
        }

        private long readInt(int width) {
            need(width);
            long v = 0;
            for (int i = 0; i < width; i++) {
                v |= (b[o + i] & 0xFFL) << (8 * i);
            }
            o += width;
            if (width < 8) {
                long sign = 1L << (8 * width - 1);
                v = (v ^ sign) - sign;
            }
            return v;
        }

        private boolean flagOn(int[] flags) {
            for (int f : flags) {
                if (mask[f] != 0) {
                    return true;
                }
            }
            return false;
        }

        private boolean test(List<Term> terms) {
            for (Term term : terms) {
                Long value = vars.get(term.var);
                if (value == null) {
                    throw new Bad("condition on " + term.var + " before it was read");
                }
                long x = term.divisor == 0 ? value : value / term.divisor;
                boolean r;
                if (term.predicate != null) {
                    r = predicates.get(term.predicate).test((int) x);
                } else if (term.items != null) {
                    r = false;
                    for (Object item : term.items) {
                        long[][] list = item instanceof String ? sets.get(item) : new long[][]{(long[]) item};
                        for (long[] range : list) {
                            r |= range[0] <= x && x <= range[1];
                        }
                    }
                } else if (term.op == null) {
                    r = x != 0;
                } else {
                    switch (term.op) {
                        case "&" -> r = (x & term.number) != 0;
                        case "==" -> r = x == term.number;
                        case "!=" -> r = x != term.number;
                        case "<" -> r = x < term.number;
                        case ">" -> r = x > term.number;
                        case "<=" -> r = x <= term.number;
                        default -> r = x >= term.number;
                    }
                }
                if (r != term.negate) {
                    return true;
                }
            }
            return false;
        }

        void run(List<Node> nodes) {
            for (Node n : nodes) {
                switch (n.kind) {
                    case INT -> {
                        long v = readInt(n.width);
                        if (n.name != null) {
                            vars.put(n.name, v);
                        }
                    }
                    case BYTES -> {
                        need(n.width);
                        o += n.width;
                    }
                    case STR -> {
                        long length = readInt(2);
                        need(length);
                        o += (int) length;
                    }
                    case REPEAT -> {
                        for (int i = 0; i < n.width; i++) {
                            run(n.body);
                        }
                    }
                    case COUNT -> {
                        int at = o;
                        long count = readInt(n.width);
                        if (count < 0 || count > b.length) {
                            throw new Bad("count " + count + " at " + at);
                        }
                        for (long i = 0; i < count; i++) {
                            run(n.body);
                        }
                    }
                    case FLAG -> {
                        int at = o;
                        long flag = readInt(1);
                        if (flag != 0 && flag != 1) {
                            throw new Bad("flag byte " + flag + " at " + at);
                        }
                        if (n.name != null) {
                            vars.put(n.name, flag);
                        }
                        run(flag != 0 ? n.body : n.other);
                    }
                    case SLOTS -> {
                        while (readInt(n.width) != 0) {
                            run(n.body);
                        }
                    }
                    case INDEXED -> {
                        while (readInt(4) != -1) {
                            run(n.body);
                        }
                    }
                    case CALL -> {
                        List<Node> rule = rules.get(n.name);
                        if (rule == null) {
                            throw new Bad("no rule @" + n.name);
                        }
                        if (n.name.equals("item")) {
                            items++;
                        }
                        run(rule);
                    }
                    case MASK -> {
                        int at = o;
                        long m = readInt(n.width);
                        for (int i = 0; i < 8 * n.width; i++) {
                            if ((m >>> i & 1) == 0) {
                                continue;
                            }
                            if (i >= n.widths.length && !n.repeatLast) {
                                throw new Bad("mask bit " + i + " at " + at + " has no width");
                            }
                            int w = n.widths[Math.min(i, n.widths.length - 1)];
                            need(w);
                            o += w;
                        }
                    }
                    case IF -> run(test(n.terms) ? n.body : n.other);
                    case SECTION_FLAG -> run(flagOn(n.flags) ? n.body : n.other);
                }
            }
        }

        void characterData() {
            need(MASK_BYTES);
            mask = java.util.Arrays.copyOfRange(b, o, o + MASK_BYTES);
            trace.add(new Span("mask", o, o + MASK_BYTES, true));
            o += MASK_BYTES;
            for (Section s : sections) {
                boolean on = s.flags == null || flagOn(s.flags);
                int at = o;
                if (on) {
                    try {
                        run(s.body);
                    } catch (Bad e) {
                        throw new Bad(s.name + ": " + e.getMessage());
                    }
                }
                trace.add(new Span(s.name, at, o, on));
            }
        }

        void setField() {
            run(rules.get("setfield_head"));
            trace.add(new Span("setfield_head", 0, o, true));
            characterData();
            int at = o;
            try {
                run(rules.get("setfield_tail"));
            } catch (Bad e) {
                throw new Bad("setfield_tail: " + e.getMessage());
            }
            trace.add(new Span("setfield_tail", at, o, true));
            end();
        }

        void end() {
            if (o != b.length) {
                throw new Bad("leftover " + (b.length - o) + " bytes (at " + o + " of " + b.length + ")");
            }
        }

        Span span(String name) {
            for (Span s : trace) {
                if (s.name.equals(name)) {
                    return s;
                }
            }
            throw new IllegalArgumentException(name);
        }
    }

    Walk walk(byte[] data) {
        return new Walk(data, 0);
    }

    void readRule(String rule, byte[] data) {
        Walk walk = new Walk(data, 0);
        walk.run(rules.get(rule));
        walk.end();
    }
}

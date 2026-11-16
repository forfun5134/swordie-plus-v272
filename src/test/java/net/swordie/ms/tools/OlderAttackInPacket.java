package net.swordie.ms.tools;

import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.user.AttackHandler;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * An attack request of client build 271.5 read by the build 272 attack reader, for the harnesses that replay 271.5 logs:
 * the fields build 272 added read as zero without taking bytes, and the two per-mob actions build 272 widened to ints
 * take the one byte 271.5 sent. The reads are found by their lines in AttackHandler.java, so the harness must run from
 * the checkout root.
 */
public final class OlderAttackInPacket extends InPacket {

    private static final Path READER_SOURCE = Path.of("src", "main", "java", "net", "swordie", "ms", "handlers", "user",
            "AttackHandler.java");
    private static final Pattern ADDED_FIELD = Pattern.compile("inPacket\\.decode(Int\\(\\)|Arr\\(\\d+\\)); // 272: ");
    private static final Pattern WIDENED_FIELD = Pattern.compile(
            "mai\\.(hitAction|forceActionAndLeft) = inPacket\\.decodeInt\\(\\);");
    private static final int ADDED_FIELDS = 3;
    private static final int WIDENED_FIELDS = 4;
    private static final Set<Integer> ADDED_LINES = new HashSet<>();
    private static final Set<Integer> WIDENED_LINES = new HashSet<>();
    private static final StackWalker WALKER = StackWalker.getInstance();

    static {
        try {
            List<String> lines = Files.readAllLines(READER_SOURCE);
            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i);
                if (WIDENED_FIELD.matcher(line).find()) {
                    WIDENED_LINES.add(i + 1);
                } else if (ADDED_FIELD.matcher(line).find()) {
                    ADDED_LINES.add(i + 1);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + READER_SOURCE.toAbsolutePath(), e);
        }
        if (ADDED_LINES.size() != ADDED_FIELDS || WIDENED_LINES.size() != WIDENED_FIELDS) {
            throw new IllegalStateException("the build 272 reads of AttackHandler moved: added " + ADDED_LINES
                    + ", widened " + WIDENED_LINES);
        }
    }

    public OlderAttackInPacket(byte[] data) {
        super(data);
    }

    private static int readerLine() {
        return WALKER.walk(frames -> frames
                .filter(f -> f.getClassName().equals(AttackHandler.class.getName()))
                .findFirst()
                .map(StackWalker.StackFrame::getLineNumber)
                .orElse(0));
    }

    @Override
    public int decodeInt() {
        int line = readerLine();
        if (ADDED_LINES.contains(line)) {
            return 0;
        }
        if (WIDENED_LINES.contains(line)) {
            return decodeByte();
        }
        return super.decodeInt();
    }

    @Override
    public byte[] decodeArr(int amount) {
        if (ADDED_LINES.contains(readerLine())) {
            return new byte[amount];
        }
        return super.decodeArr(amount);
    }
}

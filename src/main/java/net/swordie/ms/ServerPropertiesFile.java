package net.swordie.ms;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Changes single keys in server.properties and keeps everything else as written: other lines, comments, their order
 * and the file's line ends. The file is read and written as ISO-8859-1, as {@link Properties#load} reads it.
 */
public final class ServerPropertiesFile {

    static final String BACKUP_SUFFIX = ".bak-launcher";
    private static final String CRLF = "\r\n";

    private ServerPropertiesFile() {
    }

    /** @return the file's values, or none when it doesn't exist */
    public static Properties read(Path file) throws IOException {
        Properties props = new Properties();
        if (Files.isRegularFile(file)) {
            props.load(new StringReader(Files.readString(file, StandardCharsets.ISO_8859_1)));
        }
        return props;
    }

    /**
     * Writes the changes (a null value removes the key's line) through a temp file and a move; the first write keeps
     * the old file as server.properties.bak-launcher.
     */
    public static synchronized void write(Path file, Map<String, String> changes) throws IOException {
        String old = Files.isRegularFile(file) ? Files.readString(file, StandardCharsets.ISO_8859_1) : "";
        String text = apply(old, changes);
        if (text.equals(old)) {
            return;
        }
        Path backup = file.resolveSibling(file.getFileName() + BACKUP_SUFFIX);
        if (Files.isRegularFile(file) && !Files.exists(backup)) {
            Files.copy(file, backup);
        }
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.writeString(tmp, text, StandardCharsets.ISO_8859_1);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException e) {
            try {
                Files.deleteIfExists(tmp);
            } catch (IOException d) {
                e.addSuppressed(d);
            }
            throw e;
        }
    }

    /** @return the text with each changed key's line replaced in place, removed (null), or added at the end */
    static String apply(String text, Map<String, String> changes) {
        String eol = text.contains(CRLF) ? CRLF : text.contains("\n") ? "\n" : CRLF;
        List<String> lines = splitKeepingEnds(text);
        Set<String> written = new LinkedHashSet<>();
        StringBuilder out = new StringBuilder(text.length() + 64);
        boolean continued = false;
        boolean dropping = false;
        for (String line : lines) {
            String body = stripEnd(line);
            if (continued) {
                continued = endsInContinuation(body);
                if (!dropping) {
                    out.append(line);
                }
                continue;
            }
            dropping = false;
            String key = keyOf(body);
            continued = endsInContinuation(body);
            if (key != null && changes.containsKey(key)) {
                dropping = true;
                String value = changes.get(key);
                if (value != null && written.add(key)) {
                    out.append(entry(key, value)).append(line, body.length(), line.length());
                }
                continue;
            }
            out.append(line);
        }
        Map<String, String> added = new LinkedHashMap<>();
        changes.forEach((k, v) -> {
            if (v != null && !written.contains(k)) {
                added.put(k, v);
            }
        });
        if (!added.isEmpty()) {
            if (out.length() > 0 && out.charAt(out.length() - 1) != '\n') {
                out.append(eol);
            }
            added.forEach((k, v) -> out.append(entry(k, v)).append(eol));
        }
        return out.toString();
    }

    private static List<String> splitKeepingEnds(String text) {
        List<String> lines = new ArrayList<>();
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                lines.add(text.substring(start, i + 1));
                start = i + 1;
            }
        }
        if (start < text.length()) {
            lines.add(text.substring(start));
        }
        return lines;
    }

    private static String stripEnd(String line) {
        int end = line.length();
        while (end > 0 && (line.charAt(end - 1) == '\n' || line.charAt(end - 1) == '\r')) {
            end--;
        }
        return line.substring(0, end);
    }

    private static boolean endsInContinuation(String body) {
        int slashes = 0;
        for (int i = body.length() - 1; i >= 0 && body.charAt(i) == '\\'; i--) {
            slashes++;
        }
        return slashes % 2 == 1 && keyOrComment(body);
    }

    private static boolean keyOrComment(String body) {
        String s = body.stripLeading();
        return !s.startsWith("#") && !s.startsWith("!");
    }

    /** @return the key a property line sets, or null for a comment or blank line */
    static String keyOf(String body) {
        String s = body.stripLeading();
        if (s.isEmpty() || s.startsWith("#") || s.startsWith("!")) {
            return null;
        }
        StringBuilder key = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                key.append(s.charAt(++i));
            } else if (c == '=' || c == ':' || Character.isWhitespace(c)) {
                break;
            } else {
                key.append(c);
            }
        }
        return key.toString();
    }

    /** @return key=value with the value escaped so {@link Properties#load} reads it back as given */
    static String entry(String key, String value) {
        StringBuilder sb = new StringBuilder(key).append('=');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\') {
                sb.append("\\\\");
            } else if (c == ' ' && i == 0) {
                sb.append("\\ ");
            } else if (c < ' ' || c > '~') {
                sb.append(String.format("\\u%04x", (int) c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}

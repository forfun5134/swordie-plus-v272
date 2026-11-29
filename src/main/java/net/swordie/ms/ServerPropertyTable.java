package net.swordie.ms;

import net.swordie.ms.loaders.DataTable;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** The server.properties settings a server owner may change from the launcher (resources/data/server-properties.tsv). */
public final class ServerPropertyTable {

    public static final String TABLE = "server-properties";

    public enum Type {
        BOOL, INT, LONG, TEXT, URL, LIST, CHOICE;

        static Type of(String cell) {
            return valueOf(cell.trim().toUpperCase(Locale.ROOT));
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public record Setting(String key, Type type, List<String> choices, String section, boolean simple,
                          boolean restart, String label, String description) {

        /**
         * @return the value as it is written to the file
         * @throws IllegalArgumentException with a message naming the key when the value doesn't fit the type
         */
        public String normalize(String value) {
            if (value.chars().anyMatch(c -> c < ' ')) {
                throw new IllegalArgumentException(key + ": the value must be one line of text.");
            }
            String v = value.trim();
            switch (type) {
                case BOOL -> {
                    if (!v.equalsIgnoreCase("true") && !v.equalsIgnoreCase("false")) {
                        throw new IllegalArgumentException(key + " is true or false.");
                    }
                    return v.toLowerCase(Locale.ROOT);
                }
                case INT -> {
                    try {
                        return String.valueOf(Integer.parseInt(v));
                    } catch (NumberFormatException e) {
                        throw new IllegalArgumentException(key + " is a whole number.");
                    }
                }
                case LONG -> {
                    try {
                        return String.valueOf(Long.parseLong(v));
                    } catch (NumberFormatException e) {
                        throw new IllegalArgumentException(key + " is a whole number.");
                    }
                }
                case CHOICE -> {
                    if (!choices.contains(v)) {
                        throw new IllegalArgumentException(key + " is one of " + String.join(", ", choices) + ".");
                    }
                    return v;
                }
                case URL -> {
                    return httpUrl(v);
                }
                case LIST -> {
                    return Arrays.stream(v.split(",")).map(String::trim).filter(s -> !s.isEmpty())
                            .collect(Collectors.joining(","));
                }
                default -> {
                    return v;
                }
            }
        }

        private String httpUrl(String v) {
            String refusal = key + " is a web address starting with http:// or https://.";
            URI uri;
            try {
                uri = new URI(v);
            } catch (URISyntaxException e) {
                throw new IllegalArgumentException(refusal, e);
            }
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            if ((scheme.equals("http") || scheme.equals("https")) && uri.getHost() != null
                    && uri.getRawUserInfo() == null) {
                return v;
            }
            throw new IllegalArgumentException(refusal);
        }
    }

    private static final Supplier<Map<String, Setting>> SETTINGS = DataTable.cached(TABLE, ServerPropertyTable::build);

    private ServerPropertyTable() {
    }

    /** @return every setting by key, in the table's order */
    public static Map<String, Setting> settings() {
        return SETTINGS.get();
    }

    static Map<String, Setting> build(DataTable table) {
        Map<String, Setting> res = new LinkedHashMap<>();
        for (DataTable.Row row : table.rows()) {
            String choices = row.str("choices").trim();
            Setting s = new Setting(row.str("key").trim(), Type.of(row.str("type")),
                    choices.isEmpty() ? List.of() : Arrays.stream(choices.split(",")).map(String::trim).toList(),
                    row.str("section").trim(), row.b("simple"), row.b("restart"), row.str("label").trim(),
                    row.str("description").trim());
            if (res.put(s.key(), s) != null) {
                throw new IllegalArgumentException(TABLE + ": " + s.key() + " is listed twice (line " + row.line() + ")");
            }
        }
        return res;
    }
}

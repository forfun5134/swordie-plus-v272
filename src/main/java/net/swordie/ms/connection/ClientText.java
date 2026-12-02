package net.swordie.ms.connection;

import net.swordie.ms.ServerSettings;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.nio.charset.CharsetEncoder;
import java.util.Map;

/**
 * Text bytes as the client reads and writes them, in the code page set by text.codePage.
 * Windows-1252 (the default) is one byte per character; bytes 1252 leaves undefined (0x81, 0x8D, 0x8F, 0x90, 0x9D)
 * map to U+0080+n so every byte survives a round trip. Any other code page (GBK, Big5, MS949...) goes through
 * the Java charset, and lengths on the wire are byte counts.
 */
public final class ClientText {
    private static final Logger log = LogManager.getLogger(ClientText.class);

    private static final char[] HIGH = {
            '€', '\u0081', '‚', 'ƒ', '„', '…', '†', '‡',
            'ˆ', '‰', 'Š', '‹', 'Œ', '\u008D', 'Ž', '\u008F',
            '\u0090', '‘', '’', '“', '”', '•', '–', '—',
            '˜', '™', 'š', '›', 'œ', '\u009D', 'ž', 'Ÿ',
    };
    /** The first character past Latin-1, so past one byte of its own. */
    private static final char PAST_LATIN1 = 'Ā';
    private static final String WESTERN = "windows-1252";
    private static final Map<String, String> BY_NUMBER = Map.of(
            "1252", WESTERN,
            "936", "GBK",
            "950", "x-windows-950",
            "949", "x-windows-949",
            "932", "windows-31j",
            "65001", "UTF-8");

    private static volatile Charset wide = charsetFor(ServerSettings.getString("text.codePage", WESTERN));

    private ClientText() {
    }

    /** Switches the code page, by Java charset name (GBK, Big5, MS949...) or Windows number (936). */
    public static void setCodePage(String name) {
        wide = charsetFor(name);
    }

    public static String codePage() {
        Charset c = wide;
        return c == null ? WESTERN : c.name();
    }

    private static Charset charsetFor(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String key = BY_NUMBER.getOrDefault(name.trim(), name.trim());
        try {
            Charset c = Charset.forName(key);
            return c.name().equalsIgnoreCase(WESTERN) ? null : c;
        } catch (IllegalArgumentException e) {
            log.error("text.codePage: " + name + " is not a code page Java knows; using " + WESTERN);
            return null;
        }
    }

    public static char decode(byte b) {
        int v = b & 0xFF;
        return v >= 0x80 && v < 0xA0 ? HIGH[v - 0x80] : (char) v;
    }

    public static byte encode(char c) {
        if (c < PAST_LATIN1) {
            return (byte) c;
        }
        if (c >= 0xFF80) {
            // older decoding sign-extended each byte (0xB3 -> U+FFB3); scripts still carry raw bytes that way
            return (byte) c;
        }
        for (int i = 0; i < HIGH.length; i++) {
            if (HIGH[i] == c) {
                return (byte) (0x80 + i);
            }
        }
        return '?';
    }

    public static byte[] bytes(String s) {
        return bytes(s, Integer.MAX_VALUE);
    }

    /** At most max bytes of s; a character that does not fit whole is left out, with everything after it. */
    public static byte[] bytes(String s, int max) {
        if (s == null || s.isEmpty() || max <= 0) {
            return new byte[0];
        }
        Charset c = wide;
        if (c == null) {
            int n = Math.min(s.length(), max);
            byte[] out = new byte[n];
            for (int i = 0; i < n; i++) {
                out[i] = encode(s.charAt(i));
            }
            return out;
        }
        byte[] all = s.getBytes(c);
        if (all.length <= max) {
            return all;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream(max);
        for (int i = 0; i < s.length(); ) {
            int end = i + Character.charCount(s.codePointAt(i));
            byte[] one = s.substring(i, end).getBytes(c);
            if (out.size() + one.length > max) {
                break;
            }
            out.writeBytes(one);
            i = end;
        }
        return out.toByteArray();
    }

    public static String string(byte[] b) {
        Charset c = wide;
        if (c != null) {
            return new String(b, c);
        }
        char[] chars = new char[b.length];
        for (int i = 0; i < b.length; i++) {
            chars[i] = decode(b[i]);
        }
        return String.valueOf(chars);
    }

    /** s, or its longest start that fits in max bytes, cut at a whole character. */
    public static String cut(String s, int max) {
        return byteLength(s) <= max ? s : string(bytes(s, max));
    }

    /** How many bytes s takes on the wire. */
    public static int byteLength(String s) {
        if (s == null) {
            return 0;
        }
        Charset c = wide;
        return c == null ? s.length() : s.getBytes(c).length;
    }

    /** @return true if every character is one a player can type and the client can draw */
    public static boolean isPrintable(String s) {
        if (s == null) {
            return false;
        }
        Charset page = wide;
        if (page != null) {
            CharsetEncoder enc = page.newEncoder();
            return s.codePoints().allMatch(cp -> !Character.isISOControl(cp) && Character.isDefined(cp)
                    && Character.getType(cp) != Character.SURROGATE && enc.canEncode(Character.toString(cp)));
        }
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x20 && c < 0x7F || c >= 0xA0 && c <= 0xFF) {
                continue;
            }
            // the bytes 1252 leaves undefined are lead bytes of other code pages' text, e.g. a translated emoticon name
            if (!isHigh(c)) {
                return false;
            }
        }
        return true;
    }

    /** Letters and digits only, as names need: A-Z, a-z and 0-9 on 1252, any letter the code page has otherwise. */
    public static boolean isNameText(String s) {
        if (s == null || s.isEmpty()) {
            return false;
        }
        Charset c = wide;
        if (c == null) {
            return s.chars().allMatch(ch -> ch >= 'a' && ch <= 'z' || ch >= 'A' && ch <= 'Z' || ch >= '0' && ch <= '9');
        }
        CharsetEncoder enc = c.newEncoder();
        return s.codePoints().allMatch(cp -> Character.isLetterOrDigit(cp) && enc.canEncode(Character.toString(cp)));
    }

    private static boolean isHigh(char c) {
        for (char h : HIGH) {
            if (h == c) {
                return true;
            }
        }
        return false;
    }
}

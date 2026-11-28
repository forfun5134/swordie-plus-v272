package net.swordie.ms.loaders;

import java.util.regex.Pattern;

/**
 * Turns an item description from String.wz into plain text. The client marks spans with {@code #} and colours with
 * {@code #c}, {@code #k} and a few more letters; a block between {@code #tsvBegin} and {@code #tsvEnd} is a value the
 * client fills in.
 */
public final class ItemDescText {
    private static final String BREAK = "\n";
    private static final Pattern CLIENT_VALUE = Pattern.compile("#tsvBegin.*?#tsvEnd", Pattern.DOTALL);
    private static final Pattern WRITTEN_OUT_BREAK = Pattern.compile("(\\r)?\\n");
    private static final Pattern REAL_BREAK = Pattern.compile("\r\n|\r");
    private static final Pattern COLOUR = Pattern.compile("#[ck]");
    // a colour letter that is followed at once by a capital, a digit, a space or the closing mark; "#buffs#" is a span
    private static final Pattern COLOUR_BEFORE_CAPITAL = Pattern.compile("#[bgrd](?=[A-Z0-9 #])");
    private static final Pattern TRAILING_NORMAL = Pattern.compile("#n(?![A-Za-z])");
    private static final Pattern MARK = Pattern.compile("#");
    private static final Pattern BREAK_RUN = Pattern.compile("\n{3,}");
    private static final String TWO_BREAKS = "\n\n";

    private ItemDescText() {
    }

    public static String plain(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String text = CLIENT_VALUE.matcher(raw).replaceAll("");
        text = WRITTEN_OUT_BREAK.matcher(text).replaceAll(BREAK);
        text = REAL_BREAK.matcher(text).replaceAll(BREAK);
        text = COLOUR.matcher(text).replaceAll("");
        text = COLOUR_BEFORE_CAPITAL.matcher(text).replaceAll("");
        text = TRAILING_NORMAL.matcher(text).replaceAll("");
        text = MARK.matcher(text).replaceAll("");
        text = BREAK_RUN.matcher(text).replaceAll(TWO_BREAKS);
        return text.trim();
    }
}

package net.swordie.ms.loaders

/**
 * Turns an item description from String.wz into plain text. The client marks spans with `#` and colours with `#c`,
 * `#k` and a few more letters; a block between `#tsvBegin` and `#tsvEnd` is a value the client fills in.
 */
object ItemDescText {

    private const val BREAK = "\n"
    private val CLIENT_VALUE = Regex("#tsvBegin.*?#tsvEnd", RegexOption.DOT_MATCHES_ALL)
    private val WRITTEN_OUT_BREAK = Regex("(\\\\r)?\\\\n")
    private val REAL_BREAK = Regex("\\r\\n|\\r")
    private val COLOUR = Regex("#[ck]")

    // a colour letter that is followed at once by a capital, a digit, a space or the closing mark; "#buffs#" is a span
    private val COLOUR_BEFORE_CAPITAL = Regex("#[bgrd](?=[A-Z0-9 #])")
    private val TRAILING_NORMAL = Regex("#n(?![A-Za-z])")
    private val MARK = Regex("#")
    private val BREAK_RUN = Regex("\\n{3,}")
    private const val TWO_BREAKS = "\n\n"

    @JvmStatic
    fun plain(raw: String?): String {
        if (raw.isNullOrEmpty()) {
            return ""
        }
        var text = CLIENT_VALUE.replace(raw, "")
        text = WRITTEN_OUT_BREAK.replace(text, BREAK)
        text = REAL_BREAK.replace(text, BREAK)
        text = COLOUR.replace(text, "")
        text = COLOUR_BEFORE_CAPITAL.replace(text, "")
        text = TRAILING_NORMAL.replace(text, "")
        text = MARK.replace(text, "")
        text = BREAK_RUN.replace(text, TWO_BREAKS)
        return text.trim()
    }
}

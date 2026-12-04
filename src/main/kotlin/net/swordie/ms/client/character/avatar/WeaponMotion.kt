package net.swordie.ms.client.character.avatar

import net.swordie.ms.client.character.Char

/**
 * The cash weapon motion picked in the Decoration Inventory (0 default, 1 one-handed, 2 two-handed, 3 gun; client
 * 0x141ea2c30). The client keeps it in quest-ex 27042 `use=N` and builds its own look from that record (0x14079cf20);
 * other players read it from the look (+0x473).
 */
object WeaponMotion {

    @JvmField
    val QUEST_EX: Int = 27042

    private const val KEY = "use"
    private const val MAX = 3

    @JvmStatic
    fun isValid(motion: Int): Boolean = motion in 0..MAX

    @JvmStatic
    fun recordValue(motion: Int): String = "$KEY=$motion"

    @JvmStatic
    fun of(chr: Char): Int {
        val questManager = chr.getQuestManager()
        val quest = if (questManager == null) null else questManager.getQuestById(QUEST_EX)
        val value = if (quest == null) null else quest.getProperty(KEY)
        if (value == null) {
            return 0
        }
        // a record that is not a number at all reads as the default rather than throwing
        return value.trim().toIntOrNull()?.takeIf { isValid(it) } ?: 0
    }

    @JvmStatic
    fun refreshLook(chr: Char) {
        chr.getAvatarData().getAvatarLook().setWeaponMotion(of(chr))
    }
}

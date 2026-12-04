package net.swordie.ms.client.character.items

/**
 * A Unicube line the player hasn't kept or reverted yet. The new line is already on the item; a revert puts the old
 * one back while the line still holds the rolled one.
 *
 * @param equip  the item
 * @param bonus  a Bonus Unicube (the bonus potential's lines)
 * @param line   the line that was rolled (0-2)
 * @param old    the line's option before the roll
 * @param rolled the option the roll put there
 */
@JvmRecord
data class UnicubeRoll(val equip: Equip?, val bonus: Boolean, val line: Int, val old: Int, val rolled: Int)

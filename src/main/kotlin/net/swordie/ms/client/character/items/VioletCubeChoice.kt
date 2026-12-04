package net.swordie.ms.client.character.items

/**
 * A Violet Cube roll waiting for the player's pick: the item, its new (hidden) rank, how many lines it keeps and the
 * lines to pick from.
 */
@JvmRecord
data class VioletCubeChoice(val equip: Equip?, val hiddenGrade: Short, val lines: Int, val options: List<Int>)

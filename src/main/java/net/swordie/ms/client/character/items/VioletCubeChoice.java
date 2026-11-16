package net.swordie.ms.client.character.items;

import java.util.List;

/**
 * A Violet Cube roll waiting for the player's pick: the item, its new (hidden) rank, how many lines it keeps and the
 * lines to pick from.
 */
public record VioletCubeChoice(Equip equip, short hiddenGrade, int lines, List<Integer> options) {
}

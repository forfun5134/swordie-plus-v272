package net.swordie.ms.world.field.bosses.gollux

/** How far a Gollux mini-map room has been cleared, as the mini map's string value. */
enum class GolluxMiniMapFieldClearType(private val v: String) {
    Unvisited("0"),
    Attacked("1"),
    Defeated("2"),
    Visited("3");

    fun getVal(): String = v
}

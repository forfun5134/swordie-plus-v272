package net.swordie.ms.world.registry

import net.swordie.ms.enums.WorldId

/**
 * The world names a new world can have: the world numbers the v271 client lists at world select with their own icon
 * and label, each once. The client draws a button from its own data for the number and ignores the name the server
 * sends, so a world is named by the client's label. 49 and 51 are left out: they show 48's and 50's labels. 272 adds
 * Scania (19) and Hyperion (70).
 */
object WorldNames {

    /** @param label what the world-select button shows */
    /** @param name  what the server sends (WORLD_INFORMATION); the same as the label unless the official name differs */
    private enum class Offered(private val world: WorldId, private val labelText: String, private val serverNameText: String) {
        BERA(WorldId.Bera, "Bera", "Bera"),
        SCANIA(WorldId.Scania2, "Scania", "Scania"),
        LUNA(WorldId.LunaEU, "Luna", "Luna"),
        QUANAH(WorldId.Quanah, "Quanah", "Quanah"),
        KRONOS(WorldId.Kronos, "Kronos", "Kronos"),
        SOLIS(WorldId.Euboot, "Solis", "Solis"),
        CHALLENGER_INTERACTIVE(WorldId.Burning, "Challenger-Interactive", "Burning"),
        YETI_X_PINK_BEAN(WorldId.ArcaneKR, "Yeti x Pink Bean", "Yeti x Pink Bean"),
        CHALLENGER_HEROIC(WorldId.Challenger, "Challenger-Heroic", "Challenger"),
        HYPERION(WorldId.Hyperion, "Hyperion", "Hyperion");

        /** @return the label the client shows for this world number */
        fun label(): String = labelText

        fun serverName(): String = serverNameText

        fun world(): WorldId = world
    }

    /** @return every name a world can have, in world number order */
    @JvmStatic
    fun offered(): List<WorldId> = Offered.entries.map { it.world() }

    /** @return the label the client shows for this world number, or null when it isn't offered */
    @JvmStatic
    fun label(worldId: Int): String? =
        Offered.entries.firstOrNull { it.world().getVal() == worldId }?.label()

    /**
     * @return the name a new world of this number gets and the client is sent (WORLD_INFORMATION, shown at character
     * select): GMS v272 sends "Burning" for 48 and "Challenger" for 52; null when not offered
     */
    @JvmStatic
    fun serverName(worldId: Int): String? =
        Offered.entries.firstOrNull { it.world().getVal() == worldId }?.serverName()

    /** @return the offered names no record uses; a deleted record frees its name */
    @JvmStatic
    fun available(records: Collection<WorldRecord>): List<WorldId> {
        val used = records.filter { !it.deleted }.map { it.worldId }.toSet()
        return offered().filter { world -> world.getVal() !in used }
    }
}

package net.swordie.ms.world.registry

import net.swordie.ms.world.WorldConfig
import net.swordie.ms.world.WorldType
import java.time.Instant
import java.util.Objects

/**
 * One world of the server, as the registry keeps it.
 *
 * @param open           whether the next start opens the world to players
 * @param firstOpenedAt  when a start first opened it; null: never launched
 * @param hadCharacter   a character was made there once; never cleared
 * @param pendingType    a type change saved while the world was live, for the next start; null when none
 * @param typeUnverified the import found accounts but no file, so the type is a guess that stays editable
 * @param revision       raised by each change, for refusing a stale edit
 */
@JvmRecord
data class WorldRecord(
    val worldId: Int,
    val name: String,
    val type: WorldType,
    val channels: Int,
    val open: Boolean,
    val firstOpenedAt: Instant?,
    val hadCharacter: Boolean,
    val pendingType: WorldType?,
    val typeUnverified: Boolean,
    val deleted: Boolean,
    val revision: Long,
) {

    init {
        Objects.requireNonNull(name, "name")
        Objects.requireNonNull(type, "type")
    }

    fun everOpened(): Boolean = firstOpenedAt != null

    /** @return the record as a world file would describe it, enabled when it is open */
    fun descriptor(): WorldConfig.Descriptor =
        WorldConfig.Descriptor(worldId, name, type, open, channels)
}

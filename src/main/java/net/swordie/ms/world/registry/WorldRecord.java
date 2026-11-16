package net.swordie.ms.world.registry;

import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.WorldType;

import java.time.Instant;
import java.util.Objects;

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
public record WorldRecord(int worldId, String name, WorldType type, int channels, boolean open, Instant firstOpenedAt,
                          boolean hadCharacter, WorldType pendingType, boolean typeUnverified, boolean deleted,
                          long revision) {

    public WorldRecord {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(type, "type");
    }

    public boolean everOpened() {
        return firstOpenedAt != null;
    }

    /** @return the record as a world file would describe it, enabled when it is open */
    public WorldConfig.Descriptor descriptor() {
        return new WorldConfig.Descriptor(worldId, name, type, open, channels);
    }
}

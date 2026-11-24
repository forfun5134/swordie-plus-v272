package net.swordie.ms.client.character.hexa;

import net.swordie.ms.connection.db.TrackedObject;

import java.util.Arrays;
import java.util.Objects;

/**
 * A HEXA Stat node: three stat types (main + two additional, type ids 0-6, -1 = none) and their levels, in the main
 * slot (the one enhanced, reset and changed) and in the sub slot a save copies it to. The slot in use gives the stats.
 */
public class HexaStat extends TrackedObject {

    public static final int MAIN_SLOT = 0;
    public static final int SUB_SLOT = 1;

    private long id;
    private int coreId;
    private final int[] types = {-1, -1, -1};
    private final int[] levels = new int[3];
    private final int[] subTypes = {-1, -1, -1};
    private final int[] subLevels = new int[3];
    private boolean subSaved;
    private int usingSlot = MAIN_SLOT;

    public HexaStat() {
    }

    public HexaStat(int coreId) {
        this.coreId = coreId;
    }

    public int getTotalLevel() {
        return levels[0] + levels[1] + levels[2];
    }

    @Override
    public int getTransactionalHash() {
        return Objects.hash(coreId, Arrays.hashCode(types), Arrays.hashCode(levels), Arrays.hashCode(subTypes),
                Arrays.hashCode(subLevels), subSaved, usingSlot);
    }

    /** The main slot's lines become the sub slot's */
    public void saveToSubSlot() {
        System.arraycopy(types, 0, subTypes, 0, 3);
        System.arraycopy(levels, 0, subLevels, 0, 3);
        subSaved = true;
    }

    /** @return whether the slot can be used: the main one always, the sub one once saved */
    public boolean canUse(int slot) {
        return slot == MAIN_SLOT || slot == SUB_SLOT && subSaved;
    }

    /** The type of a line of the slot in use */
    public int getActiveType(int index) {
        return usingSlot == SUB_SLOT ? subTypes[index] : types[index];
    }

    /** The level of a line of the slot in use */
    public int getActiveLevel(int index) {
        return usingSlot == SUB_SLOT ? subLevels[index] : levels[index];
    }

    @Override
    public long getId() {
        return id;
    }

    @Override
    public void setId(long id) {
        this.id = id;
    }

    public int getCoreId() {
        return coreId;
    }

    public void setCoreId(int coreId) {
        this.coreId = coreId;
    }

    public int getType(int index) {
        return types[index];
    }

    public void setType(int index, int type) {
        types[index] = type;
    }

    public int getLevel(int index) {
        return levels[index];
    }

    public void setLevel(int index, int level) {
        levels[index] = level;
    }

    public int getSubType(int index) {
        return subTypes[index];
    }

    public void setSubType(int index, int type) {
        subTypes[index] = type;
    }

    public int getSubLevel(int index) {
        return subLevels[index];
    }

    public void setSubLevel(int index, int level) {
        subLevels[index] = level;
    }

    public boolean isSubSaved() {
        return subSaved;
    }

    public void setSubSaved(boolean subSaved) {
        this.subSaved = subSaved;
    }

    public int getUsingSlot() {
        return usingSlot;
    }

    public void setUsingSlot(int usingSlot) {
        this.usingSlot = usingSlot;
    }
}

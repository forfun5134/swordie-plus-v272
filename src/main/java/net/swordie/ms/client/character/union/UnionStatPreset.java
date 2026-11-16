package net.swordie.ms.client.character.union;

import net.swordie.ms.connection.OutPacket;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** One Legion stat preset: a level for each Legion stat (1 Legion Point a level) and its name. */
public class UnionStatPreset {

    /** The client reads and sends 16 levels per preset (0x1410ca890, 0x1410ca840). */
    public static final int STAT_COUNT = 16;
    /** UI.wz UIMapleUnion.img mapleUnion/presetNameEdit/edit:presetName maxlen. */
    public static final int MAX_NAME_LENGTH = 16;

    private final byte[] levels = new byte[STAT_COUNT];
    private String name = "";

    public int getLevel(int stat) {
        return stat >= 0 && stat < STAT_COUNT ? levels[stat] & 0xFF : 0;
    }

    public byte[] getLevels() {
        return levels.clone();
    }

    public void setLevels(byte[] newLevels) {
        Arrays.fill(levels, (byte) 0);
        if (newLevels != null) {
            System.arraycopy(newLevels, 0, levels, 0, Math.min(STAT_COUNT, newLevels.length));
        }
    }

    public void clear() {
        Arrays.fill(levels, (byte) 0);
    }

    public int getPointsUsed() {
        int sum = 0;
        for (int stat = 0; stat < STAT_COUNT; stat++) {
            sum += getLevel(stat);
        }
        return sum;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name == null ? "" : name;
    }

    public void encodeLevels(OutPacket outPacket) {
        outPacket.encodeArr(levels);
    }

    public List<Integer> levelList() {
        List<Integer> list = new ArrayList<>(STAT_COUNT);
        for (int stat = 0; stat < STAT_COUNT; stat++) {
            list.add(getLevel(stat));
        }
        return list;
    }

    public void setLevelList(List<Integer> list) {
        clear();
        if (list != null) {
            for (int stat = 0; stat < Math.min(STAT_COUNT, list.size()); stat++) {
                levels[stat] = (byte) Math.max(0, Math.min(0xFF, list.get(stat)));
            }
        }
    }
}

package net.swordie.ms.client.soulcollection;

import net.swordie.ms.connection.Encodable;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.loaders.SoulCollectionData;

/**
 * Created on 02/07/2021.
 *
 * @author Asura
 */
public class SoulCollectionEntry implements Encodable {
    private int id;
    private int boss;
    private int flag;

    public SoulCollectionEntry() {
    }

    /** @param boss the book's page (SoulCollectionData) */
    public SoulCollectionEntry(int boss, int flag) {
        this.boss = boss;
        this.flag = flag;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getBoss() {
        return boss;
    }

    public void setBoss(int boss) {
        this.boss = boss;
    }

    public int getFlag() {
        return flag;
    }

    public void setFlag(int flag) {
        this.flag = flag;
    }

    /** @return true once every soul of the page is in */
    public boolean isComplete() {
        int slots = SoulCollectionData.getSlotCount(getBoss());
        int all = (1 << slots) - 1;
        return slots > 0 && (getFlag() & all) == all;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(getBoss());
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof SoulCollectionEntry other && other.getBoss() == getBoss();
    }

    @Override
    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(getBoss());
        outPacket.encodeInt(getFlag());
    }
}

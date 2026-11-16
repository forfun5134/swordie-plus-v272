package net.swordie.ms.loaders.containerclasses.mobcollection;

public class MobCollectionMob {
    /** mobCollection.img mob "type": a normal monster, an elite one, and the "Monster Collection" filler slot. */
    public static final int TYPE_NORMAL = 0, TYPE_ELITE = 2, TYPE_PLACEHOLDER = 8;

    private int groupPosition;
    private int regionPosition;
    private int mobTemplateId;
    private int type;

    public MobCollectionMob() {
    }

    public MobCollectionMob(int groupPosition, int regionPosition, int mobTemplateId, int type) {
        this.groupPosition = groupPosition;
        this.regionPosition = regionPosition;
        this.mobTemplateId = mobTemplateId;
        this.type = type;
    }

    public int getGroupPosition() {
        return groupPosition;
    }

    public void setGroupPosition(int groupPosition) {
        this.groupPosition = groupPosition;
    }

    public int getMobTemplateId() {
        return mobTemplateId;
    }

    public void setMobTemplateId(int mobTemplateId) {
        this.mobTemplateId = mobTemplateId;
    }

    public int getRegionPosition() {
        return regionPosition;
    }

    public void setRegionPosition(int regionPosition) {
        this.regionPosition = regionPosition;
    }

    public int getType() {
        return type;
    }

    public void setType(int type) {
        this.type = type;
    }

    public boolean isPlaceholder() {
        return type == TYPE_PLACEHOLDER;
    }
}

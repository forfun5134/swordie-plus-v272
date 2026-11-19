package net.swordie.ms.life.pet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.PetItem;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.enums.EnterType;
import net.swordie.ms.life.Life;
import net.swordie.ms.world.field.VanishPetFields;

/**
 * Created on 12/20/2017.
 */
public class Pet extends Life {
    private final int ownerID;
    private int idx;
    private String name;
    private long petLockerSN;
    private int hue = -1;
    private short giantRate = 100;
    private boolean transformed;
    private boolean reinforced;
    private PetItem item;
    private long nextHungerAt;

    public Pet(int templateId, int ownerID) {
        super(templateId);
        this.ownerID = ownerID;
    }

    public int getActiveSkillCoolTime() {
        return 0;
    }

    public int getIdx() {
        return idx;
    }

    public void setIdx(int idx) {
        this.idx = idx;
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(getTemplateId());
        outPacket.encodeInt(0); // v271: new int after the template id (meaning unknown; the client's default is 0)
        outPacket.encodeString(getName());
        outPacket.encodeLong(getItem().getId());
        outPacket.encodePosition(getPosition());
        outPacket.encodeByte(getMoveAction());
        outPacket.encodeShort(getFh());
        outPacket.encodeInt(getHue());
        outPacket.encodeInt(getTemplateId());
        outPacket.encodeShort(getWonderGrade());
        outPacket.encodeInt(getGiantRate());
    }

    public short getWonderGrade() {
        var info = net.swordie.ms.loaders.ItemData.getPetInfoByID(getTemplateId());
        return info == null ? 0 : info.getWonderGrade();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public long getPetLockerSN() {
        return petLockerSN;
    }

    public void setPetLockerSN(long petLockerSN) {
        this.petLockerSN = petLockerSN;
    }

    public int getHue() {
        return hue;
    }

    public void setHue(int hue) {
        this.hue = hue;
    }

    public short getGiantRate() {
        return giantRate;
    }

    public void setGiantRate(short giantRate) {
        this.giantRate = giantRate;
    }

    public boolean isTransformed() {
        return transformed;
    }

    public void setTransformed(boolean transformed) {
        this.transformed = transformed;
    }

    public boolean isReinforced() {
        return reinforced;
    }

    public void setReinforced(boolean reinforced) {
        this.reinforced = reinforced;
    }

    public void setItem(PetItem item) {
        this.item = item;
    }

    public PetItem getItem() {
        return item;
    }

    /** When this pet next loses fullness (server time in ms), 0 when its timer has not started. */
    public long getNextHungerAt() {
        return nextHungerAt;
    }

    public void setNextHungerAt(long nextHungerAt) {
        this.nextHungerAt = nextHungerAt;
    }

    @Override
    public void broadcastSpawnPacket(Char onlyChar, EnterType enterType) {
        if (VanishPetFields.vanishesPets(onlyChar != null ? onlyChar.getField() : getField())) {
            return;
        }
        if (onlyChar == null && getField() != null) {
            getField().broadcastPacket(UserLocal.petActivateChange(this, true, (byte) 0));
        } else if (onlyChar != null) {
            onlyChar.write(UserLocal.petActivateChange(this, true, (byte) 0));
        }
        // onlyChar and field are null, nothing to broadcast to
    }

    @Override
    public void broadcastLeavePacket() {
        if (getField() != null) {
            getField().broadcastPacket(UserLocal.petActivateChange(this, false, (byte) 0));
        }
    }

    public int getOwnerID() {
        return ownerID;
    }
}

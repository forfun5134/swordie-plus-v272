package net.swordie.ms.client.character.avatar;

import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.info.ZeroInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.JobConstants;

/**
 * Created on 2/18/2017.
 */
public class AvatarData {

    private int id;

    private CharacterStat characterStat;
    private AvatarLook avatarLook;
    private AvatarLook zeroAvatarLook;

    private ZeroInfo zeroInfo;

    public AvatarLook getAvatarLook() {
        return avatarLook;
    }

    public CharacterStat getCharacterStat() {
        return characterStat;
    }

    public ZeroInfo getZeroInfo() {
        return zeroInfo;
    }

    public void setZeroInfo(ZeroInfo zeroInfo) {
        this.zeroInfo = zeroInfo;
    }

    public AvatarLook getZeroAvatarLook() {
        return zeroAvatarLook;
    }

    public void setZeroAvatarLook(AvatarLook zeroAvatarLook) {
        this.zeroAvatarLook = zeroAvatarLook;
    }

    public void encode(OutPacket outPacket) {
        encode(outPacket, avatarLook);
    }

    /** With another look in the look's place (the character list's); the stats keep the character's own. */
    public void encode(OutPacket outPacket, AvatarLook shown) {
        characterStat.encode(outPacket, avatarLook);
        characterStat.encodeAvatarExtra(outPacket);
        labelLooks();
        shown.setName(characterStat.getName());
        shown.setCreatedDay(characterStat.getCreatedDay());
        shown.encode(outPacket);
        if (JobConstants.isZero(getCharacterStat().getJob())) {
            zeroAvatarLook.encode(outPacket);
        }
    }

    /** Puts the character's name and creation day into its looks, which end with both. */
    public void labelLooks() {
        for (AvatarLook look : new AvatarLook[]{avatarLook, zeroAvatarLook}) {
            if (look != null) {
                look.setName(characterStat.getName());
                look.setCreatedDay(characterStat.getCreatedDay());
            }
        }
    }

    public void setCharacterStat(CharacterStat characterStat) {
        this.characterStat = characterStat;
    }

    public void setAvatarLook(AvatarLook avatarLook) {
        this.avatarLook = avatarLook;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public AvatarLook getAvatarLook(boolean zeroBetaState) {
        return zeroBetaState ? getZeroAvatarLook() : getAvatarLook();
    }
}

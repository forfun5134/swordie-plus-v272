package net.swordie.ms.client.character.avatar;

import net.swordie.ms.constants.JobConstants;

public enum EarStyle {
    Normal,
    Elf,
    Flora,
    Flora2,
    None,
    ;

    /** The class's own ears (272.1 0x1407f7c30): Mercedes elf, Illium Flora, Ark, Adele and Khali High Flora. */
    public static EarStyle defaultEar(int job) {
        if (JobConstants.isMercedes(job)) {
            return Elf;
        }
        if (JobConstants.isIllium(job)) {
            return Flora;
        }
        if (JobConstants.isArk(job) || JobConstants.isAdele(job) || JobConstants.isKhali(job)) {
            return Flora2;
        }
        return Normal;
    }
}

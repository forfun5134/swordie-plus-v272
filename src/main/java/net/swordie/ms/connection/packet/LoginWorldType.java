package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;

/**
 * The three world-type ints of SELECT_WORLD_RESULT and SELECT_CHARACTER_RESULT (272 0x143de80c0). The first two go to
 * 0x14129d8a0: the native type and the Etc/SpecialServerInfo.img section (0x14129b070: 1 normal, 2 reboot,
 * 7 burning_reboot, 9 GL_SP) whose rules the client applies. The third goes to 0x14129eb50, which reads the same
 * section into a second rule table by its own numbering (0x14129e880: 1 normal, 2 reboot, 7 burning_reboot, 8 GL_SP).
 */
public enum LoginWorldType {
    NORMAL(1, 1, 1),
    HEROIC(2, 2, 2),
    CHALLENGER_HEROIC(7, 7, 7),
    QUANAH(9, 9, 8),
    ;

    private final int nativeType;
    private final int section;
    private final int ruleSection;

    LoginWorldType(int nativeType, int section, int ruleSection) {
        this.nativeType = nativeType;
        this.section = section;
        this.ruleSection = ruleSection;
    }

    /** The third int, which a party member's world type (272 member +0x28) is checked against (0x1432a66f0). */
    public int ruleSection() {
        return ruleSection;
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(nativeType);
        outPacket.encodeInt(section);
        outPacket.encodeInt(ruleSection);
    }
}

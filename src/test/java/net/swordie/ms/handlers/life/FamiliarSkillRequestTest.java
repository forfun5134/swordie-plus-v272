package net.swordie.ms.handlers.life;

import net.swordie.ms.connection.InPacket;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** FAMILIAR_SKILL: summon slot, the familiar's template, a flag, the passive skill's item, then one more int. */
public class FamiliarSkillRequestTest {

    private static final int SNAIL = 9960000;
    private static final int SNAIL_SKILL_ITEM = 2860207;
    private static final int END_BOSSES_FAMILIAR = 9961457;
    private static final int END_BOSSES_SKILL_ITEM = 2860453;

    @Test
    public void theSkillItemIsTheFourthField() {
        byte[] rareSnail = {0x00, 0x40, (byte) 0xFA, (byte) 0x97, 0x00, 0x01, (byte) 0xAF, (byte) 0xA4, 0x2B, 0x00,
                0x01, 0x00, 0x00, 0x00};
        var request = FamiliarHandler.SkillRequest.decode(new InPacket(rareSnail));
        assertEquals(0, request.slot());
        assertEquals(SNAIL, request.templateId());
        assertEquals(SNAIL_SKILL_ITEM, request.skillItemId());
    }

    /** GMS v272, 272 End Bosses 18:38:06.452: the template is a Character.wz/Familiar id, not the codex serial. */
    @Test
    public void gmsV272RequestNamesTheSlotAndTheTemplate() {
        byte[] gms = {0x00, (byte) 0xF1, (byte) 0xFF, (byte) 0x97, 0x00, 0x09, (byte) 0xA5, (byte) 0xA5, 0x2B, 0x00,
                0x00, 0x00, 0x00, 0x00};
        InPacket in = new InPacket(gms);
        var request = FamiliarHandler.SkillRequest.decode(in);
        assertEquals(0, request.slot());
        assertEquals(END_BOSSES_FAMILIAR, request.templateId());
        assertEquals(END_BOSSES_SKILL_ITEM, request.skillItemId());
        assertEquals(0, in.getUnreadAmount());
    }
}

package net.swordie.ms.handlers.life;

import net.swordie.ms.connection.InPacket;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** The v271 client's FAMILIAR_SKILL: slot, familiar, flag, the passive skill's item, then one more int. */
public class FamiliarSkillRequestTest {

    private static final int SNAIL = 9960000;
    private static final int SNAIL_SKILL_ITEM = 2860207;

    @Test
    public void theSkillItemIsTheFourthField() {
        byte[] rareSnail = {0x00, 0x40, (byte) 0xFA, (byte) 0x97, 0x00, 0x01, (byte) 0xAF, (byte) 0xA4, 0x2B, 0x00,
                0x01, 0x00, 0x00, 0x00};
        var request = FamiliarHandler.SkillRequest.decode(new InPacket(rareSnail));
        assertEquals(SNAIL, request.familiarId());
        assertEquals(SNAIL_SKILL_ITEM, request.skillItemId());
    }
}

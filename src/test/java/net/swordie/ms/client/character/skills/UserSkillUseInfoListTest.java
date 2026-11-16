package net.swordie.ms.client.character.skills;

import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * The skill-use list ends at type 0 or -1. A v272 attack request can also carry a type 0 entry (its flag byte 0) right
 * before the -1, as GMS 272 sends a Lethe Fel Storm: type 2, then type 0 with flag 0, then -1.
 */
public class UserSkillUseInfoListTest {

    private static final int AFTER_THE_BLOCK = 0x11223344;
    private static final int LIST_END = -1;

    @Test
    public void aTypeZeroEntryDoesNotEndTheList() {
        OutPacket out = new OutPacket();
        out.encodeInt(0); // crc
        out.encodeByte(1);
        out.encodeInt(0); // flag
        out.encodeInt(2);
        out.encodeByte(1);
        out.encodeByte(0);
        out.encodeByte(0);
        out.encodeInt(192141500);
        out.encodeInt(0);
        out.encodeByte(0);
        out.encodeInt(-368);
        out.encodeInt(-181);
        for (int i = 0; i < 4; i++) {
            out.encodeInt(0);
        }
        out.encodeInt(0);
        out.encodeByte(0);
        out.encodeInt(LIST_END);
        out.encodeByte(0); // the length of the bytes after the list
        out.encodeInt(AFTER_THE_BLOCK);
        InPacket in = new InPacket(out.getData());
        SkillUseInfo sui = new SkillUseInfo();

        new UserSkillUseInfo(sui).decode(in);

        assertEquals(-368, sui.endingPosition.getX());
        assertEquals(-181, sui.endingPosition.getY());
        assertEquals(AFTER_THE_BLOCK, in.decodeInt());
        assertEquals(0, in.getUnreadAmount());
    }

    @Test
    public void aSkillRequestListStillEndsAtTypeZero() {
        OutPacket out = new OutPacket();
        out.encodeInt(0); // crc
        out.encodeByte(1);
        out.encodeInt(0); // flag
        out.encodeInt(0);
        out.encodeByte(0); // the length of the bytes after the list
        out.encodeInt(AFTER_THE_BLOCK);
        InPacket in = new InPacket(out.getData());

        new UserSkillUseInfo(new SkillUseInfo()).decode(in);

        assertEquals(AFTER_THE_BLOCK, in.decodeInt());
        assertEquals(0, in.getUnreadAmount());
    }
}

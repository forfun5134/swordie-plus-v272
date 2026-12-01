package net.swordie.ms.world.field;

import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** The optional SET_FIELD customization preserves the selected Construction background map ID. */
public class HomeFieldBackgroundTest {

    @Test
    public void encodesConstructionMapWithoutReplacingTheRealField() {
        FieldCustom custom = new FieldCustom();
        custom.setBgm("");
        custom.setBgFieldID(871100001); // Cozy Mushroom House Plan A from home-templates.tsv
        OutPacket out = new OutPacket();
        custom.encode(out);
        InPacket in = new InPacket(out.getData());
        try {
            assertEquals(0, in.decodeInt()); // party bonus
            assertEquals("", in.decodeString()); // background music
            assertEquals(871100001, in.decodeInt()); // optional background map override
            assertEquals(0, in.getUnreadAmount());
        } finally {
            in.release();
        }
    }
}

package net.swordie.ms.client.character.items;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.FileTime;
import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;

/** The pet record's fields after the name, against GMS v272 (gms-1111-v272-1111-night 2234 Channel 1). */
public class PetItemEncodeGoldenTest {

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }

    /** 22:48:11.969: a new Red Snail 5002336 from the Sprout Box, closeness 0 and size 100. */
    @Test
    public void aNewPetHasNoClosenessAndItsNormalSize() {
        PetItem pet = new PetItem();
        pet.setItemId(5002336);
        pet.setDateExpire(FileTime.fromType(FileTime.Type.MAX_TIME));
        pet.setName("Red Snail");
        pet.setLevel((byte) 1);
        pet.setRepleteness((byte) 100);
        pet.setPetSkill(0xE7);
        pet.setPetHue(-1);
        OutPacket out = new OutPacket(OutHeader.INVENTORY_OPERATION);
        pet.encode(out);
        byte[] data = out.getData();
        byte[] tail = Arrays.copyOfRange(data, data.length - 35, data.length);
        assertEquals("01" + "0000" + "64", hex(Arrays.copyOfRange(tail, 0, 4)));
        assertEquals("0000" + "E700" + "00000000" + "0000" + "00" + "FFFFFFFF" + "6400" + "0000" + "00000000",
                hex(Arrays.copyOfRange(tail, 12, 35)));
    }
}

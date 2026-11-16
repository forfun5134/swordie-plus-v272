package net.swordie.ms.handlers.life;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.PetItem;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.Util;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class PetPickUpTest {

    private static Char charWith(Item... items) {
        Inventory cash = mock(Inventory.class);
        when(cash.getItems()).thenReturn(List.of(items));
        Char chr = mock(Char.class);
        when(chr.getCashInventory()).thenReturn(cash);
        return chr;
    }

    @Test
    public void turningOffSetsEveryPetItem() {
        PetItem alreadyOff = new PetItem();
        alreadyOff.setPickUpOn(false);
        PetItem on = new PetItem();
        Char chr = charWith(alreadyOff, on, new Item());

        PetHandler.PickUpChange change = PetHandler.changePickUp(chr, false, false);

        Assert.assertTrue(change.answered());
        Assert.assertFalse(change.on());
        Assert.assertEquals(1, change.changedItems().size());
        Assert.assertSame(on, change.changedItems().get(0));
        Assert.assertFalse(on.isPickUpOn());
        Assert.assertFalse(alreadyOff.isPickUpOn());
    }

    @Test
    public void stateReportChangesNothing() {
        PetItem on = new PetItem();
        Char chr = charWith(on);

        PetHandler.PickUpChange change = PetHandler.changePickUp(chr, false, true);

        Assert.assertFalse(change.answered());
        Assert.assertTrue(change.changedItems().isEmpty());
        Assert.assertTrue(on.isPickUpOn());
    }

    private static PetItem snail() {
        PetItem pi = new PetItem();
        pi.setItemId(5000054);
        pi.setId(602011963L);
        pi.setCash(true);
        pi.setBagIndex(1);
        pi.setDateExpire(FileTime.MAX_TIME());
        pi.setDateDead(new FileTime(0x9D0BA40001DDB5A5L, true));
        pi.setName("Snail");
        pi.setLevel((byte) 1);
        pi.setTameness((short) 1);
        pi.setRepleteness((byte) 53);
        pi.setPetSkill(1);
        pi.setRemainLife(14292);
        pi.setActiveState((byte) 1);
        pi.setPetHue(-1);
        pi.setGiantRate((short) 100);
        return pi;
    }

    private static String snailUpdate(String attribute) {
        return "9600 00 00 02000000 00 03 05 0100 00 05 0100"
                + "03 764B4C00 01 3BF9E12300000000 008005BB46E61702 FFFFFFFF 01"
                + "536E61696C00000000000000000000000000000000 01 0100 35 00A40B9DA5B5DD01"
                + "0000 0100 D4370000 " + attribute + " 01 FFFFFFFF 6400 0000 00000000";
    }

    @Test
    public void itemPouchAnswersAsGms() {
        List<OutPacket> sent = new ArrayList<>();
        Char chr = PetFoodGoldenTest.owner(sent);
        PetItem pi = snail();
        chr.getCashInventory().addItem(pi);
        Assert.assertEquals(InvType.CASH, pi.getInvType());

        PetHandler.handleUserCashPetPickUpOnOffRequest(chr, new InPacket(Util.getByteArrayByString("4E1B1B02 00 00")));
        PetHandler.handleUserCashPetPickUpOnOffRequest(chr, new InPacket(Util.getByteArrayByString("1A221B02 01 00")));

        Assert.assertEquals(4, sent.size());
        assertBytes(snailUpdate("0200"), sent.get(0));
        assertBytes("F700 00 01", sent.get(1));
        assertBytes(snailUpdate("0000"), sent.get(2));
        assertBytes("F700 01 01", sent.get(3));
    }
}

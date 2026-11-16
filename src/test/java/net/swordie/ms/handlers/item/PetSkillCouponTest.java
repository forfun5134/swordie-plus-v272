package net.swordie.ms.handlers.item;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.PetItem;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.life.pet.PetSkill;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.Assert.*;

/** A pet skill coupon teaches its skill to the chosen pet once; a pet that has it, or an expired coupon, keeps it. */
public class PetSkillCouponTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    private static final int PET_ID = 501;
    private static final int AUTO_HP = 5190001;

    private static Char player(PetItem pet) {
        Char chr = WorldTestUtil.player(WorldType.Reboot);
        Client client = new Client(null, new byte[4], new byte[4]) {
            @Override public void write(Packet packet) {
            }
        };
        client.setChr(chr);
        chr.setClient(client);
        chr.getCashInventory().setSlots(24);
        chr.getCashInventory().addItem(pet);
        return chr;
    }

    private static PetItem pet() {
        PetItem pet = new PetItem();
        pet.setId(PET_ID);
        pet.setItemId(5000000);
        pet.setInvType(InvType.CASH);
        pet.setBagIndex(1);
        pet.setQuantity(1);
        return pet;
    }

    private static Item coupon(long expiry) {
        Item item = new Item();
        item.setItemId(AUTO_HP);
        item.setQuantity(2);
        item.setInvType(InvType.CASH);
        item.setDateExpire(expiry == 0 ? FileTime.MAX_TIME() : FileTime.fromEpochMillis(expiry));
        return item;
    }

    private static boolean use(Char chr, Item coupon) {
        byte[] sn = ByteBuffer.allocate(Long.BYTES).order(ByteOrder.LITTLE_ENDIAN).putLong(PET_ID).array();
        return ItemHandlerModule.handlePetSkillItem(new InPacket(sn), chr, coupon.getItemId(), coupon);
    }

    @Test public void teachesTheSkillOnceAndUsesOneCoupon() {
        PetItem pet = pet();
        Char chr = player(pet);
        Item coupon = coupon(0);
        use(chr, coupon);
        assertTrue(pet.hasPetSkill(ItemConstants.getPetSkillFromID(AUTO_HP)));
        assertEquals(1, coupon.getQuantity());
        use(chr, coupon);
        assertEquals("A pet that has the skill keeps the coupon", 1, coupon.getQuantity());
    }

    @Test public void expiredCouponTeachesNothing() {
        PetItem pet = pet();
        Char chr = player(pet);
        Item coupon = coupon(System.currentTimeMillis() - 1000);
        use(chr, coupon);
        PetSkill skill = ItemConstants.getPetSkillFromID(AUTO_HP);
        assertFalse(pet.hasPetSkill(skill));
        assertEquals(2, coupon.getQuantity());
    }
}

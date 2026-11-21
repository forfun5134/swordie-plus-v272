package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.PetItem;
import net.swordie.ms.client.character.items.WonderPets;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.packet.model.MasterPieceReward;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.MasterPieceFailReason;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The Luna Crystal window's answer: MASTER_PIECE_REWARD as the client reads it (272 0x14603b760). */
public class MasterPieceRewardTest {

    private static final long BASE_SN = 101, MATERIAL_SN = 102, MISSING_SN = 999;

    @Test
    public void failureIsZeroThenReason() {
        assertBytes("9B01" + "00" + "39000000",
                WvsContext.masterPieceReward(MasterPieceReward.fail(MasterPieceFailReason.WRONG_ITEM)));
    }

    @Test
    public void passesTheFieldGate() {
        assertTrue(NettyClient.FIELD_TEST_OUT_ALLOW.contains(OutHeader.MASTER_PIECE_REWARD.name()));
    }

    @Test
    public void sameBaseAndMaterialIsRefusedAsIdentical() {
        Char chr = withPets(0);
        assertRefused(MasterPieceFailReason.IDENTICAL_ITEMS, WonderPets.useLunaCrystal(chr, crystal(), BASE_SN, BASE_SN));
    }

    @Test
    public void missingPetIsRefusedAsWrongItem() {
        Char chr = withPets(0);
        assertRefused(MasterPieceFailReason.WRONG_ITEM, WonderPets.useLunaCrystal(chr, crystal(), BASE_SN, MISSING_SN));
    }

    @Test
    public void summonedPetIsRefused() {
        Char chr = withPets(1);
        assertRefused(MasterPieceFailReason.CANNOT_USE_NOW,
                WonderPets.useLunaCrystal(chr, crystal(), BASE_SN, MATERIAL_SN));
    }

    private static void assertRefused(MasterPieceFailReason expected, MasterPieceReward reward) {
        assertFalse(reward.isSuccess());
        assertEquals(expected, reward.getReason());
    }

    private static Item crystal() {
        Item crystal = new Item();
        crystal.setItemId(WonderPets.LUNA_CRYSTAL);
        crystal.setQuantity(1);
        return crystal;
    }

    private static Char withPets(int baseActiveState) {
        Char chr = new Char();
        chr.getCashInventory().getItems().add(pet(BASE_SN, baseActiveState));
        chr.getCashInventory().getItems().add(pet(MATERIAL_SN, 0));
        return chr;
    }

    private static PetItem pet(long sn, int activeState) {
        PetItem pet = new PetItem();
        pet.setId(sn);
        pet.setQuantity(1);
        pet.setInvType(InvType.CASH);
        pet.setActiveState((byte) activeState);
        return pet;
    }
}

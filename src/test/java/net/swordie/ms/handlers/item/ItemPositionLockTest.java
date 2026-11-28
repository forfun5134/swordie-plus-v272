package net.swordie.ms.handlers.item;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.PetItem;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.InventoryOperation;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Collectors;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * The Inventory window's lock button. The request bytes are the v272 client's (driver, console-20261119-000534 L281753:
 * the pin on Equip slot 1). The request or its answer is not known on GMS, so the answer and the pin bits are checked against
 * the client's read order (272 0x14602b580; the item decodes 0x14082fcb0, 0x1408307a0, 0x1408308b0, 0x14082ffa0), not
 * what GMS sends. The client sends lock = not the item's pin bit (0x144880920), read by the item's vtable +0x348:
 * bundle attribute 0x1000 (0x140817070), equip item state 0x80000 (0x140817090), pet attribute 0x20 (0x1408170b0).
 */
public class ItemPositionLockTest {

    private static final String LOCK_EQUIP_SLOT_1 = "F777F11A" + "01000000" + "01000000" + "01";
    private static final String UNLOCK_EQUIP_SLOT_1 = "F777F11A" + "01000000" + "01000000" + "00";
    private static final String LOCK_EQUIP_SLOT_9 = "F777F11A" + "01000000" + "09000000" + "01";
    private static final String SORT_EQUIP = "FED8C717" + "01";
    private static final String GATHER_EQUIP = "FED8C717" + "01";

    @Rule public StandInDatabase db = new StandInDatabase();
    private final List<Packet> sent = new ArrayList<>();
    private Char chr;

    @Before
    public void setUp() {
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().setAvatarLook(new AvatarLook(true));
        chr.setId(105);
        chr.setUser(new User());
        Char owner = chr;
        chr.getInventories().forEach(inv -> inv.setChr(owner));
        Client client = new Client(null, new byte[4], new byte[4]) {
            @Override
            public void write(Packet packet) {
                sent.add(packet);
            }
        };
        client.setChr(chr);
        chr.setClient(client);
    }

    private Equip equip(int itemId, int slot) {
        Equip equip = new Equip();
        equip.setItemId(itemId);
        equip.setQuantity(1);
        equip.setType(Item.Type.EQUIP);
        equip.setInvType(InvType.EQUIP);
        equip.setBagIndex(slot);
        chr.getEquipInventory().addItem(equip);
        return equip;
    }

    private static InPacket in(String hex) {
        return new InPacket(HexFormat.of().parseHex(hex));
    }

    private List<Integer> headers() {
        return sent.stream().map(Packet::getHeader).map(Integer::valueOf).collect(Collectors.toList());
    }

    private static int op(OutHeader header) {
        return header.getValue();
    }

    @Test
    public void theAnswerReadsAsTheClientReadsIt() {
        assertBytes("CE00 01000000 01000000 01", WvsContext.itemPositionLockResult(InvType.EQUIP, 1, true));
        assertBytes("CE00 04000000 18000000 00", WvsContext.itemPositionLockResult(InvType.ETC, 24, false));
    }

    @Test
    public void thePinLocksTheEquipAndFreesTheRequestLock() {
        Equip pinned = equip(1302000, 1);

        InventoryHandler.handleUserItemPositionLockRequest(chr, in(LOCK_EQUIP_SLOT_1));

        assertTrue(pinned.isPositionLocked());
        assertEquals(List.of(op(OutHeader.INVENTORY_OPERATION), op(OutHeader.ITEM_POSITION_LOCK_RESULT),
                op(OutHeader.EXCL_REQUEST)), headers());
        assertEquals(EQUIP_PINNED, equipState(addedRecord((OutPacket) sent.get(0))));
        assertBytes("CE00 01000000 01000000 01", (OutPacket) sent.get(1));
    }

    @Test
    public void thePinUnlocksALockedEquip() {
        Equip pinned = equip(1302000, 1);
        pinned.setPositionLocked(true);

        InventoryHandler.handleUserItemPositionLockRequest(chr, in(UNLOCK_EQUIP_SLOT_1));

        assertFalse(pinned.isPositionLocked());
        assertEquals(op(OutHeader.INVENTORY_OPERATION), (int) headers().get(0));
        assertEquals(0, equipState(addedRecord((OutPacket) sent.get(0))));
        assertBytes("CE00 01000000 01000000 00", (OutPacket) sent.get(1));
        assertEquals(op(OutHeader.EXCL_REQUEST), (int) headers().get(2));
    }

    @Test
    public void anEmptySlotOnlyFreesTheRequestLock() {
        equip(1302000, 1);

        InventoryHandler.handleUserItemPositionLockRequest(chr, in(LOCK_EQUIP_SLOT_9));

        assertEquals(List.of(op(OutHeader.EXCL_REQUEST)), headers());
        assertFalse(chr.getEquipInventory().getItemBySlot(1).isPositionLocked());
    }

    @Test
    public void theLockChangesTheSavedState() {
        Equip pinned = equip(1302000, 1);
        int before = pinned.getTransactionalHash();

        pinned.setPositionLocked(true);

        assertTrue(before != pinned.getTransactionalHash());
    }

    @Test
    public void sortingLeavesALockedItemInItsSlot() {
        Equip c = equip(1302003, 1);
        Equip a = equip(1302001, 2);
        Equip b = equip(1302002, 3);
        a.setPositionLocked(true);

        InventoryHandler.handleUserSortItemRequest(chr, in(SORT_EQUIP));

        assertSame(a, chr.getEquipInventory().getItemBySlot(2));
        assertSame(b, chr.getEquipInventory().getItemBySlot(1));
        assertSame(c, chr.getEquipInventory().getItemBySlot(3));
    }

    @Test
    public void gatheringLeavesALockedItemInItsSlot() {
        Equip locked = equip(1302001, 3);
        Equip loose = equip(1302002, 5);
        locked.setPositionLocked(true);

        InventoryHandler.handleUserGatherItemRequest(chr, in(GATHER_EQUIP));

        assertSame(locked, chr.getEquipInventory().getItemBySlot(3));
        assertSame(loose, chr.getEquipInventory().getItemBySlot(1));
    }

    @Test
    public void aPinnedEquipCarriesThePinInItsItemState() {
        Equip equip = equip(1302000, 1);
        assertEquals(0, equipState(encoded(equip)));

        equip.setPositionLocked(true);

        assertEquals(EQUIP_PINNED, equipState(encoded(equip)));
    }

    @Test
    public void thePinKeepsThePresetBit() {
        Equip equip = equip(1302000, 1);
        equip.setPresetFlags(PRESET_BIT);
        equip.setPositionLocked(true);

        assertEquals(PRESET_BIT | EQUIP_PINNED, equipState(encoded(equip)));
    }

    @Test
    public void aPinnedBundleCarriesThePinInItsAttribute() {
        Item potion = new Item();
        potion.setItemId(2000000);
        potion.setQuantity(5);
        potion.setType(Item.Type.ITEM);
        potion.setDateExpire(FileTime.fromType(FileTime.Type.MAX_TIME));
        assertEquals(0, bundleAttribute(potion));

        potion.setPositionLocked(true);

        assertEquals(BUNDLE_PINNED, bundleAttribute(potion));
    }

    @Test
    public void aPinnedPetCarriesThePinInItsAttribute() {
        PetItem pet = new PetItem();
        pet.setItemId(5002336);
        pet.setDateExpire(FileTime.fromType(FileTime.Type.MAX_TIME));
        pet.setName("Red Snail");
        pet.setAttribute(PetItem.ATTRIBUTE_PICK_UP_OFF);

        pet.setPositionLocked(true);

        assertEquals(PET_PINNED | PetItem.ATTRIBUTE_PICK_UP_OFF, petAttribute(pet));
        assertEquals(PetItem.ATTRIBUTE_PICK_UP_OFF, pet.getAttribute());
    }

    private static final int BUNDLE_PINNED = 0x1000;
    private static final int EQUIP_PINNED = 0x80000;
    private static final int PET_PINNED = 0x20;
    private static final int PRESET_BIT = 1 << 20;
    private static final int OWNER_BYTES = 13;
    private static final int PET_NAME_BYTES = 21;
    private static final int ITEM_STATE_BIT = 20;
    private static final int[] EQUIP_OTHER_SIZES = {1, 1, 2, 1, 1, 8, 4, 4, 1, 2, 4, 1, 1, 1, 1, 1, 1, 1, 1, 8, 4};
    /** A remove-then-add update: header, excl, equip-moved flag, count, flag, the remove (op, tab, slot), the add's. */
    private static final int ADDED_RECORD = 2 + 1 + 1 + 4 + 1 + (1 + 1 + 2) + (1 + 1 + 2);

    private static ByteBuffer addedRecord(OutPacket update) {
        byte[] data = update.getData();
        assertEquals(InventoryOperation.Remove.getVal(), data[ADDED_RECORD - 8]);
        assertEquals(InventoryOperation.Add.getVal(), data[ADDED_RECORD - 4]);
        return ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).position(ADDED_RECORD);
    }

    private static ByteBuffer encoded(Item item) {
        OutPacket out = new OutPacket();
        item.encode(out);
        return ByteBuffer.wrap(out.getData()).order(ByteOrder.LITTLE_ENDIAN);
    }

    /** GW_ItemSlotBase (0x14082fcb0): type, id, cash flag (+ serial), expiry, bag, mark. */
    private static ByteBuffer pastBase(ByteBuffer b) {
        b.get();
        b.getInt();
        if (b.get() != 0) {
            b.getLong();
        }
        b.getLong();
        b.getInt();
        b.get();
        return b;
    }

    /** 0x1408307a0: quantity, owner, then the attribute short. */
    private static int bundleAttribute(Item item) {
        ByteBuffer b = pastBase(encoded(item));
        b.getInt();
        b.position(b.position() + OWNER_BYTES);
        return b.getShort() & 0xFFFF;
    }

    /** 0x1408308b0: name, level, closeness, fullness, expiry, pet attribute, skill, life, then the attribute short. */
    private static int petAttribute(PetItem pet) {
        ByteBuffer b = pastBase(encoded(pet));
        b.position(b.position() + PET_NAME_BYTES);
        b.get();
        b.getShort();
        b.get();
        b.getLong();
        b.getShort();
        b.getShort();
        b.getInt();
        return b.getShort() & 0xFFFF;
    }

    /** 0x14082ffa0: after the stat shorts, the second mask; bit 20 is the item state int (equip +0x1aa). */
    private static int equipState(ByteBuffer record) {
        ByteBuffer b = pastBase(record);
        int statMask = b.getInt();
        b.position(b.position() + Integer.bitCount(statMask) * Short.BYTES);
        int otherMask = b.getInt();
        if ((otherMask & (1 << ITEM_STATE_BIT)) == 0) {
            return 0;
        }
        for (int bit = 0; bit < ITEM_STATE_BIT; bit++) {
            if ((otherMask & (1 << bit)) != 0) {
                b.position(b.position() + EQUIP_OTHER_SIZES[bit]);
            }
        }
        return b.getInt();
    }
}

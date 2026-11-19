package net.swordie.ms.handlers.item;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EquipPresetModule;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.EquipAttribute;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.connection.packet.ItemOperation;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.EquipBaseStat;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static net.swordie.ms.enums.InventoryOperation.Move;
import static net.swordie.ms.enums.InventoryOperation.Refresh;
import static org.junit.Assert.assertEquals;

/**
 * GMS v272 answers an equip put on or taken off with one INVENTORY_OPERATION: every moved item whose state the move
 * changed, as it is after the move, at its old slot (op 5), then the moves and the stat change point; then
 * STAT_CHANGED and USER_COMMON_ID_PAIR. No Add of the moved item follows (all 273 equip moves of the v272 logs).
 */
public class EquipMoveGoldenTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    private static final int MEDAL = 1143586;
    private static final int NEXT_MEDAL = 1143587;
    private static final int EXPIRING_MEDAL = 1143431;
    private static final int CASH_HAT = 1005942;
    private static final int CASH_RING = 1115342;
    private static final int OVERALL = 1052613;
    private static final int BOTTOM = 1062298;
    private static final int CHARM_EXP = 50;
    private static final int STAR_STATE = 0x100;
    private static final int FIELD_ID = 100000000;

    /** 19:28:56.993 (gms-1111-v272-lethe-friend 1928 Channel 1): a medal from Equip slot 3 onto the empty -49 */
    private static final String EQUIP_INTO_EMPTY = "96000101020000000005010300012273110000008005BB46E61702FFFFFFFF01300000006400640000001400FF0001100000000000000000000000000000000000000000000000000000000000000000FFFFFFFFFFFF7BCC1BD979F50F710040E0FD3B374F0100000000000000000040E0FD3B374F01000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000FF7F0000FF7F0000FF7F0000FF7F0000000000000000FFFF008005BB46E617020040E0FD3B374F01008005BB46E617020000000000000000000000000000000000000000000000000000000000000000000000000000000002010300CFFF08";
    /** 23:00:22.448 (gms-1111-v272-1111-night 2234 Channel 1): a medal from slot 9 over the worn one at -49 */
    private static final String EQUIP_SWAP = "96000101030000000005010900012373110000008005BB46E61702FFFFFFFF013F00000001000100010001009600960000001400FF0001100000000000000000000000000000000000000000000000000000000000000000FFFFFFFFFFFFC02B0100870300000040E0FD3B374F0100000000000000000040E0FD3B374F01000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000FF7F0000FF7F0000FF7F0000FF7F0000000000000000FFFF008005BB46E617020040E0FD3B374F01008005BB46E61702000000000000000000000000000000000000000000000000000000000000000000000000000000000501CFFF012273110000008005BB46E61702FFFFFFFF01300000006400640000001400FF0001000000000000000000000000000000000000000000000000000000000000000000FFFFFFFFFFFFD1270100870300000040E0FD3B374F0100000000000000000040E0FD3B374F01000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000FF7F0000FF7F0000FF7F0000FF7F0000000000000000FFFF008005BB46E617020040E0FD3B374F01008005BB46E617020000000000000000000000000000000000000000000000000000000000000000000000000000000002010900CFFF09";
    /** 21:33:02.472 (gms-1112-v272-friend1112b lethe 6): the medal at -49 taken off to the empty slot 27 */
    private static final String UNEQUIP = "9600010102000000000501CFFF018772110000003AB6C42681DD01FFFFFFFF01FF0000000300030003000300960096000300030000001400FF0011000000000000000000000000000000000000000000000000000000000000000000FFFFFFFFFFFFADD51BD979F50F710040E0FD3B374F0100000000000000000040E0FD3B374F01000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000FF7F0000FF7F0000FF7F0000FF7F0000000000000000FFFF008005BB46E617020040E0FD3B374F01008005BB46E61702000000000000000000000000000000000000000000000000000000000000000000000000000000000201CFFF1B001A";
    /** 20:52:37.377 (gms-1113-v272-lethe-skip-arcane 2046 Channel 1 (2)): a cash hat worn the first time, its charm given */
    private static final String CASH_FIRST_WEAR = "960001010200000000050602000176590F0001B299160000000000008005BB46E61702FFFFFFFF0100000000040014002000FF0001000000000000000000000000000000000000000000000000000000000000000000FFFFFFFFFFFF0040E0FD3B374F0100000000000000000040E0FD3B374F01000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000FF7F0000FF7F0000FF7F0000FF7F0000000000000000FFFF008005BB46E617020040E0FD3B374F01008005BB46E6170200000000000000000000000000000000000000000000000000000000000000000000000000000000020602009BFF0C";
    /** 20:52:38.199 (same log): a cash ring put on, nothing about it changes, the move alone */
    private static final String CASH_MOVE_ONLY = "9600010101000000000206030090FF0E";

    private final List<String> sent = new ArrayList<>();
    private final Map<Integer, EquipItemInfo> previous = new HashMap<>();
    private Char chr;

    @Before public void setUp() {
        info(MEDAL, 0);
        info(NEXT_MEDAL, 0);
        info(EXPIRING_MEDAL, 0);
        info(CASH_HAT, CHARM_EXP);
        info(CASH_RING, 0);
        info(OVERALL, 0);
        info(BOTTOM, 0);
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        World world = new World(WorldId.Bera, "test", 0, "", 100, 100, 0, 0, false, WorldType.Normal);
        chr = new Char() {
            @Override public World getWorld() { return world; }
            @Override public Union getUnion() { return null; }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().setAvatarLook(new AvatarLook(true));
        chr.getAvatarData().getAvatarLook().setEarStyle(EarStyle.Normal);
        chr.setQuestManager(new QuestManager(chr));
        chr.setUser(new User());
        chr.setAccount(new Account(204, world.getWorldId().getVal()));
        chr.getAvatarData().getCharacterStat().setJob(212);
        chr.getAvatarData().getCharacterStat().setLevel(240);
        chr.getAvatarData().getCharacterStat().setName("EquipTest");
        Char owner = chr;
        chr.getInventories().forEach(inv -> inv.setChr(owner));
        Client client = new Client(null, new byte[4], new byte[4]) {
            @Override public void write(Packet packet) {
                sent.add(HexFormat.of().withUpperCase().formatHex(packet.getData()));
            }
            @Override public World getWorld() { return world; }
        };
        client.setChr(chr);
        client.setFieldTestGate(true);
        chr.setClient(client);
        chr.setField(new Field(FIELD_ID) {
            @Override public Collection<Char> getCharsReadOnly() { return List.of(owner); }
        });
    }

    @After public void tearDown() {
        previous.forEach((id, info) -> {
            if (info == null) {
                ItemData.equips.remove(id);
            } else {
                ItemData.equips.put(id, info);
            }
        });
    }

    private void info(int itemId, int charmExp) {
        EquipItemInfo info = new EquipItemInfo();
        info.setItemId(itemId);
        info.setCharmEXP(charmExp);
        previous.put(itemId, ItemData.equips.put(itemId, info));
    }

    private static Equip equip(int itemId, long serial, InvType invType) {
        Equip equip = new Equip();
        equip.setType(Item.Type.EQUIP);
        equip.setItemId(itemId);
        equip.setId(serial);
        equip.setInvType(invType);
        equip.setBaseStat(EquipBaseStat.cuttable, 0xFF);
        equip.setBaseStat(EquipBaseStat.hyperUpgrade, STAR_STATE);
        return equip;
    }

    private static Equip medal(long serial, InvType invType) {
        Equip medal = equip(MEDAL, serial, invType);
        medal.setBaseStat(EquipBaseStat.iMaxHP, 100);
        medal.setBaseStat(EquipBaseStat.iMaxMP, 100);
        return medal;
    }

    private static Equip nextMedal(InvType invType) {
        Equip medal = equip(NEXT_MEDAL, 0x0000038700012BC0L, invType);
        for (EquipBaseStat stat : new EquipBaseStat[]{EquipBaseStat.iStr, EquipBaseStat.iDex, EquipBaseStat.iInt,
                EquipBaseStat.iLuk}) {
            medal.setBaseStat(stat, 1);
        }
        medal.setBaseStat(EquipBaseStat.iMaxHP, 150);
        medal.setBaseStat(EquipBaseStat.iMaxMP, 150);
        return medal;
    }

    private static Equip expiringMedal(InvType invType) {
        Equip medal = equip(EXPIRING_MEDAL, 0x710FF579D91BD5ADL, invType);
        medal.setDateExpire(new FileTime(0xC4B63A0001DD8126L, true));
        for (EquipBaseStat stat : new EquipBaseStat[]{EquipBaseStat.iStr, EquipBaseStat.iDex, EquipBaseStat.iInt,
                EquipBaseStat.iLuk, EquipBaseStat.iPAD, EquipBaseStat.iMAD}) {
            medal.setBaseStat(stat, 3);
        }
        medal.setBaseStat(EquipBaseStat.iMaxHP, 150);
        medal.setBaseStat(EquipBaseStat.iMaxMP, 150);
        medal.setBaseStat(EquipBaseStat.hyperUpgrade, 0x1100);
        return medal;
    }

    private static Equip cash(int itemId, long serial, InvType invType) {
        Equip equip = equip(itemId, serial, invType);
        equip.setCash(true);
        return equip;
    }

    private static Equip worn(Equip equip) {
        equip.setPresetFlags(EquipPresetModule.CARRIED);
        return equip;
    }

    private static OutPacket equipMove(int statChangePoint, ItemOperation... ops) {
        return WvsContext.equipMove(new ArrayList<>(List.of(ops)), (byte) statChangePoint);
    }

    private static ItemOperation op(net.swordie.ms.enums.InventoryOperation type, Item item, int pos, int newPos) {
        return new ItemOperation(type, item, (short) pos, (short) newPos);
    }

    private <T extends Item> T carry(T item, int slot) {
        item.setBagIndex(slot);
        chr.getInventoryByType(item.getInvType()).addItem(item);
        return item;
    }

    private <T extends Item> T wear(T item, int slot) {
        item.setBagIndex(slot);
        chr.getEquippedInventory().addItem(item);
        return item;
    }

    private void pointsUsed(int n) {
        for (int i = 0; i < n; i++) {
            chr.nextStatChangePoint();
        }
    }

    private static String header(OutHeader header) {
        return String.format("%02X%02X", header.getValue() & 0xff, (header.getValue() >> 8) & 0xff);
    }

    private static String hex(Item item) {
        OutPacket out = new OutPacket(OutHeader.INVENTORY_OPERATION);
        item.encode(out);
        return HexFormat.of().withUpperCase().formatHex(out.getData()).substring(header(OutHeader.INVENTORY_OPERATION).length());
    }

    /** What our items carry where GMS has the Preset 1 bit 20 (0x100000) on a non-cash equip just put on */
    private static String withoutPresetBit(String gms) {
        return gms.replace("FF00011000", "FF00010000");
    }

    private void assertAnsweredWith(String inventoryOperation) {
        assertEquals(sent.toString(), 3, sent.size());
        assertEquals(inventoryOperation, sent.get(0));
        assertEquals(header(OutHeader.STAT_CHANGED), sent.get(1).substring(0, 4));
        assertEquals(String.format("2E04%02X%02X%02X%02X0000000000000000", chr.getId() & 0xff,
                (chr.getId() >> 8) & 0xff, (chr.getId() >> 16) & 0xff, chr.getId() >>> 24), sent.get(2));
    }

    @Test public void equipIntoAnEmptySlotMatchesGms() {
        assertBytes(EQUIP_INTO_EMPTY, equipMove(0x08,
                op(Refresh, worn(medal(0x710FF579D91BCC7BL, InvType.EQUIPPED)), 3, -49),
                op(Move, medal(0x710FF579D91BCC7BL, InvType.EQUIPPED), 3, -49)));
    }

    @Test public void equipOverAWornOneMatchesGms() {
        assertBytes(EQUIP_SWAP, equipMove(0x09,
                op(Refresh, worn(nextMedal(InvType.EQUIPPED)), 9, -49),
                op(Refresh, medal(0x00000387000127D1L, InvType.EQUIP), -49, 9),
                op(Move, nextMedal(InvType.EQUIPPED), 9, -49)));
    }

    @Test public void unequipMatchesGms() {
        assertBytes(UNEQUIP, equipMove(0x1A,
                op(Refresh, expiringMedal(InvType.EQUIP), -49, 27),
                op(Move, expiringMedal(InvType.EQUIP), -49, 27)));
    }

    @Test public void aCashEquipWornTheFirstTimeMatchesGms() {
        Equip hat = cash(CASH_HAT, 0x1699B2L, InvType.EQUIPPED);
        hat.addAttribute(EquipAttribute.NoNonCombatStatGain);
        assertBytes(CASH_FIRST_WEAR, equipMove(0x0C, op(Refresh, hat, 2, -101), op(Move, hat, 2, -101)));
    }

    @Test public void aCashEquipThatStaysTheSameIsTheMoveAlone() {
        assertBytes(CASH_MOVE_ONLY, equipMove(0x0E, op(Move, cash(CASH_RING, 1, InvType.EQUIPPED), 3, -112)));
    }

    @Test public void puttingOnIntoAnEmptySlotIsOneUpdateThenStatsThenThePair() {
        chr.setId(0x00C6F34D);
        pointsUsed(7);
        carry(medal(0x710FF579D91BCC7BL, InvType.EQUIP), 3);
        InventoryHandler.moveSlot(chr, InvType.EQUIP, (short) 3, (short) -49, 1);
        assertAnsweredWith(withoutPresetBit(EQUIP_INTO_EMPTY));
    }

    @Test public void puttingOnOverAWornOneSendsBothItemsThenTheMove() {
        chr.setId(0x00C71368);
        pointsUsed(8);
        wear(medal(0x00000387000127D1L, InvType.EQUIPPED), 49);
        carry(nextMedal(InvType.EQUIP), 9);
        InventoryHandler.moveSlot(chr, InvType.EQUIP, (short) 9, (short) -49, 1);
        assertAnsweredWith(withoutPresetBit(EQUIP_SWAP));
    }

    @Test public void takingOffIsOneUpdateThenStatsThenThePair() {
        chr.setId(0x00C6F34D);
        pointsUsed(0x19);
        wear(expiringMedal(InvType.EQUIPPED), 49);
        InventoryHandler.moveSlot(chr, InvType.EQUIP, (short) -49, (short) 27, 1);
        assertAnsweredWith(UNEQUIP);
    }

    @Test public void aCashEquipWornTheFirstTimeIsSentWithItsCharmMark() {
        pointsUsed(0x0B);
        carry(cash(CASH_HAT, 0x1699B2L, InvType.DEC), 2);
        InventoryHandler.moveSlot(chr, InvType.DEC, (short) 2, (short) -101, 1);
        String inventoryOperation = sent.stream().filter(p -> p.startsWith(header(OutHeader.INVENTORY_OPERATION)))
                .findFirst().orElseThrow();
        assertEquals(CASH_FIRST_WEAR, inventoryOperation);
        assertEquals(sent.toString(), header(OutHeader.USER_COMMON_ID_PAIR), sent.get(sent.size() - 1).substring(0, 4));
    }

    @Test public void aCashRingIsTheMoveAlone() {
        pointsUsed(0x0D);
        carry(cash(CASH_RING, 1, InvType.DEC), 3);
        InventoryHandler.moveSlot(chr, InvType.DEC, (short) 3, (short) -112, 1);
        assertAnsweredWith(CASH_MOVE_ONLY);
    }

    /**
     * 15:00:25.775 (gms-1115-v272-bowmaster 1355 Channel 1): a bottom from slot 11 while an overall is worn: the
     * bottom sent and moved to -6, then the overall sent and moved from -5 to slot 11, in one update.
     */
    @Test public void aBottomTakesTheOverallOffInTheSameUpdate() {
        pointsUsed(0xDC);
        Equip overall = wear(equip(OVERALL, 2, InvType.EQUIPPED), 5);
        Equip bottom = carry(equip(BOTTOM, 3, InvType.EQUIP), 11);
        InventoryHandler.moveSlot(chr, InvType.EQUIP, (short) 11, (short) -6, 1);
        String point = "DD";
        assertEquals(sent.toString(), 3, sent.size());
        assertEquals("9600" + "01" + "01" + "04000000" + "00"
                + "05" + "01" + "0B00" + hex(bottom) + "02" + "01" + "0B00" + "FAFF"
                + "05" + "01" + "FBFF" + hex(overall) + "02" + "01" + "FBFF" + "0B00" + point, sent.get(0));
        assertEquals(11, overall.getBagIndex());
        assertEquals(InvType.EQUIP, overall.getInvType());
        assertEquals(6, bottom.getBagIndex());
    }
}

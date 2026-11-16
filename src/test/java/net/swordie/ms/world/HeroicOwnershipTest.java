package net.swordie.ms.world;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.*;
import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.MiniRoomAction;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.CashShopHandler;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.item.InventoryHandler;
import net.swordie.ms.handlers.life.DropHandler;
import net.swordie.ms.handlers.life.NpcHandler;
import net.swordie.ms.handlers.life.modules.NpcHandlerModule;
import net.swordie.ms.handlers.social.AuctionHandler;
import net.swordie.ms.handlers.social.ParcelHandler;
import net.swordie.ms.handlers.social.RoomHandler;
import net.swordie.ms.handlers.user.MigrationHandler;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.*;
import net.swordie.ms.mockutil.*;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Foothold;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.shop.cashshop.CashItemInfo;
import org.junit.*;
import java.nio.*;
import java.util.*;
import static org.junit.Assert.*;

public class HeroicOwnershipTest {
    @Rule public StandInDatabase db = new StandInDatabase();
    private final Map<Integer, EquipItemInfo> saved = new HashMap<>();
    private ItemInfo oldPotion;
    private static final int EYE = 4001017; // Eye of Fire, the normal Zakum summon item
    private ItemInfo oldEye;
    private java.lang.reflect.Field assigner;
    private Object oldAssigner;
    private java.lang.reflect.Field itemOffsets;
    private Object oldItemOffsets;
    @Before public void data() throws Exception {
        db.answer("SELECT GREATEST(",List.of(0L));
        db.answer("SELECT ch.id FROM characters ch JOIN accounts",List.of(101));
        db.answer("SELECT (SELECT COALESCE(SUM(pending),0)",List.of(0,0));
        assigner = Item.class.getDeclaredField("idAssigner"); assigner.setAccessible(true);
        oldAssigner = assigner.get(null);
        itemOffsets = ItemData.class.getDeclaredField("itemOffsets"); itemOffsets.setAccessible(true);
        oldItemOffsets = itemOffsets.get(null); itemOffsets.set(null, new HashMap<Integer,Integer>());
        Item.setIdAssigner(new net.swordie.ms.connection.db.IdAssigner<Item>(Item.class));
        for (int id : new int[]{1002000, 1002001}) {
            saved.put(id, ItemData.getEquips().get(id));
            EquipItemInfo info = new EquipItemInfo(); info.setItemId(id); info.setCash(id == 1002001); info.setOptions(List.of(0,0,0,0,0,0,0));
            ItemData.getEquips().put(id, info);
        }
        oldPotion = ItemData.getItems().get(2000000);
        ItemInfo info = new ItemInfo(); info.setItemId(2000000); info.setInvType(InvType.CONSUME); info.setSlotMax(100);
        ItemData.addItemInfo(info);
        oldEye = ItemData.getItems().get(EYE);
        ItemInfo eye = new ItemInfo(); eye.setItemId(EYE); eye.setInvType(InvType.ETC); eye.setSlotMax(100);
        ItemData.addItemInfo(eye);
    }
    @Before public void bera() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
    }
    @After public void restore() throws Exception {
        FeatureOverrides.clear();
        assigner.set(null, oldAssigner);
        itemOffsets.set(null, oldItemOffsets);
        saved.forEach((id, info) -> {if(info == null) ItemData.getEquips().remove(id); else ItemData.getEquips().put(id, info);});
        if (oldPotion == null) ItemData.getItems().remove(2000000); else ItemData.addItemInfo(oldPotion);
        if (oldEye == null) ItemData.getItems().remove(EYE); else ItemData.addItemInfo(oldEye);
    }
    private Char player(WorldType type) {
        Char chr = WorldTestUtil.player(type);
        chr.setUserId(301);
        Trunk trunk = new Trunk(20); trunk.setChr(chr); trunk.setItems(new ArrayList<>());
        chr.getAccount().setTrunk(trunk);
        chr.getAvatarData().getCharacterStat().setMoney(100_000);
        return chr;
    }
    private Equip equip(int id) {
        Equip eq = ItemData.getEquipDeepCopy(id, false);
        eq.setQuantity(1); eq.setBagIndex(1);
        eq.setInvType(id == 1002001 ? InvType.DEC : InvType.EQUIP);
        eq.setDateExpire(FileTime.fromType(FileTime.Type.MAX_TIME));
        return eq;
    }
    private Item potion() {
        Item item = new Item(2000000, 1, -1, FileTime.fromType(FileTime.Type.MAX_TIME),
                InvType.CONSUME, false, Item.Type.ITEM);
        item.setQuantity(10); return item;
    }
    private InPacket put(Item item, int count) {
        return new InPacket(ByteBuffer.allocate(10).order(ByteOrder.LITTLE_ENDIAN)
                .putShort((short)1).putInt(item.getItemId()).putInt(count).array());
    }
    private InPacket get(InvType inv, int count) {
        return new InPacket(ByteBuffer.allocate(6).order(ByteOrder.LITTLE_ENDIAN)
                .put(inv.getVal()).put((byte)0).putInt(count).array());
    }
    @Test public void ordinaryStorageAndCashLockerUseSeparateRules() {
        Equip combat = equip(1002000), cosmetic = equip(1002001);
        assertFalse(HeroicRules.allowsOrdinaryStorage(WorldType.Reboot, combat));
        assertFalse(HeroicRules.allowsOrdinaryStorage(WorldType.Reboot, cosmetic));
        assertTrue(HeroicRules.allowsOrdinaryStorage(WorldType.Reboot, potion()));
        assertTrue(HeroicRules.allowsCashStorage(WorldType.Reboot, cosmetic));
        combat.setCash(true); combat.setInvType(InvType.DEC);
        assertFalse(HeroicRules.allowsCashStorage(WorldType.Reboot, combat));
        assertTrue(HeroicRules.allowsOrdinaryStorage(WorldType.Normal, combat));
        assertTrue(HeroicRules.allowsMesoDrop(WorldType.Normal));
        assertFalse(HeroicRules.keepsDropsOwned(WorldType.Normal));
        assertTrue(HeroicRules.allowsPlayerExchange(WorldType.Normal));
        assertFalse(HeroicRules.allowsMesoDrop(WorldType.Reboot));
        assertTrue(HeroicRules.keepsDropsOwned(WorldType.Reboot));
        assertFalse(HeroicRules.allowsPlayerExchange(WorldType.Reboot));
    }
    @Test public void npcAndSharedStorageRejectCombatGearWithoutLoss() {
        Char chr = player(WorldType.Reboot); Trunk trunk = chr.getAccount().getTrunk();
        Equip gear = equip(1002000); chr.getEquipInventory().getItems().add(gear);
        NpcHandlerModule.handleTrunkPutItem(put(gear, 1), chr, trunk);
        assertSame(gear, chr.getEquipInventory().getItemBySlot(1));
        assertEquals(1, gear.getQuantity()); assertTrue(trunk.getItems().isEmpty());
        assertFalse(trunk.addItem(gear, 1));
        trunk.getItems().add(gear); // Existing storage is retained, not migrated/deleted.
        NpcHandlerModule.handleTrunkGetItem(get(InvType.EQUIP, 1), chr, trunk);
        assertSame(gear, trunk.getItems().get(0));
        assertFalse(trunk.removeItem(gear, 1));
        assertEquals(100_000, chr.getMoney());
    }
    @Test public void ordinaryStorageStillMovesConsumablesAndMesosInBothWorlds() {
        for (WorldType type : new WorldType[]{WorldType.Normal, WorldType.Reboot}) {
            Char chr = player(type); Trunk trunk = chr.getAccount().getTrunk();
            Item pot = potion(); chr.getConsumeInventory().getItems().add(pot);
            NpcHandlerModule.handleTrunkPutItem(put(pot, 3), chr, trunk);
            assertEquals(7, pot.getQuantity()); assertEquals(3, trunk.getItems().get(0).getQuantity());
            NpcHandlerModule.handleTrunkGetItem(get(InvType.CONSUME, 2), chr, trunk);
            assertEquals(9, pot.getQuantity()); assertEquals(1, trunk.getItems().get(0).getQuantity());
            NpcHandlerModule.handleTrunkGetMoney(new InPacket(ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(-100).array()), chr, trunk);
            assertEquals(99_900, chr.getMoney()); assertEquals(100, trunk.getMoney());
            NpcHandlerModule.handleTrunkGetMoney(new InPacket(ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(100).array()), chr, trunk);
            assertEquals(100_000, chr.getMoney()); assertEquals(0, trunk.getMoney());
        }
    }
    @Test public void mesoDropMarketAndParcelRequestsRejectBeforeMutation() {
        Char chr = player(WorldType.Reboot); Item pot = potion();
        chr.getConsumeInventory().getItems().add(pot);
        DropHandler.handleUserDropMoneyRequest(chr, new InPacket(new byte[0]));
        MigrationHandler.handleUserMigrateAuctionRequest(chr, new InPacket(new byte[0]));
        chr.sendToAuctionHouse(); assertFalse(chr.isInAuctionHouse());
        chr.setInAuctionHouse(true); // Guard transactions independently of the UI/entry state.
        AuctionHandler.handleAuctionRequest(chr, new InPacket(new byte[]{10}));
        for (byte type : new byte[]{3,5,6}) ParcelHandler.handleParcelRequest(chr, new InPacket(new byte[]{type}));
        assertSame(pot, chr.getConsumeInventory().getItemBySlot(1));
        assertEquals(10, pot.getQuantity()); assertEquals(100_000, chr.getMoney());
    }
    @Test public void miniRoomsAreRefusedWithTheReasonOnce() {
        Char chr = player(WorldType.Reboot); List<Packet> sent = new ArrayList<>();
        var client = new Client(null, new byte[4], new byte[4]) {
            @Override public void write(Packet packet) { sent.add(packet); }
        };
        client.setChr(chr); chr.setClient(client); chr.setUser(new User());
        RoomHandler.handleMiniRoom(chr, new InPacket(new byte[]{(byte) MiniRoomAction.CreateMiniRoom.getVal(), 3}));
        RoomHandler.handleMiniRoom(chr, new InPacket(new byte[]{93}));
        List<String> chats = new ArrayList<>();
        for (Packet packet : sent) {
            var in = new InPacket(packet.getData());
            if (in.decodeShort() == OutHeader.CHAT_MSG.getValue()) { in.decodeShort(); chats.add(in.decodeString()); }
        }
        assertEquals(List.of(HeroicRules.MINI_ROOM_REFUSED), chats);
    }
    private net.swordie.ms.client.Client connection(Char chr) {
        var client = new Client(null, new byte[4], new byte[4]) {
            @Override public void write(net.swordie.ms.connection.Packet packet) { }
        };
        client.setWorldId((byte) chr.getAccount().getWorldId());
        client.setChr(chr); chr.setClient(client); chr.setUser(new User());
        return client;
    }
    private void locker(String method, Char chr, Item item) throws Exception {
        var c = connection(chr);
        var target = CashShopHandler.class.getDeclaredMethod(method,
                Client.class, InPacket.class, Char.class, Trunk.class);
        target.setAccessible(true);
        target.invoke(null, c, new InPacket(ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
                .putLong(item.getId()).array()), chr, chr.getAccount().getTrunk());
    }
    @Test public void lockerMovesCosmeticsButRejectsForgedCombatCashFlags() throws Exception {
        for (int id : new int[]{1002000,1002001}) {
            Char chr = player(WorldType.Reboot); Trunk trunk = chr.getAccount().getTrunk();
            trunk.setLocker(new ArrayList<>());
            Equip item = equip(id); item.setId(777); item.setCash(true); item.setInvType(InvType.DEC);
            chr.getDecInventory().getItems().add(item);
            locker("handleMoveStoL", chr, item);
            if (id == 1002000) {
                assertSame(item, chr.getDecInventory().getItemBySlot(1));
                assertTrue(trunk.getLocker().isEmpty());
                var stored = new CashItemInfo();
                stored.setItem(item); trunk.getLocker().add(stored);
                locker("handleMoveLtoS", chr, item);
                assertSame(stored, trunk.getLocker().get(0));
            } else {
                assertTrue(chr.getDecInventory().getItems().isEmpty());
                assertEquals(1, trunk.getLocker().size());
                locker("handleMoveLtoS", chr, item);
                assertTrue(trunk.getLocker().isEmpty());
                assertSame(item, chr.getDecInventory().getItemBySlot(1));
            }
        }
    }
    @Test public void remoteStorageUsesTheSameGuardAndInteractiveGearStillMoves() {
        for (WorldType type : new WorldType[]{WorldType.Reboot,WorldType.Normal}) {
            Char chr = player(type); var client = connection(chr);
            Trunk trunk = chr.getAccount().getTrunk();
            Equip item = equip(1002000); item.setId(700);
            chr.getEquipInventory().getItems().add(item);
            chr.setInTrunk(true); // ScriptManager.openTrunk and @storage use this same dialog/handler.
            byte[] body = put(item,1).getData();
            byte[] request = new byte[body.length+1]; request[0]=6;
            System.arraycopy(body,0,request,1,body.length);
            NpcHandler.handleUserTrunkRequest(client, new InPacket(request));
            assertEquals(type == WorldType.Reboot ? 0 : 1, trunk.getItems().size());
            if (type == WorldType.Normal) {
                NpcHandlerModule.handleTrunkGetItem(get(InvType.EQUIP,1), chr, trunk);
                assertTrue(trunk.getItems().isEmpty());
            }
            assertEquals(1, chr.getEquipInventory().getItems().size());
        }
    }

    /** A map with one flat floor at y=0, so the drop path can find where an item lands. */
    private static final class FloorField extends net.swordie.ms.world.field.Field {
        private final FieldInfo info;
        FloorField(int id) {
            super(id);
            info = new FieldInfo(id) {
                @Override public net.swordie.ms.world.field.Foothold findFootHoldBelow(net.swordie.ms.util.Position pos) {
                    return new Foothold(1, 0, 0, -500, 0, 500, 0, 0, 0, 0);
                }
            };
        }
        @Override public FieldInfo getInfo() { return info; }
    }
    /** An instance helper that records what is dropped in it, like an altar would. */
    private static final class TakesEye extends net.swordie.ms.world.field.instance.instancehelper.InstanceHelper {
        final List<Item> taken = new ArrayList<>();
        net.swordie.ms.life.drop.Drop lastDrop;
        @Override public void onItemDropped(Char chr, Item item, int quantity, net.swordie.ms.util.Position at,
                                            net.swordie.ms.life.drop.Drop drop) {
            taken.add(item); lastDrop = drop;
        }
    }
    private Item eye() {
        Item item = new Item(EYE, 1, -1, FileTime.fromType(FileTime.Type.MAX_TIME), InvType.ETC, false, Item.Type.ITEM);
        item.setQuantity(1); return item;
    }
    private List<Integer> recordingConnection(Char chr) {
        List<Integer> headers = new ArrayList<>();
        var client = new Client(null, new byte[4], new byte[4]) {
            @Override public void write(net.swordie.ms.connection.Packet packet) { headers.add(packet.getHeader()); }
        };
        client.setWorldId((byte) chr.getAccount().getWorldId());
        client.setChr(chr); chr.setClient(client); chr.setUser(new User());
        return headers;
    }
    private static int chatHeader() {
        return UserLocal.chatMsg(ChatType.SystemNotice, "-").getHeader();
    }
    // GMS v272 world 52 drops ordinary items: gms-1111-v272-1111-night 2234 Channel 1 23:13:25.755, 2356 Channel 1 24:36:34.935
    @Test public void heroicDropsGoOnTheGroundForTheDropperAndStillReachTheField() {
        Char chr = player(WorldType.Reboot); List<Integer> sent = recordingConnection(chr);
        var field = new FloorField(BossConstants.NORMAL_ZAKUM_FIELD); chr.setField(field); chr.setPosition(new Position(0, -10));
        var helper = new TakesEye();
        var instance = new Instance(chr); instance.setInstanceHelper(helper);
        chr.setInstance(instance);
        Item pot = potion(); chr.getConsumeInventory().getItems().add(pot);
        Item eye = eye(); chr.getEtcInventory().getItems().add(eye);

        InventoryHandler.moveSlot(chr, InvType.CONSUME, (short)1, (short)0, 5);
        assertEquals(5, pot.getQuantity());
        assertEquals(1, helper.taken.size());
        assertEquals("Only the dropper may pick it back up", chr.getId(), helper.lastDrop.getOwnerID());
        assertFalse(sent.contains(chatHeader()));

        sent.clear();
        InventoryHandler.moveSlot(chr, InvType.ETC, (short)1, (short)0, 1);
        assertNull("The altar's summon item leaves the inventory", chr.getEtcInventory().getItemBySlot(1));
        assertEquals(2, helper.taken.size()); assertEquals(EYE, helper.taken.get(1).getItemId());
        assertEquals("Only the dropper may pick it back up", chr.getId(), helper.lastDrop.getOwnerID());
        assertFalse(sent.contains(chatHeader()));
    }
    @Test public void heroicDropsStayTheDroppersAndInteractiveDropsAreFree() {
        for (WorldType type : new WorldType[]{WorldType.Reboot, WorldType.Normal}) {
            Char chr = player(type); recordingConnection(chr);
            var field = new FloorField(100000000); chr.setField(field); chr.setPosition(new Position(0, -10));
            Item eye = eye(); chr.getEtcInventory().getItems().add(eye);
            InventoryHandler.moveSlot(chr, InvType.ETC, (short)1, (short)0, 1);
            assertNull(chr.getEtcInventory().getItemBySlot(1)); assertEquals(1, field.getDrops().size());
            assertEquals(type == WorldType.Reboot ? chr.getId() : 0, field.getDrops().iterator().next().getOwnerID());
        }
    }

}

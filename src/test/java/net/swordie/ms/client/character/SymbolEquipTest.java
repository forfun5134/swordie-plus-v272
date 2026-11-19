package net.swordie.ms.client.character;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.item.InventoryHandler;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * Putting a symbol on, as a player drags it in the symbol window: the client puts any symbol of a kind in any open
 * slot of that kind (v272: Morass sent to -1602 with three Arcane slots open), and the worn symbol's Arcane Force
 * counts at once.
 */
public class SymbolEquipTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int VANISHING_JOURNEY = 1712001;
    private static final int MORASS = 1712005;
    private static final int TALLAHART = 1714000;
    private static final int GEARDOCK = 1714001;
    /** Etc.wz/SymbolInfo.img GrandAuthentic/addLine: the quests that open the two Grand Sacred slots, in order */
    private static final int TALLAHART_LINE = 36996;
    private static final int GEARDOCK_LINE = 36873;
    private static final int[] FIRST_THREE_AREAS = {1465, 34218, 34330};

    private Char chr;
    private final Map<Integer, EquipItemInfo> previous = new HashMap<>();

    @Before
    public void setUp() {
        for (int id : new int[]{VANISHING_JOURNEY, MORASS, TALLAHART, GEARDOCK}) {
            EquipItemInfo info = new EquipItemInfo();
            info.setItemId(id);
            info.setrLevel((short) 200);
            previous.put(id, ItemData.equips.put(id, info));
        }
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        World world = new World(WorldId.Bera, "test", 0, "", 100, 100, 0, 0, false, WorldType.Normal);
        chr = new Char() {
            @Override
            public World getWorld() {
                return world;
            }

            @Override
            public Union getUnion() {
                return null;
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().setAvatarLook(new AvatarLook(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(104);
        chr.setUser(new User());
        chr.setAccount(new Account(204, world.getWorldId().getVal()));
        chr.getAvatarData().getCharacterStat().setJob(212);
        chr.getAvatarData().getCharacterStat().setLevel(240);
        Char owner = chr;
        chr.getInventories().forEach(inv -> inv.setChr(owner));
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                promise.setSuccess();
            }
        });
        Client client = new Client(channel, new byte[4], new byte[4]);
        client.setChr(chr);
        client.setFieldTestGate(true);
        chr.setClient(client);
        for (int q : FIRST_THREE_AREAS) {
            chr.getQuestManager().getQuests().put(q, new Quest(q, QuestStatus.Completed));
        }
        chr.getQuestManager().getQuests().put(34270, new Quest(34270, QuestStatus.Started));
    }

    @After
    public void tearDown() {
        previous.forEach((id, info) -> {
            if (info == null) {
                ItemData.equips.remove(id);
            } else {
                ItemData.equips.put(id, info);
            }
        });
    }

    private Equip bagSymbol(int itemId, int slot) {
        Equip e = new Equip();
        e.setItemId(itemId);
        e.setQuantity(1);
        e.setType(Item.Type.EQUIP);
        e.initSymbolStats(1, 1, chr.getJob());
        e.setBagIndex(slot);
        e.setInvType(InvType.EQUIP);
        chr.getEquipInventory().addItem(e);
        return e;
    }

    @Test
    public void anySymbolGoesInAnyOpenSlotOfItsKind() {
        assertTrue(SymbolAreas.fitsSlot(MORASS, BodyPart.AFLachelein));
        assertTrue(SymbolAreas.isSlotOpen(chr.getQuestManager(), MORASS, BodyPart.AFLachelein));
        assertFalse(SymbolAreas.isSlotOpen(chr.getQuestManager(), MORASS, BodyPart.AFArcana));
        assertFalse(SymbolAreas.fitsSlot(MORASS, BodyPart.AUSCernium));
        assertFalse(SymbolAreas.fitsSlot(1713000, BodyPart.AFVanishinJourney));
    }

    /** console 2026-11-15 12:51 asdas: Morass to -1602 was refused as an invalid position. */
    @Test
    public void morassEquipsInTheThirdSlot() {
        Equip morass = bagSymbol(MORASS, 27);

        InventoryHandler.moveSlot(chr, InvType.EQUIP, (short) 27, (short) -1602, 1);

        assertSame(morass, chr.getEquippedInventory().getItemBySlot(1602));
        assertNull(chr.getEquipInventory().getItemBySlot(27));
        assertEquals(30, chr.getTotalStat(BaseStat.arc));
    }

    /**
     * 1117-evening Challenger World 4 Events 18:26:54.052, a symbol put on at -1600: INVENTORY_OPERATION, STAT_CHANGED,
     * then USER_COMMON_ID_PAIR, as after every v272 equip and unequip.
     */
    @Test
    public void equipEndsWithStatChangeThenCommonPair() {
        List<Integer> headers = new ArrayList<>();
        Client client = new Client(null, new byte[4], new byte[4]) {
            @Override
            public void write(Packet packet) {
                headers.add(packet.getHeader());
            }
        };
        client.setChr(chr);
        chr.setClient(client);
        bagSymbol(MORASS, 27);

        InventoryHandler.moveSlot(chr, InvType.EQUIP, (short) 27, (short) -1602, 1);

        assertEquals(headers.toString(), List.of((int) OutHeader.INVENTORY_OPERATION.getValue(),
                (int) OutHeader.STAT_CHANGED.getValue(), (int) OutHeader.USER_COMMON_ID_PAIR.getValue()),
                headers.subList(headers.size() - 3, headers.size()));
    }

    @Test
    public void aShutSlotStaysShut() {
        Equip morass = bagSymbol(MORASS, 27);

        InventoryHandler.moveSlot(chr, InvType.EQUIP, (short) 27, (short) -1603, 1);

        assertNull(chr.getEquippedInventory().getItemBySlot(1603));
        assertSame(morass, chr.getEquipInventory().getItemBySlot(27));
        assertEquals(0, chr.getTotalStat(BaseStat.arc));
    }

    private void complete(int quest) {
        chr.getQuestManager().getQuests().put(quest, new Quest(quest, QuestStatus.Completed));
    }

    @Test
    public void tallahartWaitsForItsAddLineQuest() {
        Equip tallahart = bagSymbol(TALLAHART, 8);

        InventoryHandler.moveSlot(chr, InvType.EQUIP, (short) 8, (short) -BodyPart.GSSTallahart.getVal(), 1);

        assertNull(chr.getEquippedInventory().getItemBySlot(BodyPart.GSSTallahart.getVal()));
        assertSame(tallahart, chr.getEquipInventory().getItemBySlot(8));

        complete(TALLAHART_LINE);
        InventoryHandler.moveSlot(chr, InvType.EQUIP, (short) 8, (short) -BodyPart.GSSTallahart.getVal(), 1);

        assertSame(tallahart, chr.getEquippedInventory().getItemBySlot(BodyPart.GSSTallahart.getVal()));
        assertNull(chr.getEquipInventory().getItemBySlot(8));
        assertEquals(10, chr.getTotalStat(BaseStat.authForce));
    }

    @Test
    public void geardocksSlotOpensAfterBothGrandLines() {
        Equip geardock = bagSymbol(GEARDOCK, 9);
        complete(TALLAHART_LINE);

        InventoryHandler.moveSlot(chr, InvType.EQUIP, (short) 9, (short) -BodyPart.GSSGeardock.getVal(), 1);

        assertNull(chr.getEquippedInventory().getItemBySlot(BodyPart.GSSGeardock.getVal()));
        assertSame(geardock, chr.getEquipInventory().getItemBySlot(9));

        complete(GEARDOCK_LINE);
        InventoryHandler.moveSlot(chr, InvType.EQUIP, (short) 9, (short) -BodyPart.GSSGeardock.getVal(), 1);

        assertSame(geardock, chr.getEquippedInventory().getItemBySlot(BodyPart.GSSGeardock.getVal()));
    }

    @Test
    public void theGeardockLineAloneOpensNoGrandSlot() {
        bagSymbol(TALLAHART, 8);
        complete(GEARDOCK_LINE);

        InventoryHandler.moveSlot(chr, InvType.EQUIP, (short) 8, (short) -BodyPart.GSSTallahart.getVal(), 1);

        assertNull(chr.getEquippedInventory().getItemBySlot(BodyPart.GSSTallahart.getVal()));
    }

    @Test
    public void aGrandSacredSymbolIsWornOnce() {
        complete(TALLAHART_LINE);
        complete(GEARDOCK_LINE);
        bagSymbol(TALLAHART, 8);
        Equip second = bagSymbol(TALLAHART, 9);
        InventoryHandler.moveSlot(chr, InvType.EQUIP, (short) 8, (short) -BodyPart.GSSTallahart.getVal(), 1);

        InventoryHandler.moveSlot(chr, InvType.EQUIP, (short) 9, (short) -BodyPart.GSSGeardock.getVal(), 1);

        assertSame(second, chr.getEquipInventory().getItemBySlot(9));
        assertEquals(10, chr.getTotalStat(BaseStat.authForce));
    }

    @Test
    public void theSameSymbolIsWornOnce() {
        bagSymbol(VANISHING_JOURNEY, 3);
        Equip second = bagSymbol(VANISHING_JOURNEY, 4);
        InventoryHandler.moveSlot(chr, InvType.EQUIP, (short) 3, (short) -1600, 1);

        InventoryHandler.moveSlot(chr, InvType.EQUIP, (short) 4, (short) -1601, 1);

        assertSame(second, chr.getEquipInventory().getItemBySlot(4));
        assertEquals(30, chr.getTotalStat(BaseStat.arc));
    }
}

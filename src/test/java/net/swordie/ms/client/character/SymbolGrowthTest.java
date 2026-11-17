package net.swordie.ms.client.character;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.item.ItemHandler;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

/**
 * What a player sees when growing a symbol in the symbol window, against GMS v272: merging another copy keeps the
 * higher level and adds the other's whole growth (EXP may pass the next level's need), a level up spends that EXP
 * and the mesos, and the worn symbol's Arcane Force and main stat count on the server right away.
 */
public class SymbolGrowthTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int VANISHING_JOURNEY = 1712001;
    private static final int CHU_CHU = 1712002;
    private static final int CERNIUM = 1713000;
    private static final int TALLAHART = 1714000;
    private static final int GEARDOCK = 1714001;
    private static final int MAGICIAN = 212;

    private Char chr;
    private List<OutPacket> sent;

    @Before
    public void setUp() {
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
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(103);
        chr.setAccount(new Account(203, world.getWorldId().getVal()));
        chr.getAvatarData().getCharacterStat().setJob(MAGICIAN);
        chr.getAvatarData().getCharacterStat().setLevel(240);
        Char owner = chr;
        chr.getInventories().forEach(inv -> inv.setChr(owner));
        sent = new ArrayList<>();
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                sent.add((OutPacket) message);
                promise.setSuccess();
            }
        });
        Client client = new Client(channel, new byte[4], new byte[4]);
        client.setChr(chr);
        client.setFieldTestGate(true);
        chr.setClient(client);
    }

    private Equip symbol(int itemId, int level, int exp, int slot, boolean worn) {
        Equip e = new Equip();
        e.setItemId(itemId);
        e.setQuantity(1);
        e.setType(Item.Type.EQUIP);
        e.initSymbolStats(level, exp, chr.getJob());
        e.setBagIndex(slot);
        if (worn) {
            e.setInvType(InvType.EQUIPPED);
            chr.getEquippedInventory().addItem(e);
            chr.getEquippedInventory().recalcBaseStats(chr);
        } else {
            e.setInvType(InvType.EQUIP);
            chr.getEquipInventory().addItem(e);
        }
        return e;
    }

    private void request(String hex) {
        sent.clear();
        ItemHandler.handleUserArcaneSymbolRequest(chr, new InPacket(hexBytes(hex)));
    }

    private static byte[] hexBytes(String hex) {
        String h = hex.replace(" ", "");
        byte[] b = new byte[h.length() / 2];
        for (int i = 0; i < b.length; i++) {
            b[i] = (byte) Integer.parseInt(h.substring(2 * i, 2 * i + 2), 16);
        }
        return b;
    }

    private OutPacket last() {
        return sent.get(sent.size() - 1);
    }

    /** 2016 Channel 1 20:21:24.283-.391: a Lv 10 Chu Chu from the bag into the worn Lv 1 one gives Lv 10, EXP 1. */
    @Test
    public void mergingAHigherLevelCopyTakesItsLevel() {
        Equip worn = symbol(CHU_CHU, 1, 1, 1601, true);
        symbol(CHU_CHU, 10, 0, 30, false);
        assertEquals(30, chr.getTotalStat(BaseStat.arc));

        request("00000000 1E000000 BEF9FFFF");

        assertEquals(10, worn.getSymbolLevel());
        assertEquals(1, worn.getSymbolExp());
        assertEquals(120, worn.getArc());
        assertNull(chr.getEquipInventory().getItemBySlot(30));
        assertEquals(120, chr.getTotalStat(BaseStat.arc));
        assertEquals(ItemConstants.getArcaneSymbolStatByLevel(10), chr.getTotalStat(BaseStat.inte));
        assertBytes("FB0A 00000000 00000000", last());
    }

    /** 2026-11-11 2356 Channel 1 24:28:11.206-.331: a worn Lv 2 (EXP 1) takes a Lv 10 copy: Lv 10, EXP 13. */
    @Test
    public void theLowerSymbolsWholeGrowthIsKept() {
        Equip worn = symbol(VANISHING_JOURNEY, 2, 1, 1600, true);
        symbol(VANISHING_JOURNEY, 10, 0, 20, false);

        request("00000000 14000000 BFF9FFFF");

        assertEquals(10, worn.getSymbolLevel());
        assertEquals(13, worn.getSymbolExp());
    }

    /** friend1112 5.txt 18:12:15.897: EXP 453 at Lv 10, past the 111 the next level needs. */
    @Test
    public void growthIsNotCutAtTheNextLevel() {
        Equip worn = symbol(VANISHING_JOURNEY, 10, 53, 1600, true);
        symbol(VANISHING_JOURNEY, 1, 400, 5, false);

        request("00000000 05000000 C0F9FFFF");

        assertEquals(10, worn.getSymbolLevel());
        assertEquals(453, worn.getSymbolExp());
    }

    /** friend1112 5.txt 18:12:19.447: each request raises one level, the leftover EXP stays, Arcane Force counts. */
    @Test
    public void levelUpSpendsExpAndMesosAndRaisesArcaneForce() {
        Equip worn = symbol(VANISHING_JOURNEY, 10, 453, 1600, true);
        long cost = ItemConstants.getSymbolMoneyReqByLevel(10, VANISHING_JOURNEY);
        chr.getAvatarData().getCharacterStat().setMoney(cost + 5);

        request("01000000 40060000");

        assertEquals(11, worn.getSymbolLevel());
        assertEquals(342, worn.getSymbolExp());
        assertEquals(5, chr.getMoney());
        assertEquals(130, chr.getTotalStat(BaseStat.arc));
        assertEquals(ItemConstants.getArcaneSymbolStatByLevel(11), chr.getTotalStat(BaseStat.inte));
        assertBytes("FB0A 01000000 00000000 C0F9FFFF", last());

        chr.getAvatarData().getCharacterStat().setMoney(Long.MAX_VALUE / 2);
        request("01000000 40060000");
        request("01000000 40060000");
        assertEquals(13, worn.getSymbolLevel());
        assertEquals(55, worn.getSymbolExp());
    }

    /** Six Lv 20 symbols are 1,320 Arcane Force (220 each), the force Limina asks for. */
    @Test
    public void everyWornSymbolAddsItsForce() {
        for (int i = 0; i < 6; i++) {
            symbol(VANISHING_JOURNEY + i, 20, 0, 1600 + i, true);
        }
        assertEquals(1320, chr.getTotalStat(BaseStat.arc));
    }

    /** friend1112b lethe 6.txt 21:35:53.727-.769: Sacred Symbols merge the same way and answer on their own packet. */
    @Test
    public void sacredSymbolsMergeAndCountAsSacredPower() {
        Equip worn = symbol(CERNIUM, 1, 1, 1700, true);
        symbol(CERNIUM, 5, 0, 17, false);

        request("00000000 11000000 5BF9FFFF");

        assertEquals(5, worn.getSymbolLevel());
        assertEquals(1, worn.getSymbolExp());
        assertEquals(50, chr.getTotalStat(BaseStat.authForce));
        assertBytes("FC0A 00000000 00000000", last());
    }

    @Test
    public void grandSacredSymbolsAnswerOnTheGrandPacket() {
        Equip worn = symbol(TALLAHART, 1, 1, 1800, true);
        symbol(TALLAHART, 1, 1, 3, false);

        request("00000000 03000000 18F9FFFF");

        assertEquals(2, worn.getSymbolExp());
        assertBytes("FD0A 00000000 00000000", last());
    }

    @Test
    public void geardockMergesIntoTheWornCopy() {
        Equip worn = symbol(GEARDOCK, 1, 1, 1751, true);
        symbol(GEARDOCK, 3, 2, 4, false);

        request("00000000 04000000 29F9FFFF");

        assertEquals(3, worn.getSymbolLevel());
        assertNull(chr.getEquipInventory().getItemBySlot(4));
        assertEquals(30, chr.getTotalStat(BaseStat.authForce));
        assertBytes("FD0A 00000000 00000000", last());
    }

    @Test
    public void grandSacredSymbolsLevelUpToEleven() {
        int need = ItemConstants.getRequiredSymbolExp(1, TALLAHART);
        Equip worn = symbol(TALLAHART, 1, need + 3, 1750, true);
        long cost = ItemConstants.getSymbolMoneyReqByLevel(1, TALLAHART);
        chr.getAvatarData().getCharacterStat().setMoney(cost);

        request("01000000 D6060000");

        assertEquals(2, worn.getSymbolLevel());
        assertEquals(3, worn.getSymbolExp());
        assertEquals(0, chr.getMoney());
        assertEquals(20, chr.getTotalStat(BaseStat.authForce));
        assertBytes("FD0A 01000000 00000000 2AF9FFFF", last());

        Equip max = symbol(GEARDOCK, ItemConstants.MAX_GRAND_SYMBOL_LEVEL, 1000, 1751, true);
        chr.getAvatarData().getCharacterStat().setMoney(Long.MAX_VALUE / 2);
        request("01000000 D7060000");
        assertEquals(ItemConstants.MAX_GRAND_SYMBOL_LEVEL, max.getSymbolLevel());
    }

    @Test
    public void aMaxLevelSymbolTakesNoMoreCopies() {
        Equip worn = symbol(CHU_CHU, ItemConstants.MAX_ARCANE_SYMBOL_LEVEL, 0, 1601, true);
        Equip copy = symbol(CHU_CHU, 1, 1, 30, false);

        request("02000000 821F1A00");

        assertEquals(ItemConstants.MAX_ARCANE_SYMBOL_LEVEL, worn.getSymbolLevel());
        assertEquals(0, worn.getSymbolExp());
        assertSame(copy, chr.getEquipInventory().getItemBySlot(30));
        assertBytes("FB0A 00000000 00000000", last());
    }

    @Test
    public void allCopiesGoIntoASymbolBelowMaxLevel() {
        Equip worn = symbol(CHU_CHU, 1, 1, 1601, true);
        symbol(CHU_CHU, 1, 1, 30, false);
        symbol(CHU_CHU, 1, 1, 31, false);

        request("02000000 821F1A00");

        assertNull(chr.getEquipInventory().getItemBySlot(30));
        assertNull(chr.getEquipInventory().getItemBySlot(31));
        assertEquals(1, worn.getSymbolLevel());
        assertEquals(3, worn.getSymbolExp());
    }
}

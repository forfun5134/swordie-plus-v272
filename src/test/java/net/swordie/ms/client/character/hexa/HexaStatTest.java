package net.swordie.ms.client.character.hexa;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.connection.packet.HexaPacket;
import net.swordie.ms.constants.HexaConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.HexaCoreData;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;

/**
 * HEXA Stat nodes against GMS (HEXA STAT Increase.txt and HEXA STAT 2nd Node.txt, build 271; the v272 client reads
 * HEXA_STAT_UPDATE the same way, 272 0x1407ec950) and the v272 Etc.wz HexaCore.img hexaStat values: a node starts
 * with every line at level 0, and its lines count in the character's stats.
 */
public class HexaStatTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int NODE_I = 50000000;
    private static final int NODE_II = 50000001;
    private static final int CRIT_DAMAGE = 0;
    private static final int BOSS_DAMAGE = 1;
    private static final int IGNORE_DEFENSE = 2;
    private static final int DAMAGE = 3;
    private static final int MATT = 5;
    private static final int MAIN_STAT = 6;
    private static final int MAGICIAN = 212;
    private static final int FRAGMENT = 4009547;

    private Char chr;
    private List<OutPacket> sent;

    @Before
    public void setUp() {
        Assume.assumeTrue("no v272 Etc.wz HexaCore.img", HexaCoreData.getStatValue(BOSS_DAMAGE, 10, true) == 2000);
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
        chr.setId(105);
        chr.setAccount(new Account(205, world.getWorldId().getVal()));
        chr.getAvatarData().getCharacterStat().setJob(MAGICIAN);
        chr.getAvatarData().getCharacterStat().setLevel(270);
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

    private HexaStat node(int coreId, int... typeLevels) {
        HexaStat stat = new HexaStat(coreId);
        for (int i = 0; i < 3; i++) {
            stat.setType(i, typeLevels[2 * i]);
            stat.setLevel(i, typeLevels[2 * i + 1]);
        }
        chr.getHexaStats().add(stat);
        return stat;
    }

    private static byte[] hexBytes(String hex) {
        String h = hex.replace(" ", "");
        byte[] b = new byte[h.length() / 2];
        for (int i = 0; i < b.length; i++) {
            b[i] = (byte) Integer.parseInt(h.substring(2 * i, 2 * i + 2), 16);
        }
        return b;
    }

    private OutPacket lastStatUpdate() {
        OutPacket update = null;
        for (OutPacket p : sent) {
            if (p.getHeader() == OutHeader.HEXA_STAT_UPDATE.getValue()) {
                update = p;
            }
        }
        return update;
    }

    /** HEXA STAT Increase.txt 17:46:32.400: the node GMS opens has IED, Magic ATT and crit damage all at level 0. */
    @Test
    public void anActivatedNodeStartsAtLevelZero() {
        chr.getQuestManager().getQuests().put(HexaConstants.SIXTH_JOB_QUEST,
                new Quest(HexaConstants.SIXTH_JOB_QUEST, QuestStatus.Completed));
        HexaModule.addSolErda(chr, 20);
        Item fragments = new Item();
        fragments.setItemId(FRAGMENT);
        fragments.setQuantity(100);
        fragments.setType(Item.Type.ITEM);
        fragments.setInvType(InvType.ETC);
        fragments.setBagIndex(1);
        chr.getEtcInventory().addItem(fragments);

        HexaModule.handleOperation(chr, new InPacket(hexBytes("02000000 80F0FA02 02000000 05000000 00000000")));

        assertBytes("5F02 01000000 80F0FA02 80F0FA02 00000000 01000000 02000000 00000000 05000000 00000000"
                + " 00000000 00000000 80F0FA02 01000000 00000000 FFFFFFFF 00000000 FFFFFFFF 00000000 FFFFFFFF"
                + " 00000000 01000000 80F0FA02 80F0FA02 00000000 00000000 00000000", lastStatUpdate());
        assertEquals(0, chr.getHexaStats().get(0).getTotalLevel());
    }

    /** HEXA STAT 2nd Node.txt 20:29:52.720: node I at 8 / 5 / 7, node II just opened, as the client reads them. */
    @Test
    public void twoNodesAsGmsSendsThem() {
        node(NODE_I, IGNORE_DEFENSE, 8, MATT, 5, CRIT_DAMAGE, 7);
        node(NODE_II, BOSS_DAMAGE, 0, MATT, 0, CRIT_DAMAGE, 0);

        assertBytes("5F02 02000000 80F0FA02 80F0FA02 00000000 01000000 02000000 08000000 05000000 05000000"
                + " 00000000 07000000 80F0FA02 01000000 00000000 FFFFFFFF 00000000 FFFFFFFF 00000000 FFFFFFFF"
                + " 00000000 81F0FA02 81F0FA02 00000000 01000000 01000000 00000000 05000000 00000000 00000000"
                + " 00000000 81F0FA02 01000000 00000000 FFFFFFFF 00000000 FFFFFFFF 00000000 FFFFFFFF 00000000"
                + " 02000000 80F0FA02 80F0FA02 00000000 81F0FA02 81F0FA02 00000000 00000000 00000000",
                HexaPacket.statUpdate(chr));
    }

    @Test
    public void theLinesCountInTheCharactersStats() {
        int ied = chr.getTotalStat(BaseStat.ied);
        int mad = chr.getTotalStat(BaseStat.mad);
        int bossDamage = chr.getTotalStat(BaseStat.bd);
        int damage = chr.getTotalStat(BaseStat.damR);
        int inte = chr.getTotalStat(BaseStat.inte);

        node(NODE_I, IGNORE_DEFENSE, 8, MATT, 5, CRIT_DAMAGE, 7);
        node(NODE_II, BOSS_DAMAGE, 10, DAMAGE, 4, MAIN_STAT, 5);

        assertEquals(ied + 13, chr.getTotalStat(BaseStat.ied)); // main lv 8: ignoreMobpdpRPerM 1300
        assertEquals(mad + 25, chr.getTotalStat(BaseStat.mad)); // additional lv 5: madX 25
        assertEquals(bossDamage + 20, chr.getTotalStat(BaseStat.bd)); // main lv 10: bdRPerM 2000
        assertEquals(damage + 3, chr.getTotalStat(BaseStat.damR)); // additional lv 4: damRPerM 300
        assertEquals(inte + 500, chr.getTotalStat(BaseStat.inte)); // additional lv 5: indieStat 5, in hundreds
        assertEquals(2.45, HexaEffects.getStat(chr, BaseStat.crDmg), 1e-9); // additional lv 7: cdPerM 245
    }

    private void sixthJob() {
        chr.getQuestManager().getQuests().put(HexaConstants.SIXTH_JOB_QUEST,
                new Quest(HexaConstants.SIXTH_JOB_QUEST, QuestStatus.Completed));
    }

    private OutPacket lastMessage() {
        OutPacket message = null;
        for (OutPacket p : sent) {
            if (p.getHeader() == OutHeader.HEXA_MESSAGE.getValue()) {
                message = p;
            }
        }
        return message;
    }

    /** "[Stat] SaveToSubSlot" (272 0x1430aa160): a node at its max level 20 copies its main slot to the sub slot. */
    @Test
    public void aSaveFillsTheSubSlot() {
        sixthJob();
        node(NODE_I, BOSS_DAMAGE, 10, DAMAGE, 4, MAIN_STAT, 6);

        HexaModule.handleOperation(chr, new InPacket(hexBytes("04000000 80F0FA02")));

        assertBytes("5F02 01000000 80F0FA02 80F0FA02 00000000 01000000 01000000 0A000000 03000000 04000000"
                + " 06000000 06000000 80F0FA02 01000000 01000000 01000000 0A000000 03000000 04000000 06000000"
                + " 06000000 01000000 80F0FA02 80F0FA02 00000000 00000000 00000000", lastStatUpdate());
        assertBytes("5D02 04000000 00000000", lastMessage());
    }

    @Test
    public void aNodeBelowItsMaxLevelIsNotSaved() {
        sixthJob();
        HexaStat stat = node(NODE_I, BOSS_DAMAGE, 10, DAMAGE, 4, MAIN_STAT, 5);

        HexaModule.handleOperation(chr, new InPacket(hexBytes("04000000 80F0FA02")));

        assertEquals(false, stat.isSubSaved());
        assertEquals(null, lastStatUpdate());
    }

    /** "[Stat] SetUsingSlot" (272 0x1430b9e60): the saved lines count while the main slot is reset and rolled again. */
    @Test
    public void theSubSlotInUseGivesTheStats() {
        sixthJob();
        int bossDamage = chr.getTotalStat(BaseStat.bd);
        node(NODE_I, BOSS_DAMAGE, 10, DAMAGE, 4, MAIN_STAT, 6);
        HexaModule.handleOperation(chr, new InPacket(hexBytes("04000000 80F0FA02")));
        HexaModule.handleOperation(chr, new InPacket(hexBytes("05000000 80F0FA02 01000000")));
        chr.getAvatarData().getCharacterStat().setMoney(HexaConstants.STAT_RESET_MESO);
        HexaModule.handleOperation(chr, new InPacket(hexBytes("06000000 80F0FA02")));

        HexaStat stat = chr.getHexaStats().get(0);
        assertEquals(0, stat.getTotalLevel());
        assertEquals(HexaStat.SUB_SLOT, stat.getUsingSlot());
        assertEquals(bossDamage + 20, chr.getTotalStat(BaseStat.bd));
        assertBytes("5F02 01000000 80F0FA02 80F0FA02 00000000 01000000 01000000 00000000 03000000 00000000"
                + " 06000000 00000000 80F0FA02 01000000 01000000 01000000 0A000000 03000000 04000000 06000000"
                + " 06000000 01000000 80F0FA02 80F0FA02 01000000 00000000 00000000", lastStatUpdate());

        HexaModule.handleOperation(chr, new InPacket(hexBytes("05000000 80F0FA02 00000000")));
        assertBytes("5D02 05000000 00000000", lastMessage());
        assertEquals(bossDamage, chr.getTotalStat(BaseStat.bd));
    }

    @Test
    public void anEmptySubSlotCannotBeUsed() {
        sixthJob();
        HexaStat stat = node(NODE_I, BOSS_DAMAGE, 10, DAMAGE, 4, MAIN_STAT, 6);

        HexaModule.handleOperation(chr, new InPacket(hexBytes("05000000 80F0FA02 01000000")));

        assertEquals(HexaStat.MAIN_SLOT, stat.getUsingSlot());
        assertEquals(null, lastStatUpdate());
    }
}

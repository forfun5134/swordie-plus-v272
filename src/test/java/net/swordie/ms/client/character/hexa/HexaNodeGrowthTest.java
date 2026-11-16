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
import net.swordie.ms.constants.HexaConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.HexaCoreData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * What a 6th job player gets from the HEXA Matrix window with the v272 data (Etc.wz HexaCore.img): activating a node
 * pays the window's own activation cost (the HEXA_MATRIX_INFORMATION table, which matches GMS v272, golden
 * hexaMatrixInformationV272) and gives the node's skills level 1; enhancing pays the window's per-level cost and raises
 * the skills with the node. The request layouts are the v272 client's senders (0x14309c840 activate: 4 op, 4 core;
 * 0x14309f180 enhance: 4 op, 4 core, 4 from, 4 to, 4 Sol Erda, 4 fragments).
 */
public class HexaNodeGrowthTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final short ARCH_MAGE_FP = 212;

    private Char chr;
    private final List<OutPacket> sent = new ArrayList<>();

    @Before
    public void setUp() {
        GameDataAssume.wz();
        GameDataAssume.skills();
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
        chr.getAvatarData().getCharacterStat().setJob(ARCH_MAGE_FP);
        chr.getAvatarData().getCharacterStat().setLevel(265);
        Char owner = chr;
        chr.getInventories().forEach(inv -> inv.setChr(owner));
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
        for (int q : new int[]{QuestConstants.FIFTH_JOB_QUEST, HexaConstants.SIXTH_JOB_QUEST}) {
            chr.getQuestManager().getQuests().put(q, new Quest(q, QuestStatus.Completed));
        }
        Quest solErda = new Quest(HexaConstants.SOL_ERDA_QUEST, QuestStatus.Started);
        solErda.setQrValue("0=20;0exp=0");
        chr.getQuestManager().getQuests().put(HexaConstants.SOL_ERDA_QUEST, solErda);
    }

    private void fragments(int count) {
        Item item = new Item();
        item.setItemId(HexaConstants.SOL_ERDA_FRAGMENTS[0]);
        item.setQuantity(count);
        item.setType(Item.Type.ITEM);
        item.setInvType(InvType.ETC);
        item.setBagIndex(1);
        chr.getEtcInventory().addItem(item);
    }

    private static InPacket request(int... ints) {
        ByteBuffer b = ByteBuffer.allocate(ints.length * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (int i : ints) {
            b.putInt(i);
        }
        return new InPacket(b.array());
    }

    private int masteryCore() {
        return HexaCoreData.getJobCores(ARCH_MAGE_FP).stream()
                .filter(id -> id / 10_000_000 == HexaCoreData.SKILL_CORE + 1).findFirst().orElseThrow();
    }

    private boolean sentAny(OutHeader header) {
        return sent.stream().anyMatch(p -> p.getHeader() == header.getValue());
    }

    @Test
    public void activatingANodePaysTheWindowsCostAndGivesItsSkills() {
        int core = masteryCore();
        HexaCoreData.SkillCore data = HexaCoreData.getSkillCore(core);
        int type = data.getCategory() - 1;
        int erdaCost = HexaConstants.getActivateSolErda(type, data.subType);
        int fragmentCost = HexaConstants.getActivateFragments(type, data.subType);
        fragments(fragmentCost + 7);

        HexaModule.handleOperation(chr, request(HexaOperation.ActivateNode.getVal(), core));

        assertEquals(1, HexaModule.getNodeLevel(chr, core));
        assertEquals(20 - erdaCost, HexaModule.getSolErda(chr));
        assertEquals(7, HexaModule.getFragments(chr));
        for (int skill : data.connectSkills) {
            assertEquals(1, chr.getSkillLevel(skill));
        }
        assertTrue(sentAny(OutHeader.HEXA_MESSAGE));
    }

    @Test
    public void enhancingRaisesTheNodeAndItsSkills() {
        int core = masteryCore();
        HexaCoreData.SkillCore data = HexaCoreData.getSkillCore(core);
        int type = data.getCategory() - 1;
        fragments(10_000);
        HexaModule.handleOperation(chr, request(HexaOperation.ActivateNode.getVal(), core));
        int erda = HexaModule.getSolErda(chr);
        long held = HexaModule.getFragments(chr);
        int erdaCost = HexaConstants.getUpgradeSolErda(type, data.subType, 1)
                + HexaConstants.getUpgradeSolErda(type, data.subType, 2);
        int fragmentCost = HexaConstants.getUpgradeFragments(type, data.subType, 1)
                + HexaConstants.getUpgradeFragments(type, data.subType, 2);

        HexaModule.handleOperation(chr, request(HexaOperation.EnhanceNode.getVal(), core, 1, 3, erdaCost, fragmentCost));

        assertEquals(3, HexaModule.getNodeLevel(chr, core));
        assertEquals(erda - erdaCost, HexaModule.getSolErda(chr));
        assertEquals(held - fragmentCost, HexaModule.getFragments(chr));
        for (int skill : data.connectSkills) {
            assertEquals(3, chr.getSkillLevel(skill));
        }
    }

    @Test
    public void notEnoughSolErdaChangesNothing() {
        int core = masteryCore();
        Quest solErda = chr.getQuestManager().getQuestById(HexaConstants.SOL_ERDA_QUEST);
        solErda.setQrValue("0=0;0exp=0");
        fragments(10_000);

        HexaModule.handleOperation(chr, request(HexaOperation.ActivateNode.getVal(), core));

        assertEquals(0, HexaModule.getNodeLevel(chr, core));
        assertEquals(10_000, HexaModule.getFragments(chr));
    }
}

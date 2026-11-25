package net.swordie.ms.client.character.skills.vmatrix;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.ServerConstants;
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
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * The v272 V Matrix as a Lethe uses it, against GMS v272 with the v272 Etc.wz VCore.img: Nodestones turn into V points
 * (2631527 is worth 3, 2435719 1) and V points buy core levels, which become the cores' skill levels.
 */
public class V271MatrixGrowthTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final short LETHE = 19212;
    private static final int NODESTONE_3 = 2631527;
    private static final int NODESTONE_1 = 2435719;
    private static final int FEL_ASSIZE_BOOST = 20020078;
    private static final int VARGR_BOOST = 20020079;
    private static final int BECKON_VARGR_BOOST_SKILL = 400004398;

    private Char chr;
    private final List<OutPacket> sent = new ArrayList<>();
    private ItemInfo old3;
    private ItemInfo old1;

    @Before
    public void setUp() {
        GameDataAssume.wz();
        GameDataAssume.skills();
        // the game's own cores: other tests in this JVM load the heroic-v271 test VCore.img and leave it loaded
        V271Matrix.loadFrom(new WzFile(ServerConstants.WZ_DIR + "/Etc.wz").getChild("VCore.img"));
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        old3 = ItemData.items.put(NODESTONE_3, consume(NODESTONE_3));
        old1 = ItemData.items.put(NODESTONE_1, consume(NODESTONE_1));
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
        chr.setId(106);
        chr.setAccount(new Account(206, world.getWorldId().getVal()));
        chr.getAvatarData().getCharacterStat().setJob(LETHE);
        chr.getAvatarData().getCharacterStat().setLevel(230);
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
        chr.getQuestManager().getQuests().put(QuestConstants.FIFTH_JOB_QUEST,
                new Quest(QuestConstants.FIFTH_JOB_QUEST, QuestStatus.Completed));
    }

    @After
    public void tearDown() {
        restore(NODESTONE_3, old3);
        restore(NODESTONE_1, old1);
    }

    private static void restore(int id, ItemInfo info) {
        if (info == null) {
            ItemData.items.remove(id);
        } else {
            ItemData.items.put(id, info);
        }
    }

    private static ItemInfo consume(int id) {
        ItemInfo info = new ItemInfo();
        info.setItemId(id);
        info.setInvType(InvType.CONSUME);
        info.setSlotMax(9999);
        return info;
    }

    private void hold(int itemId, int count, int slot) {
        Item item = new Item();
        item.setItemId(itemId);
        item.setQuantity(count);
        item.setType(Item.Type.ITEM);
        item.setInvType(InvType.CONSUME);
        item.setBagIndex(slot);
        chr.getConsumeInventory().addItem(item);
    }

    private void request(int... ints) {
        ByteBuffer b = ByteBuffer.allocate(ints.length * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (int i : ints) {
            b.putInt(i);
        }
        V271Matrix.handleRequest(chr, new InPacket(b.array()));
    }

    /** 2026-11-11 2356 Channel 1 24:44:05.356 (40 x 2631527: 0 -> 120); 1928 Channel 1 20:04:19.519 (6 x 2435719: 0 -> 6) */
    @Test
    public void nodestonesBecomeVPoints() {
        hold(NODESTONE_3, 40, 1);
        hold(NODESTONE_1, 6, 2);

        request(V271Matrix.REQ_GEMSTONE, NODESTONE_3, 40);
        assertEquals(120, V271Matrix.getPoints(chr));
        request(V271Matrix.REQ_GEMSTONE, NODESTONE_1, 6);
        assertEquals(126, V271Matrix.getPoints(chr));
        assertEquals(0, chr.getConsumeInventory().getItems().size());
    }

    /** 2016 Channel 1 20:22:40.388: Beckon: Vargr Boost 1 -> 60 costs 79 (161 -> 82); 2356 Channel 1 24:35:18.834: 0 -> 1 costs 1 */
    @Test
    public void vPointsBuyCoreLevels() {
        hold(NODESTONE_3, 60, 1);
        request(V271Matrix.REQ_GEMSTONE, NODESTONE_3, 60);
        assertEquals(180, V271Matrix.getPoints(chr));

        request(V271Matrix.REQ_LEVEL_UP, VARGR_BOOST, 1);
        assertEquals(179, V271Matrix.getPoints(chr));
        request(V271Matrix.REQ_LEVEL_UP, VARGR_BOOST, 60);
        assertEquals(100, V271Matrix.getPoints(chr));
        assertEquals(60, chr.getSkillLevel(BECKON_VARGR_BOOST_SKILL));

        request(V271Matrix.REQ_LEVEL_UP, FEL_ASSIZE_BOOST, 60);
        assertEquals(20, V271Matrix.getPoints(chr));
    }
}

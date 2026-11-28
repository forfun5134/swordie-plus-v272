package net.swordie.ms.client.character.erdalink;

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
import net.swordie.ms.client.character.hexa.HexaModule;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.ErdaLinkPacket;
import net.swordie.ms.constants.HexaConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.loaders.ErdaLinkData;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Erel Light's 6th job is Erda Link: v272 Etc.wz ErdaLink.img has its board under tree/18112 (center node 1000 =
 * Origin stone 10000 Fall of Melin; top node 0 = rush stone 33, no prevIdx) and HexaCore.img has no cores for 18112.
 * ErdaLinkSolerda.img: origin/origin and rush/default activation costs, solerdaSub fragments. The Origin stone's
 * connectSkill (181141500) is left out: unit tests have no skill data.
 */
public class ErelLightErdaLinkTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final short EREL_LIGHT_4 = 18112;
    private static final short LETHE_4 = 19212;
    private static final int ORIGIN_STONE = 10000;
    private static final int RUSH_STONE = 33;
    private static final int FRAGMENT = 4009548;

    private final List<OutPacket> sent = new ArrayList<>();
    private Char chr;

    private static WzProperty<?> dir(String name, WzProperty<?>... children) {
        WzProperty<?> dir = new WzProperty<>(name, null, WzProperty.Type.SUB_PROPERTY, true);
        for (WzProperty<?> child : children) {
            dir.addChild(child);
        }
        return dir;
    }

    private static WzProperty<?> num(String name, int value) {
        return new WzProperty<>(name, value, WzProperty.Type.COMPRESSED_INTEGER);
    }

    private static WzProperty<?> str(String name, String value) {
        return new WzProperty<>(name, value, WzProperty.Type.STRING);
    }

    private static void loadErelLightBoard() {
        WzProperty<?> board = dir("ErdaLink.img",
                dir("tree", dir("18112",
                        dir("top", dir("0", num("stoneId", RUSH_STONE))),
                        dir("center", dir("1000", num("stoneId", ORIGIN_STONE))))),
                dir("stone", dir("18112",
                        dir("rush", dir("33", num("maxLevel", 1), str("name", "Buff Duration"))),
                        dir("origin", dir("10000", str("name", "Fall of Melin"), num("maxLevel", 30),
                                str("costType", "origin"))))));
        WzProperty<?> costs = dir("ErdaLinkSolerda.img",
                dir("runeStone", dir("activation",
                        dir("origin", dir("origin", num("main", 5), num("sub", 100))),
                        dir("rush", dir("default", num("main", 1), num("sub", 50))))),
                dir("solerdaSub", num("0", 4009548), num("1", 4009547), num("2", 4009550)));
        ErdaLinkData.load(board, null, costs);
    }

    /** The game's own boards when there is game data, for the tests that run after this one in the same JVM. */
    @AfterClass
    public static void dropBoard() {
        WzObject<?, ?> board = null;
        WzFile etc = null;
        try {
            etc = new WzFile(ServerConstants.WZ_DIR + "/Etc.wz");
            board = etc.getChild("ErdaLink.img");
        } catch (RuntimeException e) {
            // no game data
        }
        if (board != null) {
            ErdaLinkData.load(board, etc.getChild("ErdaLinkShineStone.img"), etc.getChild("ErdaLinkSolerda.img"));
        } else {
            ErdaLinkData.load(dir("ErdaLink.img"), null, null);
        }
    }

    @Before
    public void setUp() {
        loadErelLightBoard();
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
        chr.setId(107);
        chr.setAccount(new Account(207, world.getWorldId().getVal()));
        chr.getAvatarData().getCharacterStat().setJob(EREL_LIGHT_4);
        chr.getAvatarData().getCharacterStat().setLevel(260);
        chr.getQuestManager().addQuest(new Quest(QuestConstants.FIFTH_JOB_QUEST, QuestStatus.Completed));
        chr.getQuestManager().addQuest(new Quest(HexaConstants.SIXTH_JOB_QUEST, QuestStatus.Completed));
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

    private static InPacket activateRequest(int stoneId, int category) {
        OutPacket request = new OutPacket();
        request.encodeInt(ErdaLinkPacket.ACTIVATE);
        request.encodeInt(0);
        request.encodeInt(stoneId);
        request.encodeInt(category);
        return new InPacket(request.getData());
    }

    private byte[] lastResult() {
        for (int i = sent.size() - 1; i >= 0; i--) {
            if (sent.get(i).getHeader() == OutHeader.ERDA_LINK_RESULT.getValue()) {
                return sent.get(i).getData();
            }
        }
        throw new AssertionError("no ERDA_LINK_RESULT sent");
    }

    @Test
    public void erelLightsSixthJobIsErdaLinkAndLetheKeepsTheHexaMatrix() {
        assertTrue(ErdaLinkModule.usesErdaLink(EREL_LIGHT_4));
        assertFalse(ErdaLinkModule.usesErdaLink(LETHE_4));
    }

    /** An Erel Light past the 6th job advancement gets the Origin stone at the next login or level up */
    @Test
    public void erelLightsSixthJobOpensItsOriginStone() {
        HexaModule.unlockSixthJob(chr);

        assertTrue(ErdaLinkModule.hasErdaLink(chr));
        assertEquals(1, ErdaLinkModule.getLevel(chr, ORIGIN_STONE));
    }

    /** A fresh Erel Light at 260 with the 5th job done and no 1488 yet gets the 6th job and the Origin stone */
    @Test
    public void freshErelLightAtLevel260GetsTheSixthJob() {
        GameDataAssume.skills(); // completing 1488 reads the quest data
        chr.getQuestManager().getQuests().remove(HexaConstants.SIXTH_JOB_QUEST);
        assertFalse(HexaModule.hasSixthJob(chr));

        HexaModule.unlockSixthJob(chr);

        assertTrue(HexaModule.hasSixthJob(chr));
        assertTrue(ErdaLinkModule.hasErdaLink(chr));
        assertEquals(1, ErdaLinkModule.getLevel(chr, ORIGIN_STONE));
    }

    @Test
    public void erelLightActivatesARushStone() {
        HexaModule.unlockSixthJob(chr);
        Quest solErda = new Quest(HexaConstants.SOL_ERDA_QUEST, QuestStatus.Started);
        solErda.setQrValue("0=1;0exp=0");
        chr.getQuestManager().getQuests().put(HexaConstants.SOL_ERDA_QUEST, solErda);
        Item fragments = new Item(FRAGMENT, 1, -1, FileTime.fromType(FileTime.Type.MAX_TIME), InvType.ETC, false,
                Item.Type.ITEM);
        fragments.setQuantity(60);
        fragments.setId(1);
        chr.getInventoryByType(InvType.ETC).addItem(fragments);

        ErdaLinkModule.handleRequest(chr, activateRequest(RUSH_STONE, ErdaLinkData.RUSH));

        assertArrayEquals(ErdaLinkPacket.activateResult(ErdaLinkPacket.OK, RUSH_STONE, ErdaLinkData.RUSH).getData(),
                lastResult());
        assertEquals(1, ErdaLinkModule.getLevel(chr, RUSH_STONE));
        assertEquals(0, HexaModule.getSolErda(chr));
    }
}

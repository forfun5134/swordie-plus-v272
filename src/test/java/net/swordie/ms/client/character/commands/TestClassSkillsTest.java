package net.swordie.ms.client.character.commands;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.hexa.HexaModule;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.HexaCoreData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * !testclass drops the skills of other classes a reused test character kept, but not the 6th job skills its own HEXA
 * nodes give: their ids sit under the 4th job + 2 (Lethe 19212: 192141500 Eye of Eternity), off the job path.
 */
public class TestClassSkillsTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final short LETHE = 19212;
    private static final int LETHE_ORIGIN_NODE = 10000151;
    private static final int EYE_OF_ETERNITY = 192141500;
    private static final int HAYATO_ORIGIN_NODE = 10000046;
    private static final int SHIN_QUICK_DRAW = 41141500;

    private Char chr;

    @Before
    public void setUp() {
        GameDataAssume.wz();
        GameDataAssume.skills();
        Assume.assumeNotNull("the game data is older than v272", HexaCoreData.getSkillCore(LETHE_ORIGIN_NODE));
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
        chr.getAvatarData().getCharacterStat().setJob(LETHE);
        chr.getAvatarData().getCharacterStat().setLevel(265);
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
    }

    @Test
    public void ownHexaSkillsStayAndAnotherClassesGo() {
        HexaModule.setNodeLevel(chr, LETHE_ORIGIN_NODE, 30);
        HexaModule.setNodeLevel(chr, HAYATO_ORIGIN_NODE, 30);

        AdminCommands.TestClass.dropOtherPathSkills(chr);

        assertEquals(30, chr.getSkill(EYE_OF_ETERNITY).getCurrentLevel());
        assertNull(chr.getSkill(SHIN_QUICK_DRAW));
    }
}

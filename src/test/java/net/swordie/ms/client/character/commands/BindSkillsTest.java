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
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.constants.HexaConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.HexaCoreData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/**
 * !bindskills &lt;ids&gt; right after !testclass on a reused test character: the job's HEXA skills are learned without a
 * relog, a HEXA skill the client keeps off the keys binds the skill whose key casts it, and an id that can't be bound
 * leaves its key empty instead of moving the ids after it up one key.
 */
public class BindSkillsTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final short HERO = 112;
    private static final short ILLIUM = 15212;
    // Etc.wz HexaCore.img: 20000100 HEXA Beam Blade/Rending Edge, 20000146 HEXA Puncture/Final Attack/Cry Valhalla,
    // 20000041 HEXA Radiant Javelin (connectSkillForDesc 152141000, 152141004)
    private static final int BEAM_BLADE_NODE = 20000100;
    private static final int CRY_VALHALLA_NODE = 20000146;
    private static final int RADIANT_JAVELIN_NODE = 20000041;
    private static final int HEXA_BEAM_BLADE = 1141003, BEAM_BLADE = 1111016;
    private static final int HEXA_CRY_VALHALLA = 1141006, CRY_VALHALLA = 1121054;
    private static final int HEXA_RADIANT_JAVELIN = 152141000, HEXA_WINGED_JAVELIN = 152141004;
    private static final int RADIANT_JAVELIN = 152001001, RADIANT_JAVELIN_II = 152120001;
    private static final int LUCENT_BRAND_II = 152110009, WINGS_OF_GLORY = 152111003;
    private static final int DEPLOY_CRYSTAL = 152101003, LONGINUS_SPEAR = 152121004;
    private static final int CRYSTALLINE_SPIRIT = 400021068, FLASH_CRYSTAL_BATTERY = 152121011;

    private Char chr;

    @Before
    public void setUp() {
        GameDataAssume.wz();
        GameDataAssume.skills();
        Assume.assumeNotNull("the game data is older than v272", HexaCoreData.getSkillCore(CRY_VALHALLA_NODE));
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
        chr.setId(108);
        chr.setAccount(new Account(208, world.getWorldId().getVal()));
        chr.getAvatarData().getCharacterStat().setJob(HERO);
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

    private void setJob(short job) {
        chr.getAvatarData().getCharacterStat().setJob(job);
    }

    private void learn(int... ids) {
        for (int id : ids) {
            chr.addSkill(id, 20, 30);
        }
    }

    /** The node is at its level but its skills went with an earlier !testclass as another class */
    private void nodeWithoutItsSkills(int coreId, int... skills) {
        HexaModule.setNodeLevel(chr, coreId, 30);
        for (int id : skills) {
            chr.removeSkill(id);
            assertNull(chr.getSkill(id));
        }
    }

    private List<Integer> resolve(String... ids) {
        String[] args = new String[ids.length + 1];
        args[0] = "bindskills";
        System.arraycopy(ids, 0, args, 1, ids.length);
        List<Integer> out = new ArrayList<>();
        for (Skill s : AdminCommands.BindSkills.resolveIds(chr, args, new ArrayList<>())) {
            out.add(s == null ? null : s.getSkillId());
        }
        return out;
    }

    @Test
    public void maxSkillsGivesBackTheSkillsOfNodesAlreadyAtMax() {
        Quest sixth = new Quest(HexaConstants.SIXTH_JOB_QUEST, QuestStatus.Completed);
        chr.getQuestManager().addQuest(sixth);
        for (int coreId : HexaCoreData.getJobCores(HERO)) {
            HexaModule.setNodeLevel(chr, coreId, HexaCoreData.getSkillCore(coreId).maxLevel);
        }
        chr.removeSkill(HEXA_BEAM_BLADE);
        chr.removeSkill(HEXA_CRY_VALHALLA);

        assertEquals(0, HexaModule.maxAllNodes(chr)); // every node already at its max

        assertEquals(30, chr.getSkill(HEXA_BEAM_BLADE).getCurrentLevel());
        assertEquals(30, chr.getSkill(HEXA_CRY_VALHALLA).getCurrentLevel());
    }

    @Test
    public void heroHexaSkillsBindFromTheirBaseKeysWithoutARelog() {
        learn(BEAM_BLADE, CRY_VALHALLA);
        nodeWithoutItsSkills(BEAM_BLADE_NODE, HEXA_BEAM_BLADE);
        nodeWithoutItsSkills(CRY_VALHALLA_NODE, HEXA_CRY_VALHALLA);

        AdminCommands.BindSkills.learnLinkedSkills(chr);

        assertNotNull(chr.getSkill(HEXA_BEAM_BLADE));
        assertNotNull(chr.getSkill(HEXA_CRY_VALHALLA));
        assertEquals(Arrays.asList(CRY_VALHALLA, BEAM_BLADE), resolve("1141006", "1141003"));
    }

    @Test
    public void hexaRadiantJavelinBindsRadiantJavelinNotAnotherReqOfRadiantJavelinII() {
        setJob(ILLIUM);
        learn(RADIANT_JAVELIN, RADIANT_JAVELIN_II, LUCENT_BRAND_II, WINGS_OF_GLORY, HEXA_RADIANT_JAVELIN);

        Skill keyed = AdminCommands.BindSkills.keyFor(chr, chr.getSkill(HEXA_RADIANT_JAVELIN));

        assertEquals(RADIANT_JAVELIN, keyed.getSkillId());
    }

    /** In game the names decide: HEXA Radiant Javelin and Radiant Javelin II both come down to Radiant Javelin */
    @Test
    public void namesLeadAHexaSkillToItsBaseSkill() {
        if (StringData.getSkillStringById(RADIANT_JAVELIN) == null) {
            StringData.loadSkillStringsFromWz();
        }
        assertEquals("Radiant Javelin", AdminCommands.BindSkills.baseName(HEXA_RADIANT_JAVELIN));
        assertEquals("Radiant Javelin", AdminCommands.BindSkills.baseName(RADIANT_JAVELIN_II));
        assertEquals("Beam Blade", AdminCommands.BindSkills.baseName(HEXA_BEAM_BLADE));
        setJob(ILLIUM);
        learn(RADIANT_JAVELIN, RADIANT_JAVELIN_II, LUCENT_BRAND_II, WINGS_OF_GLORY, HEXA_RADIANT_JAVELIN);

        assertEquals(RADIANT_JAVELIN,
                AdminCommands.BindSkills.keyFor(chr, chr.getSkill(HEXA_RADIANT_JAVELIN)).getSkillId());
    }

    @Test
    public void illiumDriverListKeepsEveryIdOnItsKey() {
        setJob(ILLIUM);
        learn(RADIANT_JAVELIN, RADIANT_JAVELIN_II, LUCENT_BRAND_II, WINGS_OF_GLORY, DEPLOY_CRYSTAL, LONGINUS_SPEAR,
                CRYSTALLINE_SPIRIT, FLASH_CRYSTAL_BATTERY);
        nodeWithoutItsSkills(RADIANT_JAVELIN_NODE, HEXA_RADIANT_JAVELIN);
        AdminCommands.BindSkills.learnLinkedSkills(chr);

        assertEquals(Arrays.asList(DEPLOY_CRYSTAL, RADIANT_JAVELIN, LONGINUS_SPEAR, CRYSTALLINE_SPIRIT,
                FLASH_CRYSTAL_BATTERY), resolve("152101003", "152141000", "152121004", "400021068", "152121011"));
    }

    @Test
    public void anIdThatCantBeBoundLeavesItsKeyEmpty() {
        setJob(ILLIUM);
        learn(DEPLOY_CRYSTAL, CRYSTALLINE_SPIRIT, FLASH_CRYSTAL_BATTERY);

        // 152141000 not learned here; 152101003 twice is one key
        assertEquals(Arrays.asList(DEPLOY_CRYSTAL, null, CRYSTALLINE_SPIRIT, null, FLASH_CRYSTAL_BATTERY),
                resolve("152101003", "152141000", "400021068", "152101003", "152121011"));
    }

    @Test
    public void anotherClassesNodeTeachesNothing() {
        nodeWithoutItsSkills(RADIANT_JAVELIN_NODE, HEXA_RADIANT_JAVELIN, HEXA_WINGED_JAVELIN);

        AdminCommands.BindSkills.learnLinkedSkills(chr); // a Hero

        assertNull(chr.getSkill(HEXA_RADIANT_JAVELIN));
        assertNull(chr.getSkill(HEXA_WINGED_JAVELIN));
    }
}

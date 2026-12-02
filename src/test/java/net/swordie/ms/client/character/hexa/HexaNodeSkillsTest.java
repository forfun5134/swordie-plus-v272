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
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.jobs.Zero;
import net.swordie.ms.client.jobs.adventurer.warrior.Hero;
import net.swordie.ms.connection.OutPacket;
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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Every HEXA node in Etc.wz HexaCore.img gives each of its connectSkill skills at the node's level, and a learned node
 * of the character's job whose skill record went missing gets it back at login (Lethe's Origin node 10000151 lists
 * 192141500 Eye of Eternity, Hayato's 10000046 lists 41141500 Shin Quick Draw).
 */
public class HexaNodeSkillsTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final short LETHE = 19212;
    private static final short HAYATO = 4112;
    private static final short HERO = 112;
    private static final int LETHE_ORIGIN_NODE = 10000151;
    private static final int EYE_OF_ETERNITY = 192141500;
    private static final int SHIN_QUICK_DRAW = 41141500;
    private static final int BEAM_BLADE_NODE = 20000100;
    private static final short ZERO = 10112;
    private static final int ZERO_MASTERY_NODE = 20000038;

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
        chr.setId(106);
        chr.setAccount(new Account(206, world.getWorldId().getVal()));
        chr.getAvatarData().getCharacterStat().setJob(LETHE);
        chr.getAvatarData().getCharacterStat().setLevel(265);
        List<OutPacket> sent = new ArrayList<>();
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

    @Test
    public void everyNodeGivesEveryConnectSkill() {
        List<String> missing = new ArrayList<>();
        int nodes = 0;
        for (HexaCoreData.SkillCore core : HexaCoreData.getSkillCores()) {
            HexaModule.setNodeLevel(chr, core.id, core.maxLevel);
            nodes++;
            for (int skillId : core.connectSkills) {
                if (chr.getSkill(skillId) == null || chr.getSkill(skillId).getCurrentLevel() != core.maxLevel) {
                    missing.add(core.id + ":" + skillId);
                }
            }
        }
        assertTrue(nodes > 500);
        assertEquals(List.of(), missing);
    }

    @Test
    public void loginGivesBackALearnedNodesMissingSkill() {
        HexaModule.setNodeLevel(chr, LETHE_ORIGIN_NODE, 30);
        chr.removeSkill(EYE_OF_ETERNITY);
        assertNull(chr.getSkill(EYE_OF_ETERNITY));

        HexaModule.restoreNodeSkills(chr);

        assertNotNull(chr.getSkill(EYE_OF_ETERNITY));
        assertEquals(30, chr.getSkill(EYE_OF_ETERNITY).getCurrentLevel());
    }

    @Test
    public void loginLeavesAnotherJobsNodeAlone() {
        int heroOrigin = HexaCoreData.getJobCores(HERO).stream()
                .filter(id -> id / 10_000_000 == HexaCoreData.SKILL_CORE).findFirst().orElseThrow();
        int heroSkill = HexaCoreData.getSkillCore(heroOrigin).connectSkills.get(0);
        HexaModule.setNodeLevel(chr, heroOrigin, 30);
        chr.removeSkill(heroSkill);

        HexaModule.restoreNodeSkills(chr);

        assertNull(chr.getSkill(heroSkill));
    }

    /** Two made-up nodes listing one skill (no two v272 nodes share a connectSkill, but nothing in the code relies on it) */
    private static Map<HexaCoreData.SkillCore, Integer> twoNodesSharingASkill(int firstLevel, int secondLevel) {
        HexaCoreData.SkillCore first = new HexaCoreData.SkillCore(20_000_901);
        HexaCoreData.SkillCore second = new HexaCoreData.SkillCore(30_000_902);
        for (HexaCoreData.SkillCore core : List.of(first, second)) {
            core.maxLevel = 30;
            core.connectSkills.add(EYE_OF_ETERNITY);
        }
        Map<HexaCoreData.SkillCore, Integer> learned = new LinkedHashMap<>();
        learned.put(first, firstLevel);
        learned.put(second, secondLevel);
        return learned;
    }

    @Test
    public void twoNodesWithOneSkillGiveTheHigherLevel() {
        HexaModule.restoreNodeSkills(chr, twoNodesSharingASkill(20, 10));
        assertEquals(20, chr.getSkill(EYE_OF_ETERNITY).getCurrentLevel());

        chr.removeSkill(EYE_OF_ETERNITY);
        HexaModule.restoreNodeSkills(chr, twoNodesSharingASkill(10, 20));
        assertEquals(20, chr.getSkill(EYE_OF_ETERNITY).getCurrentLevel());
    }

    @Test
    public void loginNeverLowersAHeldSkill() {
        chr.addSkill(EYE_OF_ETERNITY, 25, 30);
        HexaModule.restoreNodeSkills(chr, twoNodesSharingASkill(20, 10));
        assertEquals(25, chr.getSkill(EYE_OF_ETERNITY).getCurrentLevel());
    }

    /** Etc.wz HexaCore.img 20000100 (HEXA Beam Blade/Rending Edge) lists 1141003 and 1140005, not Final Blade */
    @Test
    public void theBeamBladeNodeGivesFinalBladeAtItsLevel() {
        HexaCoreData.SkillCore core = HexaCoreData.getSkillCore(BEAM_BLADE_NODE);
        Assume.assumeNotNull(core);
        assertFalse(core.connectSkills.contains(Hero.FINAL_BLADE));
        chr.getAvatarData().getCharacterStat().setJob(HERO);

        HexaModule.setNodeLevel(chr, BEAM_BLADE_NODE, 12);

        assertEquals(12, chr.getSkill(Hero.HEXA_BEAM_BLADE).getCurrentLevel());
        assertEquals(12, chr.getSkill(Hero.FINAL_BLADE).getCurrentLevel());
    }

    @Test
    public void loginGivesFinalBladeToALearnedBeamBladeNode() {
        Assume.assumeNotNull(HexaCoreData.getSkillCore(BEAM_BLADE_NODE));
        chr.getAvatarData().getCharacterStat().setJob(HERO);
        HexaModule.setNodeLevel(chr, BEAM_BLADE_NODE, 30);
        chr.removeSkill(Hero.FINAL_BLADE);

        HexaModule.restoreNodeSkills(chr);

        assertEquals(30, chr.getSkill(Hero.FINAL_BLADE).getCurrentLevel());
    }

    @Test
    public void ownSixthJobSkillRootsComeFromTheJobsNodes() {
        assertTrue(HexaCoreData.getJobSkillRoots(LETHE).contains(EYE_OF_ETERNITY / 10000));
        assertTrue(HexaCoreData.getJobSkillRoots(HAYATO).contains(SHIN_QUICK_DRAW / 10000));
        assertFalse(HexaCoreData.getJobSkillRoots(LETHE).contains(SHIN_QUICK_DRAW / 10000));
    }

    @Test
    public void zerosNodeListsHexaGroundbreakerAndStormBreakAtItsLevelWithoutRecords() {
        HexaCoreData.SkillCore core = HexaCoreData.getSkillCore(ZERO_MASTERY_NODE);
        assertFalse(core.connectSkills.contains(Zero.HEXA_GROUNDBREAKER));
        assertTrue(core.descSkills.containsAll(List.of(Zero.HEXA_GROUNDBREAKER, Zero.HEXA_STORM_BREAK)));
        chr.getAvatarData().getCharacterStat().setJob(ZERO);
        assertEquals(0, HexaModule.listedSkillLevel(chr, Zero.HEXA_GROUNDBREAKER));

        HexaModule.setNodeLevel(chr, ZERO_MASTERY_NODE, 17);

        assertNull(chr.getSkill(Zero.HEXA_GROUNDBREAKER));
        assertNull(chr.getSkill(Zero.HEXA_STORM_BREAK));
        assertEquals(17, HexaModule.listedSkillLevel(chr, Zero.HEXA_GROUNDBREAKER));
        assertEquals(17, HexaModule.listedSkillLevel(chr, Zero.HEXA_STORM_BREAK));
        assertEquals(0, HexaModule.listedSkillLevel(chr, Zero.HEXA_STORM_BREAK_FIELD));
    }

    @Test
    public void anotherJobsNodeListsNothing() {
        HexaModule.setNodeLevel(chr, ZERO_MASTERY_NODE, 30);

        assertEquals(0, HexaModule.listedSkillLevel(chr, Zero.HEXA_GROUNDBREAKER));
    }

    /** Listed-only skills the server reads a level of: Zero's attacks, Mihile's Radiant Cross - Assault, the common node's 500001008 */
    private static final List<Integer> LISTED_SKILLS_READ = List.of(101141001, 101141003, 101141008, 101141009,
            101141015, 101141019, 101141022, 101141024, 101141027, 101141030, 101141031, 51141001, 500001008);
    private static final int LISTED_LEVEL = 17;

    @Test
    public void everyListedOnlySkillGoesAtItsNodesLevelForAMatrixOnlyCharacter() {
        List<String> wrong = new ArrayList<>();
        Set<Integer> covered = new HashSet<>();
        for (int job = 0; job <= Short.MAX_VALUE; job++) {
            if (!HexaCoreData.hasJobCores(job)) {
                continue;
            }
            chr.getAvatarData().getCharacterStat().setJob((short) job);
            for (int coreId : HexaCoreData.getJobCores(job)) {
                HexaCoreData.SkillCore core = HexaCoreData.getSkillCore(coreId);
                if (core == null) {
                    continue;
                }
                for (int skillId : core.descSkills) {
                    if (core.connectSkills.contains(skillId)) {
                        continue;
                    }
                    chr.getHexaSkills().clear();
                    new ArrayList<>(chr.getSkills()).forEach(s -> chr.removeSkill(s.getSkillId()));
                    int level = Math.min(core.maxLevel, LISTED_LEVEL);
                    HexaModule.setNodeLevel(chr, coreId, level);
                    covered.add(skillId);
                    if (chr.getSkill(skillId) != null || HexaModule.listedSkillLevel(chr, skillId) != level) {
                        wrong.add(job + "/" + coreId + ":" + skillId);
                    }
                }
            }
        }
        assertEquals(List.of(), wrong);
        assertTrue(covered.containsAll(LISTED_SKILLS_READ));
    }
}

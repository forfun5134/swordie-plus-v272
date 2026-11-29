package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.commands.AdminCommands;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.Rule;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * A level jump (!leveluntil, !testclass) sends the player one level-raising STAT_CHANGED and no level-up effect of its
 * own, and the others one level-up: GMS v272 sends a level-up's REMOTE_EFFECT to the others only (20 levels, 4 level STAT_CHANGEDs, no REMOTE_EFFECT for the player); the others' level-up
 * body is GMS's (int id, 00, FF FF FF FF).
 */
public class LevelJumpTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    /** Resi_tutor10 / enter_993166000: a tutorial skip levels a new character to 10 (here mid-jump). */
    private static final int TUTORIAL_SKIP_LEVELS = 9;
    private static final int LEVEL_AT_THE_SKIP = 50;
    /** Below 140, whose milestone completes a quest from the WZ data. */
    private static final int JUMP_TARGET = 139;

    private final List<OutPacket> sent = new ArrayList<>();
    private final List<OutPacket> toSelf = new ArrayList<>();
    private final List<OutPacket> toOthers = new ArrayList<>();

    private Char hero(int level) {
        World world = new World(WorldId.Bera, "test", 0, "", 100, 100, 0, 0, false, WorldType.Normal);
        Char[] self = new Char[1];
        Field field = new Field(100000000) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
                toSelf.add(outPacket);
                toOthers.add(outPacket);
            }

            @Override
            public void broadcastPacket(OutPacket outPacket, Char exceptChr) {
                if (exceptChr != self[0]) {
                    toSelf.add(outPacket);
                }
                toOthers.add(outPacket);
            }
        };
        Char chr = new Char() {
            @Override
            public World getWorld() {
                return world;
            }

            @Override
            public Field getField() {
                return field;
            }

            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }

            @Override
            public Union getUnion() {
                return null;
            }
        };
        self[0] = chr;
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(288);
        chr.setAccount(new Account(201, world.getWorldId().getVal()));
        var cs = chr.getAvatarData().getCharacterStat();
        cs.setJob(JobEnum.LETHE.getJobId());
        cs.setLevel(level);
        cs.setExp(1234L);
        cs.setHp(1);
        return chr;
    }

    private long levelRaises() {
        return sent.stream().filter(p -> p.getHeader() == OutHeader.STAT_CHANGED.getValue()
                && (ByteBuffer.wrap(p.getData()).order(ByteOrder.LITTLE_ENDIAN).getLong(5) & Stat.level.getVal()) != 0)
                .count();
    }

    @Test
    public void testClassJumpIsOneLevelUpForThePlayerAndTheOthers() {
        Char chr = hero(30);
        AdminCommands.LevelUntil.execute(chr, new String[]{"leveluntil", "139"});
        assertEquals(139, chr.getLevel());
        assertEquals(0L, chr.getAvatarData().getCharacterStat().getExp());
        assertEquals(1, levelRaises());
        assertTrue(toSelf.isEmpty());
        assertEquals(1, toOthers.size());
        assertBytes("B404" + "20010000" + "00" + "FFFFFFFF", toOthers.get(0));
    }

    @Test
    public void everyLevelStillGivesItsPointsAndMaxHp() {
        Char chr = hero(30);
        int mhp = chr.getStat(Stat.mhp);
        chr.jumpToLevel(35);
        assertEquals(35, chr.getLevel());
        assertTrue(chr.getStat(Stat.mhp) > mhp);
        assertEquals(chr.getMaxHP(), chr.getStat(Stat.hp));
    }

    @Test
    public void theJumpGivesEachLevelsHonorExpAndTheLevelRecord() {
        Char chr = hero(48);
        chr.jumpToLevel(51);
        assertEquals(LevelUpRecords.honorFor(49) + LevelUpRecords.honorFor(50) + LevelUpRecords.honorFor(51),
                chr.getHonorExp());
        assertTrue(chr.getQuestManager().getQuestById(LevelUpRecords.LEVEL_RECORD) != null);
    }

    @Test
    public void noJumpAtOrAboveTheTarget() {
        Char chr = hero(100);
        chr.jumpToLevel(100);
        chr.jumpToLevel(50);
        assertEquals(100, chr.getLevel());
        assertTrue(sent.isEmpty());
        assertTrue(toOthers.isEmpty());
    }

    @Test
    public void levelCommandShowsTheLevelUpToTheOthersOnly() {
        Char chr = hero(30);
        AdminCommands.Level.execute(chr, new String[]{"level", "31"});
        assertTrue(toSelf.isEmpty());
        assertEquals(1, toOthers.size());
    }

    @Test
    public void aScriptsLevelUpDuringAJumpNeitherUndoesNorPassesIt() {
        Char chr = hero(30);
        ScriptManagerImpl script = new ScriptManagerImpl(chr);
        boolean[] skipped = {false};
        chr.setJobHandler(new Job(chr) {
            @Override
            public boolean isHandlerOfJob(short id) {
                return true;
            }

            @Override
            public void handleLevelUp() {
                super.handleLevelUp();
                if (chr.getLevel() == LEVEL_AT_THE_SKIP && !skipped[0]) {
                    skipped[0] = true;
                    script.addLevel(TUTORIAL_SKIP_LEVELS);
                }
            }
        });
        chr.jumpToLevel(JUMP_TARGET);
        assertTrue(skipped[0]);
        assertEquals(JUMP_TARGET, chr.getLevel());
    }

    @Test
    public void aScriptsLevelsStopAtTheCap() {
        Char chr = hero(LEVEL_AT_THE_SKIP);
        chr.setJobHandler(new Job(chr) {
            @Override
            public boolean isHandlerOfJob(short id) {
                return true;
            }
        });
        chr.getAvatarData().getCharacterStat().setLevel(GameConstants.MAX_CHAR_LEVEL - 2);
        new ScriptManagerImpl(chr).addLevel(TUTORIAL_SKIP_LEVELS);
        assertEquals(GameConstants.MAX_CHAR_LEVEL, chr.getLevel());
    }
}

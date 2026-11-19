package net.swordie.ms.client.character;

import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.db.IdAssigner;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

/** A Hyper Blink mission's level reward under an EXP bonus: GMS v272 levels the character with exp=0 left. */
public class ExactExpTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int HAT_EXP_RATE = 5100;
    private static final int START_LEVEL = 151;
    private static final int MISSION_LEVEL = 152;

    // the level-up's job medal check puts the medal in a copied bag, which gives it an id
    @Before
    public void itemIds() {
        Item.setIdAssigner(mock(IdAssigner.class));
    }

    @After
    public void noItemIds() {
        Item.setIdAssigner(null);
    }

    private Char boosted() {
        World world = new World(WorldId.Bera, "test", 0, "", 100, 100, 0, 0, false, WorldType.Normal);
        Field field = new Field(100000000) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
            }

            @Override
            public void broadcastPacket(OutPacket outPacket, Char exceptChr) {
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
            }

            @Override
            public Union getUnion() {
                return null;
            }

            @Override
            public int getTotalStat(BaseStat stat) {
                return stat == BaseStat.expR ? HAT_EXP_RATE : super.getTotalStat(stat);
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(101);
        chr.setAccount(new Account(201, world.getWorldId().getVal()));
        var cs = chr.getAvatarData().getCharacterStat();
        cs.setJob(100);
        cs.setLevel(START_LEVEL);
        return chr;
    }

    @Test
    public void aMissionLevelsToItsLevelWithNoExpOver() {
        GameDataAssume.dats();
        Assume.assumeTrue("the level-up reads the game data (Inner Ability, job medals)",
                Files.isDirectory(Path.of(ServerConstants.WZ_DIR, "Etc")) || Files.isDirectory(Path.of(ServerConstants.WZ_DIR, "Etc.wz")));
        Char chr = boosted();
        HyperBlink.levelTo(chr, MISSION_LEVEL);
        assertEquals(MISSION_LEVEL, chr.getLevel());
        assertEquals(0, chr.getAvatarData().getCharacterStat().getExp());
    }

    @Test
    public void exactExpIsTheAmountGiven() {
        Char chr = boosted();
        long half = GameConstants.charExp[START_LEVEL] / 2;
        chr.addExactExp(half, false);
        assertEquals(START_LEVEL, chr.getLevel());
        assertEquals(half, chr.getAvatarData().getCharacterStat().getExp());
    }
}

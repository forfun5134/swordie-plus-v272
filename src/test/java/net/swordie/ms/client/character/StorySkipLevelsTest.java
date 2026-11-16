package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The job story skip's levels against GMS v272 (gms-1111-v272-lethe-friend 1928 Channel 1, 19:28:34.002). */
public class StorySkipLevelsTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private final List<OutPacket> sent = new ArrayList<>();
    private final List<OutPacket> toSelf = new ArrayList<>();

    private Char lethe() {
        World world = new World(WorldId.Bera, "test", 0, "", 100, 100, 0, 0, false, WorldType.Normal);
        Char[] self = new Char[1];
        Field field = new Field(100000000) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
                toSelf.add(outPacket);
            }

            @Override
            public void broadcastPacket(OutPacket outPacket, Char exceptChr) {
                if (exceptChr != self[0]) {
                    toSelf.add(outPacket);
                }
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
        chr.setId(101);
        chr.setAccount(new Account(201, world.getWorldId().getVal()));
        var cs = chr.getAvatarData().getCharacterStat();
        cs.setJob(19000);
        cs.setLevel(1);
        cs.setBurningType(BurningModule.TYPE_HYPER_MAX);
        return chr;
    }

    @Test
    public void eachLevelSendsItsStatsThenTheExpAsAQuests() {
        Char chr = lethe();
        chr.gainOneLevel();
        assertEquals(2, chr.getLevel());
        assertEquals(0L, chr.getAvatarData().getCharacterStat().getExp());
        int stat = -1;
        int exp = -1;
        for (int i = 0; i < sent.size(); i++) {
            int header = sent.get(i).getHeader();
            if (header == OutHeader.STAT_CHANGED.getValue()) {
                stat = i;
            } else if (header == OutHeader.MESSAGE.getValue() && sent.get(i).getData()[2] == 3) {
                exp = i;
            }
        }
        assertTrue("stats " + stat + " before the EXP " + exp, stat >= 0 && stat < exp);
        assertBytes("B500" + "03" + "01" + "0F00000000000000" + "01" + "00000000" + "0000000000000000" + "00"
                + "00000000", sent.get(exp));
    }

    @Test
    public void thirtyLevelsAreTwentyNineLevelUpsWithoutBurningOrALocalEffect() {
        Char chr = lethe();
        for (int level = 1; level < StorySkipModule.TARGET_LEVEL; level++) {
            chr.gainOneLevel();
        }
        assertEquals(StorySkipModule.TARGET_LEVEL, chr.getLevel());
        assertEquals(StorySkipModule.TARGET_LEVEL - 1, sent.stream()
                .filter(p -> p.getHeader() == OutHeader.MESSAGE.getValue() && p.getData()[2] == 3).count());
        assertTrue(toSelf.isEmpty());
    }
}

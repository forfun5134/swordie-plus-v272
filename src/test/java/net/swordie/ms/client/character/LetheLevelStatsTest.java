package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

/** Lethe's level and 1st job stats against GMS v272 (gms-1111-v272-1111-night, gms-1111-v272-lethe-friend). */
public class LetheLevelStatsTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private final List<OutPacket> sent = new ArrayList<>();

    @Test
    public void letheGainsTwentyHpAndThirtyNineMpALevel() {
        // +20 / +39 in 134 level ups of 2234, 2356 Channel 1 and lethe-friend 1927, 1928 Channel 1 (beginner to 4th job)
        for (int job : new int[]{19000, 19200, 19210, 19211, 19212}) {
            assertArrayEquals(new int[]{20, 39}, GameConstants.getHpMpPerLevel((short) job));
        }
    }

    @Test
    public void firstJobPutsIntelligenceAtThirtyFiveAsGms() {
        World world = new World(WorldId.Bera, "test", 0, "", 100, 100, 0, 0, false, WorldType.Normal);
        Char chr = new Char() {
            @Override
            public World getWorld() {
                return world;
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
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(101);
        chr.setAccount(new Account(201, world.getWorldId().getVal()));
        var cs = chr.getAvatarData().getCharacterStat();
        cs.setJob(19200);
        cs.setLevel(10);
        cs.setStr(52);
        cs.setDex(10);
        cs.setInt(4);
        cs.setLuk(4);
        AutoAbilityModule.setDefaultOn(chr);
        AutoAbilityModule.onFirstJobAdvance(chr);
        // lethe-friend 1928 Channel 1, 19:28:34.002: STR 4, DEX 4, INT 35, AP 23, then INT +23
        List<Integer> intSets = new ArrayList<>();
        for (OutPacket p : sent) {
            ByteBuffer b = ByteBuffer.wrap(p.getData()).order(ByteOrder.LITTLE_ENDIAN);
            if (p.getHeader() == OutHeader.STAT_CHANGED.getValue() && b.getLong(5) == Stat.inte.getVal()) {
                intSets.add((int) b.getShort(13));
            }
        }
        assertEquals(List.of(35), intSets);
        assertEquals("[4, 4, 58, 4, 0]", List.of(cs.getStr(), cs.getDex(), cs.getInt(), cs.getLuk(), cs.getAp()).toString());
        // explorer magician: gms-1107-explorer 083730 8585-63368, 08:49:57.711 (INT 20)
        assertEquals(20, AutoAbilityModule.firstJobRequirement(200, Stat.inte));
    }
}

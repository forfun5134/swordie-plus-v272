package net.swordie.ms.client.jobs.resistance.demon;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.OutPacket;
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

import static org.junit.Assert.assertEquals;

/** Lethe's job advancement stats against GMS v272 (gms-1111-v272-1111-night 2234 Channel 1). */
public class LetheAdvancementStatsTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private final List<OutPacket> sent = new ArrayList<>();

    private Char lethe(int maxHp, int maxMp) {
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
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setId(101);
        chr.setAccount(new Account(201, world.getWorldId().getVal()));
        var cs = chr.getAvatarData().getCharacterStat();
        cs.setMaxHp(maxHp);
        cs.setMaxMp(maxMp);
        cs.setHp(1);
        cs.setMp(1);
        return chr;
    }

    private List<Long> statMasks() {
        List<Long> masks = new ArrayList<>();
        for (OutPacket p : sent) {
            if (p.getHeader() == OutHeader.STAT_CHANGED.getValue()) {
                masks.add(ByteBuffer.wrap(p.getData()).order(ByteOrder.LITTLE_ENDIAN).getLong(5));
            }
        }
        return masks;
    }

    @Test
    public void secondAndThirdJobAddThreeHundredMaxMpThenHeal() {
        // 22:47:16.340: max MP 1175 -> 1475, then HP and MP filled; 22:58:23.477: 2255 -> 2555
        Char chr = lethe(770, 1175);
        Lethe.giveAdvancementStats(chr, 19210);
        assertEquals(1475, chr.getAvatarData().getCharacterStat().getMaxMp());
        assertEquals(List.of(Stat.mmp.getVal(), Stat.hp.getVal(), Stat.mp.getVal()), statMasks());
        sent.clear();
        Lethe.giveAdvancementStats(chr, 19211);
        assertEquals(1775, chr.getAvatarData().getCharacterStat().getMaxMp());
    }

    @Test
    public void firstJobAddsOneHundredFiftyMaxMpAndMpWithoutHealing() {
        // lethe-friend 1928 Channel 1 19:28:34.002: max MP 113 -> 263, MP 2713 -> 2863; 2234 22:39:32.332: 245 -> 395
        Char chr = lethe(194, 113);
        chr.getAvatarData().getCharacterStat().setMp(100);
        Lethe.giveAdvancementStats(chr, 19200);
        assertEquals(263, chr.getAvatarData().getCharacterStat().getMaxMp());
        assertEquals(250, chr.getAvatarData().getCharacterStat().getMp());
        assertEquals(List.of(Stat.mmp.getVal(), Stat.mp.getVal()), statMasks());
    }

    @Test
    public void fourthJobOnlyHeals() {
        // 23:15:46.812: no max MP change, HP and MP filled
        Char chr = lethe(1970, 4115);
        Lethe.giveAdvancementStats(chr, 19212);
        assertEquals(4115, chr.getAvatarData().getCharacterStat().getMaxMp());
        assertEquals(List.of(Stat.hp.getVal(), Stat.mp.getVal()), statMasks());
    }
}

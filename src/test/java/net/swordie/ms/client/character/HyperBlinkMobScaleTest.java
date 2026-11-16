package net.swordie.ms.client.character;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.field.modules.EliteFieldModule;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * World Inside the Hat's monsters at the character's level, against GMS v272 (the friend's Lethe log, "1928 Channel 1"):
 * the stat block of each entry the hat's waves send.
 */
public class HyperBlinkMobScaleTest {

    /** 19:45:47.997: an Orange Mushroom (9834329) entering at level 80, its stat block as GMS sends it. */
    private static final String LEVEL_80_BLOCK =
            "D430000000000000D00700001B48000000000000F4010000E50100000A0000000A000000A0000000270000002003000000000000500000000000000000";

    @Test
    public void aWaveMonsterTakesTheCharactersLevelAndItsStats() {
        Mob mob = new Mob(HyperBlinkMissions.ORANGE_MUSHROOM);
        HyperBlinkMissions.scale(mob, 80);
        OutPacket out = new OutPacket(OutHeader.MOB_ENTER_FIELD);
        mob.getForcedMobStat().encode(out, null);
        assertEquals(LEVEL_80_BLOCK, PacketBytes.hex(out).replace(" ", "").substring(4));
        assertEquals(12500, mob.getHp());
    }

    @Test
    public void everyWaveMonsterSharesALevelsRow() {
        assertEquals(HyperBlinkMissions.statsFor(HyperBlinkMissions.SLIME, 160),
                HyperBlinkMissions.statsFor(HyperBlinkMissions.ORANGE_MUSHROOM, 160));
        assertEquals(682317, HyperBlinkMissions.statsFor(HyperBlinkMissions.SLIME, 160).exp());
    }

    /** 19:5x: the Elite Boss mission's Black Knight at 190 has its own row; the waves' row there is another. */
    @Test
    public void theBlackKnightHasItsOwnRow() {
        assertEquals(73912500, HyperBlinkMissions.statsFor(HyperBlinkMissions.BLACK_KNIGHT, 190).hp());
        assertEquals(1095000, HyperBlinkMissions.statsFor(HyperBlinkMissions.SLIME, 190).hp());
    }

    @Test
    public void aLevelWithNoRowTakesTheRowBelowIt() {
        assertEquals(85, HyperBlinkMissions.statsFor(HyperBlinkMissions.SLIME, 87).level());
        assertEquals(80, HyperBlinkMissions.statsFor(HyperBlinkMissions.SLIME, 50).level());
    }

    /** 19:51:54.069: the Elite Monster mission's elite, its level-160 Slime times the 150-199 band. */
    @Test
    public void theHatsEliteIsItsScaledMonsterTimesItsBand() {
        Mob elite = new Mob(HyperBlinkMissions.SLIME);
        HyperBlinkMissions.scale(elite, 160);
        EliteFieldModule.strengthen(elite);
        assertEquals(14850000, elite.getMaxHp());
        assertEquals(15352132, elite.getForcedMobStat().getExp());
        assertEquals(6926, elite.getPad());
        assertEquals(6832, elite.getMad());
    }
}

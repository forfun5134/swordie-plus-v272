package net.swordie.ms.life.mob;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Mob.wz info/ignoreMovable=1 (Gloom 8644650, Black Mage phases 2-4 8880502-8880504; not the phase 1 knights 8880500):
 * stuns and binds don't hold, and the attacker gets the mob's "cannot be stunned" line, read from mobs.dat.
 */
public class MoveStopImmuneTest {
    private static final int GLOOM = 8644650;
    private static final int BLACK_MAGE_2 = 8880502;
    private static final int KNIGHT = 8880500;
    private static final int ERDA_NOVA = 400001008;

    private Field field;
    private final List<OutPacket> sent = new ArrayList<>();

    @Before
    public void aField() {
        GameDataAssume.mobs();
        field = new Field(450004150) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
            }
        };
    }

    private Mob mob(int id) {
        MobData.getMobs().remove(id);
        Mob mob = new Mob(id);
        mob.setObjectId(25413904);
        mob.setMaxHp(1000);
        mob.setHp(1000);
        mob.setField(field);
        return mob;
    }

    private boolean apply(Mob mob, MobStat stat) {
        Char attacker = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }
        };
        mob.getTemporaryStat().addStatOptionsAndBroadcast(attacker, stat, new Option(1, ERDA_NOVA, 1));
        return mob.getTemporaryStat().hasCurrentMobStat(stat);
    }

    @Test
    public void theFlagComesFromTheGameData() {
        assertTrue(mob(GLOOM).getMobInfo().isMoveStopImmune());
        assertTrue(mob(BLACK_MAGE_2).getMobInfo().isMoveStopImmune());
        assertFalse(mob(KNIGHT).getMobInfo().isMoveStopImmune());
    }

    @Test
    public void gloomTakesNoStunOrBindAndTheAttackerIsTold() {
        Mob gloom = mob(GLOOM);
        assertFalse(apply(gloom, MobStat.Stun));
        assertFalse(apply(gloom, MobStat.Freeze));
        assertEquals(2, sent.size());
        assertArrayEquals(MobPool.stunImmuneMessage(gloom).getData(), sent.get(0).getData());
    }

    @Test
    public void theBlackMageKnightsCanStillBeBound() {
        assertTrue(apply(mob(KNIGHT), MobStat.Freeze));
        assertTrue(sent.isEmpty());
    }
}

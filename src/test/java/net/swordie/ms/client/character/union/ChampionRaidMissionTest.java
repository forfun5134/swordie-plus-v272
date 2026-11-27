package net.swordie.ms.client.character.union;

import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** A Champion Raid mission lets go of its monsters once they are gone from the stage, however they left. */
public class ChampionRaidMissionTest {

    /** A monster of this test alone: which one doesn't matter. */
    private static final int MISSION_MOB = 9_999_538;

    private static Mob spawn(Field field) {
        Mob mob = new Mob(MISSION_MOB);
        mob.setField(field);
        field.spawnLife(mob, null);
        return mob;
    }

    @Test
    public void monstersGoneWithoutADeathTheRaidHeardOfNoLongerHoldTheStage() {
        MobData.addMob(new MobInfo(MISSION_MOB));
        Field field = new Field(ChampionRaid.STAGES[0]);
        Mob first = spawn(field);
        Mob second = spawn(field);
        Set<Mob> mission = ConcurrentHashMap.newKeySet();
        mission.add(first);
        mission.add(second);

        assertTrue("both are still there", ChampionRaid.dropGone(mission, field).isEmpty());
        assertEquals(2, mission.size());

        field.removeLife(first.getObjectId());
        assertEquals("the one gone is dropped", List.of(first), ChampionRaid.dropGone(mission, field));
        assertEquals(1, mission.size());

        field.removeLife(second.getObjectId());
        assertEquals(List.of(second), ChampionRaid.dropGone(mission, field));
        assertTrue("the last one gone empties the mission", mission.isEmpty());
        assertTrue("an emptied mission drops nothing more", ChampionRaid.dropGone(mission, field).isEmpty());
    }
}

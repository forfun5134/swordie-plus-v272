package net.swordie.ms.client.character.union;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.events.Events;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelperFactory;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A hunt monster killed in a Champion Raid stage scores, as on GMS v272 (a score update per kill). */
public class ChampionRaidScoreTest {

    private static final int OWNER_ID = 9_100_011;
    private static final int SCOUT = 9_834_538;

    private static Mob scout(Field field) {
        MobData.addMob(new MobInfo(SCOUT));
        Mob mob = new Mob(SCOUT);
        mob.setField(field);
        mob.setMaxHp(1_000);
        mob.setHp(1_000);
        field.spawnLife(mob, null);
        return mob;
    }

    @Test
    public void aKilledHuntMonsterScoresAndSendsTheScore() {
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(OWNER_ID);
        when(owner.getAccount()).thenReturn(new Account(0, WorldId.Bera.getVal()));
        Instance instance = new Instance(owner);
        Field field = new Field(ChampionRaid.STAGES[0]);
        field.setInstance(instance);
        ChampionRaid.Run run = new ChampionRaid.Run(owner, instance);
        ChampionRaid.attachHelper(run);
        assertNotNull("the raid hears its instance's events", InstanceHelperFactory.getHelperByInstance(instance));

        ChampionRaidStage stage = ChampionRaidStage.of(0);
        run.stage = 0;
        run.goal = stage.goal(0, 0);
        run.missionOn = true;
        Mob mob = scout(field);
        run.huntMobs.put(mob, new ChampionRaidStage.Spawn("M1_0", 0, 0));

        Events.onMobDeath(field, mob);

        assertEquals(stage.huntScore(0, run.goal, false), run.score);
        assertTrue(run.score > 0);
        assertFalse("a kill is not a monster gone unseen", run.huntMobs.containsKey(mob));
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(owner, atLeastOnce()).write(sent.capture());
        List<OutPacket> packets = sent.getAllValues();
        assertTrue(packets.stream().anyMatch(p -> p.getHeader() == OutHeader.CHAMPION_RAID_FIELD.getValue()));
    }
}

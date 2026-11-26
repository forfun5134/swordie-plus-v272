package net.swordie.ms.client.character;

import net.swordie.ms.client.jobs.JobManager;
import net.swordie.ms.client.jobs.resistance.demon.DemonAvenger;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertFalse;

/**
 * Char.setJob stores the new job before it swaps the job handler, and removing the old class's buffs in between caps
 * HP. For a Demon becoming a Demon Avenger (3001 to 3101) the handler is still the beginner Demon's then: the cap cast
 * it to DemonAvenger and threw ClassCastException, which stopped the job story skip at Lv. 10 and the 1st job.
 */
public class DemonAvengerJobChangeHpCapTest {

    @Rule
    public StandInDatabase db = new StandInDatabase();

    @Test
    public void cappingHpBeforeTheAvengerHandlerIsSetDoesNotThrow() {
        var world = new net.swordie.ms.world.World(net.swordie.ms.enums.WorldId.Bera, "test", 0, "", 100, 100, 0, 0,
                false, WorldType.Normal);
        Char chr = new Char() {
            @Override
            public net.swordie.ms.world.World getWorld() {
                return world;
            }

            @Override
            public net.swordie.ms.client.character.union.Union getUnion() {
                return null;
            }

            @Override
            public void write(net.swordie.ms.connection.OutPacket outPacket) {
            }
        };
        chr.setAvatarData(new net.swordie.ms.client.character.avatar.AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new net.swordie.ms.client.character.quest.QuestManager(chr));
        chr.setAccount(new net.swordie.ms.client.Account(204, world.getWorldId().getVal()));
        chr.setJobHandler(JobManager.getJobById((short) 3001, chr));
        assertFalse(chr.getJobHandler() instanceof DemonAvenger);
        chr.getAvatarData().getCharacterStat().setJob(3101);
        chr.capHpMpToMax();
    }
}

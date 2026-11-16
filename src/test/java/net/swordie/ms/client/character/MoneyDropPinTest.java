package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** A meso drop a monster left: the mesos go in and the pickup answer and the meso gain go out. */
public class MoneyDropPinTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int MESOS = 1234;
    private final List<OutPacket> sent = new ArrayList<>();

    private Char player() {
        World world = new World(WorldId.Bera, "test", 0, "", 100, 100, 0, 0, false, WorldType.Normal);
        Char chr = new Char() {
            @Override
            public World getWorld() {
                return world;
            }

            @Override
            public Union getUnion() {
                return null;
            }

            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(103);
        chr.setAccount(new Account(203, world.getWorldId().getVal()));
        chr.getAvatarData().getCharacterStat().setJob(100);
        chr.getAvatarData().getCharacterStat().setLevel(10);
        return chr;
    }

    @Test
    public void aMonstersMesosArePickedUp() {
        Char chr = player();
        assertTrue(chr.addDrop(new Drop(0, MESOS), false, 0));
        assertEquals(MESOS, chr.getMoney());
        assertTrue(sent.size() >= 2);
    }
}

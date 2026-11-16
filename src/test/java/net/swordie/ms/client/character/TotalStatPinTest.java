package net.swordie.ms.client.character;

import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

/** Both kinds of total stat: an additive one sums its sources, a non-additive one multiplies them in. */
public class TotalStatPinTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int STR = 45;
    private static final int PASSIVE_STR = 12;
    private static final int IED_A = 30;
    private static final int IED_B = 20;

    private static Char player() {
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
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(102);
        chr.setAccount(new Account(202, world.getWorldId().getVal()));
        chr.getAvatarData().getCharacterStat().setJob(100);
        return chr;
    }

    @Test
    public void anAdditiveStatSumsItsSources() {
        Char chr = player();
        chr.setStat(Stat.str, STR);
        chr.getBaseStats().put(BaseStat.str, (long) PASSIVE_STR);
        assertEquals(STR + PASSIVE_STR, chr.getTotalStat(BaseStat.str));
    }

    @Test
    public void ignoreDefenseMultipliesItsSources() {
        Char chr = player();
        List<Integer> ied = new ArrayList<>(List.of(IED_A, IED_B));
        chr.getNonAddBaseStats().put(BaseStat.ied, ied);
        assertEquals(100 - (int) (100 * (1 - IED_A / 100D) * (1 - IED_B / 100D)), chr.getTotalStat(BaseStat.ied));
        assertEquals(0, chr.getTotalStat(BaseStat.fd));
    }
}

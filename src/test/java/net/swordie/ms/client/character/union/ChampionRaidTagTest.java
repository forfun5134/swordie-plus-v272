package net.swordie.ms.client.character.union;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.jobs.Zero;
import net.swordie.ms.enums.WorldId;
import org.junit.Assert;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

/** A champion tagged in during the Champion Raid plays as a logged-in character on the owner's session. */
public class ChampionRaidTagTest {

    private static final short ZERO_JOB = 10112;

    @Test
    public void aTaggedChampionThatWasNotLoggedInPlaysAsOnline() {
        Account acc = new Account(0, WorldId.Bera.getVal()) {
            private final Set<Char> characters = new HashSet<>();

            @Override
            public Set<Char> getCharacters() {
                return characters;
            }
        };
        User user = new User();
        Char zero = new Char(acc, "Champion", 0, 0, ZERO_JOB, (short) 0, (byte) 1, (byte) 0, 21173, 37141,
                new int[0]);
        zero.getAvatarData().getCharacterStat().setJob(ZERO_JOB);
        Assert.assertFalse(zero.isOnline());

        ChampionRaid.takeOver(zero, null, user, acc);

        Assert.assertTrue(zero.isOnline());
        Assert.assertSame(user, zero.getUser());
        Assert.assertSame(acc, zero.getAccount());
        Assert.assertTrue(zero.getJobHandler() instanceof Zero);
    }
}

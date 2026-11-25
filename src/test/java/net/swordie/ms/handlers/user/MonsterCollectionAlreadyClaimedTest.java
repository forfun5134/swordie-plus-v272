package net.swordie.ms.handlers.user;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.MonsterCollection;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.OutPacket;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A claim the server already has on record answers "already claimed" and resends the claim record, so the Claim button goes away. */
public class MonsterCollectionAlreadyClaimedTest {

    @Test
    public void anAlreadyClaimedRewardResendsItsRecord() {
        Assume.assumeTrue("no items.dat", Files.isRegularFile(Path.of(ServerConstants.DAT_DIR, "items.dat")));
        Char chr = mock(Char.class);
        MonsterCollection mc = mock(MonsterCollection.class);
        when(chr.canHold(any(Item.class))).thenReturn(true);
        when(mc.claimReward(8, 5, 4)).thenReturn(false);
        AtomicInteger sent = new AtomicInteger();

        boolean given = UserHandler.giveCollectionReward(chr, mc, 8, 5, 4, 2000000, 1, 0, sent::incrementAndGet);

        Assert.assertFalse(given);
        Assert.assertEquals(1, sent.get());
        verify(chr).write(any(OutPacket.class));
    }

    @Test
    public void aGroupOrPageTheServerHasClaimedAlsoResendsItsRecord() {
        Char chr = mock(Char.class);
        AtomicInteger sent = new AtomicInteger();

        UserHandler.answerAlreadyClaimed(chr, sent::incrementAndGet);

        Assert.assertEquals(1, sent.get());
        verify(chr).write(any(OutPacket.class));
    }
}

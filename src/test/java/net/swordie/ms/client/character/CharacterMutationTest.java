package net.swordie.ms.client.character;

import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.world.World;
import net.swordie.orm.dao.CharDao;
import org.junit.Test;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import static org.junit.Assert.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The lock and quarantine of Heroic characters (only Heroic worlds take the lock). */
public class CharacterMutationTest {
    private static World heroicWorld() {
        World world = mock(World.class);
        when(world.isReboot()).thenReturn(true);
        return world;
    }

    private static Char heroic() {
        World world = heroicWorld();
        return new Char() {
            @Override public World getWorld() { return world; }
        };
    }

    @Test public void savedCoinBaselineUsesTheDatabaseSnapshotRatherThanALaterMutation() {
        var coin=new Item();coin.setId(1);coin.setItemId(4310286);coin.setQuantity(5);
        var query=new net.swordie.ms.connection.db.QueryHolder<>(coin,false);
        query.captureHash();coin.setQuantity(8);query.setLastSavedHash();
        assertEquals(5,coin.getLastSavedQuantity());assertEquals(8,coin.getQuantity());assertFalse(coin.isClean());
        coin.setLastSavedHash();assertEquals(8,coin.getLastSavedQuantity());assertTrue(coin.isClean());
    }
    @Test public void quarantineBelongsToLoadedObjectEvenWhenItsIdentityChanges() {
        Char stale=heroic(),reloaded=heroic();
        CharacterMutation.LOCK.lock();
        try {
            CharacterMutation.quarantine(stale);
            stale.setId(20); // neither hashing an incomplete character nor changing its id bypasses quarantine
            assertFalse(CharacterMutation.canSave(stale));
            assertTrue(CharacterMutation.canSave(reloaded));
            try {CharacterMutation.requireMutable(stale);fail();}catch(IllegalStateException expected){}
            new CharDao().saveOrUpdate(stale); // must return before reading its missing avatar/inventory state
        } finally {CharacterMutation.LOCK.unlock();}
    }
    @Test public void autosaveCannotReadAnAvatarUntilClaimPublicationReleasesTheLock() throws Exception {
        var entered=new CountDownLatch(1);var snapshot=new CountDownLatch(1);
        World world=heroicWorld();
        Char chr=new Char(){
            @Override public AvatarData getAvatarData(){snapshot.countDown();throw new StopSnapshot();}
            @Override public World getWorld(){return world;}
        };
        var executor=Executors.newSingleThreadExecutor();
        CharacterMutation.LOCK.lock();
        Future<?> saving=null;
        try {
            saving=executor.submit(()->{entered.countDown();new CharDao().saveOrUpdate(chr);});
            assertTrue(entered.await(3,TimeUnit.SECONDS));
            assertFalse("Autosave captured pre-publication state",snapshot.await(100,TimeUnit.MILLISECONDS));
        } finally {CharacterMutation.LOCK.unlock();}
        try {
            assertTrue(snapshot.await(3,TimeUnit.SECONDS));
            try {saving.get(3,TimeUnit.SECONDS);fail();}catch(ExecutionException e){ // SaveSteps reports the failed part when the save ends
                assertTrue(String.valueOf(e.getCause()),e.getCause() instanceof net.swordie.ms.connection.db.DatabaseException && e.getCause().getMessage().contains("avatarData"));}
        } finally {executor.shutdownNow();}
    }
    /** A character on a non-Heroic world whose save stops at its first read, recording that it started. */
    private static Char interactive(AtomicBoolean read) {
        World world = mock(World.class);
        when(world.isReboot()).thenReturn(false);
        return new Char() {
            @Override public World getWorld() { return world; }
            @Override public AvatarData getAvatarData() { read.set(true); throw new StopSnapshot(); }
        };
    }

    @Test public void aQuarantinedCharacterIsNotSavedOnANonHeroicWorld() {
        AtomicBoolean read = new AtomicBoolean();
        Char stale = interactive(read);
        assertFalse(CharacterMutation.guards(stale));
        CharacterMutation.LOCK.lock();
        try {
            CharacterMutation.quarantine(stale);
        } finally {CharacterMutation.LOCK.unlock();}

        new CharDao().saveOrUpdate(stale);
        new CharDao().saveOrUpdate(null, stale);
        // the burning designation's write takes the whole quest record with it
        new CharDao().saveBurningDesignation(stale);

        assertFalse("the save returned before reading the character", read.get());
    }

    @Test public void aCharacterNotQuarantinedOnANonHeroicWorldIsSavedWithoutTheLock() throws Exception {
        AtomicBoolean read = new AtomicBoolean();
        Char chr = interactive(read);
        var executor = Executors.newSingleThreadExecutor();
        CharacterMutation.LOCK.lock();
        try {
            // as on v272: a non-Heroic save doesn't wait for the lock
            Future<?> saving = executor.submit(() -> new CharDao().saveOrUpdate(chr));
            try {saving.get(3, TimeUnit.SECONDS);fail();}catch(ExecutionException expected){}
            assertTrue("the save read the character", read.get());
        } finally {CharacterMutation.LOCK.unlock();executor.shutdownNow();}
    }
    private static final class StopSnapshot extends RuntimeException {}
}

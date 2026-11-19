package net.swordie.ms.world.field;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/**
 * A monster enters a player's client once: a first-enter script runs async, so its boss can spawn after the player
 * joined the field but before the field sent that player its monsters: Verus Hilla 8880450 went out twice, identical, on
 * a v272 run.
 */
public class FieldLifeEntryOnceTest {

    private static final int FIELD_ID = 450010930;
    private static final int VERUS_HILLA = 8880450;
    private static final int CHAR_ID = 0x120;
    private static final int OTHER_CHAR_ID = 0x121;
    private static final long DEADLOCK_WAIT_MS = 5000;

    @Rule
    public StandInDatabase database = new StandInDatabase();

    private static Field field() {
        return new Field(FIELD_ID) {
            @Override
            public FieldInfo getInfo() {
                return new FieldInfo(FIELD_ID);
            }

            @Override
            public void execUserEnterScript(Char chr) {
            }
        };
    }

    private static Mob mob(int objectId) {
        Mob mob = new Mob(VERUS_HILLA) {
            @Override
            public MobInfo getMobInfo() {
                return new MobInfo(VERUS_HILLA);
            }
        };
        mob.setObjectId(objectId);
        return mob;
    }

    private Char recording(List<Integer> headers) {
        return recording(CHAR_ID, headers);
    }

    private Char recording(int id, List<Integer> headers) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setId(id);
        var client = new Client(null, new byte[4], new byte[4]) {
            @Override
            public void write(Packet packet) {
                headers.add((int) packet.getHeader());
            }
        };
        client.setChr(chr);
        chr.setClient(client);
        chr.setUser(new User());
        chr.getAccount().setUnion(new Union());
        AvatarLook look = new AvatarLook(true);
        look.setEarStyle(EarStyle.Normal);
        chr.getAvatarData().setAvatarLook(look);
        return chr;
    }

    private static long entries(List<Integer> headers) {
        return headers.stream().filter(h -> h == OutHeader.MOB_ENTER_FIELD.getValue()).count();
    }

    @Test
    public void aMonsterSpawnedWhileThePlayerLoadsEntersItOnce() {
        Field field = field();
        List<Integer> headers = new ArrayList<>();
        Char chr = recording(headers);
        field.addChar(chr);
        field.spawnLife(mob(0x0F4241), null);
        field.spawnLifesForChar(chr);
        assertEquals(1, entries(headers));
    }

    @Test
    public void monstersAlreadyThereAndSpawnedLaterEnterOnceEach() {
        Field field = field();
        field.spawnLife(mob(0x0F4241), null);
        List<Integer> headers = new ArrayList<>();
        Char chr = recording(headers);
        field.addChar(chr);
        field.spawnLifesForChar(chr);
        assertEquals(1, entries(headers));
        field.spawnLife(mob(0x0F4242), null);
        assertEquals(2, entries(headers));
    }

    @Test
    public void aPlayerWhoLeftBeforeLoadingGetsTheMonstersWhenBack() {
        Field field = field();
        List<Integer> headers = new ArrayList<>();
        Char chr = recording(headers);
        field.addChar(chr);
        field.spawnLife(mob(0x0F4241), null);
        field.removeChar(chr);
        headers.clear();
        field.addChar(chr);
        field.spawnLifesForChar(chr);
        assertEquals(1, entries(headers));
    }

    @Test
    public void aMonsterForTheLoadingPlayerOnlyEntersItOnce() {
        Field field = field();
        List<Integer> headers = new ArrayList<>();
        Char chr = recording(headers);
        field.addChar(chr);
        field.spawnLife(mob(0x0F4241), chr);
        field.spawnLifesForChar(chr);
        assertEquals(1, entries(headers));
    }

    @Test
    public void aMonsterForAnotherPlayerOnlyStillReachesTheLoadingPlayer() {
        Field field = field();
        List<Integer> otherHeaders = new ArrayList<>();
        Char other = recording(OTHER_CHAR_ID, otherHeaders);
        field.addChar(other);
        field.spawnLifesForChar(other);
        List<Integer> headers = new ArrayList<>();
        Char chr = recording(headers);
        field.addChar(chr);
        field.spawnLife(mob(0x0F4241), other);
        assertEquals(0, entries(headers));
        field.spawnLifesForChar(chr);
        assertEquals(1, entries(headers));
        assertEquals(1, entries(otherHeaders));
    }

    @Test
    public void aSecondPlayerAlreadyThereGetsTheMonsterOnceToo() {
        Field field = field();
        List<Integer> otherHeaders = new ArrayList<>();
        Char other = recording(OTHER_CHAR_ID, otherHeaders);
        field.addChar(other);
        field.spawnLifesForChar(other);
        List<Integer> headers = new ArrayList<>();
        Char chr = recording(headers);
        field.addChar(chr);
        field.spawnLife(mob(0x0F4241), null);
        field.spawnLifesForChar(chr);
        assertEquals(1, entries(headers));
        assertEquals(1, entries(otherHeaders));
    }

    @Test
    public void aMonsterGoneBeforeThePlayerLoadedIsNotSentAgain() {
        Field field = field();
        List<Integer> headers = new ArrayList<>();
        Char chr = recording(headers);
        field.addChar(chr);
        Mob mob = mob(0x0F4241);
        field.spawnLife(mob, null);
        field.removeLife(mob.getObjectId(), false);
        field.spawnLifesForChar(chr);
        assertEquals(1, entries(headers));
        assertNull(field.getLifeByObjectID(mob.getObjectId()));
        field.spawnLife(mob(0x0F4242), null);
        assertEquals(2, entries(headers));
    }

    /**
     * A removal runs under the field's monitor and can spawn (Illium's crystal reacting to a Longinus Zone that ends
     * spawns a summon from AffectedArea's leave), while another thread spawns at the same time.
     */
    @Test
    public void aSpawnFromInsideARemovalDoesNotDeadlockWithAnotherSpawn() throws InterruptedException {
        Field field = field();
        CountDownLatch inRemoval = new CountDownLatch(1);
        AtomicReference<Thread> spawner = new AtomicReference<>();
        Life crystal = new Life(0) {
            @Override
            public void broadcastLeavePacket() {
                inRemoval.countDown();
                long until = System.currentTimeMillis() + DEADLOCK_WAIT_MS / 2;
                while (spawner.get().getState() != Thread.State.BLOCKED && System.currentTimeMillis() < until) {
                    Thread.onSpinWait();
                }
                field.spawnLife(mob(0x0F4243), null);
            }
        };
        field.spawnLife(crystal, null);
        Thread remover = new Thread(() -> field.removeLife(crystal.getObjectId(), false));
        Thread other = new Thread(() -> {
            try {
                inRemoval.await();
            } catch (InterruptedException e) {
                return;
            }
            field.spawnLife(mob(0x0F4244), null);
        });
        remover.setDaemon(true);
        other.setDaemon(true);
        spawner.set(other);
        other.start();
        remover.start();
        remover.join(DEADLOCK_WAIT_MS);
        other.join(DEADLOCK_WAIT_MS);
        assertFalse("the removal is stuck", remover.isAlive());
        assertFalse("the other spawn is stuck", other.isAlive());
        assertNotNull(field.getLifeByObjectID(0x0F4243));
        assertNotNull(field.getLifeByObjectID(0x0F4244));
    }
}

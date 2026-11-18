package net.swordie.ms.life.mob;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.Position;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * The state a mob the client moves itself keeps between MOB_REQUESTs: the pending skill move (set by the newest
 * scheduled move only, taken once) and the running requested attack.
 */
public class MobRequestStateTest {

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int QIONGQI = 8880900;
    private Mob mob;

    @Before
    public void qiongqi() {
        MobData.addMob(new MobInfo(QIONGQI));
        mob = new Mob(QIONGQI);
    }

    @After
    public void forgetQiongqi() {
        MobData.getMobs().remove(QIONGQI);
    }

    private static MobSkillMove.Pending move(int requestNo) {
        return new MobSkillMove.Pending(requestNo, new Position(-430, -212), 2);
    }

    @Test
    public void anOlderScheduledMoveDoesntReplaceANewerOne() {
        int older = mob.nextSkillMoveGen();
        int newer = mob.nextSkillMoveGen();
        MobSkillMove.Pending newMove = move(9);
        assertTrue(mob.offerSkillMove(newer, newMove));
        assertFalse(mob.offerSkillMove(older, move(5)));
        assertSame(newMove, mob.getSkillMove());
    }

    @Test
    public void anOlderScheduledMoveFiringAfterTheNewerArrivedIsNotSet() {
        int older = mob.nextSkillMoveGen();
        int newer = mob.nextSkillMoveGen();
        assertTrue(mob.offerSkillMove(newer, move(9)));
        mob.takeSkillMove(9);
        assertFalse(mob.offerSkillMove(older, move(5)));
        assertNull(mob.getSkillMove());
    }

    @Test
    public void aMoveIsTakenOnceAndOnlyByItsNumber() {
        mob.setSkillMove(move(5));
        assertNull(mob.takeSkillMove(4));
        assertEquals(5, mob.takeSkillMove(5).requestNo());
        assertNull(mob.takeSkillMove(5));
    }

    @Test
    public void twoArrivalsAtOnceTakeTheMoveOnce() throws InterruptedException {
        for (int round = 0; round < 200; round++) {
            mob.setSkillMove(move(5));
            AtomicInteger taken = new AtomicInteger();
            CountDownLatch go = new CountDownLatch(1);
            Runnable arrive = () -> {
                try {
                    go.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                if (mob.takeSkillMove(5) != null) {
                    taken.incrementAndGet();
                }
            };
            Thread a = new Thread(arrive);
            Thread b = new Thread(arrive);
            a.start();
            b.start();
            go.countDown();
            a.join();
            b.join();
            assertEquals(1, taken.get());
        }
    }

    @Test
    public void aRequestedAttackRunsItsLength() {
        // a 1530 ms attack at 0: GMS's client asked again at 1585 the soonest
        assertTrue(mob.tryStartRequestedAttack(0, 1530, 200));
        assertFalse(mob.tryStartRequestedAttack(1000, 1530, 200));
        assertTrue(mob.tryStartRequestedAttack(1585, 2190, 200));
        assertFalse(mob.tryStartRequestedAttack(3000, 1530, 200));
        assertTrue(mob.tryStartRequestedAttack(1585 + 2241, 1530, 200));
    }

    @Test
    public void qiongqiIsClientMovedUnlessPatternsDriveIt() {
        assertTrue(MobSkillMove.isClientMoved(mob));
        mob.setPatternState(new MobPatternDriver.State());
        assertFalse(MobSkillMove.isClientMoved(mob));
    }

    @Test
    public void moveAbilityIsReadFromInfo() {
        WzProperty<?> image = new WzProperty<>("8880907.img", null, WzProperty.Type.SUB_PROPERTY, true);
        WzProperty<?> info = new WzProperty<>("info", null, WzProperty.Type.SUB_PROPERTY, true);
        info.addChild(new WzProperty<>("moveAbility", 1, WzProperty.Type.COMPRESSED_INTEGER));
        image.addChild(info);
        assertEquals(1, MobSkillMove.moveAbilityOf(image));
        assertEquals(0, MobSkillMove.moveAbilityOf(
                new WzProperty<>("8881100.img", null, WzProperty.Type.SUB_PROPERTY, true)));
    }

    @Test
    public void qiongqisAttackLengthsComeFromTheServersWz() {
        Assume.assumeTrue("no wz folder", Files.isDirectory(Path.of(ServerConstants.WZ_DIR, "Mob"))
                || Files.isDirectory(Path.of(ServerConstants.WZ_DIR, "Mob.wz")));
        // the lengths GMS's client reports in its requests (Bosses 20261023.txt)
        assertEquals(1530, MobSkillMove.attackLength(QIONGQI, 0));
        assertEquals(1530, MobSkillMove.attackLength(QIONGQI, 1));
        assertEquals(2190, MobSkillMove.attackLength(QIONGQI, 2));
    }
}

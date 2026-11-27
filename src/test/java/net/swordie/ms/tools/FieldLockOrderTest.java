package net.swordie.ms.tools;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Zero;
import net.swordie.ms.client.jobs.common.OzSkillHandler;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.Life;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldownership.FieldOwnershipManager;
import org.junit.Test;

import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndiePADR;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The field's lock and a character's buff lock are taken in one order only: buffs first. A buff that runs out can end a
 * summon (buff lock, then the field's), so a life's leave, which can take buffs off the characters inside it, runs
 * after the field's lock is let go.
 */
public class FieldLockOrderTest {

    private static final int FIELD_ID = 100000000;
    private static final int LEVEL = 260;
    private static final int SLV = 4;
    private static final long WAIT_MS = 5000;

    @Test
    public void aLifeLeavesWithoutTheFieldsLock() {
        Field field = new Field(FIELD_ID);
        AtomicBoolean heldOnLeave = new AtomicBoolean(true);
        Life life = new Life(0) {
            @Override
            public void broadcastLeavePacket() {
                heldOnLeave.set(Thread.holdsLock(field));
            }
        };
        field.addLife(life);

        field.removeLife(life.getObjectId(), true);

        assertFalse("the leave ran under the field's lock", heldOnLeave.get());
        assertNull(field.getLifeByObjectID(life.getObjectId()));
    }

    @Test
    public void anAreaEndingWhileABuffEndsASummonDoesNotDeadlock() throws Exception {
        GameDataAssume.skills();
        Field field = new Field(FIELD_ID);
        field.setFieldOwnershipManager(new FieldOwnershipManager(field));
        Char chr = CastHarness.newChar(1, LEVEL, new ArrayList<>(), "SELF");
        chr.setField(field);
        chr.setJob(JobConstants.JobEnum.NIGHT_WALKER_4.getJobId());
        chr.initBaseStats();
        field.getChars().add(chr);
        chr.setPosition(new Position(0, 0));
        new OzSkillHandler(chr).handleSkill(chr, chr.getTemporaryStatManager(), OzSkillHandler.RING_OF_RESTRAINT,
                SLV, null, new SkillUseInfo());
        var tsm = chr.getTemporaryStatManager();
        AffectedArea zone = field.getAffectedAreas().stream()
                .filter(aa -> aa.getSkillID() == OzSkillHandler.RING_OF_RESTRAINT).findFirst().orElseThrow();
        assertTrue("the caster stands in the zone", tsm.hasAffectedArea(zone));
        Life summonLike = new Life(0);
        field.addLife(summonLike);

        Thread areaEnd = new Thread(() -> field.removeLife(zone.getObjectId(), true), "area-end");
        areaEnd.setDaemon(true);
        CountDownLatch buffEndDone = new CountDownLatch(1);
        Thread buffEnd = new Thread(() -> {
            tsm.inOneReset(() -> {
                areaEnd.start();
                long until = System.currentTimeMillis() + WAIT_MS;
                while (areaEnd.getState() != Thread.State.BLOCKED && System.currentTimeMillis() < until) {
                    Thread.onSpinWait();
                }
                field.removeLife(summonLike.getObjectId(), true);
            });
            buffEndDone.countDown();
        }, "buff-end");
        buffEnd.setDaemon(true);
        buffEnd.start();

        assertTrue("the buff's end waited on the field's lock held by the area's end",
                buffEndDone.await(WAIT_MS, TimeUnit.MILLISECONDS));
        areaEnd.join(WAIT_MS);
        assertFalse("the area's end finished", areaEnd.isAlive());
        assertNull(field.getLifeByObjectID(zone.getObjectId()));
        assertNull(field.getLifeByObjectID(summonLike.getObjectId()));
        assertFalse(tsm.hasAffectedArea(zone));
        assertEquals("the zone's bonus went with it", null, tsm.getOptByCTSAndSkill(IndiePADR, OzSkillHandler.RING_OF_RESTRAINT));
    }

    private Char charInField(Field field) {
        GameDataAssume.skills();
        field.setFieldOwnershipManager(new FieldOwnershipManager(field));
        Char chr = CastHarness.newChar(1, LEVEL, new ArrayList<>(), "SELF");
        chr.setField(field);
        chr.setJob(JobConstants.JobEnum.ZERO_4.getJobId());
        chr.initBaseStats();
        field.getChars().add(chr);
        chr.setPosition(new Position(0, 0));
        return chr;
    }

    private static void assertNoAreaBuff(TemporaryStatManager tsm, AffectedArea area) {
        assertFalse("the area stayed on the character", tsm.hasAffectedArea(area));
        assertFalse("the area's buff stayed", tsm.hasStatBySkillId(Zero.TIME_DISTORTION));
    }

    /** A character entering the map (or moving) has the area in hand as it ends: entering after the leave gives nothing. */
    @Test
    public void anAreaThatLeftGivesNoBuffToALateEntry() {
        Field field = new Field(FIELD_ID);
        Char chr = charInField(field);
        AffectedArea area = AffectedArea.getPassiveAA(chr, Zero.TIME_DISTORTION, 1);
        field.addLife(area);

        field.removeLife(area.getObjectId(), true);
        area.handleCharInside(chr);

        assertNoAreaBuff(chr.getTemporaryStatManager(), area);
    }

    /** The area ends after the entering character is marked inside but before its buff is put: the buff comes off. */
    @Test
    public void anAreaEndingDuringAnEntryTakesTheBuffBack() {
        Field field = new Field(FIELD_ID);
        Char chr = charInField(field);
        AtomicBoolean endNow = new AtomicBoolean(false);
        AffectedArea area = new AffectedArea(Zero.TIME_DISTORTION) {
            @Override
            public boolean isMobOwnedAA() {
                if (endNow.compareAndSet(true, false)) {
                    field.removeLife(getObjectId(), true);
                }
                return super.isMobOwnedAA();
            }
        };
        area.setOwner(chr);
        area.setSkillID(Zero.TIME_DISTORTION);
        area.setSlv(1);
        area.setPosition(chr.getPosition());
        field.addLife(area);

        endNow.set(true);
        area.handleCharInside(chr);

        assertFalse("the area ended during the entry", endNow.get());
        assertNull(field.getLifeByObjectID(area.getObjectId()));
        assertNoAreaBuff(chr.getTemporaryStatManager(), area);
    }
}

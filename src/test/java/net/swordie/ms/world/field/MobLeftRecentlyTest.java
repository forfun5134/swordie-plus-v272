package net.swordie.ms.world.field;

import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The client keeps moving a monster for a moment while its death plays, and MobHandler answered every such move with
 * another MOB_LEAVE_FIELD: three per kill, 119 in one second of a big kill. A monster that left a moment ago is known,
 * so those moves get no answer; one the field never had (a client out of step) still gets its leave.
 */
public class MobLeftRecentlyTest {

    private static final int FIELD_ID = 100000000;
    private static final int MOB_ID = 100100;

    private static Field field() {
        return new Field(FIELD_ID) {
            @Override
            public FieldInfo getInfo() {
                return new FieldInfo(FIELD_ID);
            }
        };
    }

    private static Mob mob(int objectId) {
        Mob mob = new Mob(MOB_ID) {
            @Override
            public MobInfo getMobInfo() {
                return new MobInfo(MOB_ID);
            }
        };
        mob.setObjectId(objectId);
        return mob;
    }

    @Test
    public void aMonsterThatJustLeftIsKnown() {
        Field field = field();
        Mob mob = mob(0x0F4261);
        field.addLife(mob);
        field.removeLife(mob.getObjectId());
        assertTrue(field.mobLeftRecently(mob.getObjectId(), System.currentTimeMillis()));
    }

    @Test
    public void aMonsterTheFieldNeverHadIsNot() {
        assertFalse(field().mobLeftRecently(0x0F4262, System.currentTimeMillis()));
    }

    @Test
    public void itIsForgottenAfterAFewSeconds() {
        Field field = field();
        Mob mob = mob(0x0F4263);
        field.addLife(mob);
        field.removeLife(mob.getObjectId());
        assertFalse(field.mobLeftRecently(mob.getObjectId(), System.currentTimeMillis() + Field.MOB_LEFT_MEMORY_MS + 1));
    }

    @Test
    public void aMonsterStillThereIsNot() {
        Field field = field();
        Mob mob = mob(0x0F4264);
        field.addLife(mob);
        assertFalse(field.mobLeftRecently(mob.getObjectId(), System.currentTimeMillis()));
    }
}

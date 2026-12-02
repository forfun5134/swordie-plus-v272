package net.swordie.ms.client.jobs.jianghu;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Peck's bird stayed idle with ActivatingPeckingTargetMobID 0 (two sessions, no Earth Pulverization): the client has
 * an OnRep for that property, so the server gives the bird the mob Lynn hits.
 */
public class PeckTargetTest {

    private static final int FIRST_MOB = 1001;
    private static final int SECOND_MOB = 1002;

    private Field field;
    private Client client;
    private Lynn lynn;

    @Before
    public void setUp() {
        Char chr = mock(Char.class);
        field = mock(Field.class);
        client = mock(Client.class);
        when(chr.getField()).thenReturn(field);
        when(chr.getPosition()).thenReturn(new Position(0, 0));
        when(client.getChr()).thenReturn(chr);
        lynn = new Lynn(chr);
    }

    @After
    public void stopTheSearch() {
        lynn.stopTimers();
    }

    private void onField(int mobId) {
        when(field.getLifeByObjectID(Mob.class, mobId)).thenReturn(mock(Mob.class));
    }

    private void hit(int... mobIds) {
        AttackInfo attack = new AttackInfo();
        attack.skillId = Lynn.STRIKE_2;
        attack.mobAttackInfo = new ArrayList<>();
        for (int mobId : mobIds) {
            MobAttackInfo mai = new MobAttackInfo();
            mai.mobId = mobId;
            attack.mobAttackInfo.add(mai);
        }
        lynn.handleAttack(client, attack);
    }

    @Test
    public void withPeckOnTheBirdTakesTheMobLynnHits() {
        onField(FIRST_MOB);
        lynn.setPeck(Lynn.PECK, 1);

        hit(FIRST_MOB);

        assertEquals(FIRST_MOB, lynn.getPeckTargetMob());
    }

    @Test
    public void theBirdKeepsItsTargetWhileItLives() {
        onField(FIRST_MOB);
        onField(SECOND_MOB);
        lynn.setPeck(Lynn.PECK, 1);
        hit(FIRST_MOB);

        hit(SECOND_MOB);

        assertEquals(FIRST_MOB, lynn.getPeckTargetMob());
    }

    @Test
    public void aDeadTargetIsReplacedByTheNextHit() {
        onField(SECOND_MOB);
        lynn.setPeck(Lynn.PECK, 1);
        hit(FIRST_MOB);

        hit(SECOND_MOB);

        assertEquals(SECOND_MOB, lynn.getPeckTargetMob());
    }

    private Mob around(int mobId, int x, int y) {
        Mob mob = mock(Mob.class);
        when(mob.getObjectId()).thenReturn(mobId);
        when(mob.getPosition()).thenReturn(new Position(x, y));
        when(field.getLifeByObjectID(Mob.class, mobId)).thenReturn(mob);
        return mob;
    }

    @Test
    public void peckOnTakesTheNearestMobByItself() {
        Mob far = around(FIRST_MOB, 500, 0);
        Mob near = around(SECOND_MOB, -120, 0);
        when(field.getMobsInRect(any(Rect.class))).thenReturn(List.of(far, near));

        lynn.setPeck(Lynn.PECK, 1);

        assertEquals(SECOND_MOB, lynn.getPeckTargetMob());
    }

    @Test
    public void theSearchReplacesATargetThatDied() {
        Mob first = around(FIRST_MOB, 50, 0);
        when(field.getMobsInRect(any(Rect.class))).thenReturn(List.of(first));
        lynn.setPeck(Lynn.PECK, 1);
        when(field.getLifeByObjectID(Mob.class, FIRST_MOB)).thenReturn(null);
        Mob next = around(SECOND_MOB, 300, 0);
        when(field.getMobsInRect(any(Rect.class))).thenReturn(List.of(next));

        lynn.findPeckTarget();

        assertEquals(SECOND_MOB, lynn.getPeckTargetMob());
    }

    @Test
    public void withNothingAroundTheBirdHasNoTarget() {
        when(field.getMobsInRect(any(Rect.class))).thenReturn(List.of());

        lynn.setPeck(Lynn.PECK, 1);

        assertEquals(0, lynn.getPeckTargetMob());
    }

    @Test
    public void withPeckOffNoTargetIsSet() {
        onField(FIRST_MOB);

        hit(FIRST_MOB);

        assertEquals(0, lynn.getPeckTargetMob());
    }
}

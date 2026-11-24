package net.swordie.ms.constants;

import net.swordie.ms.enums.FieldType;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.world.field.Portal;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Spiegelmann's Arcane River skip offer never opens on boss, waiting, door or reward maps. */
public class SkipOfferFieldTest {

    private static FieldInfo map(int id) {
        FieldInfo info = new FieldInfo(id);
        info.setForcedReturn(999999999);
        return info;
    }

    @Test
    public void anOrdinaryMapAndATownAllowIt() {
        assertTrue(FieldConstants.allowsSkipOffer(map(450001000), 450001000));
        FieldInfo town = map(450001000);
        town.setTown(true);
        town.setForcedReturn(450001000);
        assertTrue(FieldConstants.allowsSkipOffer(town, 450001000));
    }

    @Test
    public void theBlackHeavenBossDoorMapDoesNot() {
        FieldInfo door = map(350060300);
        door.setForcedReturn(350060300);
        Portal in = new Portal(1);
        in.setName("bossIn00");
        door.addPortal(in);
        assertFalse(FieldConstants.allowsSkipOffer(door, 350060300));
        FieldInfo selfReturn = map(211042300);
        selfReturn.setForcedReturn(211042300);
        assertFalse(FieldConstants.allowsSkipOffer(selfReturn, 211042300));
    }

    @Test
    public void waitingTimedSpecialAndEventMapsDoNot() {
        FieldInfo waiting = map(450001000);
        waiting.setOnUserEnter(FieldConstants.WAITING_ROOM_ENTER_SCRIPT);
        assertFalse(FieldConstants.allowsSkipOffer(waiting, 450001000));
        FieldInfo timed = map(450001000);
        timed.setTimeLimit(300);
        assertFalse(FieldConstants.allowsSkipOffer(timed, 450001000));
        FieldInfo special = map(450001000);
        special.setFieldType(FieldType.WAITING_ROOM);
        assertFalse(FieldConstants.allowsSkipOffer(special, 450001000));
        assertFalse(FieldConstants.allowsSkipOffer(map(910000000), 910000000));
        assertFalse(FieldConstants.allowsSkipOffer(map(950000000), 950000000));
        assertFalse(FieldConstants.allowsSkipOffer(null, 1));
    }
}

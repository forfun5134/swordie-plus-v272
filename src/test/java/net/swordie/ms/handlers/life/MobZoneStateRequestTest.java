package net.swordie.ms.handlers.life;

import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.util.Rect;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** USER_REQUEST_CHANGE_MOB_ZONE_STATE for a boss no fight helper sets a zone for. */
public class MobZoneStateRequestTest {

    private static final int GUARDIAN_ANGEL_SLIME = 8880711;

    private static MobInfo withZones(int... zoneIds) {
        MobInfo info = new MobInfo(GUARDIAN_ANGEL_SLIME);
        for (int zoneId : zoneIds) {
            info.addMobZone(zoneId, new Rect(-1, -1, 1, 1));
        }
        return info;
    }

    @Test
    public void aBossWithOneMobZoneIsAnsweredWithThatZone() {
        assertEquals(1, MobHandler.defaultZone(0, withZones(1)));
    }

    @Test
    public void aZoneTheFightSetStays() {
        assertEquals(3, MobHandler.defaultZone(3, withZones(1, 2, 3)));
    }

    @Test
    public void severalZonesWithoutAHelperPickNone() {
        assertEquals(0, MobHandler.defaultZone(0, withZones(1, 2)));
        assertEquals(0, MobHandler.defaultZone(0, withZones()));
        assertEquals(0, MobHandler.defaultZone(0, null));
    }
}

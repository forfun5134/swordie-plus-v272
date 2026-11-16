package net.swordie.ms.connection.packet;

import net.swordie.ms.client.jobs.anima.Ren;
import net.swordie.ms.client.jobs.resistance.Blaster;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** USER_BONUS_ATTACK_REQUEST in the field order the v272 client reads (static only: no v272 GMS packet of it). */
public class UserBonusAttackRequestClientOrderTest {

    @Test
    public void afterimageShockEndsWithAByteAfterItsIntInV272ClientOrderStaticOnly() {
        assertBytes("8205 7DAFD717 00000000 01 00000000 00000000 00000000 00", UserLocal.userBonusAttackRequest(Blaster.AFTERIMAGE_SHOCK_3));
    }

    @Test
    public void thousandBlossomFlurryExKeepsItsOneIntInV272ClientOrderStaticOnly() {
        assertBytes("8205 8CAFD717 00000000 01 00000000 00000000 00000000", UserLocal.userBonusAttackRequest(Ren.THOUSAND_BLOSSOM_FLURRY_EX));
    }
}

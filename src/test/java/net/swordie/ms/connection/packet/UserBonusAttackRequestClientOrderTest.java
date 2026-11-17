package net.swordie.ms.connection.packet;

import net.swordie.ms.client.jobs.anima.Ren;
import net.swordie.ms.client.jobs.resistance.Blaster;
import org.junit.Test;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** USER_BONUS_ATTACK_REQUEST in the field order the v272 client reads, and against GMS v272 (Ren). */
public class UserBonusAttackRequestClientOrderTest {

    @Test
    public void afterimageShockEndsWithAByteAfterItsIntInV272ClientOrderStaticOnly() {
        assertBytes("8205 7DAFD717 00000000 01 00000000 00000000 00000000 00", UserLocal.userBonusAttackRequest(Blaster.AFTERIMAGE_SHOCK_3));
    }

    @Test
    public void thousandBlossomFlurryExKeepsItsOneIntInV272ClientOrderStaticOnly() {
        assertBytes("8205 8CAFD717 00000000 01 00000000 00000000 00000000", UserLocal.userBonusAttackRequest(Ren.THOUSAND_BLOSSOM_FLURRY_EX));
    }

    @Test
    public void thousandBlossomFlurryExCarriesTheTriggeringAttackLikeGmsV272() {
        // 272 End Bosses.txt 18:36:20.426, after the HEXA Plum Blossom Sword: Storm (161141000) attack at 18:36:20.368
        assertBytes("8205 8CAFD717 01000000 00 00000000 00000000 2B258E00 00000000 08D19A09",
                UserLocal.userBonusAttackRequestFrom(Ren.THOUSAND_BLOSSOM_FLURRY_EX, List.of(0x008E252B),
                        Ren.HEXA_PLUM_BLOSSOM_SWORD_STORM));
    }
}

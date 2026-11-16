package net.swordie.ms.handlers.life;

import net.swordie.ms.connection.InPacket;
import org.junit.Assert;
import org.junit.Test;

import java.util.HexFormat;

/** MOB_ATTACK_MOB as the client writes it: the damage is a long after two bytes. */
public class MobAttackMobRequestTest {

    @Test
    public void decodesAttackerTargetAndDamage() {
        byte[] body = HexFormat.of().parseHex("038ADC00" + "41420F00" + "CF89DC00" + "00" + "00" + "7038000000000000"
                + "01" + "671C1401" + "00000000" + "0000" + "0000" + "00");
        var request = MobAttackMobRequest.decode(new InPacket(body));
        Assert.assertEquals(0x00DC8A03, request.attackerId());
        Assert.assertEquals(0x00DC89CF, request.targetId());
        Assert.assertEquals(14448L, request.damage());
    }
}

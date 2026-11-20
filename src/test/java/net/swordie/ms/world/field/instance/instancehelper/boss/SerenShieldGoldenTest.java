package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.field.Field;
import org.junit.Assert;
import org.junit.Ignore;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * Hard Seren's Dawn shield: each shield set raises the calc index by two (3, 5, 7 from spawn), the gauge is 20 of
 * 1,050,000,000 at the start, and a hit on a player shows Mob/8880603/info/shield with her sound.
 */
public class SerenShieldGoldenTest {

    private static final int SEREN_BODY = 8880602;
    private static final int SEREN_DAWN = 8880603;
    private static final int OID = 0x00123456;
    private static final String OID_HEX = "56341200";
    private static final String SHIELD_MASK = "000000000000000000000000" + "02000000" + "00000000";

    private static Mob mob(int templateId, Field field) {
        Mob mob = new Mob(templateId);
        mob.setObjectId(OID);
        mob.setField(field);
        return mob;
    }

    private static List<String> sent(Field field) {
        ArgumentCaptor<OutPacket> out = ArgumentCaptor.forClass(OutPacket.class);
        verify(field, atLeast(0)).broadcastPacket(out.capture());
        return out.getAllValues().stream().map(p -> PacketBytes.hex(p).replace(" ", "")).collect(Collectors.toList());
    }

    private static String hex(String s) {
        StringBuilder sb = new StringBuilder();
        for (byte b : s.getBytes(StandardCharsets.US_ASCII)) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }

    @Test
    @Ignore("needs v272 bytes")
    public void shieldSetsRaiseTheCalcIndexByTwo() {
        Field field = mock(Field.class);
        Mob body = mob(SEREN_BODY, field);
        SerenInstanceHelper.setShieldStat(body);
        SerenInstanceHelper.setShieldStat(body);
        SerenInstanceHelper.setShieldStat(body);
        List<String> out = sent(field);
        Assert.assertEquals("DA06" + OID_HEX + SHIELD_MASK + "0000" + "03", out.get(0));
        Assert.assertEquals("DA06" + OID_HEX + SHIELD_MASK + "0000" + "05", out.get(1));
        Assert.assertEquals("DA06" + OID_HEX + SHIELD_MASK + "0000" + "07", out.get(2));
    }

    @Test
    public void gaugeAndHitEffectMatchGms() {
        Mob dawn = mob(SEREN_DAWN, mock(Field.class));
        Assert.assertEquals("2B07" + OID_HEX + "14000000" + "80BA953E00000000",
                PacketBytes.hex(SerenInstanceHelper.shieldGauge(dawn, 20)).replace(" ", ""));
        Assert.assertEquals("3D07" + OID_HEX + "1700" + hex("Mob/8880603/info/shield") + "02000000" + "00000000"
                        + "01000000" + "DB818700",
                PacketBytes.hex(SerenInstanceHelper.shieldEffect(dawn)).replace(" ", ""));
    }
}

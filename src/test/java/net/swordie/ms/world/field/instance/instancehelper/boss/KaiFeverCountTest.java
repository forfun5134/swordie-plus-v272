package net.swordie.ms.world.field.instance.instancehelper.boss;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.field.BossFieldSetInfoPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import org.junit.Test;

import java.util.HashMap;
import java.util.HexFormat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Kai's fever count in a Time Distortion: its rise, the loss per distortion attack and the cooldown cut, as on GMS. */
public class KaiFeverCountTest {

    private static final int GMS_CHAR = 0x00C821E6;

    private static Char fighter() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setPosMap(993277600);
        chr.getAvatarData().setCharacterStat(cs);
        chr.setId(GMS_CHAR);
        chr.setSkillCoolTimes(new HashMap<>());
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                promise.setSuccess();
            }
        });
        Client client = new Client(channel, new byte[4], new byte[4]);
        client.setChr(chr);
        client.setFieldTestGate(true);
        chr.setClient(client);
        return chr;
    }

    private static String hex(OutPacket p) {
        return HexFormat.of().withUpperCase().formatHex(p.getData()).substring(4);
    }

    @Test
    public void cooldownCutByEveryFeverTier() {
        int[][] cases = {{0, 0}, {5950, 0}, {5999, 0}, {6000, 10_000}, {7999, 10_000}, {8000, 20_000},
                {9999, 20_000}, {10_000, 40_000}};
        for (int[] c : cases) {
            assertEquals("fever " + c[0], c[1], KaiInstanceHelper.cooldownCutMs(c[0]));
        }
        assertTrue(KaiInstanceHelper.feverNotice(5950).startsWith("Failing to stop the time distortion"));
        assertTrue(KaiInstanceHelper.feverNotice(6000).endsWith("by 10 sec."));
        assertTrue(KaiInstanceHelper.feverNotice(8000).endsWith("by 20 sec."));
        assertTrue(KaiInstanceHelper.feverNotice(10_000).endsWith("by 40 sec."));
    }

    @Test
    public void lossOfEveryDistortionAttackInBothModes() {
        // {global pattern id, fever lost}: 1088 / 1090 patterns 004-006, Normal (x00xxx) and Hard (x01xxx)
        int[][] cases = {
                {108800004, 750}, {108800005, 500}, {108800006, 1000},
                {108801004, 1500}, {108801005, 1000}, {108801006, 2000},
                {109000004, 375}, {109000005, 750}, {109000006, 500},
                {109001004, 750}, {109001005, 1500}, {109001006, 1000}};
        for (int[] c : cases) {
            assertEquals("pattern " + c[0], c[1], KaiInstanceHelper.feverLoss(c[0]));
        }
        // Kai's normal attacks, Chrono Energy's hazards and no run at all cost no fever
        for (int run : new int[]{108800000, 108800003, 108800007, 108800008, 108900000, 109000002, -1}) {
            assertEquals("pattern " + run, 0, KaiInstanceHelper.feverLoss(run));
        }
    }

    @Test
    public void feverRisesSixHundredASecondForTwentySeconds() {
        KaiInstanceHelper kai = new KaiInstanceHelper();
        Char chr = fighter();
        kai.startFever(chr, KaiInstanceHelper.FEVER_RISE, 0);
        kai.stepFever(chr, 1000);
        assertEquals(594, kai.fever(chr)); // 33 steps of 18
        kai.stepFever(chr, 10_000);
        assertEquals(333 * 18, kai.fever(chr));
        kai.stepFever(chr, 60_000); // the rise stops after 20 s and the count tops out at 10000
        assertEquals(KaiInstanceHelper.FEVER_MAX, kai.fever(chr));
    }

    @Test
    public void distortionAttackHitsCostFeverOnlyBelowTheTop() {
        KaiInstanceHelper kai = new KaiInstanceHelper();
        Char chr = fighter();
        kai.startFever(chr, KaiInstanceHelper.FEVER_RISE_REVIVED, 0);
        kai.loseFever(chr, 108800006, 3000); // 30 steps of 50, then 1000 off
        assertEquals(500, kai.fever(chr));
        kai.loseFever(chr, 108800005, 3000);
        assertEquals(0, kai.fever(chr));
        kai.startFever(chr, KaiInstanceHelper.FEVER_RISE, 3000);
        kai.stepFever(chr, 23_000);
        assertEquals(KaiInstanceHelper.FEVER_MAX, kai.fever(chr));
        kai.loseFever(chr, 108800006, 23_000);
        assertEquals(KaiInstanceHelper.FEVER_MAX, kai.fever(chr));
    }

    @Test
    public void cooldownCutLeavesEachCooldownTheTimeLeftLessTheCut() {
        Char chr = fighter();
        chr.addSkillCoolTime(41121001, 48_351);
        chr.addSkillCoolTime(400001020, 4_000);
        KaiInstanceHelper.cutCooldowns(chr, 10_000);
        long left = chr.getRemainingCoolTime(41121001);
        assertTrue("left " + left, left > 38_000 && left <= 38_351);
        assertEquals(0, chr.getRemainingCoolTime(400001020));
    }

    @Test
    public void packetsMatchGms() {
        assertEquals("0C0000006707000001", hex(BossFieldSetInfoPacket.uiVisible(KaiInstanceHelper.FEVER_UI, true)));
        assertEquals("0C0000006707000000", hex(BossFieldSetInfoPacket.uiVisible(KaiInstanceHelper.FEVER_UI, false)));
        String feverCount = "0A004665766572436F756E74";
        assertEquals("02000000E621C800" + feverCount + "120000001E000000204E0000",
                hex(FieldPacket.fieldSetContextUserTimedAdd(GMS_CHAR, "FeverCount", 18, 30, 20_000)));
        assertEquals("03000000E621C800" + feverCount,
                hex(FieldPacket.fieldSetContextUserTimedStop(GMS_CHAR, "FeverCount")));
    }
}

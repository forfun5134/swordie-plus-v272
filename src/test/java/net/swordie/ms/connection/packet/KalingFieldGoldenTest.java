package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.field.KalingFieldPacket;
import net.swordie.ms.connection.packet.field.KalingFourSeasonsFieldPacket;
import net.swordie.ms.connection.packet.field.KalingHundunFieldPacket;
import net.swordie.ms.connection.packet.field.KalingQiongqiFieldPacket;
import net.swordie.ms.connection.packet.field.KalingTaowuFieldPacket;
import net.swordie.ms.connection.packet.field.kaling.HundunResult;
import net.swordie.ms.connection.packet.field.kaling.KalingFlameEvent;
import net.swordie.ms.connection.packet.field.kaling.KalingResult;
import net.swordie.ms.connection.packet.field.kaling.QiongqiResult;
import net.swordie.ms.connection.packet.field.kaling.SeasonPickResult;
import net.swordie.ms.connection.packet.field.kaling.TaowuEvent;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** Kaling's field and its sub-fields: one packet class per client field handler. */
public class KalingFieldGoldenTest {

    private static final int HUNDUN = 8880600;
    private static final int CHAR_ID = 42;

    @Test
    public void kalingField() {
        assertBytes("E908 00000000 64000000", KalingFieldPacket.fieldResult(KalingResult.willpower(100)));
        assertBytes("E908 01000000 01000000 01 02000000 00 03000000 01", KalingFieldPacket.fieldResult(
                KalingResult.seasons(new int[]{1, 2, 3}, new boolean[]{true, false, true})));
        assertBytes("E408 EB030000 05000000 09000000", KalingFieldPacket.flameEvent(KalingFlameEvent.attack(5, 9)));
    }

    @Test
    public void taowuField() {
        assertBytes("E608 0B000000 B80B0000", KalingTaowuFieldPacket.electricEvent(TaowuEvent.timer(3000)));
        assertBytes("E608 02000000 01 07000000 00", KalingTaowuFieldPacket.electricEvent(TaowuEvent.attack(true, 7, false)));
    }

    @Test
    public void qiongqiField() {
        assertBytes("E508 00000000 60EA0000", KalingQiongqiFieldPacket.springResult(QiongqiResult.disturbanceTimer(60000)));
    }

    @Test
    public void hundunField() {
        assertBytes("E708 07000000 D8818700", KalingHundunFieldPacket.hundunResult(HundunResult.init(HUNDUN)));
        assertBytes("E708 02000000 01 E803000000000000", KalingHundunFieldPacket.hundunResult(HundunResult.bar(true, 1000)));
        assertBytes("E708 02000000 00", KalingHundunFieldPacket.hundunResult(HundunResult.bar(false, 0)));
        assertBytes("E708 06000000 F401000000000000", KalingHundunFieldPacket.hundunResult(HundunResult.barValue(500)));
        assertBytes("E708 05000000 E8030000", KalingHundunFieldPacket.hundunResult(HundunResult.amplifyTimer(1000)));
        assertBytes("E708 04000000 01 0A000000 1100 4D6F622F383838303630302E696D672F61 0000"
                        + " 1100 4D6F622F383838303630302E696D672F62 " + "00".repeat(20),
                KalingHundunFieldPacket.hundunResult(HundunResult.animation(10, HUNDUN, "a", "b")));
    }

    @Test
    public void fourSeasonsHub() {
        assertBytes("E308 03000000 2A000000 02000000 00000000",
                KalingFourSeasonsFieldPacket.seasonPick(SeasonPickResult.choice(CHAR_ID, 2)));
        assertBytes("E308 04000000 2A000000 01", KalingFourSeasonsFieldPacket.seasonPick(SeasonPickResult.ready(CHAR_ID, true)));
        assertBytes("E308 05000000 2A000000", KalingFourSeasonsFieldPacket.seasonPick(SeasonPickResult.leave(CHAR_ID)));
    }

    @Test
    public void seasonDestroyed() {
        assertBytes("2E03132F004574632F426F73734B6172696E672E696D672F706572696C7347617567652F73637265656E4566662F686F6E646F6E",
                FieldPacket.fieldEffect(FieldEffect.topScreen("Etc/BossKaring.img/perilsGauge/screenEff/hondon")));
        assertBytes("F9042000536F756E642F4574632E696D672F4B6172696E67476175676550656E616C7479",
                FieldPacket.playEventSound("Sound/Etc.img/KaringGaugePenalty"));
    }
}

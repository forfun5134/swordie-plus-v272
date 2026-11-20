package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.WzConstants;
import net.swordie.ms.world.field.ClockPacket;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** FIELD_EFFECT boss intros and the screen overlay, as GMS sends them. */
public class FieldEffectGoldenTest {

    @Test
    public void akechiClearLetterBox() {
        assertBytes("2F03 17 2700 4D61702F456666656374504C2E696D672F53656E676F6B75332F6F64617061726B2F636C656172"
                        + " 00000000 FFFFFFFF",
                FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromWz("Map/EffectPL.img/Sengoku3/odapark/clear", 0)));
    }

    @Test
    public void akechiClearedMessage() {
        assertBytes("1001 65005573652074686520706F7274616C20616674657220636C61696D696E6720796F75722072657761726420746F20657869742E20596F752077696C6C206265206B69636B6564206F7574206175746F6D61746963616C6C7920696E2035206D696E757465732E",
                UserPacket.scriptProgressMessage("Use the portal after claiming your reward to exit. You will be kicked out automatically in 5 minutes."));
    }

    /** gms-1111-v272-1111-night 2234 Channel 1 22:46:38.454: the vargr's tale opens its two memory layers. */
    @Test
    public void memoryLayerAtItsZ() {
        assertBytes("2F03 3D 0400 64697231 802604C0",
                FieldPacket.fieldEffect(FieldEffect.memoryOpen("dir1", 0xC0042680)));
    }

    /** gms-1111-v272-1111-night 2234 Channel 1 22:46:39.822: a hit flash drawn on the "eff" memory layer. */
    @Test
    public void illustrationOnMemoryLayer() {
        assertBytes("2F03 51 0200 3030 2500 536B696C6C2F31393231302E696D672F736B696C6C2F3139323130313030302F6869742F30"
                        + " 00 64000000 9CFFFFFF E42604C0 00000000 FFFFFFFF 0200 6363 00 00000000 01000000 00000000"
                        + " FF000000 00 0300 656666",
                FieldPacket.fieldEffect(FieldEffect.illustrationShowOnMemory("eff", 0xC00426E4, "00",
                        "Skill/19210.img/skill/192101000/hit/0", 100, -100, 1)));
    }

    /** gms-1111-v272-1111-night 2234 Channel 1 22:34:30.982: the fade after the story UI's PLAY. */
    @Test
    public void overlapFade() {
        assertBytes("2F03 23 2C010000", FieldPacket.fieldEffect(FieldEffect.takeSnapShotOfClient(300)));
    }

    /** gms-1111-v272-1111-night 2234 Channel 1 22:35:00.046 and 22:34:59.866: a scene's end and the camera's release. */
    @Test
    public void sceneEndAndCameraRelease() {
        assertBytes("2605 1C BC020000", UserLocal.inGameDirectionEvent(InGameDirectionEvent.sceneEnd()));
        assertBytes("2605 0B 00000000", UserLocal.inGameDirectionEvent(InGameDirectionEvent.cameraReleaseFromUserPoint(0)));
    }

    @Test
    public void keyedLayerAlpha() {
        assertBytes("2F03 4E 02000000 0200 3030 00000000 FF000000 DC050000 00000000",
                FieldPacket.fieldEffect(FieldEffect.keyedLayerAlpha("00", 0, 255, 1500, 0)));
    }

    @Test
    public void spineIntro() {
        assertBytes("2F03 54 0100 6B 0100 70 01 0000000000000000 02000000 00000000 00 00 0100 61"
                + " 00 00000000 00 00000000 FF000000", FieldPacket.fieldEffect(FieldEffect.spineScene("k", "p", "a")));
    }

    @Test
    public void spineSceneWithGivenInts() {
        assertBytes("2F03 54 0100 6B 0100 70 01 0000000000000000 00000000 E8030000 00 00 0100 61"
                + " 00 00000000 00 00000000 FF000000",
                FieldPacket.fieldEffect(FieldEffect.spineScene("k", "p", "a", 0, 1000)));
    }

    @Test
    public void spineSceneEnd() {
        assertBytes("2F03 55 0300 303030 01000000 14050000",
                FieldPacket.fieldEffect(FieldEffect.spineSceneEnd("000", 1, 1300)));
    }

    @Test
    public void bossEnterAnimation() {
        assertBytes("2F03 2F 0000 0100 70 29230000 01 000000000000000000 FF000000",
                FieldPacket.fieldEffect(FieldEffect.bossEnterAnimation("p")));
    }

    @Test
    public void bossEnterSkeleton() {
        String limbo = "2F03 2C 0000 0100 70 29230000 01 0100 61 00 FEFFFFFF EFFEFFFF FF000000 0000";
        assertBytes(limbo, FieldPacket.fieldEffect(FieldEffect.bossEnterSkeleton("p", "a", -2, -273)));
        assertBytes("2F03 2C 0000 0100 70 29230000 01 0100 61 00 00000000 00000000 FF000000 0000",
                FieldPacket.fieldEffect(FieldEffect.bossEnterSkeleton("p", "a", 0, 0)));
    }

    @Test
    public void onLayerStill() {
        assertBytes("2F03 22 00 E8030000 0200 3030 00000000 00000000 00000000 2900"
                + " 4D61702F45666665637453656E676F6B752E696D672F6A6F6252656D616B652F68696E6F6D61727530 04000000 00 FFFFFFFF"
                + " 00 00000000 00000000 00",
                FieldPacket.fieldEffect(FieldEffect.onOffLayer(0, 1000, "00", 0, 0, 0,
                        "Map/EffectSengoku.img/jobRemake/hinomaru0", 4, false, -1, false)));
    }

    @Test
    public void onLayerLooping() {
        assertBytes("2F03 22 00 01000000 0200 3031 00000000 00000000 00000000 2700"
                + " 4D61702F45666665637453656E676F6B752E696D672F6A6F6252656D616B652F73746172416E69 04000000 01 00000000"
                + " 00 00000000 01000000 00",
                FieldPacket.fieldEffect(FieldEffect.onOffLayer(0, 1, "01", 0, 0, 0,
                        "Map/EffectSengoku.img/jobRemake/starAni", 4, true, 0, true)));
    }

    @Test
    public void tremble() {
        assertBytes("2F03 01 01 00000000 1E00", FieldPacket.fieldEffect(FieldEffect.tremble(0)));
    }

    @Test
    public void screenOverlay() {
        assertBytes("2F03 58 01000000", FieldPacket.fieldEffect(FieldEffect.screenOverlay(true)));
        assertBytes("2F03 58 00000000", FieldPacket.fieldEffect(FieldEffect.screenOverlay(false)));
    }

    @Test
    public void memoryFlash() {
        String remember = "0800 72656D656D626572";
        assertBytes("2F03 3D " + remember + " 00000000", FieldPacket.fieldEffect(FieldEffect.memoryOpen("remember")));
        assertBytes("2F03 41 " + remember + " 1F00 4566666563742F5472616E736974696F6E4D61736B2E696D672F696E6B2F33"
                + " E0FCFFFF 0CFEFFFF 40060000 52030000 32000000 B0040000 00000000 01000000"
                + " 00000000 00000000 00000000 00000000 000000000000F03F 000000000000F03F",
                FieldPacket.fieldEffect(FieldEffect.memoryMask("remember", "Effect/TransitionMask.img/ink/3", -800, -500,
                        1600, 850, 50, 1200)));
        assertBytes("2F03 42 " + remember + " 50000000 B0040000 00000000",
                FieldPacket.fieldEffect(FieldEffect.memoryClose("remember", 80, 1200)));
    }

    @Test
    public void layerAlpha() {
        assertBytes("2F03 22 05 C8000000 0800 72656D656D626572 FF000000 00000000 0000",
                FieldPacket.fieldEffect(FieldEffect.layerAlpha("remember", 200, 255)));
        assertBytes("2F03 22 05 E8030000 0800 72656D656D626572 00000000 00000000 0000",
                FieldPacket.fieldEffect(FieldEffect.layerAlpha("remember", 1000, 0)));
    }

    @Test
    public void outOfLivesScreenAndClock() {
        assertBytes("2F03 04 0B00 68696C6C61682F6661696C",
                FieldPacket.fieldEffect(FieldEffect.screen(WzConstants.BOSS_FAIL_SCREEN)));
        assertBytes("3D03 02 03000000", FieldPacket.clock(ClockPacket.secondsClock(3)));
    }
}

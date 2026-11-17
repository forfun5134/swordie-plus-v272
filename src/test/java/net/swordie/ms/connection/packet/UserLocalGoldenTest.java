package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.damage.DamageSkinResult;
import net.swordie.ms.client.character.damage.DamageSkinType;
import net.swordie.ms.client.character.familiar.FamiliarModifiedType;
import net.swordie.ms.enums.OpenUrlType;
import net.swordie.ms.enums.WeatherEffNoticeType;
import net.swordie.ms.util.Position;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** UserLocal answers moved out of the handlers: FAMILIAR_MODIFY_RESULT, the Violet Cube use. */
public class UserLocalGoldenTest {

    @Test
    public void mysticFrontierRefused() {
        assertBytes("6706 0F 03 00", UserLocal.familiarModifyResult(FamiliarModifiedType.MysticFrontier, 3));
    }

    /** Kanna Familiars 1 Slot 09:02:47.724 (271.4; the 272 layout is the same): 99 extracted, 1485 points. */
    @Test
    public void familiarExtractResultMatchesGms() {
        assertBytes("6706 00 CD050000", UserLocal.familiarModifyResult(FamiliarModifiedType.Extract, 1485));
    }

    /** gms-1112-v272-friend1112/6.txt 18:27:30.585. */
    @Test
    public void familiarReleaseOptionResultMatchesGms() {
        assertBytes("6706 05 01", UserLocal.familiarModifyResult(FamiliarModifiedType.ReleaseOption, true));
    }

    @Test
    public void violetCubeUse() {
        // 1056 = 0x420
        assertBytes("3704 07000000 01 01000000 01000000 01000000 01000000 01000000 01000000 01000000 01000000",
                UserLocal.violetCubeUse(7));
    }

    @Test
    public void userWeatherEffectCurse() {
        assertBytes("B705 6A00 46726565207468652072756E6520616E64206C6966742074686520456C69746520426F7373206375727365215C6E437572736520537461676520343A203130302520726564756374696F6E206F662045585020616E642044726F70205261746520696E20656666656374 E7000000 0000 64000000 64000000 00000000",
                UserLocal.userWeatherEffect("Free the rune and lift the Elite Boss curse!\\nCurse Stage 4: 100% reduction of EXP and Drop Rate in effect", WeatherEffNoticeType.CursedRune, false, 100, 100));
        assertBytes("B705 2500 54686520456C69746520426F737320637572736520686173206265656E206C696674656421 E7000000 0101 00000000 00000000 00000000",
                UserLocal.userWeatherEffect("The Elite Boss curse has been lifted!", WeatherEffNoticeType.CursedRune, true, 0, 0));
        assertBytes("B705 0000 E7000000 0101 00000000 00000000 00000000",
                UserLocal.userWeatherEffect("", WeatherEffNoticeType.CursedRune, true, 0, 0));
    }

    @Test
    public void inGameDirectionMode() {
        assertBytes("0505 01010000 010000", UserLocal.setInGameDirectionMode(true, true, false));
        assertBytes("0505 0000", UserLocal.setInGameDirectionMode(false, false, false));
        assertBytes("0505 01000101 010000", UserLocal.setInGameDirectionMode(true, false, true, true));
        assertBytes("0505 01010000 00080073 6B69705F 313030", UserLocal.setInGameDirectionModeWithSkip(true, "skip_100"));
    }

    @Test
    public void mapleGuidesOpenUrlMatchesGms() {
        assertBytes("5605 0201 3400 68747470733A2F2F6D61706C6573746F72792E6E65786F6E2E6E65742F6E6577732F35393830332F6D61706C652D677569646573",
                UserLocal.openUrl(OpenUrlType.Guide, "https://maplestory.nexon.net/news/59803/maple-guides"));
        assertBytes("5605 0200", UserLocal.openUrl(OpenUrlType.Guide, ""));
    }

    @Test
    public void bossIntroLockWithLocalSkipMatchesGms() {
        assertBytes("0505 01000000 000000", UserLocal.setInGameDirectionModeWithSkip(false, ""));
    }

    @Test
    public void adventurerMarks() {
        assertBytes("0A06 0F263100 01010000 004D0000 00010000 00DC0500 00000000 00930200 00010000 0000", UserLocal.setMobAdvMark(3221007, 77, 1500));
        assertBytes("0A06 0F263100 00", UserLocal.clearMobAdvMarks(3221007));
    }

    @Test
    public void damageSkinAnswers() {
        assertBytes("7B02 0000", UserLocal.damageSkinResult(DamageSkinResult.answer(DamageSkinType.Req_Reg, DamageSkinType.Res_Success)));
        assertBytes("7B02 0102", UserLocal.damageSkinResult(DamageSkinResult.answer(DamageSkinType.Req_Remove, DamageSkinType.Res_Fail_SlotCount)));
    }

    @Test
    public void wildHunterAssistRequest() {
        assertBytes("8205 E210F901 00000000 01 00000000 00000000", UserLocal.userBonusAttackRequest(33100002));
    }

    @Test
    public void wildHunterPreyMark() {
        assertBytes("0A06 2D8EF701 01 01000000 8059250A 01000000 00000000 C0270900 00000000 01 00000000",
                UserLocal.setTimedMobAdvMark(33001005, 0x0A255980, 600000));
    }

    @Test
    public void webVideo() {
        assertBytes("2B053D0068747470733A2F2F6E7863616368652E6E65786F6E2E6E65742F6D61"
                + "706C6573746F72792F766964656F2F79742F6D6F7875616E696776312E68746D"
                + "6C00",
                UserLocal.videoWebByScript("https://nxcache.nexon.net/maplestory/video/yt/moxuanigv1.html", false));
    }

    @Test
    public void medalObtained() {
        assertBytes("BB05 F5740000 E26D1100", UserLocal.medalObtainedMessage(29941, 1142242));
    }

    /** Chaos Papulatus's Alarm mode: 10% of 85,884 max HP each second. */
    @Test
    public void notifyHpDecByField() {
        assertBytes("F504 8C210000", UserLocal.notifyHpDecByField(8588));
    }

    @Test
    public void sixthJobSceneDirectionsMatchGms() {
        assertBytes("2505 16 01 00000000 FF000000", UserLocal.inGameDirectionEvent(InGameDirectionEvent.sceneAlpha(255, 0)));
        assertBytes("2505 09 01", UserLocal.inGameDirectionEvent(InGameDirectionEvent.cameraZoomBack()));
    }

    @Test
    public void questStoryDirectionEffectsMatchGms() {
        assertBytes("2505031F004566666563742F4F6E557365724566662E696D672F656D6F74696F6E2F6F680000000000000000E7FFFFFF010000000001F1F83B00000000",
                UserLocal.inGameDirectionEvent(InGameDirectionEvent.effectPlay("Effect/OnUserEff.img/emotion/oh", 0,
                new Position(0, -25), 0, 0x3BF8F1, true, 0)));
        assertBytes("2505090000000000DC05000000000000B0FFFFFF7CFCFFFF0000000000000000",
                UserLocal.inGameDirectionEvent(InGameDirectionEvent.cameraZoom(0, 1500, 0, new Position(-80, -900))));
    }

    @Test
    public void quanahWorldLeapZoneForcedMovesMatchGms() {
        // gms-1112-v272-friend1112c Quanah World Start 21:46:02.139 (no answer) and 21:46:05.467 (answered 49 00)
        assertBytes("2505 17 02000000 96000000 00", UserLocal.inGameDirectionEvent(InGameDirectionEvent.forcedMove(false, 150)));
        assertBytes("2505 17 01000000 50000000 01",
                UserLocal.inGameDirectionEvent(InGameDirectionEvent.forcedMove(true, 80, true)));
    }
}

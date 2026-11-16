package net.swordie.ms.connection.packet;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.TownPortal;
import net.swordie.ms.connection.packet.field.BlackMageFieldPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.field.ScenePacket;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.world.field.fieldeffect.IllustrationLayer;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.Position;
import org.junit.Assert;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static net.swordie.ms.connection.packet.PacketBytes.hex;

/** Exact bytes of packet writers whose layout was fixed against the client's decoder. */
public class PacketGoldenTest {

    private static final int TOWN = 100000000;
    private static final int FIELD = 104000000;
    private static final int MYSTIC_DOOR = 2311002;

    private static TownPortal portal(int townId, int fieldId) {
        Char chr = new Char();
        chr.setClient(new Client(null, new byte[4], new byte[4]));
        return new TownPortal(chr, new Position(), new Position(-120, 35), townId, fieldId, MYSTIC_DOOR, 1000);
    }

    @Test
    public void townPortalWithRealFieldsSendsSkillAndPosition() {
        assertBytes("E600 00E1F505 00EA3206 5A432300 88FF 2300", WvsContext.townPortal(portal(TOWN, FIELD)));
    }

    @Test
    public void townPortalWithoutFieldSendsOnlyTheTwoIds() {
        assertBytes("E600 00E1F505 FFC99A3B", WvsContext.townPortal(portal(TOWN, GameConstants.NO_MAP_ID)));
        assertBytes("E600 FFC99A3B FFC99A3B",
                WvsContext.townPortal(portal(GameConstants.NO_MAP_ID, GameConstants.NO_MAP_ID)));
        assertBytes("E600 FFC99A3B 00EA3206", WvsContext.townPortal(portal(GameConstants.NO_MAP_ID, FIELD)));
    }

    @Test
    public void transferIgnoredChannel() {
        assertBytes("2403 01", FieldPacket.transferChannelReqIgnored(FieldPacket.TRANSFER_IGNORED_CHANNEL));
    }

    @Test
    public void transferIgnoredCashShop() {
        assertBytes("2403 02", FieldPacket.transferChannelReqIgnored(FieldPacket.TRANSFER_IGNORED_CASH_SHOP));
    }

    @Test
    public void bossFieldInfoOutsideABossRunIsZero() {
        assertBytes("4002 00", WvsContext.bossFieldInfo(false, FIELD));
    }

    @Test
    public void bossFieldInfoInABossRunTurnsOnTheAscentCount() {
        // 1, two empty strings, flags 0 0 1 0, 4 0, 1 0, 1 0, 4 0, list 0, map 0, field, empty string, 4 0, 1 0
        assertBytes("4002 01 0000 0000 00000100 00000000 0000 00000000 00000000 00000000 00EA3206 0000 00000000 00",
                WvsContext.bossFieldInfo(true, FIELD));
    }

    @Test
    public void skillChainMatchesGms() {
        assertBytes("9902 00000000 01 0AD19A09", WvsContext.skillChainResult(161141002, true));
        assertBytes("9902 01000000 DE5B9A09", WvsContext.skillChainReset(161111006));
    }

    @Test
    public void npcSetAlphaMatchesGms() {
        assertBytes("7007 CDC69611 00000000 F4010000", NpcPool.npcSetAlpha(295093965, 0, 500));
    }

    @Test
    public void mobForcedActionAndAttackMatchGms() {
        assertBytes("F606 01D3CC00 05000000 01", MobPool.forcedAction(13423361, 5, true));
        assertBytes("F006 6E608E01 01000000 00000000 00000000", MobPool.forceAttack(26108014, 0));
    }

    @Test
    public void sixthSkillCountsMatchGms() {
        // GMS at a boss entry: 573 with each Ascent's 6thCount, then 574 empty
        assertBytes("4202 01000000 3D078302 03000000",
                WvsContext.sixthSkillCount(java.util.Map.of(42141501, 3)));
        assertBytes("4302 00000000", WvsContext.sixthSkillCountOther(java.util.Map.of()));
    }

    @Test
    public void epicDungeonWindowMatchesGms() {
        // GMS: region 0 first, the three pages with their ids, NX records 50 / 58 / 63 and the clearStage key
        assertBytes("180B 00000000 03000000 00000000 5B660000 32000000 0A00 636C6561725374616765 01000000 DF690000 3A000000 0A00 636C6561725374616765"
                        + " 02000000 00000000 3F000000 0A00 636C6561725374616765",
                net.swordie.ms.world.field.instance.instancehelper.epic.EpicDungeon.uiOpen(null,
                        net.swordie.ms.world.field.instance.instancehelper.epic.EpicDungeon.REGION_HIGH_MOUNTAIN));
    }

    @Test
    public void inGamePingIsEmpty() {
        assertBytes("2100", new net.swordie.ms.connection.OutPacket(OutHeader.PING_CHECK_RESULT));
    }

    @Test
    public void loginAliveRequestIsEmpty() {
        assertBytes("2000", Login.sendAliveReq());
    }

    @Test
    public void sceneIllustrationShowMatchesGms() {
        assertBytes("2E03 51 0200 3030 2600 4566666563742F446972656374696F6E474C2E696D672F4572656C2F696C6C7573742F302F30"
                        + " 00 06FFFFFF 32000000 0A000000 E8030000 FFFFFFFF 0200 6363 00 00000000 FFFFFFFF 00000000 FF000000 00 0000",
                ScenePacket.illustrationShow("00", "Effect/DirectionGL.img/Erel/illust/0/0", false, -250, 50, 10, 1000,
                        false, -1, 255));
    }

    @Test
    public void sceneIllustrationWithOriginAndLayerMatchesGms() {
        assertBytes("2E03 51 0200 3030 3000 4566666563742F446972656374696F6E34332E696D672F35736B696C6C5F323032342F6566666563742F302F6C6F6E67"
                        + " 00 64000000 00000000 00000000 64000000 FFFFFFFF 0200 6363 00 02000000 01000000 00000000 FF000000 00 0000",
                ScenePacket.illustrationShow("00", "Effect/Direction43.img/5skill_2024/effect/0/long", false, 100, 0, 0,
                        100, "cc", false, IllustrationLayer.FRONT, 1, 255));
        assertBytes("2E03 51 0200 3030 2B00 4566666563742F446972656374696F6E34332E696D672F35736B696C6C5F323032342F6566666563742F31"
                        + " 00 00000000 00000000 00000000 64000000 FFFFFFFF 0C00 6E7063313031323035303435 00 02000000 FFFFFFFF 00000000 FF000000 00 0000",
                ScenePacket.illustrationShow("00", "Effect/Direction43.img/5skill_2024/effect/1", false, 0, 0, 0, 100,
                        FieldEffect.npcOrigin(101205045), false, IllustrationLayer.FRONT, -1, 255));
    }

    @Test
    public void sceneIllustrationRemoveAndScaleMatchGms() {
        assertBytes("2E03 52 0200 3030 64000000", ScenePacket.illustrationRemove("00", 100));
        assertBytes("2E03 53 0200 3031 78000000 78000000 00000000 00000000 0000 00000000",
                ScenePacket.illustrationScale("01", 120, 120));
    }

    @Test
    public void sceneNarrationAndFaceMatchGms() {
        String text = "#fnArial##fs30#When the strange darkness began to infest the world of light,\r\n #ra black mark#k appeared.";
        assertBytes("2505 1F 6900 23666E417269616C232366733330235768656E2074686520737472616E6765206461726B6E65737320626567616E"
                        + "20746F20696E666573742074686520776F726C64206F66206C696768742C0D0A2023726120626C61636B206D61726B236B"
                        + "2061707065617265642E 00 00000000 00000000 00000000 C8000000 02000000 0A00 30784646303030303030",
                ScenePacket.narration(text, false, 0, 200, 2, "0xFF000000"));
        assertBytes("2505 12 0700 626C696E6B2F31 FFFFFFFF", ScenePacket.face("blink/1", -1));
    }

    @Test
    public void sceneMoveSpeedMatchesGms() {
        assertBytes("A700 00000100 50000000", ScenePacket.moveSpeed(80));
    }

    @Test
    public void sceneFloatingAndNavigationMatchGms() {
        assertBytes("7B05 3A734E29 03000000 03000000 03000000 01 00000000", ScenePacket.fieldFloating(693007162, 3, 3, 3, true));
        assertBytes("3B01 9A724E29 01000000 0700 39323031373234 00000000", ScenePacket.navigationToNpc(693007002, 9201724));
    }

    @Test
    public void questNavigationClearMatchesGms() {
        assertBytes("3C01 E7060100", ScenePacket.clearNavigation(67303));
    }

    @Test
    public void blackMageObstacleMatchesGms() {
        assertBytes("6003 00014B000000EFFA9150C6070000A8FDFFFFC60700005500000032000000000000000000000000000000000000000032"
                        + "000000000000008A020000000000002C01000001000000AD0200000000000000000000000000000000000000",
                BlackMageFieldPacket.obstacle(new BlackMageFieldPacket.Atom(0, 75, 1351744239, 1990, -600, 1990, 85, 50,
                        50, 650, 0, 300, 1, 685, 0)));
        assertBytes("6003 05014D000000DB1895502AFCFFFFA8FDFFFF2BFCFFFF11FFFFFF5F0000000000000000000000000000000000000000230"
                        + "0000000000000AD010000E80300004B00000007000000680100000000000000804640000000000000000000",
                BlackMageFieldPacket.obstacle(new BlackMageFieldPacket.Atom(5, 77, 1351948507, -982, -600, -981, -239, 95,
                        35, 429, 1000, 75, 7, 360, 45)));
    }

    @Test
    public void blackMageSpineSceneMatchesGms() {
        assertBytes("2E03 540500696E74726F3A004566666563742F446972656374696F6E32302E696D672F626F7373426C61636B4D6167652F"
                        + "7374617274325F7370696E652F736B656C65746F6E010000000000000000020000000000000000000900616E696D6174"
                        + "696F6E00000000000000000000FF000000",
                ScenePacket.spineScene("intro", "Effect/Direction20.img/bossBlackMage/start2_spine/skeleton", "animation"));
    }

    @Test
    public void sceneActionPacketsMatchGms() {
        assertBytes("2505 01", ScenePacket.clearForcedAction());
        assertBytes("2505 13 01000000", ScenePacket.actionHold(true));
    }

    @Test
    public void directionSkipMatchesGms() {
        assertBytes("2505 25 000000", UserLocal.inGameDirectionEvent(InGameDirectionEvent.skipped()));
    }
}

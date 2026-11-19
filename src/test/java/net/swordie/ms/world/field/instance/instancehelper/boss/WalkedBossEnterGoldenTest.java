package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.MobMoveAction;
import net.swordie.ms.loaders.DropData;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;

/**
 * A boss the server walks enters as GMS v272 sends it, in its walking action facing right (move action 2; the
 * client walks it along the move orders from that action): Baldrix phase 1 (End Bosses 18:48:10.617) and Lotus
 * phases 2 and 3 (Quanah World Bosses 22:33:00.074, 22:34:03.350), each through StagedBossHelper's spawn.
 */
public class WalkedBossEnterGoldenTest {

    private static final int EXPIRY_TICK_MS = 500;
    private static final int LEVEL_WITHOUT_STAT_BLOCK = 290;
    // from the enter tag's end: object id, calc index, template, stat flag, stat mask and block
    private static final int INIT_FROM_TAG_END = 4 + 1 + 4 + 1 + 20 + 217;
    private static final int HP_IN_INIT = 16;
    // the byte after the after-attack argument: the client reads it only for an after-attack (272 0x143f956b0)
    private static final int AFTER_ATTACK_FLAG_IN_INIT = 56;
    private static final int GAUGE_LAYERS_IN_INIT = 97;
    private static final int BALDRIX_CHAR_ID = 0x00CB60E8, LOTUS_CHAR_ID = 0x00C68BBB;

    private static final String BALDRIX_P1 = "001300626F737342616C647269785F4E6F726D616C5FDB5F8F0001C1858700000000C0FF0000000000000000FFFF3F080000"
            + "0080000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "80FD00000000000000000000000000000000000000000000000000000000000000000000000000000080FD00000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000080FD00000000000000000000000000001200020100010000FEFF6400000000752B7D0000000000000000000000"
            + "00000000000000000000000000FFFFFFFF00000000FFFFFFFF3800000000000064000000FFFFFFFF00000000000000000000"
            + "000000000000000000000000010000004CB90B000000000000000000000000000000000000000000E860CB00000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000000000";
    private static final String LOTUS_P2 = "001F00626F7373426C61636B48656176656E52656D61737465725F4E6F726D616C5FE6C9100001CD838700000000C0FF0000"
            + "000000000000FFFF3F0800000080000000000000000000000000000000000000000000000000000000000000000000000000"
            + "00000000000000000000000049B8000000000000000000000000000000000000000000000000000000000000000000000000"
            + "00000049B8000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000049B800000000000000000000000003026100020800080000FEFF6400000000752B"
            + "7D000000000000000000000000000000000000000000000000FFFFFFFF00000000FFFFFFFF2000000000000064000000FFFF"
            + "FFFF00000000000000000000000000000000000000000000010000009A000000000000000000000000000000000000000000"
            + "0000BB8BC6000000000000000000000000000000000000000000000000000000000000000000000000000000000000";
    private static final String LOTUS_P3 = "001F00626F7373426C61636B48656176656E52656D61737465725F4E6F726D616C5FE8CF100001CE838700000000C0FF0000"
            + "000000000000FFFF3F0800000080000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000CAB7000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000CAB7000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000CAB700000000000000000000000003025A00020300030000FEFF6400000000752B"
            + "7D000000000000000000000000000000000000000000000000FFFFFFFF00000000FFFFFFFF3800000000000064000000FFFF"
            + "FFFF0000000000000000000000000000000000000000000001000000CD000000000000000000000000000000000000000000"
            + "0000BB8BC6000000000000000000000000000000000000000000000000000000000000000000000000000000000000";

    private MockedStatic<MobData> mobData;
    private MockedStatic<DropData> dropData;

    @Before
    public void exTemplatesWithoutTheDatFiles() {
        Map<Integer, MobInfo> infos = new HashMap<>();
        IntFunction<MobInfo> info = id -> infos.computeIfAbsent(id, t -> {
            MobInfo i = new MobInfo(t);
            i.setEx(true);
            i.getForcedMobStat().setLevel(LEVEL_WITHOUT_STAT_BLOCK);
            return i;
        });
        mobData = mockStatic(MobData.class);
        mobData.when(() -> MobData.getMobInfoById(anyInt())).thenAnswer(call -> info.apply(call.getArgument(0)));
        mobData.when(() -> MobData.getMobDeepCopyById(anyInt())).thenAnswer(call -> info.apply(call.getArgument(0)).toMob());
        dropData = mockStatic(DropData.class);
        dropData.when(() -> DropData.getDropInfoByID(anyInt())).thenReturn(new HashSet<>());
    }

    @After
    public void releaseTemplates() {
        mobData.close();
        dropData.close();
    }

    private static String enterOf(StagedBossHelper helper, int stage, int foothold, int charId, int expiry) {
        List<OutPacket> sent = new ArrayList<>();
        StagedBossHelper.Stage s = helper.stages()[stage];
        Foothold ground = new Foothold(foothold, 0, 0, -2000, s.y(), 2000, s.y(), 0, 0, 0);
        Field field = new Field(s.fieldId()) {
            @Override
            public Foothold findFootHoldBelow(Position pos) {
                return ground;
            }
        };
        Char chr = spy(MockUtil.createChar());
        doReturn(charId).when(chr).getId();
        doReturn(false).when(chr).isHidden();
        doAnswer(call -> sent.add(call.getArgument(0))).when(chr).write(any(OutPacket.class));
        field.getChars().add(chr);
        StagedBossHelper spawner = spy(helper);
        doReturn(field).when(spawner).getField();
        try (MockedStatic<Util> util = mockStatic(Util.class, CALLS_REAL_METHODS)) {
            util.when(Util::getCurrentTime).thenReturn(-expiry * EXPIRY_TICK_MS);
            spawner.spawnStage(stage);
        }
        OutPacket enter = sent.stream().filter(p -> p.getHeader() == OutHeader.MOB_ENTER_FIELD.getValue())
                .findFirst().orElseThrow();
        return HexFormat.of().withUpperCase().formatHex(enter.getData()).substring(4);
    }

    /** GMS with our object id and HP (the HP is the stage's) and the after-attack flag we leave 0. */
    private static String gmsWithOurs(String gms, String ours) {
        return gmsWithOurs(gms, ours, false);
    }

    /**
     * Lotus's gauge layers stay ours: v272 GMS enters with 154 (Normal phases 1-2) and 205 (phase 3), and its barrier
     * holds the gauge times the layers, which was matched to 225.
     */
    private static String gmsWithOurs(String gms, String ours, boolean ourGaugeLayers) {
        int tagEnd = 3 + Integer.parseInt(gms.substring(4, 6) + gms.substring(2, 4), 16);
        int init = tagEnd + INIT_FROM_TAG_END;
        StringBuilder sb = new StringBuilder(gms);
        sb.replace(2 * tagEnd, 2 * (tagEnd + 4), ours.substring(2 * tagEnd, 2 * (tagEnd + 4)));
        int hp = init + HP_IN_INIT;
        sb.replace(2 * hp, 2 * (hp + 8), ours.substring(2 * hp, 2 * (hp + 8)));
        int flag = init + AFTER_ATTACK_FLAG_IN_INIT;
        sb.replace(2 * flag, 2 * (flag + 1), "00");
        if (ourGaugeLayers) {
            int layers = init + GAUGE_LAYERS_IN_INIT;
            sb.replace(2 * layers, 2 * (layers + 4), ours.substring(2 * layers, 2 * (layers + 4)));
        }
        return sb.toString();
    }

    private static byte moveActionIn(String hex) {
        int tagEnd = 3 + Integer.parseInt(hex.substring(4, 6) + hex.substring(2, 4), 16);
        int at = tagEnd + INIT_FROM_TAG_END + 4;
        return (byte) Integer.parseInt(hex.substring(2 * at, 2 * at + 2), 16);
    }

    @Test
    public void baldrixPhaseOneEntersWalkingAsGms() {
        String ours = enterOf(new BaldrixInstanceHelper(), 0, 1, BALDRIX_CHAR_ID, 0xFD80);
        assertEquals(MobMoveAction.MOVE.facing(false), moveActionIn(BALDRIX_P1));
        assertEquals(gmsWithOurs(BALDRIX_P1, ours), ours);
    }

    @Test
    public void lotusPhaseTwoEntersWalkingAsGms() {
        String ours = enterOf(new LotusV265InstanceHelper(), 1, 8, LOTUS_CHAR_ID, 0xB849);
        assertEquals(gmsWithOurs(LOTUS_P2, ours, true), ours);
    }

    @Test
    public void lotusPhaseThreeEntersWalkingAsGms() {
        String ours = enterOf(new LotusV265InstanceHelper(), 2, 3, LOTUS_CHAR_ID, 0xB7CA);
        assertEquals(gmsWithOurs(LOTUS_P3, ours, true), ours);
    }
}

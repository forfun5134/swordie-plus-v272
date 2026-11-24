package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.ItemBurningPlusPacket;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import net.swordie.ms.util.Util;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.List;
import java.util.Map;
import net.swordie.ms.loaders.QuestData;
import org.mockito.MockedStatic;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mockStatic;

/**
 * Item Burning Plus against GMS v272 (gms-1115-v272-bowmaster 2026-11-15 1355 Channel 1 15:08:27.016: a Bowmaster's
 * issued gear and the 22 mission packets with the gear after each stage).
 */
public class ItemBurningPlusTest {

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    @After
    public void closeQuestData() {
        questData.close();
    }

    private static final int BOWMASTER = 312;
    private static final int LETHE = 19200;
    private static final int HAT = 1;
    private static final int SHOULDER = 7;
    private static final int WEAPON = 8;
    private static final int CHALLENGER_HAT = 1006533;
    private static final int SURESHOT_BOW = 1452284;
    private static final int BOW_ATTACK = 300;
    private static final int LEVEL = 200;
    private static final String HAT_RECORD = "01C55B0F0000007A0A88F1B8DD01FFFFFFFF01F30100008100A1006702680124001E00E20201821E000C08000A04FF6E3BE8"
            + "D938000000000100000000000000000000000000000003125A754A4E000000000000000000000000FFFFFFFFFFFF00000000"
            + "000000000040E0FD3B374F0100000000000000000040E0FD3B374F0100000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000FF7F0000FF7F0000FF7F0000FF7F0000000000000000FFFF008005"
            + "BB46E617020040E0FD3B374F01008005BB46E617020000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000001D301000049004900FF001E001E00B601";

    private EquipItemInfo savedBow;

    @Before
    public void seedBow() {
        savedBow = ItemData.getEquips().get(SURESHOT_BOW);
        EquipItemInfo info = new EquipItemInfo();
        info.setItemId(SURESHOT_BOW);
        info.setrLevel((short) LEVEL);
        info.setiPad((short) BOW_ATTACK);
        ItemData.getEquips().put(SURESHOT_BOW, info);
    }

    @After
    public void restoreBow() {
        if (savedBow == null) {
            ItemData.getEquips().remove(SURESHOT_BOW);
        } else {
            ItemData.getEquips().put(SURESHOT_BOW, savedBow);
        }
    }

    private static Equip piece(int itemId, int job, int step, int piece, boolean cooldownHat) {
        Equip equip = new Equip();
        equip.setItemId(itemId);
        ItemBurningPlus.apply(equip, job, step, piece, cooldownHat);
        return equip;
    }

    private static List<Integer> lines(Equip equip) {
        return List.of(equip.getOptionBase(0), equip.getOptionBase(1), equip.getOptionBase(2));
    }

    /** The mission0_cooldownCap packet: int 1, the key, one item as the inventory writes it. */
    @Test
    public void theMissionPacketFrame() {
        Item hat = new Item() {
            @Override
            public void encode(OutPacket out) {
                out.encodeArr(Util.getByteArrayByString(HAT_RECORD));
            }
        };
        assertBytes("240B" + "01000000" + "1400" + "6D697373696F6E305F636F6F6C646F776E436170" + "01000000" + HAT_RECORD,
                ItemBurningPlusPacket.stage(ItemBurningPlus.LISTENER, "mission0_cooldownCap", List.of(hat)));
    }

    /** The issued hat: 17 stars, Epic DEX % lines, the four bonus stat lines at tier 3 (exGradeOption 243173043013). */
    @Test
    public void theIssuedHat() {
        Equip hat = piece(CHALLENGER_HAT, BOWMASTER, ItemBurningPlus.ISSUED, HAT, false);
        assertEquals(17, hat.getChuc());
        assertEquals(List.of(20042, 10042, 10042), lines(hat));
        assertEquals(243173043013L, hat.getExGradeOption());
    }

    /** Each stage's hat as the mission packets show it: stars, lines, bonus stat tiers, and the cooldown hat. */
    @Test
    public void theHatAfterEachStage() {
        Equip first = piece(CHALLENGER_HAT, BOWMASTER, 0, HAT, false);
        assertEquals(18, first.getChuc());
        assertEquals(List.of(30042, 20042, 0), lines(first));
        assertEquals(244174044014L, first.getExGradeOption());
        Equip second = piece(CHALLENGER_HAT, BOWMASTER, 1, HAT, false);
        assertEquals(List.of(30042, 30042, 0), lines(second));
        assertEquals(245175045015L, second.getExGradeOption());
        assertEquals(List.of(40042, 30042, 0), lines(piece(CHALLENGER_HAT, BOWMASTER, 3, HAT, false)));
        assertEquals(List.of(40557, 30042, 0), lines(piece(CHALLENGER_HAT, BOWMASTER, 3, HAT, true)));
        assertEquals(List.of(30042, 30042, 0), lines(piece(CHALLENGER_HAT, BOWMASTER, 2, HAT, true)));
        assertEquals(19, piece(CHALLENGER_HAT, BOWMASTER, 5, HAT, false).getChuc());
        assertEquals(22, piece(CHALLENGER_HAT, BOWMASTER, 10, HAT, false).getChuc());
    }

    /** Shoes, cape and gloves reach a star a stage before the hat, top, pants and shoulder (missions 4 and 5). */
    @Test
    public void theStarsGoUpByGroup() {
        assertEquals(19, ItemBurningPlus.gear(4, 4).stars());
        assertEquals(18, ItemBurningPlus.gear(4, HAT).stars());
        assertEquals(19, ItemBurningPlus.gear(5, SHOULDER).stars());
        assertEquals(18, ItemBurningPlus.gear(10, WEAPON).stars());
        for (var step : ItemBurningPlus.steps()) {
            for (int piece = HAT; piece <= WEAPON; piece++) {
                assertNotNull("step " + step.step() + " piece " + piece, ItemBurningPlus.gear(step.step(), piece));
            }
        }
    }

    /** The bow: issued Epic Ignore DEF with two Rare ATT % lines, Legendary Boss from stage 3; bonus tiers 3/3/3/4 then +1, +2. */
    @Test
    public void theBow() {
        Equip issued = piece(SURESHOT_BOW, BOWMASTER, ItemBurningPlus.ISSUED, WEAPON, false);
        assertEquals(List.of(20291, 10051, 10051), lines(issued));
        assertEquals(243233213174L, issued.getExGradeOption());
        Equip first = piece(SURESHOT_BOW, BOWMASTER, 0, WEAPON, false);
        assertEquals(List.of(30602, 20291, 20051), lines(first));
        assertEquals(244234214175L, first.getExGradeOption());
        assertEquals(245235215176L, piece(SURESHOT_BOW, BOWMASTER, 1, WEAPON, false).getExGradeOption());
        assertEquals(List.of(40603, 30291, 30051), lines(piece(SURESHOT_BOW, BOWMASTER, 2, WEAPON, false)));
    }

    /** A magician's lines: INT, INT + LUK and Magic ATT (the Lethe's gear at stage 1: 2046 Channel 1 (2) 20:47:46.899). */
    @Test
    public void aMagiciansLines() {
        Equip hat = piece(CHALLENGER_HAT, LETHE, 1, HAT, false);
        assertEquals(245185095025L, hat.getExGradeOption());
        assertEquals(List.of(30043, 30043, 0), lines(hat));
        assertEquals(List.of(30602, 20291, 20052), ItemBurningPlus.potential(LETHE, "30602,20291,att:2"));
    }

    /** The shoulder has no bonus stats; the stage table follows UI.wz 2606ItemBurningPlus/step. */
    @Test
    public void theShoulderAndTheStages() {
        assertEquals(0L, piece(1152227, BOWMASTER, ItemBurningPlus.ISSUED, SHOULDER, false).getExGradeOption());
        assertEquals(11, ItemBurningPlus.steps().size());
        ItemBurningPlus.Step first = ItemBurningPlus.step(0);
        assertEquals(225, first.level());
        assertEquals(103002, first.bossQuest());
        assertEquals(6500, ItemBurningPlus.step(10).crest());
        assertNull(ItemBurningPlus.step(11));
    }

    /** A claimed stage stays in the record's value, which is what a login carries to the client. */
    @Test
    public void theStageSurvivesALogin() {
        Char chr = mock(Char.class);
        QuestManager qm = new QuestManager(chr);
        when(chr.getQuestManager()).thenReturn(qm);
        ItemBurningPlus.setKey(chr, ItemBurningPlus.MAIN_RECORD, "step", "1");
        ItemBurningPlus.setKey(chr, ItemBurningPlus.MAIN_RECORD, "r0", "1");
        Quest record = qm.getQuestById(ItemBurningPlus.MAIN_RECORD);
        assertNotNull(record);
        assertTrue(record.getQRValue().contains("step=1"));
        assertTrue(record.getQRValue().contains("r0=1"));
        assertEquals("1", ItemBurningPlus.key(chr, ItemBurningPlus.MAIN_RECORD, "step"));
    }

    /** A record an older build kept only as quest-ex is copied into the record the login carries. */
    @Test
    public void anExOnlyRecordGetsItsValueForTheLogin() {
        Char chr = mock(Char.class);
        QuestManager qm = new QuestManager(chr);
        when(chr.getQuestManager()).thenReturn(qm);
        Quest record = qm.getOrCreateExRecord(ItemBurningPlus.MAIN_RECORD);
        record.putPropertiesEx(Map.of("step", "1"));
        record.setQrValue("");
        ItemBurningPlus.syncRecord(chr, ItemBurningPlus.MAIN_RECORD);
        assertTrue(record.getQRValue().contains("step=1"));
    }
}

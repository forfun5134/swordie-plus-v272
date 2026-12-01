package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.events.SpecterBlast.Champion;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.temp.V271LocalStats;
import net.swordie.ms.connection.packet.WvsContext;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;

public class SpecterBlastTest {

    @Test
    public void roomMobHitsTheChampion() {
        // Abyssal Hunter's Image (Mob.wz 9834775: PADamage 24) on Gaon Lv. 1 (def 15)
        assertEquals(15, SpecterBlast.def(Champion.GAON, 1));
        assertEquals(20, SpecterBlast.mobHitDamage(24, SpecterBlast.def(Champion.GAON, 1)));
        assertEquals(1, SpecterBlast.mobHitDamage(0, 15));
        assertEquals(1, SpecterBlast.mobHitDamage(24, 100));
    }

    @Test
    public void expTableMatchesGms() {
        // Lv. 1, EXP 26 (74.29%)
        assertEquals(1, SpecterBlast.levelFor(26));
        assertEquals(0.7429, SpecterBlast.ratio(26), 0.0001);
        assertEquals(2, SpecterBlast.levelFor(35));
        assertEquals(0, SpecterBlast.expInLevel(35));
        long all = 0;
        for (int need : SpecterBlastData.expTable()) {
            all += need;
        }
        assertEquals(20, SpecterBlast.levelFor(all));
        assertEquals(20, SpecterBlast.levelFor(all * 10));
        assertEquals(0.0, SpecterBlast.ratio(all), 0); // Lv. 20: "0 [0.00%]" on GMS
        assertEquals(0, SpecterBlast.expInLevel(all));
    }

    @Test
    public void twoSkillsAtLevelOneAllAtEighteen() {
        assertEquals(2, SpecterBlast.skillsAt(Champion.GAON, 1).length);
        assertEquals(7, SpecterBlast.skillsAt(Champion.KEIRA, 13).length);
        assertArrayEquals(new int[]{80004247, 80004246}, SpecterBlast.skillsAt(Champion.GAON, 2)); // Ctrl, C
    }

    @Test
    public void dungeonMapGraph() {
        assertEquals(SpecterBlast.STIRRING, SpecterBlast.nextRoom(SpecterBlast.DESOLATION, 1));
        assertEquals(SpecterBlast.STABILITY, SpecterBlast.nextRoom(SpecterBlast.DESOLATION, 2));
        assertEquals(SpecterBlast.FEROCITY, SpecterBlast.nextRoom(SpecterBlast.STIRRING, 3));
        assertEquals(SpecterBlast.FEROCITY, SpecterBlast.nextRoom(SpecterBlast.STABILITY, 1));
        assertEquals(SpecterBlast.DESPAIR, SpecterBlast.nextRoom(SpecterBlast.FEROCITY, 2));
        assertEquals(0, SpecterBlast.nextRoom(SpecterBlast.DESPAIR, 1));
        assertTrue(SpecterBlast.isRoom(SpecterBlast.DESPAIR));
        assertFalse(SpecterBlast.isRoom(SpecterBlast.LOBBY));
    }

    @Test
    public void weeklyExpAndClearCoupons() {
        Map<String, String> m = new HashMap<>();
        assertArrayEquals(new int[]{1, 0, 1}, SpecterBlast.decide(m, "2026-11-26", 500)); // first clear: EXP
        assertArrayEquals(new int[]{0, 0, 0}, SpecterBlast.decide(m, "2026-11-26", 300)); // same week: nothing more
        assertArrayEquals(new int[]{1, 0, 2}, SpecterBlast.decide(m, "2026-12-03", 300)); // coupons: from the Event List
        SpecterBlast.decide(m, "2026-12-10", 600);
        assertArrayEquals(new int[]{1, 0, 4}, SpecterBlast.decide(m, "2026-12-17", 600));
        assertArrayEquals(new int[]{1, 0, 5}, SpecterBlast.decide(m, "2026-12-24", 600));
    }

    @Test
    public void statRowsAgreeWithGms() {
        // Keira Lv. 5: EXP 46 (26.59%), HP max 950, 3 skills open
        assertEquals(0.2659, 46.0 / SpecterBlast.expToNext(5), 0.0001);
        assertEquals(950, SpecterBlast.maxHp(Champion.KEIRA, 5));
        assertEquals(1230, SpecterBlast.maxHp(Champion.KEIRA, 7));
        assertEquals(1050, SpecterBlast.maxMp(Champion.KEIRA, 5));
        assertEquals(1370, SpecterBlast.maxMp(Champion.KEIRA, 7));
        assertEquals(350, SpecterBlast.maxHp(Champion.GAON, 1));
        // Gaon Lv. 18: HP 3,975, EXP 16,390 (76.40%); Lv. 19: HP 4,150, EXP 318 (0.99%)
        assertEquals(3975, SpecterBlast.maxHp(Champion.GAON, 18));
        assertEquals(4150, SpecterBlast.maxHp(Champion.GAON, 19));
        assertEquals(0.7640, 16390.0 / SpecterBlast.expToNext(18), 0.0001);
        assertEquals(0.0099, 318.0 / SpecterBlast.expToNext(19), 0.0001);
        assertEquals(100, SpecterBlast.maxMp(Champion.GAON, 1)); // NF 100 (GMS Out 700)
        assertEquals(3, SpecterBlast.skillsAt(Champion.KEIRA, 5).length);
        assertEquals(5, SpecterBlast.skillsAt(Champion.KEIRA, 7).length);
        // Keira Lv. 10: HP 1,730, MP 2,020, EXP 540 (94.24%), 6 skills
        assertEquals(1730, SpecterBlast.maxHp(Champion.KEIRA, 10));
        assertEquals(2020, SpecterBlast.maxMp(Champion.KEIRA, 10));
        assertEquals(0.9424, 540.0 / SpecterBlast.expToNext(10), 0.0001);
        assertEquals(6, SpecterBlast.skillsAt(Champion.KEIRA, 10).length);
        // Keira Lv. 13: HP 2,150, MP 2,500, EXP 766 (20.83%), all 7 skills
        assertEquals(2150, SpecterBlast.maxHp(Champion.KEIRA, 13));
        assertEquals(2500, SpecterBlast.maxMp(Champion.KEIRA, 13));
        assertEquals(0.2083, 766.0 / SpecterBlast.expToNext(13), 0.0001);
        assertEquals(7, SpecterBlast.skillsAt(Champion.KEIRA, 13).length);
        assertEquals(6, SpecterBlast.skillsAt(Champion.KEIRA, 12).length);
        // Keira Lv. 1 (GMS): HP 280, MP 320, 2 skills
        assertEquals(280, SpecterBlast.maxHp(Champion.KEIRA, 1));
        assertEquals(320, SpecterBlast.maxMp(Champion.KEIRA, 1));
        assertEquals(2, SpecterBlast.skillsAt(Champion.KEIRA, 1).length);
        // Keira Lv. 20: HP 3,270, MP 4,080
        assertEquals(3270, SpecterBlast.maxHp(Champion.KEIRA, 20));
        assertEquals(4080, SpecterBlast.maxMp(Champion.KEIRA, 20));
    }

    @Test
    public void weeklyExpIsSixtyPercentOfTheLevel() {
        // GMS: Lv. 269 6.457% -> 66.654%
        long need = 1_000_000L;
        assertEquals(602_000L, need * SpecterBlast.WEEKLY_EXP_PERMILLE / 1000);
    }

    @Test
    public void randomPickNeverDuplicates() {
        for (int i = 0; i < 100; i++) {
            assertEquals(Champion.KEIRA, SpecterBlast.randomFree(java.util.List.of(Champion.GAON)));
            assertEquals(Champion.GAON, SpecterBlast.randomFree(java.util.List.of(Champion.KEIRA)));
        }
    }

    @Test
    public void onByDefault() {
        assertTrue(SpecterBlast.enabled());
        assertTrue(SpecterBlast.selectWindow());
    }

    @Test
    public void clientChampionValues() {
        assertEquals(Champion.GAON, SpecterBlast.fromClient(1));
        assertEquals(Champion.KEIRA, SpecterBlast.fromClient(2));
        assertEquals(null, SpecterBlast.fromClient(3));
        assertEquals(1, SpecterBlast.clientId(Champion.GAON));
        assertEquals(2, SpecterBlast.clientId(Champion.KEIRA));
    }

    @Test
    public void selectTimerCountsFromEntryAndLookTestsStayOff() {
        SpecterBlast.Selecting sel = new SpecterBlast.Selecting();
        int left = SpecterBlast.selectMsLeft(sel);
        assertTrue(left <= SpecterBlast.SELECT_SECONDS * 1000 && left > SpecterBlast.SELECT_SECONDS * 1000 - 5000);
        assertEquals(48, SpecterBlast.RP_SUB1_SOLO.length() / 2); // op 2309 sub 1 as GMS sent it
        assertTrue(sel.started > System.currentTimeMillis()); // the timer starts after the loading wait
        Option o = SpecterBlast.lookOption(Champion.GAON, 0);
        assertEquals(4, o.nOption); // JOB_INDEX: RPDungeonStat 80003488
        assertEquals(1, o.dOption[0]); // LEVEL
        assertEquals(350, o.dOption[2]); // MAX_HP
        assertEquals(SpecterBlast.GAON_LOOK, o.rOption);
        assertEquals(SpecterBlast.LOOK_MS, o.tOption);
        assertEquals(1, o.xOption); // RP slot 2: the level key
        o.setTimeToMillis();
        assertEquals(SpecterBlast.LOOK_MS, o.tOption); // already ms
    }

    /** GMS's Out 700 reads to its last byte with the client's layout (0x1410958e0) and holds both champions. */
    @Test
    public void gmsTableReadsLikeTheClient() {
        byte[] body = SpecterBlastTable.body();
        assertTrue(body.length > 0);
        Map<Integer, Map<Integer, int[]>> stats = SpecterBlastTable.parse(body);
        assertEquals(23, stats.size());
        int[] gaon = stats.get(SpecterBlast.GAON_LOOK).get(1);
        assertEquals(350, gaon[0]); // maxHp
        assertEquals(100, gaon[2]); // maxMp: Gaon's NF 100 (GMS)
        assertEquals(280, stats.get(SpecterBlast.KEIRA_LOOK).get(1)[0]);
        assertEquals(320, stats.get(SpecterBlast.KEIRA_LOOK).get(1)[2]);
        assertEquals(20, stats.get(80003488).size());
        ByteBuffer b = ByteBuffer.wrap(SpecterBlast.lookTable().getData()).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(700, b.getShort());
        assertEquals(body.length, b.remaining());
    }

    /** The RP tail as GMS sent it at Gaon Lv. 1 (TEMPORARY_STAT_SET). */
    @Test
    public void tailMatchesGms() {
        int[] tail = SpecterBlast.rpTail(Champion.GAON, 1, 0);
        assertArrayEquals(new int[]{1, 0, 350, 100, 280, 3, 15, 22, 0, 70, 200, 160, 123, 100, 0, 0, 0, 95, 105, 0, 0, 0,
                0, 0}, tail);
        assertEquals(525, SpecterBlast.rpTail(Champion.GAON, 2, 2)[2]);
    }

    /** RPEventStat goes out at the v272 client's index 978 with its generic n / r / t and, later, its 24-int tail. */
    @Test
    public void rpEventStatSetCarriesTheTail() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Option o = SpecterBlast.lookOption(Champion.GAON, 1, 0);
        tsm.putCharacterStatValue(CharacterTemporaryStat.RPEventStat, o, true);
        assertEquals(978, V271LocalStats.getIndex(CharacterTemporaryStat.RPEventStat));
        byte[] data = WvsContext.temporaryStatSet(tsm).getData();
        ByteBuffer generic = ByteBuffer.allocate(2 + 4 + 4).order(ByteOrder.LITTLE_ENDIAN);
        generic.putShort((short) o.nOption).putInt(o.rOption).putInt(o.tOption);
        ByteBuffer tail = ByteBuffer.allocate(4 * TemporaryStatManager.RP_TAIL_INTS).order(ByteOrder.LITTLE_ENDIAN);
        for (int v : o.dOption) {
            tail.putInt(v);
        }
        int at = indexOf(data, generic.array());
        assertTrue(at > 0);
        assertTrue(indexOf(data, tail.array()) > at);
    }

    /** Gaon's bar: bar 122 twice, record 600555, 13 records of 55 bytes with the cooltime at +26, the empty timer. */
    @Test
    public void championBarKeepsTheRecordLayout() {
        ByteBuffer b = ByteBuffer.wrap(SpecterBlast.championBar(Champion.GAON, 1).getData()).order(ByteOrder.LITTLE_ENDIAN);
        b.getShort();
        assertEquals(122, b.getInt());
        assertEquals(122, b.getInt());
        b.get();
        b.getInt();
        assertEquals(600555, b.getInt());
        assertEquals(SpecterBlast.barOf(Champion.GAON).length, b.getInt());
        int first = b.position();
        assertEquals(80004242, b.getInt(first + 1));
        assertEquals(1, b.get(first + 5));
        assertEquals(SpecterBlast.barOf(Champion.GAON)[4][1], b.getInt(first + 4 * 55 + 26));
        assertEquals(first + 13 * 55 + 4 + 2 + 4, b.limit());
    }

    private static int indexOf(byte[] data, byte[] part) {
        outer:
        for (int i = 0; i + part.length <= data.length; i++) {
            for (int j = 0; j < part.length; j++) {
                if (data[i + j] != part[j]) {
                    continue outer;
                }
            }
            return i;
        }
        return -1;
    }
}

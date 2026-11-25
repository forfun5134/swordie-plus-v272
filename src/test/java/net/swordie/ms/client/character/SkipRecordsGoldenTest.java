package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.Rule;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * The records GMS v272 sends around a job story skip and a quest's EXP (gms-1111-v272-lethe-friend 1928 Channel 1,
 * 19:28:33.965 and 19:28:34.002; gms-1111-v272-1111-night 2234 Channel 1, 22:36:14.516).
 */
public class SkipRecordsGoldenTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final String MINUTE = "202611120328";

    private final List<OutPacket> sent = new ArrayList<>();

    private Char lethe() {
        World world = new World(WorldId.Bera, "test", 0, "", 100, 100, 0, 0, false, WorldType.Normal);
        Field field = new Field(100000000) {
            @Override
            public void broadcastPacket(OutPacket outPacket, Char exceptChr) {
            }
        };
        Char chr = new Char() {
            @Override
            public World getWorld() {
                return world;
            }

            @Override
            public Field getField() {
                return field;
            }

            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }

            @Override
            public Union getUnion() {
                return null;
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(101);
        chr.setAccount(new Account(201, world.getWorldId().getVal()));
        chr.getAvatarData().getCharacterStat().setJob(19000);
        chr.getAvatarData().getCharacterStat().setLevel(1);
        return chr;
    }

    private static String questEx(int id, String value) {
        byte[] text = value.getBytes(StandardCharsets.US_ASCII);
        return "B500" + "0D" + HexFormat.of().withUpperCase().formatHex(new byte[]{(byte) id, (byte) (id >> 8),
                (byte) (id >> 16), (byte) (id >> 24), (byte) text.length, (byte) (text.length >> 8)})
                + HexFormat.of().withUpperCase().formatHex(text);
    }

    /** 19:28:34.002: the Lv. 2 Combat Power record, raw. */
    @Test
    public void combatPowerRecordBytes() {
        assertBytes("B500" + "0D" + "038D0100" + "2800" + "4D617841503D3538313B526563656E7441503D3534353B446174653D"
                        + "323032363131313230333238",
                WvsContext.message(MessagePacket.questRecordExMessage(ActivityPoints.RECORD,
                        ActivityPoints.value(581, 545, MINUTE))));
    }

    /** Each skip level: the new highest, then the latest, within the same minute. */
    @Test
    public void aHigherCombatPowerSendsTheHighestThenTheLatest() {
        Char chr = lethe();
        chr.getQuestManager().setHiddenRecord(ActivityPoints.RECORD, ActivityPoints.value(545, 545, MINUTE));
        ActivityPoints.update(chr, 581, MINUTE);
        assertEquals(2, sent.size());
        assertBytes(questEx(ActivityPoints.RECORD, "MaxAP=581;RecentAP=545;Date=" + MINUTE), sent.get(0));
        assertBytes(questEx(ActivityPoints.RECORD, "MaxAP=581;RecentAP=581;Date=" + MINUTE), sent.get(1));
    }

    /** 2234 22:36:14.516: a new minute goes first with the old totals. */
    @Test
    public void aNewMinuteGoesFirst() {
        Char chr = lethe();
        chr.getQuestManager().setHiddenRecord(ActivityPoints.RECORD, ActivityPoints.value(530, 530, "202611120634"));
        ActivityPoints.update(chr, 1776, "202611120636");
        assertEquals(List.of("MaxAP=530;RecentAP=530;Date=202611120636", "MaxAP=1776;RecentAP=530;Date=202611120636",
                "MaxAP=1776;RecentAP=1776;Date=202611120636"), values(ActivityPoints.RECORD));
    }

    /** 2234: no record at Lv. 12-21, under the 1,776 of Lv. 11. */
    @Test
    public void aLowerCombatPowerSendsNothing() {
        Char chr = lethe();
        chr.getQuestManager().setHiddenRecord(ActivityPoints.RECORD, ActivityPoints.value(1776, 1776, MINUTE));
        ActivityPoints.update(chr, 1700, MINUTE);
        assertTrue(sent.isEmpty());
        assertEquals(1776, ActivityPoints.read(chr, ActivityPoints.MAX_KEY));
    }

    /** 2229 22:29:34.566: a record never written is built up key by key. */
    @Test
    public void aNewRecordIsBuiltKeyByKey() {
        Char chr = lethe();
        ActivityPoints.update(chr, 523, "202611120629");
        assertEquals(List.of("Date=202611120629", "MaxAP=523;Date=202611120629",
                "MaxAP=523;RecentAP=523;Date=202611120629"), values(ActivityPoints.RECORD));
    }

    /** Boss-entry points go to our own record; the Combat Power in 101635 is neither changed nor sent. */
    @Test
    public void bossPointsLeaveTheCombatPowerAlone() {
        Char chr = lethe();
        String cp = ActivityPoints.value(530, 520, "202611120634");
        chr.getQuestManager().setHiddenRecord(ActivityPoints.RECORD, cp);
        ActivityPoints.award(chr, 1722);
        ActivityPoints.award(chr, 100);
        assertEquals(1822, ActivityPoints.points(chr));
        assertEquals(cp, chr.getQuestManager().getHiddenRecord(ActivityPoints.RECORD));
        assertTrue(sent.isEmpty());
        assertTrue(QuestManager.isHiddenRecordId(ActivityPoints.POINTS_RECORD));
    }

    /** The points do not hold back a Combat Power update, as the old MaxAP bump did. */
    @Test
    public void bossPointsDoNotBlockALevelUpRecord() {
        Char chr = lethe();
        chr.getQuestManager().setHiddenRecord(ActivityPoints.RECORD, ActivityPoints.value(530, 530, "202611120634"));
        ActivityPoints.award(chr, 1722);
        ActivityPoints.update(chr, 600, "202611120636");
        assertEquals(List.of("MaxAP=530;RecentAP=530;Date=202611120636", "MaxAP=600;RecentAP=530;Date=202611120636",
                "MaxAP=600;RecentAP=600;Date=202611120636"), values(ActivityPoints.RECORD));
    }

    /** 19:28:33.965 and 19:28:34.002: the skip record's values, raw for two of them. */
    @Test
    public void skipRecordValues() {
        assertBytes("B500" + "0D" + "438E0000" + "0D00" + "736B69703D313B737465703D30",
                WvsContext.message(MessagePacket.questRecordExMessage(StorySkipModule.SKIP_RECORD,
                        StorySkipModule.skipValue(0, 0))));
        assertEquals("skip=1;step=5", StorySkipModule.skipValue(0, 5));
        assertEquals("skip=1;1st=1;step=6", StorySkipModule.skipValue(1, 6));
        assertEquals("skip=1;1st=1;step=7", StorySkipModule.skipValue(1, 7));
        assertEquals("skip=1;1st=1;2nd=1;step=12", StorySkipModule.skipValue(2, 12));
        assertEquals("skip=1;1st=1;2nd=1;step=13", StorySkipModule.skipValue(2, 13));
    }

    /** 22:36:14.516: a quest's EXP comes after the stats, with the quest flag (EXP +1,242). */
    @Test
    public void questExpFollowsTheStatsWithTheQuestFlag() {
        Char chr = lethe();
        chr.addQuestExp(1242);
        int stat = -1;
        int exp = -1;
        for (int i = 0; i < sent.size(); i++) {
            int header = sent.get(i).getHeader();
            if (header == OutHeader.STAT_CHANGED.getValue()) {
                stat = i;
            } else if (header == OutHeader.MESSAGE.getValue() && sent.get(i).getData()[2] == 3) {
                exp = i;
            }
        }
        assertTrue("stats " + stat + " before the EXP " + exp, stat >= 0 && stat < exp);
        assertBytes("B500" + "03" + "01" + "DA04000000000000" + "01" + "00000000" + "0000000000000000" + "00"
                + "00000000", sent.get(exp));
    }

    private List<String> values(int record) {
        List<String> res = new ArrayList<>();
        for (OutPacket p : sent) {
            byte[] d = p.getData();
            if (p.getHeader() == OutHeader.MESSAGE.getValue() && d[2] == 0x0D
                    && ((d[3] & 0xFF) | (d[4] & 0xFF) << 8 | (d[5] & 0xFF) << 16) == record) {
                int len = (d[7] & 0xFF) | (d[8] & 0xFF) << 8;
                res.add(new String(d, 9, len, StandardCharsets.US_ASCII));
            }
        }
        return res;
    }
}

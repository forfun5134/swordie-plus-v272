package net.swordie.ms.client.character;

import net.swordie.ms.ServerSettings;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * The two flags the v271 character data reads after the quest section (0x1407CD50C, 0x1407CD5BC). Left at 0, the
 * Cash Shop refuses limited items with "more than one account is logged in" before sending anything.
 */
public class AccountRecordAccessTest {
    @Rule public StandInDatabase database = new StandInDatabase();

    @Before
    public void bera() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
    }

    @After
    public void restore() {
        FeatureOverrides.clear();
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    @Test
    public void bothAccountRecordFlagsFollowTheQuestSection() {
        GameDataAssume.wz();
        byte[] data = afterQuests(player());
        assertEquals("ISN record access", 1, data[0]);
        assertEquals("no ISN records", 0, data[1] | data[2] | data[3] | data[4]);
        assertEquals("OID record access", 1, data[5]);
        assertEquals("no NX records below the Daily Gift's level", 0, data[6] | data[7] | data[8] | data[9]);
    }

    @Test
    public void theDailyGiftRecordGoesWithTheNxRecordsAsOnGms() {
        GameDataAssume.wz();
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse("2026-09-22T20:00:00Z"), ZoneOffset.UTC));
        Char chr = player();
        chr.getAvatarData().getCharacterStat().setLevel(40);
        chr.getQuestManager().setHiddenRecord(DailyGiftModule.STATE_QR, "month=202609;day=8;last=20260922");
        byte[] gms = hex("01 00 00 00 00 01 01 00 00 00 0f 00 00 00 1b 00 64 61 74 65 3d 32 30 32 36 30 39 32 32 3b 64 61 79 3d 38 3b"
                + " 63 6f 75 6e 74 3d 31");
        assertArrayEquals(gms, Arrays.copyOf(afterQuests(chr), gms.length));
    }

    private byte[] afterQuests(Char chr) {
        assertTrue(BossUiAccess.getQuestsToShowCompleted(chr).isEmpty());
        OutPacket full = new OutPacket();
        CharEncoder.encodeV271Minimal(chr, full);
        byte[] data = full.getData();
        byte[] questEx = questEx(chr);
        assertTrue("the quest ex list is long enough to find", questEx.length > 16);

        int at = indexOf(data, questEx, 0);
        assertTrue("the quest section is in the character data", at >= 0);
        assertEquals("the quest section is found once", -1, indexOf(data, questEx, at + 1));
        // the empty F17 list (a 2-byte count of 0) the login carries after the quest ex list since 1e62f46d9
        int flags = at + questEx.length + (ServerSettings.getBoolean("test.fieldDefaults", true) ? 2 : 0);
        return Arrays.copyOfRange(data, flags, data.length);
    }

    private static byte[] hex(String text) {
        String[] parts = text.split(" ");
        byte[] out = new byte[parts.length];
        for (int i = 0; i < parts.length; i++) {
            out[i] = (byte) Integer.parseInt(parts[i], 16);
        }
        return out;
    }

    private static Char player() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setId(101);
        chr.getAvatarData().getCharacterStat().setName("RecordTest");
        Account account = new Account(201, WorldId.Bera.getVal());
        chr.setAccount(account);
        return chr;
    }

    private static byte[] questEx(Char chr) {
        OutPacket outPacket = new OutPacket();
        CharEncoder.encodeQuestExV271(chr, outPacket);
        return outPacket.getData();
    }

    private static int indexOf(byte[] data, byte[] part, int from) {
        for (int i = from; i + part.length <= data.length; i++) {
            if (Arrays.equals(data, i, i + part.length, part, 0, part.length)) {
                return i;
            }
        }
        return -1;
    }
}

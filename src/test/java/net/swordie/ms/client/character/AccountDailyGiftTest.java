package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.WorldType;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;

import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * The Daily Gift is the account's, as in GMS: a gift claimed on one character is today's gift claimed for every
 * character of the account, and the next day's gift follows on from it.
 */
public class AccountDailyGiftTest {

    @Rule
    public final StandInDatabase database = new StandInDatabase();

    private static final int ACCOUNT = 8301;

    private static Char player(int id, int accountId) {
        Char chr = WorldTestUtil.player(WorldType.Reboot);
        chr.setId(id);
        chr.setAccount(new Account(accountId, WorldId.Bera.getVal()));
        chr.getAvatarData().getCharacterStat().setLevel(120);
        return chr;
    }

    private static String today() {
        return ResetClock.today().format(DateTimeFormatter.BASIC_ISO_DATE);
    }

    @Test
    public void aGiftClaimedOnOneCharacterIsClaimedForTheAccount() {
        Char first = player(83011, ACCOUNT);
        Char second = player(83012, ACCOUNT);
        Char elsewhere = player(83013, ACCOUNT + 1);
        Assert.assertFalse(DailyGiftModule.claimedToday(second));

        AccountDailyGift.record(first, DailyGiftModule.monthForProbe(), 1, today()); // what first's claim saves

        Assert.assertTrue(DailyGiftModule.claimedToday(second));
        Assert.assertFalse(DailyGiftModule.claimedToday(elsewhere));
        Assert.assertTrue(DailyGiftModule.nxRecord(second).endsWith("day=1;count=1"));
    }

    @Test
    public void anUnreadableCalendarIsNotTakenForAnEmptyOne() {
        Char chr = player(83031, ACCOUNT + 20);
        database.failReadOn("account_daily_gift");
        Assert.assertFalse(AccountDailyGift.isReadable(chr));
        Assert.assertNull(AccountDailyGift.get(chr));

        database.recover();
        database.answer("account_daily_gift", List.of(DailyGiftModule.monthForProbe(), 3, today()));
        Assert.assertTrue(AccountDailyGift.isReadable(chr));
        Assert.assertTrue(DailyGiftModule.claimedToday(chr));
    }

    @Test
    public void theNextDayFollowsOnFromTheAccountsLastGift() {
        Char second = player(83022, ACCOUNT + 10);
        AccountDailyGift.record(second, DailyGiftModule.monthForProbe(), 5, "20000101");

        Assert.assertFalse(DailyGiftModule.claimedToday(second));
        Assert.assertTrue(DailyGiftModule.nxRecord(second).endsWith("day=5;count=0"));
    }
}

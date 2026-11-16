package net.swordie.orm.dao;

import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.*;

/** While a checkout's outcome is uncertain the database has the NX balance, so an account save leaves it alone. */
public class AccountNxSaveTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final int CHAR_ID = 90931, ACCOUNT_ID = 90931, USER_ID = 90039;
    private static final int COMMITTED_NX = 1_000, STALE_NX = 5_000;

    private Char player() throws Exception {
        Char chr = db.player(CHAR_ID, ACCOUNT_ID, USER_ID, WorldType.Reboot);
        db.sql("UPDATE accounts SET nxPrepaid=" + COMMITTED_NX + ", nxCredit=0 WHERE id=" + ACCOUNT_ID);
        chr.getAccount().setCurrentChr(chr);
        chr.getAccount().setUnion(new Union());
        db.sql("REPLACE INTO monster_collections(id) VALUES(" + ACCOUNT_ID + ")");
        chr.getAccount().getMonsterCollection().setId(ACCOUNT_ID);
        chr.getAccount().setNxPrepaid(STALE_NX);
        return chr;
    }

    private static User user() {
        User user = new User();
        user.setId(USER_ID);
        return user;
    }

    @Test public void quarantinedCharacterKeepsTheDatabaseBalance() throws Exception {
        Char chr = player();
        CharacterMutation.LOCK.lock();
        try {
            CharacterMutation.quarantine(chr);
        } finally {
            CharacterMutation.LOCK.unlock();
        }
        new AccountDao().saveRow(user(), chr.getAccount());
        assertEquals(COMMITTED_NX, db.scalar("SELECT nxPrepaid FROM accounts WHERE id=" + ACCOUNT_ID));
    }

    @Test public void ordinarySaveWritesTheBalance() throws Exception {
        Char chr = player();
        new AccountDao().saveRow(user(), chr.getAccount());
        assertEquals(STALE_NX, db.scalar("SELECT nxPrepaid FROM accounts WHERE id=" + ACCOUNT_ID));
    }
}

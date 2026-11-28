package net.swordie.orm.dao;

import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.constants.DamageSkinConstants;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.*;

/** The account's Damage Skin Storage slots are saved with its row and read back with it. */
public class AccountDamageSkinSlotsSaveTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final int CHAR_ID = 90941, ACCOUNT_ID = 90941, USER_ID = 90049;

    private Char player() throws Exception {
        if (db.scalar("SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() "
                + "AND table_name = 'accounts' AND column_name = 'damageSkinSlots'") == 0) {
            db.migrate("V342_Damage_Skin_Slots.sql");
        }
        Char chr = db.player(CHAR_ID, ACCOUNT_ID, USER_ID, WorldType.Reboot);
        chr.getAccount().setCurrentChr(chr);
        chr.getAccount().setUnion(new Union());
        db.sql("REPLACE INTO monster_collections(id) VALUES(" + ACCOUNT_ID + ")");
        chr.getAccount().getMonsterCollection().setId(ACCOUNT_ID);
        return chr;
    }

    @Test public void theSlotCountIsSavedAndLoaded() throws Exception {
        Char chr = player();
        assertEquals(DamageSkinConstants.START_SLOTS, db.scalar("SELECT damageSkinSlots FROM accounts WHERE id=" + ACCOUNT_ID));
        chr.getAccount().setDamageSkinSlots(DamageSkinConstants.START_SLOTS + 2);
        User user = new User();
        user.setId(USER_ID);

        new AccountDao().saveRow(user, chr.getAccount());

        assertEquals(DamageSkinConstants.START_SLOTS + 2,
                db.scalar("SELECT damageSkinSlots FROM accounts WHERE id=" + ACCOUNT_ID));
        try (var c = db.open(); var s = c.createStatement(); var r = s.executeQuery(
                "SELECT * FROM accounts a WHERE a.id=" + ACCOUNT_ID)) {
            assertTrue(r.next());
            assertEquals(DamageSkinConstants.START_SLOTS + 2, r.getInt("a.damageSkinSlots"));
        }
    }
}

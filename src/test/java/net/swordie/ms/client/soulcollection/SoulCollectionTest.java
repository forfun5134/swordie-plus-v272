package net.swordie.ms.client.soulcollection;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.loaders.SoulCollectionData;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.*;

/** The Soul Collection book: a soul goes in its own boss's page, and a register request gets one answer. */
public class SoulCollectionTest {

    // hardcode-ok: Etc.wz/SoulCollection.img (v272)
    private static final int FIRST_LUCID_SOUL = 2591582; // Beefy Lucid Soul, Lucid/soulList/0 ... Magnificent 8
    private static final int LUCID_SOULS = 9;
    private static final int[] MU_GONG_SOULS = {2591038, 2591039, 2591040, 2591041, 2591042, 2591043, 2591044};
    private static final int STR_CYGNUS_SOUL = 2591075; // Cygnus/soulList/0
    private static final int NOT_A_SOUL = 2000000;

    @BeforeClass
    public static void book() {
        for (int slot = 0; slot < LUCID_SOULS; slot++) {
            SoulCollectionData.add(FIRST_LUCID_SOUL + slot, BossSoulType.Lucid.getVal(), slot);
        }
        for (int slot = 0; slot < MU_GONG_SOULS.length; slot++) {
            SoulCollectionData.add(MU_GONG_SOULS[slot], BossSoulType.MuGong.getVal(), slot);
        }
        SoulCollectionData.add(STR_CYGNUS_SOUL, BossSoulType.Cygnus.getVal(), 0);
    }

    private static Account account() {
        Account account = new Account(0, 0);
        account.setSoulCollectionEntries(new ArrayList<>());
        return account;
    }

    private static Item soul(int itemId) {
        Item item = new Item();
        item.setItemId(itemId);
        item.setQuantity(1);
        return item;
    }

    private static SoulCollectionEntry page(Account account, BossSoulType type) {
        return SoulCollectionModule.getSoulCollectionEntryByBossSoulType(account, type);
    }

    /** Nine Lucid souls in one request: Lucid's page, full; Cygnus's page (where they used to go) untouched. */
    @Test
    public void lucidSoulsGoInLucidsPage() {
        Account account = account();
        List<Item> souls = new ArrayList<>();
        for (int i = 0; i < LUCID_SOULS; i++) {
            souls.add(soul(FIRST_LUCID_SOUL + i));
        }
        var result = SoulCollectionModule.register(account, souls);

        assertEquals(LUCID_SOULS, result.registered().size());
        assertEquals(1, result.changed().size());
        assertEquals(BossSoulType.Lucid, result.changed().get(0).getBossSoul());
        assertEquals(0x1FF, page(account, BossSoulType.Lucid).getFlag());
        assertTrue(page(account, BossSoulType.Lucid).isComplete());
        assertNull("no Cygnus page", page(account, BossSoulType.Cygnus));
    }

    @Test
    public void aSoulAlreadyInTheBookIsKept() {
        Account account = account();
        SoulCollectionModule.register(account, List.of(soul(MU_GONG_SOULS[3])));
        var again = SoulCollectionModule.register(account, List.of(soul(MU_GONG_SOULS[3]), soul(NOT_A_SOUL)));

        assertTrue(again.registered().isEmpty());
        assertTrue(again.changed().isEmpty());
    }

    @Test
    public void oneRequestFillsSeveralPagesOnce() {
        Account account = account();
        var result = SoulCollectionModule.register(account,
                List.of(soul(MU_GONG_SOULS[3]), soul(STR_CYGNUS_SOUL), soul(MU_GONG_SOULS[4])));

        assertEquals(3, result.registered().size());
        assertEquals(2, result.changed().size());
        assertEquals((1 << 3) | (1 << 4), page(account, BossSoulType.MuGong).getFlag());
        assertEquals(1, page(account, BossSoulType.Cygnus).getFlag());
    }

    @Test
    public void aSevenSoulPageIsCompleteWithEverySlot() {
        Account account = account();
        List<Item> all = new ArrayList<>();
        for (int id : MU_GONG_SOULS) {
            all.add(soul(id));
        }
        SoulCollectionModule.register(account, all.subList(0, all.size() - 1));
        assertFalse(page(account, BossSoulType.MuGong).isComplete());
        SoulCollectionModule.register(account, all);
        assertTrue(page(account, BossSoulType.MuGong).isComplete());
    }

    @Test
    public void resultGolden() {
        // v272 handler 0x145f3f6d0: 1, 4 n, n x (4 boss, 4 flag) (0x1410acf90), 4 m, m x 4 item (0x14066d650)
        var packet = WvsContext.changeSoulCollectionResult(
                List.of(new SoulCollectionEntry(BossSoulType.Lucid, 0x1FF)), List.of(FIRST_LUCID_SOUL));
        assertBytes("9901 01 01000000 1D000000 FF010000 01000000 5E8B2700", packet);
    }

    @Test
    public void emptyResultGolden() {
        assertBytes("9901 01 00000000 00000000", WvsContext.changeSoulCollectionResult(List.of(), List.of()));
    }
}

package net.swordie.ms.client.soulcollection;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.loaders.SoulCollectionData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.*;

/** The Soul Collection book: a soul goes in its own boss's page, and a register request gets one answer. */
public class SoulCollectionTest {

    private static final int FIRST_LUCID_SOUL = 2591582; // Beefy Lucid Soul, Lucid/soulList/0 ... Magnificent 8
    private static final int LUCID_SOULS = 9;
    private static final int[] MU_GONG_SOULS = {2591038, 2591039, 2591040, 2591041, 2591042, 2591043, 2591044};
    private static final int STR_CYGNUS_SOUL = 2591075; // Cygnus/soulList/0
    private static final int NOT_A_SOUL = 2000000;
    private static final int LUCID = BossSoulType.Lucid.getVal();
    private static final int MU_GONG = BossSoulType.MuGong.getVal();
    private static final int CYGNUS = BossSoulType.Cygnus.getVal();
    private static final int LOTUS = BossSoulType.Lotus.getVal();
    /** The client takes 2591000-2591999 as souls (0x1410ab2c0). */
    private static final int FIRST_SOUL_ITEM = 2591000;
    private static final int SOUL_ITEMS = 1000;
    private static final int BEEFY_LOTUS_SOUL = 2591419; // Lotus/soulList/0/0, the time-limited drop
    private static final int SWIFT_LOTUS_SOUL = 2591461; // Lotus/soulList/1/1, the tradable kind
    private static final int MAGNIFICENT_LOTUS_SOUL = 2591427; // Lotus/soulList/8/0
    private static final int BEEFY_A_WEAPON_LOTUS_SOUL = 2591736; // 36/soulList/0/0 (UISoulCollection page 36, mob 8881200)
    private static final int A_WEAPON_LOTUS = 36;

    @BeforeClass
    public static void book() {
        for (int slot = 0; slot < LUCID_SOULS; slot++) {
            SoulCollectionData.add(FIRST_LUCID_SOUL + slot, LUCID, slot);
        }
        for (int slot = 0; slot < MU_GONG_SOULS.length; slot++) {
            SoulCollectionData.add(MU_GONG_SOULS[slot], MU_GONG, slot);
        }
        SoulCollectionData.add(STR_CYGNUS_SOUL, CYGNUS, 0);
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

    private static SoulCollectionEntry page(Account account, int boss) {
        return SoulCollectionModule.getSoulCollectionEntry(account, boss);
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
        assertEquals(LUCID, result.changed().get(0).getBoss());
        assertEquals(0x1FF, page(account, LUCID).getFlag());
        assertTrue(page(account, LUCID).isComplete());
        assertNull("no Cygnus page", page(account, CYGNUS));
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
        assertEquals((1 << 3) | (1 << 4), page(account, MU_GONG).getFlag());
        assertEquals(1, page(account, CYGNUS).getFlag());
    }

    @Test
    public void aSevenSoulPageIsCompleteWithEverySlot() {
        Account account = account();
        List<Item> all = new ArrayList<>();
        for (int id : MU_GONG_SOULS) {
            all.add(soul(id));
        }
        SoulCollectionModule.register(account, all.subList(0, all.size() - 1));
        assertFalse(page(account, MU_GONG).isComplete());
        SoulCollectionModule.register(account, all);
        assertTrue(page(account, MU_GONG).isComplete());
    }

    @Test
    public void resultGolden() {
        // v272 handler 0x145f3f6d0: 1, 4 n, n x (4 boss, 4 flag) (0x1410acf90), 4 m, m x 4 item (0x14066d650)
        var packet = WvsContext.changeSoulCollectionResult(
                List.of(new SoulCollectionEntry(LUCID, 0x1FF)), List.of(FIRST_LUCID_SOUL));
        assertBytes("9901 01 01000000 1D000000 FF010000 01000000 5E8B2700", packet);
    }

    @Test
    public void emptyResultGolden() {
        assertBytes("9901 01 00000000 00000000", WvsContext.changeSoulCollectionResult(List.of(), List.of()));
    }

    /** Etc.wz/SoulCollection.img's souls by page and slot (one per slot: the first the book lists). */
    private static Map<Integer, Map<Integer, Integer>> bookSouls() {
        GameDataAssume.wz();
        Map<Integer, Map<Integer, Integer>> pages = new TreeMap<>();
        for (int id = FIRST_SOUL_ITEM; id < FIRST_SOUL_ITEM + SOUL_ITEMS; id++) {
            var slot = SoulCollectionData.getSlot(id);
            if (slot != null) {
                pages.computeIfAbsent(slot.boss(), b -> new TreeMap<>()).putIfAbsent(slot.slot(), id);
            }
        }
        return pages;
    }

    /** One register per page of the book, every soul kind at once: the page fills and the answer names it alone. */
    @Test
    public void everyPageOfTheBookTakesItsSouls() {
        var pages = bookSouls();
        assertEquals(SoulCollectionData.getBosses(), pages.keySet());
        for (var page : pages.entrySet()) {
            int boss = page.getKey();
            Account account = account();
            List<Item> souls = page.getValue().values().stream().map(SoulCollectionTest::soul).toList();
            var result = SoulCollectionModule.register(account, souls);

            assertEquals("page " + boss, souls.size(), result.registered().size());
            assertEquals("page " + boss, List.of(new SoulCollectionEntry(boss, 0)), result.changed());
            assertEquals("page " + boss, SoulCollectionData.getSlotCount(boss), souls.size());
            assertTrue("page " + boss, page(account, boss).isComplete());
        }
    }

    /** One soul per page: it lands on its own page only. */
    @Test
    public void oneSoulOfEachPageGoesInItsPage() {
        var pages = bookSouls();
        for (var page : pages.entrySet()) {
            Account account = account();
            var first = page.getValue().entrySet().iterator().next();
            var result = SoulCollectionModule.register(account, List.of(soul(first.getValue())));

            assertEquals("soul " + first.getValue(), List.of(first.getValue()), result.registeredItemIds());
            assertEquals(1, account.getSoulCollectionEntries().size());
            assertEquals(1 << first.getKey(), page(account, page.getKey()).getFlag());
            assertFalse(page(account, page.getKey()).isComplete());
        }
    }

    /** Normal Lotus souls (Lotus Normal's drop and the tradable kind) go in Lotus's page, not A. Weapon Lotus's. */
    @Test
    public void normalLotusSoulsGoInLotusPage() {
        bookSouls();
        Account account = account();
        var result = SoulCollectionModule.register(account,
                List.of(soul(BEEFY_LOTUS_SOUL), soul(SWIFT_LOTUS_SOUL), soul(MAGNIFICENT_LOTUS_SOUL)));

        assertEquals(List.of(BEEFY_LOTUS_SOUL, SWIFT_LOTUS_SOUL, MAGNIFICENT_LOTUS_SOUL), result.registeredItemIds());
        assertEquals(1, result.changed().size());
        assertEquals((1 << 0) | (1 << 1) | (1 << 8), page(account, LOTUS).getFlag());
        assertNull(page(account, A_WEAPON_LOTUS));
        assertBytes("9901 01 01000000 0B000000 03010000 03000000 BB8A2700 E58A2700 C38A2700",
                WvsContext.changeSoulCollectionResult(result.changed(), result.registeredItemIds()));
    }

    /** A page past the last BossSoulType (A. Weapon Lotus, 36) is taken too. */
    @Test
    public void annihilationWeaponLotusSoulGoesInItsPage() {
        bookSouls();
        assertNull(BossSoulType.getByVal(A_WEAPON_LOTUS));
        Account account = account();
        var result = SoulCollectionModule.register(account, List.of(soul(BEEFY_A_WEAPON_LOTUS_SOUL)));

        assertEquals(List.of(BEEFY_A_WEAPON_LOTUS_SOUL), result.registeredItemIds());
        assertEquals(1, page(account, A_WEAPON_LOTUS).getFlag());
        assertNull(page(account, LOTUS));
    }
}

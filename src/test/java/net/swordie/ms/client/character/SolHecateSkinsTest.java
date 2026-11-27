package net.swordie.ms.client.character;

import net.swordie.ms.client.character.SolHecateSkins.Catalog;
import net.swordie.ms.client.character.SolHecateSkins.Entry;
import net.swordie.ms.client.character.SolHecateSkins.Family;
import net.swordie.ms.client.character.SolHecateSkins.Refusal;
import net.swordie.ms.client.character.SolHecateSkins.Skin;
import net.swordie.ms.client.character.SolHecateSkins.State;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SolHecateSkinsTest {

    /** The 272.3 catalog's shape: family 0 the default, 1-2 for mesos (5 colours each), 6 a coupon, 7 hidden */
    private static Catalog catalog() {
        Map<Integer, Family> families = Map.of(
                0, new Family(0, 0, false), 1, new Family(1, 0, false), 2, new Family(2, 0, false),
                6, new Family(6, 1, false), 7, new Family(7, 1, true));
        Map<Integer, Skin> skins = new HashMap<>();
        skins.put(0, new Skin(0, 0, 0));
        int id = 1;
        for (int family : new int[]{1, 2}) {
            for (int color = 0; color < 5; color++) {
                skins.put(id, new Skin(id, family, color));
                id++;
            }
        }
        skins.put(26, new Skin(26, 6, 0));
        skins.put(31, new Skin(31, 7, 0));
        return new Catalog(families, skins);
    }

    @Test
    public void recordRoundTrips() {
        State s = State.parse("owned=2,1;equip=7");
        assertEquals(List.of(1, 2), List.copyOf(s.owned()));
        assertEquals(7, s.equipped());
        assertEquals("owned=1,2;equip=7", s.format());
        assertEquals(s, State.parse(s.format()));
    }

    @Test
    public void emptyOrBrokenRecordOwnsOnlyTheDefault() {
        for (String v : new String[]{null, "", "owned=;equip=", "owned=x;equip=y", "junk"}) {
            State s = State.parse(v);
            assertTrue(v, s.owned().isEmpty());
            assertEquals(v, 0, s.equipped());
            assertTrue(v, s.owns(0));
            assertFalse(v, s.owns(1));
        }
    }

    @Test
    public void ownedFamiliesAreListedByTheirFirstColour() {
        assertEquals(List.of(new Entry(1, 0), new Entry(6, 0)), SolHecateSkins.entries(State.parse("owned=1,2"), catalog()));
    }

    @Test
    public void theWornColourIsListedWithState1() {
        // family 1 worn in its first colour: its own row says worn
        assertEquals(List.of(new Entry(1, 1), new Entry(6, 0)),
                SolHecateSkins.entries(State.parse("owned=1,2;equip=1"), catalog()));
        // family 2 worn in its third colour: the family's row stays owned, the colour gets its own worn row
        assertEquals(List.of(new Entry(1, 0), new Entry(6, 0), new Entry(8, 1)),
                SolHecateSkins.entries(State.parse("owned=1,2;equip=8"), catalog()));
    }

    @Test
    public void theDefaultAndUnownedSkinsAreNotListed() {
        assertEquals(List.of(), SolHecateSkins.entries(State.parse("owned=;equip=0"), catalog()));
        // worn skin of a family that isn't owned (record edited by hand): not listed
        assertEquals(List.of(new Entry(1, 0)), SolHecateSkins.entries(State.parse("owned=1;equip=8"), catalog()));
        // a family the game data doesn't have: skipped
        assertEquals(List.of(), SolHecateSkins.entries(State.parse("owned=40"), catalog()));
    }

    @Test
    public void unlockNeedsAMesoFamilyNotOwnedAndThePrice() {
        Catalog c = catalog();
        State none = State.parse("");
        long price = SolHecateSkins.PRICE;
        assertEquals(Refusal.NONE, SolHecateSkins.checkUnlock(none, c, 1, price));
        assertEquals(Refusal.NO_MESOS, SolHecateSkins.checkUnlock(none, c, 1, price - 1));
        assertEquals(Refusal.OWNED, SolHecateSkins.checkUnlock(State.parse("owned=1"), c, 1, price));
        assertEquals(Refusal.NOT_FOR_MESOS, SolHecateSkins.checkUnlock(none, c, 6, price));
        assertEquals(Refusal.UNKNOWN, SolHecateSkins.checkUnlock(none, c, 0, price));
        assertEquals(Refusal.UNKNOWN, SolHecateSkins.checkUnlock(none, c, 7, price));
        assertEquals(Refusal.UNKNOWN, SolHecateSkins.checkUnlock(none, c, 99, price));
    }

    @Test
    public void wearingNeedsTheFamily() {
        Catalog c = catalog();
        assertEquals(Refusal.NONE, SolHecateSkins.checkEquip(State.parse(""), c, 0));
        assertEquals(Refusal.NOT_OWNED, SolHecateSkins.checkEquip(State.parse(""), c, 3));
        assertEquals(Refusal.NONE, SolHecateSkins.checkEquip(State.parse("owned=1"), c, 3));
        assertEquals(Refusal.UNKNOWN, SolHecateSkins.checkEquip(State.parse("owned=1"), c, 99));
    }

    /** The new family's row goes out in Out 495 in place of the old map reload, with the rows already owned. */
    @Test
    public void unlockingDoesNotReloadTheMap() {
        assertEquals(List.of(new Entry(1, 0), new Entry(6, 0)),
                SolHecateSkins.update(State.parse("owned=1"), State.parse("owned=1,2"), catalog()));
    }

    @Test
    public void wearingAnotherColourClearsTheOldWornRow() {
        // the client keeps rows it isn't sent, so the colour worn before goes out again as owned
        assertEquals(List.of(new Entry(1, 0), new Entry(6, 0), new Entry(9, 1), new Entry(8, 0)),
                SolHecateSkins.update(State.parse("owned=1,2;equip=8"), State.parse("owned=1,2;equip=9"), catalog()));
        assertEquals(List.of(new Entry(1, 0), new Entry(6, 0), new Entry(8, 0)),
                SolHecateSkins.update(State.parse("owned=1,2;equip=8"), State.parse("owned=1,2;equip=0"), catalog()));
        // a family's first colour stays listed, so its row is just updated
        assertEquals(List.of(new Entry(1, 0), new Entry(6, 1)),
                SolHecateSkins.update(State.parse("owned=1,2;equip=1"), State.parse("owned=1,2;equip=6"), catalog()));
    }

    /**
     * Modes 1 and 2 show the unlock's "You obtained the %s skin." pop-up and the reader has no "equipped" pop-up, so
     * wearing answers the "equipped" chat line alone, mode 0.
     */
    @Test
    public void wearingAnswersWithTheChatLineAndThePopUp() {
        byte[] data = SolHecateSkins.wornMessage(catalog(), 8).getData();
        ByteBuffer b = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        b.position(data.length - 12);
        assertEquals(1, b.getInt());
        assertEquals(SolHecateSkins.SHOW_EQUIPPED, b.getInt());
        assertEquals(2, b.getInt()); // skin 8 is family 2's third colour
    }

    /**
     * The worn message names the skin by its family: the client looks the id up in the family list, so skin 6
     * (Zephyr's first colour) read as family 6, Mimica.
     */
    @Test
    public void theWornMessageNamesTheFamily() {
        Catalog c = catalog();
        assertEquals(1, SolHecateSkins.wornMessageFamily(c, 1));
        assertEquals(1, SolHecateSkins.wornMessageFamily(c, 3));
        assertEquals(2, SolHecateSkins.wornMessageFamily(c, 6));
        assertEquals(2, SolHecateSkins.wornMessageFamily(c, 10));
        assertEquals(6, SolHecateSkins.wornMessageFamily(c, 26));
        assertEquals(0, SolHecateSkins.wornMessageFamily(c, 0));
    }

    /** Others see the worn skin when the wearer owns its family (as the client's own check), else the default. */
    @Test
    public void othersSeeTheWornSkinOfAnOwnedFamily() {
        Catalog c = catalog();
        assertEquals(8, SolHecateSkins.shownSkin(State.parse("owned=1,2;equip=8"), c));
        assertEquals(1, SolHecateSkins.shownSkin(State.parse("owned=1;equip=1"), c));
        assertEquals(0, SolHecateSkins.shownSkin(State.parse("owned=1;equip=8"), c));
        assertEquals(0, SolHecateSkins.shownSkin(State.parse("owned=1;equip=99"), c));
        assertEquals(0, SolHecateSkins.shownSkin(State.parse(""), c));
    }
}

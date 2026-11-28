package net.swordie.ms.handlers;

import net.swordie.ms.Server;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.MaxSlotsModule;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Preset;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.Map;

import static net.swordie.ms.constants.ServerFeatures.Feature.CHARACTER_SLOTS;
import static net.swordie.ms.constants.ServerFeatures.Feature.EXTRA_INVENTORY_SLOTS;
import static net.swordie.ms.constants.ServerFeatures.Feature.EXTRA_STORAGE_SLOTS;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * A login's character slots belong to no world. A world's character slots setting opens at least that many there
 * without changing the login's own count; 0 is the official count: the login's own slots, as on GMS.
 */
public class WorldCharacterSlotsTest {
    private static final int USER = 2_000_000_301;
    private static final int BERA_SLOTS = 10;

    @Rule
    public StandInDatabase db = new StandInDatabase(); // a World reads its auction house as it's made

    private User user;

    @Before
    public void worlds() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(CHARACTER_SLOTS, BERA_SLOTS));
        FeatureOverrides.setWorld(WorldId.Kronos.getVal(), Map.of(CHARACTER_SLOTS, 0));
        user = new User("slotTest");
        user.setId(USER);
        user.setCharacterSlots(MaxSlotsModule.START_CHARACTERS);
    }

    @After
    public void restore() {
        Server.getInstance().removeUser(user);
        FeatureOverrides.clear();
    }

    @Test
    public void aWorldsCharacterSlotsOpenOnlyThere() {
        pick(WorldId.Bera);

        assertEquals(BERA_SLOTS, slots(WorldId.Bera, 0));
        assertEquals("the login's own count is not raised", MaxSlotsModule.START_CHARACTERS, user.getCharacterSlots());
        assertEquals(MaxSlotsModule.START_CHARACTERS, slots(WorldId.Kronos, 0));
    }

    @Test
    public void pickingAWorldWithMaxSlotsRaisesTheLogin() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(CHARACTER_SLOTS, ServerConstants.MAX_CHARACTERS));

        pick(WorldId.Bera);

        assertEquals(ServerConstants.MAX_CHARACTERS, slots(WorldId.Bera, 0));
    }

    @Test
    public void pickingAWorldWithoutItKeepsTheLoginsSlots() {
        pick(WorldId.Kronos);

        assertEquals(MaxSlotsModule.START_CHARACTERS, user.getCharacterSlots());
        assertEquals(MaxSlotsModule.START_CHARACTERS, slots(WorldId.Kronos, 0));
    }

    @Test
    public void raisedSlotsAreNeverLowered() {
        user.setCharacterSlots(ServerConstants.MAX_CHARACTERS);

        pick(WorldId.Kronos);

        assertEquals(ServerConstants.MAX_CHARACTERS, user.getCharacterSlots());
        assertEquals(ServerConstants.MAX_CHARACTERS, slots(WorldId.Kronos, 0));
        assertEquals(ServerConstants.MAX_CHARACTERS, slots(WorldId.Bera, 0));
    }

    @Test
    public void withoutMaxSlotsOnlyTheLoginsSlotsAreOpen() {
        assertEquals(MaxSlotsModule.START_CHARACTERS, slots(WorldId.Kronos, 0));
        assertEquals("characters are never hidden", 6, slots(WorldId.Kronos, 6));
        user.setCharacterSlots(MaxSlotsModule.START_CHARACTERS + 1); // a Character Slot Coupon
        assertEquals(MaxSlotsModule.START_CHARACTERS + 1, slots(WorldId.Kronos, 0));
    }

    @Test
    public void withMaxSlotsEverySlotIsOpen() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(CHARACTER_SLOTS, CHARACTER_SLOTS.getMax()));

        assertEquals(ServerConstants.MAX_CHARACTERS, slots(WorldId.Bera, 0));
    }

    @Test
    public void moreCharactersThanTheWorldsSlotsAreAllShown() {
        assertEquals(BERA_SLOTS + 2, slots(WorldId.Bera, BERA_SLOTS + 2));
    }

    @Test
    public void theSettingStopsAtTheClientsMaximum() {
        assertEquals(ServerConstants.MAX_CHARACTERS, CHARACTER_SLOTS.getMax());
        assertEquals(0, CHARACTER_SLOTS.getMin());
        assertTrue(CHARACTER_SLOTS.getDescription().startsWith("0 = official"));
    }

    @Test
    public void theGmsLikeAndHeroicPresetsHaveOfficialCharacterSlots() {
        for (Preset preset : new Preset[]{Preset.GMS_LIKE, Preset.HEROIC}) {
            assertEquals(preset.name(), 0, preset.getValues().get(CHARACTER_SLOTS));
        }
    }

    @Test
    public void everyPresetHasOfficialSlots() {
        assertNull("Every slot open is gone", ServerFeatures.Feature.getByKey("max_slots"));
        for (Preset preset : Preset.values()) {
            for (ServerFeatures.Feature f : new ServerFeatures.Feature[]{CHARACTER_SLOTS, EXTRA_INVENTORY_SLOTS,
                    EXTRA_STORAGE_SLOTS}) {
                assertEquals(preset + " " + f.getKey(), 0, preset.getValues().get(f));
            }
            assertEquals(preset.name(), MaxSlotsModule.START_CHARACTERS, MaxSlotsModule.characterSlots(user,
                    new FeatureValues(FeatureOverrides.worldScope(preset.getValues())), 0));
        }
    }

    private int slots(WorldId id, int characters) {
        return MaxSlotsModule.characterSlots(user, ServerFeatures.forWorld(id.getVal()), characters);
    }

    /** World select, for a login that already has an account in that world (so nothing is written). */
    private void pick(WorldId id) {
        Account account = new Account(0, id.getVal());
        account.setUser(user);
        user.addAccount(account);
        LoginHandler.bindWorld(client(), user, world(id), 1);
    }

    private static Client client() {
        return new Client(null, new byte[4], new byte[4]);
    }

    private static World world(WorldId id) {
        return new World(id, "test", 0, "", 100, 100, 0, 0, false,
                id == WorldId.Kronos ? WorldType.Reboot : WorldType.Normal);
    }
}

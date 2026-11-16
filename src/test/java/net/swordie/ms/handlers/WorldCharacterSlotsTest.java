package net.swordie.ms.handlers;

import net.swordie.ms.Server;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.MaxSlotsModule;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.Map;

import static net.swordie.ms.constants.ServerFeatures.Feature.MAX_SLOTS;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * A login's character slots belong to no world: they follow the world the player picks, raised where max_slots is
 * on and never lowered.
 */
public class WorldCharacterSlotsTest {
    private static final int USER = 2_000_000_301;

    @Rule
    public StandInDatabase db = new StandInDatabase(); // a World reads its auction house as it's made

    private User user;

    @Before
    public void worlds() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(MAX_SLOTS, true));
        FeatureOverrides.setWorld(WorldId.Kronos.getVal(), Map.of(MAX_SLOTS, false));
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
    public void pickingAWorldWithMaxSlotsRaisesTheLogin() {
        pick(WorldId.Bera);

        assertEquals(ServerConstants.MAX_CHARACTERS, user.getCharacterSlots());
    }

    @Test
    public void pickingAWorldWithoutItKeepsTheLoginsSlots() {
        pick(WorldId.Kronos);

        assertEquals(MaxSlotsModule.START_CHARACTERS, user.getCharacterSlots());
    }

    @Test
    public void raisedSlotsAreNeverLowered() {
        user.setCharacterSlots(ServerConstants.MAX_CHARACTERS);

        pick(WorldId.Kronos);

        assertEquals(ServerConstants.MAX_CHARACTERS, user.getCharacterSlots());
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

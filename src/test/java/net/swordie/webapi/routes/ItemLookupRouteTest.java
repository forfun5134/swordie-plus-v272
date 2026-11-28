package net.swordie.webapi.routes;

import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.loaders.HexaCoreData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture.Session;
import net.swordie.ms.world.events.RunRewards;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.Map;

import static net.swordie.ms.mockutil.SettingsRouteFixture.BERA;
import static net.swordie.ms.mockutil.SettingsRouteFixture.body;
import static net.swordie.ms.mockutil.SettingsRouteFixture.refused;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

/** The item lookup the launcher's reward editor uses: an item's name, kind and the largest count and symbol level it takes. */
public class ItemLookupRouteTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final int POTION = 2000005;
    private static final int SWORD = 1302000;
    private static final int ARCANE_SYMBOL = 1712002;
    private static final int SOL_ERDA = 0;
    private static final int PET = 5000000;
    private static final int NO_SUCH_ITEM = 2_100_000_000;
    private Session session;

    @Before
    public void signIn() throws Exception {
        session = Session.open(db, BERA);
    }

    @After
    public void signOut() throws Exception {
        session.close();
    }

    @Test
    public void itemLookupAnswersNameKindAndBounds() {
        ItemLookupRoute route = new ItemLookupRoute();

        Map<String, Object> stack = route.item(POTION, session.admin);
        assertEquals(Map.of("id", POTION, "name", RunRewards.name(POTION), "kind", "STACK",
                "maxCount", ItemData.getItemInfoByID(POTION).getSlotMax(), "maxSymbolLevel", 0), stack);

        Map<String, Object> equip = route.item(SWORD, session.admin);
        assertEquals("EQUIP", equip.get("kind"));
        assertEquals(1, equip.get("maxCount"));

        Map<String, Object> symbol = route.item(ARCANE_SYMBOL, session.admin);
        assertEquals("SYMBOL", symbol.get("kind"));
        assertEquals(1, symbol.get("maxCount"));
        assertEquals(ItemConstants.getMaxSymbolLevel(ARCANE_SYMBOL), symbol.get("maxSymbolLevel"));
    }

    @Test
    public void solErdaIsItemZero() {
        Map<String, Object> sol = new ItemLookupRoute().item(SOL_ERDA, session.admin);

        assertEquals("Sol Erda", sol.get("name"));
        assertEquals("SOL_ERDA", sol.get("kind"));
        assertEquals(SOL_ERDA, sol.get("id"));
        assertEquals(HexaCoreData.getSolErdaSlotMax(Integer.MAX_VALUE), sol.get("maxCount"));
        assertEquals(0, sol.get("maxSymbolLevel"));
    }

    @Test
    public void unknownItemIs404() {
        Response response = refused(() -> new ItemLookupRoute().item(NO_SUCH_ITEM, session.admin));

        assertEquals(404, response.getStatus());
        assertEquals("NOT_FOUND", body(response).get("code"));
    }

    @Test
    public void aPetIsNotARewardItemSoItIs404() {
        Response response = refused(() -> new ItemLookupRoute().item(PET, session.admin));

        assertEquals(404, response.getStatus());
        assertEquals("NOT_FOUND", body(response).get("code"));
    }

    @Test
    public void onlyAnAdminMayLookItemsUp() {
        assertThrows(ForbiddenException.class, () -> new ItemLookupRoute().item(POTION, session.player));
    }
}

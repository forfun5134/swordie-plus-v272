package net.swordie.webapi.routes;

import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.loaders.HexaCoreData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture.Session;
import net.swordie.ms.world.events.RunRewards;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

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

    private static final String RUN = "run";
    private static final String BEYOND = "beyond";
    private static final String WINTER = "winter";
    private static final String SYMBOL_NAME = "Arcane Symbol Search Test";

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> matches(Map<String, Object> answer) {
        return (List<Map<String, Object>>) answer.get("matches");
    }

    private static List<Object> ids(Map<String, Object> answer) {
        return matches(answer).stream().map(m -> m.get("id")).toList();
    }

    private static final String POTION_NAME = "Search Test Potion";
    private static final String SWORD_NAME = "Search Test Sword";

    private static String potionName() {
        return POTION_NAME.toLowerCase();
    }

    @Before
    public void nameTheItems() {
        StringData.itemStrings.put(POTION, POTION_NAME);
        StringData.itemStrings.put(SWORD, SWORD_NAME);
    }

    @After
    public void forgetTheNames() {
        StringData.itemStrings.remove(POTION);
        StringData.itemStrings.remove(SWORD);
    }

    @Test
    public void searchNeedsAdmin() {
        assertThrows(jakarta.ws.rs.ForbiddenException.class, () -> new ItemLookupRoute().search(potionName(), null, null, null, session.player));
    }

    @Test
    public void searchWithoutSlotMarksRewards() {
        StringData.itemStrings.put(PET, "Pet Search Test");
        try {
            ItemLookupRoute route = new ItemLookupRoute();
            Map<String, Object> pet = matches(route.search("pet search test", null, null, null, session.admin)).get(0);
            assertEquals(PET, pet.get("id"));
            assertEquals(false, pet.get("reward"));
            assertEquals(false, pet.containsKey("maxCount"));

            Map<String, Object> potion = matches(route.search(potionName(), null, null, null, session.admin)).stream()
                    .filter(m -> m.get("id").equals(POTION)).findFirst().orElseThrow();
            assertEquals(true, potion.get("reward"));
            assertEquals(ItemData.getItemInfoByID(POTION).getSlotMax(), potion.get("maxCount"));
            assertEquals("STACK", potion.get("kind"));
        } finally {
            StringData.itemStrings.remove(PET);
        }
    }

    @Test
    public void searchForRunLeavesOutSolErda() {
        assertEquals(false, ids(new ItemLookupRoute().search("sol erda", RUN, null, null, session.admin)).contains(SOL_ERDA));
    }

    @Test
    public void searchForBeyondOffersSolErdaNotSymbols() {
        ItemLookupRoute route = new ItemLookupRoute();
        assertEquals(SOL_ERDA, ids(route.search("sol erda", BEYOND, null, null, session.admin)).get(0));
        StringData.itemStrings.put(ARCANE_SYMBOL, SYMBOL_NAME);
        try {
            assertEquals(List.of(), ids(route.search(SYMBOL_NAME, BEYOND, null, null, session.admin)));
            assertEquals(List.of(ARCANE_SYMBOL), ids(route.search(SYMBOL_NAME, RUN, null, null, session.admin)));
        } finally {
            StringData.itemStrings.remove(ARCANE_SYMBOL);
        }
    }

    @Test
    public void searchForWinterLeavesOutSolErda() {
        assertEquals(false, ids(new ItemLookupRoute().search("sol erda", WINTER, null, null, session.admin)).contains(SOL_ERDA));
    }

    @Test
    public void limitAndMore() {
        ItemLookupRoute route = new ItemLookupRoute();
        Map<String, Object> one = route.search("search test", RUN, 1, null, session.admin);
        assertEquals(1, matches(one).size());
        assertEquals(true, one.get("more"));
        assertEquals(true, matches(route.search("search test", RUN, 500, null, session.admin)).size() <= 200);
        assertEquals(false, route.search(SYMBOL_NAME + " nothing like this", RUN, null, null, session.admin).get("more"));
    }

    @Test
    public void descIsPlainText() {
        StringData.itemDescs.put(POTION, "Restores 300 HP.");
        try {
            Map<String, Object> potion = matches(new ItemLookupRoute().search(potionName(), null, null, null, session.admin)).stream()
                    .filter(m -> m.get("id").equals(POTION)).findFirst().orElseThrow();
            assertEquals("Restores 300 HP.", potion.get("desc"));
        } finally {
            StringData.itemDescs.remove(POTION);
        }
    }

    @Test
    public void unknownSlotIsRefused() {
        Response response = refused(() -> new ItemLookupRoute().search(potionName(), "mailbox", null, null, session.admin));

        assertEquals(400, response.getStatus());
        assertEquals("SLOT_UNKNOWN", body(response).get("code"));
    }

    /** an id with a name in String.wz and no entry in the item data, which the live v272.3 data has */
    private static final int NAMED_WITHOUT_DATA = 2002013;
    private static final String NAMED_WITHOUT_DATA_NAME = "Search Test Nameonly";

    @Test
    public void searchPastANamedItemWithoutDataLogsNoError() {
        List<String> errors = new CopyOnWriteArrayList<>();
        var context = (LoggerContext) LogManager.getContext(false);
        var appender = new AbstractAppender("item-search-test", null, null,
                true, Property.EMPTY_ARRAY) {
            @Override
            public void append(LogEvent event) {
                errors.add(event.getMessage().getFormattedMessage());
            }
        };
        appender.start();
        var root = context.getConfiguration().getRootLogger();
        root.addAppender(appender, Level.ERROR, null);
        context.updateLoggers();
        StringData.itemStrings.put(NAMED_WITHOUT_DATA, NAMED_WITHOUT_DATA_NAME);
        try {
            ItemLookupRoute route = new ItemLookupRoute();
            Map<String, Object> bare = matches(route.search(NAMED_WITHOUT_DATA_NAME, null, null, null, session.admin)).get(0);
            assertEquals(false, bare.get("reward"));
            assertEquals(List.of(), ids(route.search(NAMED_WITHOUT_DATA_NAME, RUN, null, null, session.admin)));
            assertEquals(List.of(), errors.stream().filter(m -> m.contains(String.valueOf(NAMED_WITHOUT_DATA))).toList());
        } finally {
            StringData.itemStrings.remove(NAMED_WITHOUT_DATA);
            root.removeAppender(appender.getName());
            context.updateLoggers();
            appender.stop();
        }
    }

    @Test
    public void rewardsOnlyFiltersBeforeTheLimit() {
        StringData.itemStrings.put(PET, "Search Test Pet");
        try {
            Map<String, Object> answer = new ItemLookupRoute().search("search test", null, 1, true, session.admin);
            assertEquals(1, matches(answer).size());
            assertEquals(true, matches(answer).get(0).get("reward"));
            assertEquals(false, ids(new ItemLookupRoute().search("search test pet", null, null, true, session.admin))
                    .contains(PET));
        } finally {
            StringData.itemStrings.remove(PET);
        }
    }

    @Test
    public void shortQueryAnswersNothing() {
        Map<String, Object> answer = new ItemLookupRoute().search("p", RUN, null, null, session.admin);
        assertEquals(List.of(), matches(answer));
        assertEquals(false, answer.get("more"));
    }
}

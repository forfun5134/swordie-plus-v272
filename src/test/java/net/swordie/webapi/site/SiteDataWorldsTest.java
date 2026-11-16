package net.swordie.webapi.site;

import net.swordie.ms.Server;
import net.swordie.ms.client.character.commands.PlayerCommands;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.world.BuffedChannels;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.World;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static net.swordie.ms.constants.ServerFeatures.Feature.*;
import static org.junit.Assert.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The website describes every running world: what all of them share once, anything else per world by name, and never
 * one world's settings as the whole server's.
 */
public class SiteDataWorldsTest {
    private static final int FIRST_BUFFED = 2;
    private static final int BUFFED_COUNT = 3;
    private static final String GO = "@go [town]";
    private static final Map<Feature, Object> BERA_SETTINGS = Map.of(SWORDIE_COINS, true,
            SCROLLS_ALWAYS_SUCCEED, true, CUSTOM_EXP_CURVE, true, CMD_GO, true);
    private static final Map<Feature, Object> KRONOS_SETTINGS = Map.of(SWORDIE_COINS, false,
            SCROLLS_ALWAYS_SUCCEED, false, CUSTOM_EXP_CURVE, false, CMD_GO, false);

    private final Map<String, Object> previousBuffed = new LinkedHashMap<>();
    private final List<World> added = new ArrayList<>();

    @Before
    public void buffedChannelsOn() throws ReflectiveOperationException {
        // as the rates table gives them, and not read again during the case
        share("mode", BuffedChannels.ALWAYS);
        share("first", FIRST_BUFFED);
        share("count", BUFFED_COUNT);
        share("readAt", Long.MAX_VALUE);
    }

    @After
    public void restore() throws ReflectiveOperationException {
        Server.getInstance().getWorlds().removeAll(added);
        FeatureOverrides.clear();
        for (Map.Entry<String, Object> e : previousBuffed.entrySet()) {
            buffedField(e.getKey()).set(null, e.getValue());
        }
    }

    private void share(String name, Object value) throws ReflectiveOperationException {
        Field field = buffedField(name);
        previousBuffed.putIfAbsent(name, field.get(null));
        field.set(null, value);
    }

    private static Field buffedField(String name) throws NoSuchFieldException {
        Field field = BuffedChannels.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    /** A running world with these settings and channels, as the server lists it. */
    private void run(WorldId id, String name, int channels, Map<Feature, Object> settings) {
        FeatureOverrides.setWorld(id.getVal(), settings);
        World world = mock(World.class);
        List<Channel> list = new ArrayList<>();
        for (int channel = 1; channel <= channels; channel++) {
            list.add(new Channel(id, channel));
        }
        when(world.getWorldId()).thenReturn(id);
        when(world.getName()).thenReturn(name);
        when(world.getChannels()).thenReturn(list);
        when(world.getFeatures()).thenCallRealMethod();
        added.add(world);
        Server.getInstance().getWorlds().add(world);
    }

    private static String announcement(String kind) {
        return SiteData.getAnnouncements().stream().filter(a -> kind.equals(a.get("kind")))
                .map(a -> (String) a.get("text")).collect(Collectors.joining(" | "));
    }

    private static String coinShop() {
        return SiteData.getAnnouncements().stream().filter(a -> "Swordie Coin Shop".equals(a.get("title")))
                .map(a -> (String) a.get("text")).findFirst().orElse(null);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> list(String name) {
        return (List<Map<String, Object>>) SiteData.getFeatures().get(name);
    }

    private static List<String> titles() {
        return list("qol").stream().map(e -> (String) e.get("title")).toList();
    }

    private static Map<String, Object> entry(String title) {
        return list("qol").stream().filter(e -> title.equals(e.get("title"))).findFirst()
                .orElseThrow(() -> new AssertionError("No " + title + " in " + titles()));
    }

    @Test
    public void buffedChannelsThatDifferAreNamedPerWorldWithOneVerb() {
        run(WorldId.Bera, "Bera", 2, BERA_SETTINGS);
        run(WorldId.Kronos, "Kronos", 5, KRONOS_SETTINGS);

        assertTrue(announcement("buffed"),
                announcement("buffed").startsWith("Channel 2 in Bera and Channels 2, 3 and 4 in Kronos have "));
    }

    @Test
    public void buffedChannelsThatAgreeAreOneText() {
        run(WorldId.Bera, "Bera", 2, BERA_SETTINGS);
        assertTrue(announcement("buffed"), announcement("buffed").startsWith("Channel 2 has "));

        run(WorldId.Kronos, "Kronos", 2, KRONOS_SETTINGS);
        assertTrue(announcement("buffed"), announcement("buffed").startsWith("Channel 2 has "));
    }

    @Test
    public void severalChannelsInEveryWorldStillHave() {
        run(WorldId.Bera, "Bera", 5, BERA_SETTINGS);
        run(WorldId.Kronos, "Kronos", 5, KRONOS_SETTINGS);

        assertTrue(announcement("buffed"), announcement("buffed").startsWith("Channels 2, 3 and 4 have "));
    }

    @Test
    public void theCoinShopIsAnnouncedForTheWorldsThatHaveIt() {
        run(WorldId.Bera, "Bera", 2, BERA_SETTINGS);
        assertFalse(coinShop().startsWith("In "));

        run(WorldId.Kronos, "Kronos", 2, KRONOS_SETTINGS);
        assertTrue(coinShop(), coinShop().startsWith("In Bera: Earn coins"));
    }

    @Test
    public void featuresTheWorldsShareAreListedOnceAndTheRestPerWorld() {
        run(WorldId.Bera, "Bera", 2, BERA_SETTINGS);
        run(WorldId.Kronos, "Kronos", 2, KRONOS_SETTINGS);

        List<String> titles = titles();
        assertTrue(titles.toString(), titles.contains("Onboarding checklist"));
        assertFalse(titles.toString(), titles.contains("Onboarding checklist (Bera)"));
        assertTrue(((String) entry("Enhancing (Bera)").get("text")).contains("Scrolls never fail."));
        assertFalse(((String) entry("Enhancing (Kronos)").get("text")).contains("Scrolls never fail."));
        assertFalse(titles.toString(), titles.contains("Enhancing"));
        assertTrue(((String) entry("Leveling, stats and rebirth (Bera)").get("text")).startsWith("From level "));
        assertTrue(((String) entry("Leveling, stats and rebirth (Kronos)").get("text"))
                .startsWith("Monster EXP by level: "));
        String go = list("commands").stream().filter(c -> GO.equals(c.get("command")))
                .map(c -> (String) c.get("text")).findFirst().orElseThrow();
        assertTrue(go, go.endsWith(" (Bera)"));
    }

    @Test
    public void oneWorldIsDescribedAsItIs() {
        run(WorldId.Bera, "Bera", 2, BERA_SETTINGS);

        for (String title : titles()) {
            assertFalse(title, title.endsWith(" (Bera)"));
        }
        assertTrue(((String) entry("Enhancing").get("text")).contains("Scrolls never fail."));
        String go = list("commands").stream().filter(c -> GO.equals(c.get("command")))
                .map(c -> (String) c.get("text")).findFirst().orElseThrow();
        String helpText = PlayerCommands.getCommandList().stream().filter(c -> GO.equals(c[0])).map(c -> c[1])
                .findFirst().orElseThrow();
        assertEquals(helpText, go);
    }
}

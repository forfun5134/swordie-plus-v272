package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import javax.script.Bindings;
import javax.script.Compilable;
import javax.script.CompiledScript;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static net.swordie.ms.constants.ServerFeatures.Feature.*;
import static org.junit.Assert.*;

/**
 * Daily-entry and shop scripts on one script engine, each compiled once as ScriptManagerImpl compiles it, run for
 * players of different worlds in turn: every run answers by its own player's world, never by the run before it or by
 * the server-wide value, and a player's next run sees a change to its world at once.
 */
public class WorldScriptSettingsTest {
    private static final WorldId BERA = WorldId.Bera;
    private static final WorldId KRONOS = WorldId.Kronos;
    /** A second Heroic world, for the shop only Heroic worlds have. */
    private static final WorldId EUBOOT = WorldId.Euboot;
    private static final int ERDA_REQUEST = 504608;

    private static final String ERDA_SPECTRUM_LEVEL = "Please complete #b[Vanishing Journey] Arcane Symbol: Vanishing "
            + "Journey#k and reach Lv. 200 to help with the #bErda Spectrum#k.";
    private static final String ERDA_SPECTRUM_CLOSED = "#b<Erda Spectrum>#k isn't open on this server right now.";
    private static final String ERDA_REQUEST_TODAY = "Today, defeat #b5,000 Sacred Power enemies#k in the Grandis "
            + "regions, and the Erda will gather into #bSol Erda#k for you.";
    private static final String ERDA_REQUEST_THIS_WEEK = "This week, defeat #b5,000 Sacred Power enemies#k in the "
            + "Grandis regions, and the Erda will gather into #bSol Erda#k for you.";
    private static final String COINS_FROM_REBIRTHS = "bounties and rebirths.";
    private static final String MESO_POTENTIAL_RESETS = "Custom direct Potential resets for mesos are also enabled.";

    private static final Map<Feature, Object> BERA_SETTINGS = Map.of(ARCANE_WEEKLY_MINIGAMES, true,
            ERDA_REQUEST_DAILY, true, SWORDIE_COINS, true, REBIRTH, true);
    private static final Map<Feature, Object> KRONOS_SETTINGS = Map.of(ARCANE_WEEKLY_MINIGAMES, false,
            ERDA_REQUEST_DAILY, false, SWORDIE_COINS, true, REBIRTH, false, HEROIC_CUBE_SHOP, true,
            HEROIC_MESO_POTENTIAL_RESET, false);
    private static final Map<Feature, Object> EUBOOT_SETTINGS = Map.of(HEROIC_CUBE_SHOP, true,
            HEROIC_MESO_POTENTIAL_RESET, true);

    @Rule public StandInDatabase db = new StandInDatabase();

    private final ScriptEngine engine = new ScriptEngineManager().getEngineByName(ScriptManagerImpl.SCRIPT_ENGINE_NAME);
    private final Map<String, CompiledScript> compiled = new HashMap<>();

    @Before
    public void threeWorlds() {
        FeatureOverrides.setWorld(BERA.getVal(), BERA_SETTINGS);
        FeatureOverrides.setWorld(KRONOS.getVal(), KRONOS_SETTINGS);
        FeatureOverrides.setWorld(EUBOOT.getVal(), EUBOOT_SETTINGS);
    }

    @After
    public void restore() {
        FeatureOverrides.clear();
    }

    @Test
    public void dailyEntryScriptsAnswerByEachRunsPlayer() throws Exception {
        Player bera = new Player(WorldTestUtil.player(WorldType.Normal, BERA));
        Player kronos = new Player(WorldTestUtil.player(WorldType.Reboot, KRONOS));
        List<String> expectedBeraEntry = List.of(ERDA_SPECTRUM_LEVEL, ERDA_REQUEST_TODAY);
        List<String> expectedKronosEntry = List.of(ERDA_SPECTRUM_CLOSED, ERDA_REQUEST_THIS_WEEK);

        List<String> beraScriptEntry = entry(bera);
        List<String> kronosScriptEntry = entry(kronos);
        List<String> beraAfterKronos = entry(bera);

        assertEquals(expectedBeraEntry, beraScriptEntry);
        assertEquals(expectedKronosEntry, kronosScriptEntry);
        assertEquals("the run after Kronos's answers by Bera again", expectedBeraEntry, beraAfterKronos);

        // the next run of Kronos's player, in the globals its first run left, sees Kronos's change
        Map<Feature, Object> opened = new HashMap<>(KRONOS_SETTINGS);
        opened.put(ARCANE_WEEKLY_MINIGAMES, true);
        opened.put(ERDA_REQUEST_DAILY, true);
        FeatureOverrides.setWorld(KRONOS.getVal(), opened);
        assertEquals(expectedBeraEntry, entry(kronos));
    }

    @Test
    public void shopScriptsAnswerByEachRunsPlayer() throws Exception {
        Player bera = new Player(WorldTestUtil.player(WorldType.Normal, BERA));
        Player kronos = new Player(WorldTestUtil.player(WorldType.Reboot, KRONOS));
        Player euboot = new Player(WorldTestUtil.player(WorldType.Reboot, EUBOOT));

        List<Boolean> coinsFromRebirths = new ArrayList<>();
        for (Player player : List.of(bera, kronos, bera)) {
            coinsFromRebirths.add(run("npc/swordieCoinShop", player, 0).get(0).contains(COINS_FROM_REBIRTHS));
        }
        assertEquals("the coin shop names rebirths in Bera only", List.of(true, false, true), coinsFromRebirths);

        List<Boolean> mesoResets = new ArrayList<>();
        for (Player player : List.of(euboot, kronos, euboot)) {
            mesoResets.add(run("npc/heroicCubeShop", player, 0).get(0).contains(MESO_POTENTIAL_RESETS));
        }
        assertEquals("the cube shop offers meso resets in Euboot only", List.of(true, false, true), mesoResets);
    }

    private List<String> entry(Player player) throws Exception {
        List<String> said = new ArrayList<>(run("npc/arcane1MO_Enter", player, 0));
        said.addAll(run("quest/q504608s", player, ERDA_REQUEST));
        return said;
    }

    /** One run of a script for the player, in that player's globals for it, as ScriptManagerImpl keeps them. */
    private List<String> run(String script, Player player, int parentId) throws Exception {
        CompiledScript code = compiled.get(script);
        if (code == null) {
            code = ((Compilable) engine).compile(Files.readString(Path.of("scripts", script + ".py")));
            compiled.put(script, code);
        }
        Bindings globals = player.globals.computeIfAbsent(script, name -> engine.createBindings());
        Dialog sm = new Dialog();
        globals.put("sm", sm);
        globals.put("chr", player.chr);
        globals.put("parentID", parentId);
        code.eval(globals);
        return sm.said;
    }

    private record Player(Char chr, Map<String, Bindings> globals) {
        Player(Char chr) {
            this(chr, new HashMap<>());
        }
    }

    /** What the player would read; the player leaves every list (Esc) and says no. */
    public static final class Dialog {
        private final List<String> said = new ArrayList<>();

        public void setSpeakerID(int npcId) {
        }

        public int getFieldID() {
            return 0;
        }

        public boolean hasQuestCompleted(int questId) {
            return false;
        }

        public void sendSayOkay(String text) {
            said.add(text);
        }

        public int sendNext(String text) {
            said.add(text);
            return -1;
        }

        public boolean sendAskYesNo(String text) {
            said.add(text);
            return false;
        }

        public void startQuest(int questId) {
        }

        public String formatNumber(String number) {
            return number;
        }

        public void dispose() {
        }
    }
}

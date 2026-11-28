package net.swordie.ms.scripts;

import net.swordie.ms.client.character.WzXml;
import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * A portal script keyed on (field, parentID) runs with parentID = the Map.wz index of the portal that names it
 * (FieldData: portal/&lt;index&gt;/script), so every key must be a portal of that map carrying the script's name.
 * Run against the v272 XML export: set WZ_XML to its folder.
 */
public class PortalScriptIndexTest {

    private static final Path PORTAL_SCRIPTS = Path.of("scripts", "portal");
    private static final String KEY_LOOKUP = "(sm.getFieldID(), parentID)";
    private static final Pattern KEY = Pattern.compile("\\((\\d{6,9}),\\s*(\\d+)\\)\\s*:");
    private static final int MAP_FOLDER_DIVISOR = 100_000_000;

    /** Keys the data can't settle: the map has several portals with the script, or none, or the script keys several. */
    private static final Set<String> UNSETTLED = Set.of(
            "2019CNY_evan 100030200",
            "450001007_PCS00 450001310",
            "DT_TA_NextMove 706051300",
            "out01_025 811000025");

    @Test
    public void everyKeyIsThePortalThatCarriesTheScript() throws IOException {
        Path maps = WzXml.file("Map.wz/Map");
        Map<Integer, Map<Integer, String>> scriptsByMap = new HashMap<>();
        List<String> mismatches = new ArrayList<>();
        Set<String> unsettled = new TreeSet<>();
        for (Map.Entry<String, Map<Integer, Set<Integer>>> script : keyedScripts().entrySet()) {
            String name = script.getKey();
            for (Map.Entry<Integer, Set<Integer>> field : script.getValue().entrySet()) {
                int fieldId = field.getKey();
                Map<Integer, String> portals = scriptsByMap.computeIfAbsent(fieldId, id -> portalScripts(maps, id));
                if (portals == null) {
                    continue;
                }
                List<Integer> carriers = portals.entrySet().stream()
                        .filter(p -> name.equals(p.getValue())).map(Map.Entry::getKey).toList();
                Set<Integer> wrong = new TreeSet<>(field.getValue());
                wrong.removeAll(carriers);
                if (wrong.isEmpty()) {
                    continue;
                }
                if (carriers.size() == 1 && field.getValue().size() == 1) {
                    mismatches.add(name + " field " + fieldId + " keys " + wrong + ", Map.wz portal " + carriers.get(0));
                } else {
                    unsettled.add(name + " " + fieldId);
                }
            }
        }
        assertTrue("portal scripts keyed to another index than their Map.wz portal: " + mismatches, mismatches.isEmpty());
        assertEquals("keys the map data can't settle (list them on the tracker row, don't guess)", UNSETTLED, unsettled);
    }

    /** script name -> field -> the parentIDs its (field, parentID) table keys */
    private static Map<String, Map<Integer, Set<Integer>>> keyedScripts() throws IOException {
        Map<String, Map<Integer, Set<Integer>>> keyed = new TreeMap<>();
        try (Stream<Path> files = Files.list(PORTAL_SCRIPTS)) {
            for (Path file : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".py")).sorted()::iterator) {
                String text = Files.readString(file);
                if (!text.contains(KEY_LOOKUP)) {
                    continue;
                }
                String name = file.getFileName().toString().replaceFirst("\\.py$", "");
                Matcher m = KEY.matcher(text);
                while (m.find()) {
                    keyed.computeIfAbsent(name, n -> new TreeMap<>())
                            .computeIfAbsent(Integer.parseInt(m.group(1)), f -> new TreeSet<>())
                            .add(Integer.parseInt(m.group(2)));
                }
            }
        }
        return keyed;
    }

    /** portal index -> script of a v272 map, or null when the export has no such map */
    private static Map<Integer, String> portalScripts(Path maps, int fieldId) {
        String relative = "Map" + fieldId / MAP_FOLDER_DIVISOR + "/" + String.format("%09d.img.xml", fieldId);
        if (!Files.isRegularFile(maps.resolve(relative))) {
            return null;
        }
        Map<Integer, String> scripts = new HashMap<>();
        Element portal = WzXml.at(WzXml.root("Map.wz/Map/" + relative), "portal");
        if (portal == null) {
            return scripts;
        }
        NodeList kids = portal.getChildNodes();
        for (int i = 0; i < kids.getLength(); i++) {
            Node n = kids.item(i);
            if (n instanceof Element e) {
                String script = WzXml.value(e, "script");
                scripts.put(Integer.parseInt(e.getAttribute("name")), script == null ? "" : script);
            }
        }
        return scripts;
    }
}

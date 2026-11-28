package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.character.WzXml;
import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Sellas from Speaking With Light to Sinking Ships (37907, 37909, 37910, 37911; 37908 is blocked): every start and end
 * script Quest.wz names exists, and walking the chain through the record 37900 keys the scripts set, each quest's
 * start and end NPC is shown (Npc.wz condition on 37900) when the player gets to it, up to Shubert of the next quest,
 * Debris Beneath the Sea. A forfeit puts the NPCs back where the quest starts.
 */
public class SellasVoyageChainTest {
    private static final int RECORD = 37900;
    private static final int[] CHAIN = {37907, 37909, 37910, 37911};
    private static final int BLOCKED = 37908;
    private static final int NEXT = 37912;
    private static final String SHOWN = "h1";
    private static final Pattern QR_VALUE = Pattern.compile("createQuestWithQRValue\\(" + RECORD + ", \"([^\"]*)\"\\)");
    private static final Pattern QUEST_EX = Pattern.compile("setQuestEx\\(" + RECORD + ", \\{([^}]*)\\}\\)");
    private static final Pattern PAIR = Pattern.compile("\"(\\w+)\": \"(\\w+)\"");
    private static final Pattern HELPER = Pattern.compile("execfile\\(\"(scripts/[^\"]+)\"\\)");

    private static Element quest(int id) {
        return WzXml.root("Quest.wz/QuestData/" + id + ".img.xml");
    }

    private static Path script(String name) {
        return Path.of("scripts", "quest", name + ".py");
    }

    private static String source(String name) throws IOException {
        Path file = script(name);
        if (!Files.isRegularFile(file)) {
            return "";
        }
        String src = Files.readString(file);
        Matcher m = HELPER.matcher(src);
        StringBuilder all = new StringBuilder(src);
        while (m.find()) {
            all.append('\n').append(Files.readString(Path.of(m.group(1))));
        }
        return all.toString();
    }

    /** The 37900 keys a script sets, in order. */
    private static void apply(Map<String, String> record, String name) throws IOException {
        Matcher m = QUEST_EX.matcher(source(name));
        while (m.find()) {
            Matcher p = PAIR.matcher(m.group(1));
            while (p.find()) {
                record.put(p.group(1), p.group(2));
            }
        }
    }

    /** The 37900 key whose h1 shows the NPC (Npc.wz conditionN/37900/0). */
    private static String showKey(int npc) {
        Element root = WzXml.root("Npc.wz/" + npc + ".img.xml");
        NodeList kids = root.getChildNodes();
        for (int i = 0; i < kids.getLength(); i++) {
            Node n = kids.item(i);
            if (n instanceof Element c && c.getAttribute("name").startsWith("condition")) {
                Element cond = WzXml.at(c, RECORD + "/0");
                if (cond != null && SHOWN.equals(WzXml.value(cond, "value")) && WzXml.find(c, "stand") != null
                        && WzXml.find(c, "hide") == null) {
                    return WzXml.value(cond, "key");
                }
            }
        }
        return null;
    }

    private static void assertShown(String step, int npc, Map<String, String> record) {
        String key = showKey(npc);
        assertNotNull(npc + " has a 37900 condition", key);
        assertEquals(step + ": NPC " + npc + " (37900 key " + key + ")", SHOWN, record.get(key));
    }

    private static int npc(Element quest, String check) {
        String v = WzXml.value(quest, "Check/" + check + "/npc");
        return v == null ? 0 : Integer.parseInt(v);
    }

    @Test
    public void everyScriptTheChainNamesExists() {
        for (int id : CHAIN) {
            Element q = quest(id);
            for (String path : new String[]{"Check/0/startscript", "Check/1/endscript"}) {
                String name = WzXml.value(q, path);
                if (name != null) {
                    assertTrue(id + " " + path + " " + name, Files.isRegularFile(script(name)));
                }
            }
        }
        assertEquals("Chasing the Signal is blocked", "1", WzXml.value(quest(BLOCKED), "QuestInfo/blocked"));
    }

    @Test
    public void eachStartAndEndNpcIsShownWhenThePlayerGetsThere() throws IOException {
        Map<String, String> record = new HashMap<>();
        Matcher m = QR_VALUE.matcher(source("q37906s"));
        String last = null;
        while (m.find()) {
            last = m.group(1);
        }
        assertNotNull("Suiting Up sets 37900", last);
        for (String kv : last.split(";")) {
            String[] p = kv.split("=");
            record.put(p[0], p[1]);
        }
        for (int id : CHAIN) {
            Element q = quest(id);
            assertShown(id + " start", npc(q, "0"), record);
            apply(record, WzXml.value(q, "Check/0/startscript"));
            int end = npc(q, "1");
            if (end != 0) {
                assertShown(id + " end", end, record);
            }
            apply(record, WzXml.value(q, "Check/1/endscript"));
        }
        assertShown(NEXT + " start", npc(quest(NEXT), "0"), record);
    }

    @Test
    public void forfeitingPutsTheNpcsBackForTheStart() throws IOException {
        for (int id : List.of(37909, 37910)) {
            Element q = quest(id);
            Map<String, String> record = new HashMap<>();
            apply(record, WzXml.value(q, "Check/0/startscript"));
            String resign = WzXml.value(q, "QuestInfo/resignScript");
            assertTrue(id + " resign " + resign, Files.isRegularFile(script(resign)));
            apply(record, resign);
            assertShown(id + " forfeited", npc(q, "0"), record);
        }
    }
}

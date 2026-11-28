package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.character.WzXml;
import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Stellar Detectives (59700 to 59757, then 59788) walked from the quest data: every script Quest.wz names exists, no
 * quest script sits where Quest.wz names none (the client would never ask for it), the chapters with no start script
 * have their accept or completion hook, every scene a start script opens has its map script, and the prerequisites
 * reach every chapter from The Erased Diary.
 */
public class StellarDetectivesChainTest {

    private static final int FIRST = 59700;
    private static final int LAST = 59757;
    private static final int HYPERSPACE_CUBE = 59788;
    private static final Pattern SCENE = Pattern.compile("startScene\\((\\d{9})\\)");

    private record WzQuest(int id, String startScript, String endScript, boolean autoStart, boolean selfComplete,
                             boolean autoComplete, List<Integer> prerequisites) {
    }

    private static Map<Integer, WzQuest> quests() {
        Map<Integer, WzQuest> quests = new LinkedHashMap<>();
        List<Integer> ids = new ArrayList<>();
        for (int id = FIRST; id <= LAST; id++) {
            ids.add(id);
        }
        ids.add(HYPERSPACE_CUBE);
        Path questData = WzXml.file("Quest.wz/QuestData/" + FIRST + ".img.xml").getParent();
        for (int id : ids) {
            if (!Files.exists(questData.resolve(id + ".img.xml"))) {
                continue; // record ids (59744 to 59751) have no quest file
            }
            Element root = WzXml.root("Quest.wz/QuestData/" + id + ".img.xml");
            List<Integer> prerequisites = new ArrayList<>();
            Element pre = WzXml.at(root, "Check/0/quest");
            if (pre != null) {
                NodeList kids = pre.getChildNodes();
                for (int i = 0; i < kids.getLength(); i++) {
                    Node n = kids.item(i);
                    if (n instanceof Element e) {
                        prerequisites.add(WzXml.intValue(e, "id"));
                    }
                }
            }
            quests.put(id, new WzQuest(id, WzXml.value(root, "Check/0/startscript"),
                    WzXml.value(root, "Check/1/endscript"), "1".equals(WzXml.value(root, "QuestInfo/autoStart")),
                    "1".equals(WzXml.value(root, "QuestInfo/selfComplete")),
                    "1".equals(WzXml.value(root, "QuestInfo/autoComplete")), prerequisites));
        }
        return quests;
    }

    private static boolean script(String dir, String name) {
        return Files.isRegularFile(Path.of("scripts", dir, name + ".py"));
    }

    @Test
    public void everyScriptTheWzQuestNamesExists() {
        for (WzQuest q : quests().values()) {
            if (q.startScript() != null) {
                assertTrue(q.id() + " start " + q.startScript(), script("quest", q.startScript()));
            }
            if (q.endScript() != null) {
                assertTrue(q.id() + " end " + q.endScript(), script("quest", q.endScript()));
            }
        }
    }

    @Test
    public void noQuestScriptTheClientNeverAsksFor() {
        for (WzQuest q : quests().values()) {
            if (q.startScript() == null) {
                assertTrue(q.id() + ": Quest.wz names no start script", !script("quest", "q" + q.id() + "s"));
            }
            if (q.endScript() == null) {
                assertTrue(q.id() + ": Quest.wz names no end script", !script("quest", "q" + q.id() + "e"));
            }
        }
    }

    @Test
    public void theChaptersWithNoStartScriptHaveTheirHook() {
        // the client accepts these from the notifier and completes them itself (selfComplete, nothing asked)
        List<Integer> noScript = new ArrayList<>();
        for (WzQuest q : quests().values()) {
            if (q.startScript() == null && q.autoStart()) {
                noScript.add(q.id());
            }
        }
        assertEquals(List.of(59737, 59741), noScript);
        assertTrue(script("quest", "done_59737"));
        assertTrue(script("quest", "start_59741"));
        assertTrue("its scene completes it", StellarHold.refusesClientComplete(59741));
        // 59719 is not autoStart: A Space-Gun for Hire's hand-in starts it
        assertTrue(!quests().get(59719).autoStart());
    }

    @Test
    public void theQuestsWhoseMapCompletesThemAreSelfComplete() {
        for (WzQuest q : quests().values()) {
            if (StellarHold.refusesClientComplete(q.id())) {
                assertTrue(q.id() + " would never be asked to complete by the client", q.selfComplete());
            }
        }
    }

    @Test
    public void everySceneAStartScriptOpensHasItsMapScript() throws IOException {
        int scenes = 0;
        for (WzQuest q : quests().values()) {
            for (String name : new String[]{q.startScript(), "start_" + q.id()}) {
                Path file = name == null ? null : Path.of("scripts", "quest", name + ".py");
                if (file == null || !Files.isRegularFile(file)) {
                    continue;
                }
                Matcher m = SCENE.matcher(Files.readString(file));
                while (m.find()) {
                    assertTrue(q.id() + " opens " + m.group(1), script("field", "enter_" + m.group(1)));
                    scenes++;
                }
            }
        }
        assertTrue("scenes found: " + scenes, scenes > 20);
    }

    @Test
    public void thePrerequisitesReachEveryChapterFromTheErasedDiary() {
        Map<Integer, WzQuest> quests = quests();
        Set<Integer> done = new HashSet<>();
        boolean grew = true;
        while (grew) {
            grew = false;
            for (WzQuest q : quests.values()) {
                if (!done.contains(q.id()) && done.containsAll(q.prerequisites())) {
                    done.add(q.id());
                    grew = true;
                }
            }
        }
        assertEquals(quests.keySet(), done);
        assertEquals(List.of(), quests.get(FIRST).prerequisites());
    }
}

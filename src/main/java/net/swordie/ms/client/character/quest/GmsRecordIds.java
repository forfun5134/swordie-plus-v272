package net.swordie.ms.client.character.quest;

import net.swordie.ms.ServerConstants;
import org.apache.logging.log4j.LogManager;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

/**
 * The quest record ids GMS v272 sends in a login's CharacterData (resources/data/gms-record-ids-272.tsv): the quest
 * ex records (F16) and the quests in progress (F9). A record this server keeps that GMS never sends stays on the
 * server and isn't put in the packet.
 */
public final class GmsRecordIds {
    private static final String FILE = "gms-record-ids-272.tsv";
    private static final Set<Integer> EX = new HashSet<>();
    private static final Set<Integer> QUEST = new HashSet<>();

    static {
        try {
            for (String line : Files.readAllLines(Path.of(ServerConstants.RESOURCES_DIR, "data", FILE),
                    StandardCharsets.UTF_8)) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] c = line.split("\t");
                (c[0].equals("ex") ? EX : QUEST).add(Integer.parseInt(c[1]));
            }
        } catch (IOException e) {
            LogManager.getLogger(GmsRecordIds.class).error("Could not read " + FILE, e);
        }
    }

    private GmsRecordIds() {
    }

    /** @return whether a quest ex record of this id is one GMS sends (an empty file lets every record through) */
    public static boolean sendsAsQuestEx(int id) {
        return EX.isEmpty() || EX.contains(id);
    }

    /** @return whether this id is a hidden record GMS carries in the quest ex list only, not among the quests in progress */
    public static boolean isQuestExOnly(int id) {
        return !EX.isEmpty() && EX.contains(id) && !QUEST.contains(id);
    }
}

package net.swordie.ms.client.character.events;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.quest.requirement.QuestRecordRequirement;
import net.swordie.ms.client.character.quest.requirement.QuestStartMinStatRequirement;
import net.swordie.ms.client.character.quest.requirement.QuestStartRequirement;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.world.events.Track;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tera Blink's missions: the order, EXP and items from the rule profile's tera table, and what each mission quest
 * demands from the client's Quest.wz (level, job advancement and the record values its Check.img names). Mission 0 is
 * the welcome quest; missions 1 and up are the counted ones.
 */
public final class TeraBlinkMissions {
    private static final Logger log = LogManager.getLogger(TeraBlinkMissions.class);

    /** the mission quest range rule, the welcome quest included and the entry quests (Learn, Enter) not */
    static final String QUESTS_RULE = "tera.mission_quests";
    private static final String NO_ITEMS = "-";
    /** Check.img/&lt;quest&gt;/1: what completing the quest demands */
    private static final String CHECK_COMPLETE = "Check.img/%d/1/jobLevelDemand";

    private static final Map<Integer, Demands> DEMANDS = new ConcurrentHashMap<>();
    private static volatile WzFile questWz;

    private TeraBlinkMissions() {
    }

    /**
     * One mission of the profile.
     *
     * @param exp   the EXP it gives, through the ordinary EXP path
     * @param items the item ids it gives; they must be exactly the rewards table's {@code mission:<n>} items
     */
    public record Mission(int number, int quest, long exp, List<Integer> items) {
        public Mission {
            items = List.copyOf(items);
        }
    }

    /** One record value a mission quest needs (Check.img infoex): the key on its own record and the value it wants. */
    public record Objective(String key, String value) {
    }

    /**
     * What the client data asks of a mission quest.
     *
     * @param minLevel the level it can be started at (Check.img/0/lvmin), 0 for none
     * @param jobLevel the job advancement completing it needs (Check.img/1/jobLevelDemand), 0 for none
     */
    public record Demands(int minLevel, int jobLevel, List<Objective> objectives) {
        public Demands {
            objectives = List.copyOf(objectives);
        }

        /** @return whether completing it needs nothing but its dialogue (Check.img/1 demands nothing) */
        public boolean scriptOnly() {
            return jobLevel == 0 && objectives.isEmpty();
        }
    }

    /**
     * @return the profile's missions in order: numbered 0, 1, 2... without gaps, with distinct quests
     * @throws IllegalStateException the table is unavailable or malformed, which keeps Tera Blink closed
     */
    public static List<Mission> missions(BurningEventData profile) {
        List<Mission> res = new ArrayList<>();
        Set<Integer> quests = new HashSet<>();
        for (BurningEventData.Row row : profile.rows(BurningEventData.Table.TERA, Track.TERA_BLINK)) {
            String where = "tera line " + row.line() + " (" + row.manifest() + ")";
            Mission mission;
            try {
                mission = new Mission(row.i("mission"), row.i("quest"), Long.parseLong(row.str("exp")),
                        items(row.str("items")));
            } catch (NumberFormatException e) {
                throw new IllegalStateException(where + " has no number where one belongs");
            }
            if (mission.number() != res.size()) {
                throw new IllegalStateException(where + " is mission " + mission.number() + ", expected " + res.size());
            }
            if (mission.exp() < 0 || !quests.add(mission.quest())) {
                throw new IllegalStateException(where + " has a negative EXP or a repeated quest");
            }
            res.add(mission);
        }
        if (res.isEmpty()) {
            throw new IllegalStateException("the tera table has no missions");
        }
        return Collections.unmodifiableList(res);
    }

    private static List<Integer> items(String cell) {
        if (cell.equals(NO_ITEMS)) {
            return List.of();
        }
        return Arrays.stream(cell.split(";")).map(String::trim).map(Integer::parseInt).toList();
    }

    /** @return the mission quest range (rules {@value #QUESTS_RULE}, "first-last"), or null when it has none */
    public static int[] questRange(BurningEventData profile) {
        String value;
        try {
            value = profile.optionalRule(QUESTS_RULE).orElse(null);
        } catch (IllegalStateException e) {
            return null;
        }
        if (value == null) {
            return null;
        }
        String[] ends = value.split("-");
        try {
            return new int[]{Integer.parseInt(ends[0].trim()), Integer.parseInt(ends[1].trim())};
        } catch (RuntimeException e) {
            log.error("[Tera Blink] Rule " + QUESTS_RULE + " is not a quest range: " + value);
            return null;
        }
    }

    /** @return what the mission quest demands, read once from the loaded quest data and Quest.wz */
    public static Demands demands(int quest) {
        return DEMANDS.computeIfAbsent(quest, TeraBlinkMissions::read);
    }

    private static Demands read(int quest) {
        QuestInfo info = QuestData.getQuestInfoById(quest);
        if (info == null) {
            throw new IllegalStateException("Quest " + quest + " is not in the quest data");
        }
        int minLevel = 0;
        for (QuestStartRequirement req : info.getQuestStartRequirements()) {
            if (req instanceof QuestStartMinStatRequirement stat && stat.getStat() == Stat.level) {
                minLevel = stat.getReqAmount();
            }
        }
        List<Objective> objectives = new ArrayList<>();
        for (QuestStartRequirement req : info.getQuestCompleteRequirements()) {
            if (req instanceof QuestRecordRequirement record && record.getQuestID() == quest) {
                for (QuestRecordRequirement.Entry entry : record.getEntries()) {
                    if (!entry.getExVariable().isEmpty()) {
                        objectives.add(new Objective(entry.getExVariable(), entry.getValue()));
                    }
                }
            }
        }
        return new Demands(minLevel, jobLevelDemand(quest), objectives);
    }

    /** The quest data loader doesn't keep jobLevelDemand, so it is read from Quest.wz itself. */
    private static int jobLevelDemand(int quest) {
        WzFile wz = questWz;
        if (wz == null) {
            synchronized (TeraBlinkMissions.class) {
                if (questWz == null) {
                    questWz = new WzFile(ServerConstants.WZ_DIR + "/Quest.wz");
                }
                wz = questWz;
            }
        }
        WzObject<?, ?> node;
        synchronized (TeraBlinkMissions.class) {
            node = wz.getChildByPath(String.format(CHECK_COMPLETE, quest));
        }
        if (!(node instanceof WzProperty<?> property) || property.getValue() == null) {
            return 0;
        }
        return Integer.parseInt(property.getValue().toString());
    }
}

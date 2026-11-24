package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.events.EventBossEncounters.Encounter;
import net.swordie.ms.client.character.events.ItemBurningMissions.Target;
import net.swordie.ms.client.character.events.ItemBurningProgress.Participation;
import net.swordie.ms.client.character.events.ItemBurningProgress.State;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.ItemBurningPlusPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.Track;
import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The client's own Item Burning Plus window (UI.wz UIMake 1740). It draws each stage from the equipment the server
 * sends and from the character's records: the window record's start, step and r&lt;stage&gt; keys, and each stage's
 * level, boss and crest quests, ticked when completed. What its buttons can't do stays in the Event List dialog.
 */
public final class ItemBurningWindow {
    private static final Logger log = LogManager.getLogger(ItemBurningWindow.class);

    public static final int UI = 1740;
    /** the key this window's manager registers with the client's UI-event router; window 1798's is 1 */
    public static final int LISTENER = 0;
    /** USER_RUN_SCRIPT type the window sends while its stage cache is empty */
    public static final short RUN_SCRIPT_STAGES = 119;

    static final String RECORD_RULE = "item.window_record";
    static final String LEVEL_QUESTS_RULE = "item.level_quests";
    static final String BOSS_QUESTS_RULE = "item.boss_quests";
    static final String CREST_QUESTS_RULE = "item.crest_quests";
    static final String STARTED = "start";
    static final String STEP = "step";
    static final String RECEIVED = "r";
    private static final String ON = "1";
    /** the client reads the stage number after these characters: mission0 to mission7 */
    static final String STAGE_KEY = "mission";

    /** the stage buttons' ids: one group per button state, the stage added to its first id */
    private static final int BUTTON_BASE = 2000;
    private static final int GROUP = 10;

    /** The state a stage button shows; the group of ids it sits in. */
    enum Button {
        ABLE(BUTTON_BASE),
        PROGRESS(BUTTON_BASE + GROUP),
        COMPLETE(BUTTON_BASE + 2 * GROUP),
        PREVIOUS(BUTTON_BASE + 3 * GROUP);

        private final int first;

        Button(int first) {
            this.first = first;
        }
    }

    /** @param stage the stage the button belongs to, counted from 0 */
    record Pressed(Button kind, int stage) {
    }

    /** The quests the window reads, in stage order; the crest quests belong to the stages that spend crests. */
    record Quests(int record, List<Integer> level, List<Integer> boss, List<Integer> crest) {
    }

    /**
     * @param record the window record's keys
     * @param done   the stage quests the window shows ticked
     */
    record View(Map<String, String> record, Set<Integer> done) {
    }

    /** A participation's pieces as a stage leaves them. */
    interface Preview {
        List<Equip> at(Char chr, Participation p, int stage);
    }

    private ItemBurningWindow() {
    }

    /** Opens the window for a character whose equipment is out. @return whether it was opened (else the dialog stands in) */
    public static boolean open(Char chr) {
        if (!canOpen(chr)) {
            return false;
        }
        chr.write(FieldPacket.openUI(UI));
        return true;
    }

    /** @return whether the profile plays the 8-stage Item Burning Plus: its equipment and the window's quests */
    public static boolean eightStages(BurningEventData profile) {
        try {
            ItemBurningProfile.of(profile);
        } catch (IllegalStateException e) {
            return false;
        }
        return quests(profile).isPresent();
    }

    /** @return whether the character has the window: it took part in a run whose profile names the window's quests */
    public static boolean canOpen(Char chr) {
        return participation(chr).isPresent() && context(chr).flatMap(ctx -> quests(ctx.profile())).isPresent();
    }

    /** The window asks for its stages (USER_RUN_SCRIPT {@link #RUN_SCRIPT_STAGES}). */
    public static void sendStages(Char chr) {
        context(chr).ifPresent(ctx -> sendStages(chr, ctx, ItemBurningEquipment::preview));
    }

    /**
     * Every stage's equipment as that stage leaves it, under this window's listener, after the records the window reads.
     * Only for a character whose equipment is out in a run that holds the 8-stage Item Burning Plus.
     *
     * @return whether the stages were sent
     */
    static boolean sendStages(Char chr, EventContext ctx, Preview preview) {
        Optional<Participation> mine = active(chr, ctx);
        if (mine.isEmpty() || !refresh(chr, ctx)) {
            return false;
        }
        int stages = ItemBurningProfile.of(ctx.profile()).stages();
        for (int stage = 0; stage < stages; stage++) {
            chr.write(ItemBurningPlusPacket.stage(LISTENER, STAGE_KEY + stage, preview.at(chr, mine.get(), stage + 1)));
        }
        return true;
    }

    /**
     * Brings the records the window reads up to date: its start, step and received stages, and each stage's quests
     * ticked as far as the character met them (its level, its run's solo clears, its crests).
     *
     * @return whether they could be worked out
     */
    static boolean refresh(Char chr, EventContext ctx) {
        Optional<Participation> mine = active(chr, ctx);
        Optional<Quests> quests = quests(ctx.profile());
        if (mine.isEmpty() || quests.isEmpty()) {
            return false;
        }
        List<Encounter> proofs;
        try (Connection con = HikariCPDataSource.getConnection()) {
            proofs = ItemBurningMissions.proofs(con, mine.get().runId(), chr.getId());
        } catch (SQLException e) {
            log.error("[Burning events] Could not read the Item Burning clears of character " + chr.getId(), e);
            return false;
        }
        View view = view(ItemBurningMissions.targets(ctx.profile()), quests.get(), chr.getLevel(), proofs,
                mine.get().stage(), chr.getItemBurning().crests(mine.get().runId()));
        ItemBurningMissions.record(chr, quests.get().record(), view.record(), Set.of(), true);
        QuestManager qm = chr.getQuestManager();
        for (int questId : view.done()) {
            Quest quest = qm.getQuestById(questId);
            if (quest != null && quest.getStatus() == QuestStatus.Completed) {
                continue;
            }
            if (quest == null) {
                quest = QuestData.createQuestFromId(questId);
            }
            quest.setStatus(QuestStatus.Completed);
            quest.setCompletedTime(FileTime.currentTime());
            qm.addQuest(quest);
            if (chr.isOnline() && chr.getClient() != null) {
                chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
            }
        }
        return true;
    }

    /**
     * @param claimed how many stages the character has received
     * @param crests  the crests it holds now
     * @return what the window shows: a received stage is all ticked, a later one by what the character has met
     */
    static View view(List<Target> targets, Quests quests, int level, List<Encounter> proofs, int claimed, int crests) {
        Map<String, String> record = new HashMap<>();
        Set<Integer> done = new HashSet<>();
        record.put(STARTED, ON);
        record.put(STEP, Integer.toString(Math.min(claimed, targets.size() - 1)));
        int crestStage = 0;
        for (int stage = 0; stage < targets.size(); stage++) {
            Target target = targets.get(stage);
            boolean received = stage < claimed;
            if (received) {
                record.put(RECEIVED + stage, ON);
            }
            if (received || level >= target.level()) {
                done.add(quests.level().get(stage));
            }
            if (received || ItemBurningMissions.meetsBoss(target, proofs)) {
                done.add(quests.boss().get(stage));
            }
            if (target.crests() > 0) {
                if (crestStage < quests.crest().size() && (received || crests >= target.crests())) {
                    done.add(quests.crest().get(crestStage));
                }
                crestStage++;
            }
        }
        return new View(Map.copyOf(record), Set.copyOf(done));
    }

    /** @return the character's participation in the context's run while its equipment is out under the 8-stage rules */
    private static Optional<Participation> active(Char chr, EventContext ctx) {
        if (chr == null || ctx == null || ctx.track() != Track.ITEM_BURNING_PLUS || ctx.characterId() != chr.getId()
                || !ctx.claimsOpen()) {
            return Optional.empty();
        }
        try {
            ItemBurningProfile.of(ctx.profile());
        } catch (IllegalStateException e) {
            return Optional.empty();
        }
        return chr.getItemBurning().participation(ctx.run().id())
                .filter(p -> p.state() == State.ACTIVE && ctx.at().isBefore(p.expiresAt()));
    }

    /**
     * A button of the window. Only window 1740's are taken. The claim button claims the stage (the mission code
     * checks it again); a stage button that can't be pressed says why.
     *
     * @return whether the button belongs to this window
     */
    public static boolean onButton(Char chr, int ui, int button) {
        if (ui != UI) {
            return false;
        }
        Optional<Pressed> pressed = button(button);
        if (pressed.isEmpty() || participation(chr).isEmpty()) {
            return true;
        }
        Optional<EventContext> ctx = context(chr);
        Optional<Quests> quests = ctx.flatMap(c -> quests(c.profile()));
        if (quests.isEmpty() || pressed.get().stage() >= ItemBurningMissions.targets(ctx.get().profile()).size()) {
            return true;
        }
        switch (pressed.get().kind()) {
            case PROGRESS -> chr.chatMessage("Finish this stage's missions first.");
            case COMPLETE -> chr.chatMessage("You have already received this stage.");
            case PREVIOUS -> chr.chatMessage("Receive the earlier stages first.");
            case ABLE -> {
                ActionResult result = ItemBurningMissions.claimStage(chr, ctx.get(), pressed.get().stage() + 1);
                if (result != ActionResult.APPLIED) {
                    chr.chatMessage(ItemBurningMissions.message(result));
                }
                refresh(chr, ctx.get());
            }
        }
        return true;
    }

    /** @return the state and stage a button id stands for, empty when it is none of the stage buttons */
    static Optional<Pressed> button(int id) {
        for (Button kind : Button.values()) {
            if (id >= kind.first && id < kind.first + GROUP) {
                return Optional.of(new Pressed(kind, id - kind.first));
            }
        }
        return Optional.empty();
    }

    /** @return the quests the profile names for the window, or none when it names none or too few for its stages */
    static Optional<Quests> quests(BurningEventData profile) {
        Optional<String> record = profile.optionalRule(RECORD_RULE);
        List<Integer> level = range(profile.optionalRule(LEVEL_QUESTS_RULE));
        List<Integer> boss = range(profile.optionalRule(BOSS_QUESTS_RULE));
        int stages;
        try {
            stages = ItemBurningMissions.targets(profile).size();
        } catch (IllegalStateException | IllegalArgumentException e) {
            return Optional.empty();
        }
        if (record.isEmpty() || stages == 0 || level.size() < stages || boss.size() < stages) {
            return Optional.empty();
        }
        return Optional.of(new Quests(Integer.parseInt(record.get()), level, boss,
                range(profile.optionalRule(CREST_QUESTS_RULE))));
    }

    /** @return the ids of a "first-last" rule, empty when the rule is missing */
    private static List<Integer> range(Optional<String> rule) {
        List<Integer> res = new ArrayList<>();
        if (rule.isPresent()) {
            String[] ends = rule.get().split("-");
            int last = Integer.parseInt(ends[ends.length - 1].trim());
            for (int id = Integer.parseInt(ends[0].trim()); id <= last; id++) {
                res.add(id);
            }
        }
        return res;
    }

    private static Optional<EventContext> context(Char chr) {
        return BurningEventService.get().own(chr, Track.ITEM_BURNING_PLUS, Instant.now());
    }

    private static Optional<Participation> participation(Char chr) {
        return chr == null || chr.getItemBurning() == null ? Optional.empty() : chr.getItemBurning().current();
    }
}

package net.swordie.ms.world.field;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.StringData;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Genesis Weapon liberation: the "Traces of ..." quests (35658-35665) ask for a boss to be defeated "according to the
 * mission conditions" and for Traces of Darkness, which the client reads from the record of [Genesis Weapon] Trailing the
 * Traces of the Black Mage (35650) as <code>clear=N</code> and <code>point=N</code>. The Destiny Weapon's Battle quests
 * work the same way on their own records (35858 for the first stage, 35878 for the second), with the boss list in
 * resources/data/weapon-liberation-bosses.tsv.
 * <p>
 * Traces come from the boss clears in resources/data/genesis-traces.tsv, split among everyone who entered, tripled by
 * the Genesis Pass and capped at 3,000. A mission counts when the clear meets its party rule (alone, or at most two
 * characters who all have the quest in progress; six when all of them hold the Genesis Pass); the fight restrictions
 * the tooltips list (sealed weapons, damage and HP changes, potion limits) are not applied. The Destiny records still
 * get the points their quest asks for with the clear.
 */
public final class GenesisLiberation {

    private static final Logger log = LogManager.getLogger();

    public static final int RECORD = 35650;
    /** UI.wz UIWeaponQuest.img weaponQuest gauge tooltip: "You can collect up to 3,000 Traces of Darkness." */
    public static final int TRACE_CAP = 3000;
    /** UI.wz UIWeaponQuest.img passTooltipPoint: "3x Traces of Darkness for defeating bosses". */
    public static final int PASS_TRACE_RATE = 3;
    private static final String KEY = "clear";
    private static final String POINTS = "point";
    private static final int REMNANT_NONE = 0;
    private static final int UNCHECKED = 0;

    /** One liberation quest: the record holding clear/point, the clear value it sets, and the bosses that count. */
    record Stage(int record, int quest, int clear, int remnant, int points, int party, int passParty, Set<Integer> mobs) {
    }

    private static final Supplier<List<Stage>> STAGES = DataTable.cached("weapon-liberation-bosses", t -> t.rows()
            .stream()
            .map(r -> new Stage(r.i("record"), r.i("quest"), r.i("clear"), r.i("remnant", REMNANT_NONE),
                    r.i("points"), r.i("party", UNCHECKED), r.i("passParty", UNCHECKED), ids(r.ints("mobs"))))
            .toList());

    /** A boss clear's Traces of Darkness, and the monster whose name the line shows. */
    record Trace(int traces, int nameMob) {
    }

    /** genesis-traces.tsv, by the monster whose death ends the clear. */
    private static final Supplier<Map<Integer, Trace>> TRACES = DataTable.cached("genesis-traces", t -> {
        Map<Integer, Trace> traces = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            for (int mob : r.ints("mobs")) {
                traces.put(mob, new Trace(r.i("traces"), r.i("gmsMob", mob)));
            }
        }
        return Map.copyOf(traces);
    });

    private GenesisLiberation() {
    }

    private static Set<Integer> ids(int[] mobs) {
        Set<Integer> set = new HashSet<>();
        for (int mob : mobs) {
            set.add(mob);
        }
        return Set.copyOf(set);
    }

    public static void onMobDeath(Field field, Mob mob) {
        if (field == null || mob == null) {
            return;
        }
        int templateId = mob.getTemplateId();
        Collection<Char> chars = field.getCharsReadOnly();
        Trace trace = TRACES.get().get(templateId);
        if (trace != null) {
            String name = StringData.getMobStringById(trace.nameMob());
            int entrants = entrants(chars);
            for (Char chr : chars) {
                try {
                    giveTraces(chr, trace.traces(), entrants, name);
                } catch (Exception e) {
                    log.error("Traces of Darkness failed for " + chr.getName() + " (mob " + templateId + ")", e);
                }
            }
        }
        for (Stage stage : STAGES.get()) {
            if (!stage.mobs().contains(templateId) || !meetsPartyRule(stage, chars)) {
                continue;
            }
            for (Char chr : chars) {
                try {
                    credit(chr, stage);
                } catch (Exception e) {
                    log.error("Genesis/Destiny weapon credit failed for " + chr.getName() + " (mob "
                            + templateId + ")", e);
                }
            }
        }
    }

    /** Everyone who entered the fight: the characters here and the instance's whole roster, left or not. */
    static int entrants(Collection<Char> chars) {
        Set<Integer> ids = new HashSet<>();
        for (Char chr : chars) {
            ids.add(chr.getId());
            if (chr.getInstance() != null) {
                ids.addAll(chr.getInstance().getCharIds());
            }
        }
        return Math.max(1, ids.size());
    }

    /** One character's Traces from a clear: the boss's amount split among the entrants, rounded down, tripled by the pass. */
    static int share(int traces, int entrants, boolean pass) {
        int share = traces / Math.max(1, entrants);
        return pass ? share * PASS_TRACE_RATE : share;
    }

    static void giveTraces(Char chr, int traces, int entrants, String mobName) {
        QuestManager qm = chr.getQuestManager();
        if (!qm.hasQuestInProgress(RECORD) || chr.isBossPractice()) {
            return;
        }
        Quest record = qm.getQuestById(RECORD);
        int before = record.getIntProperty(POINTS);
        int gained = Math.min(share(traces, entrants, GenesisPass.applied(chr)), TRACE_CAP - before);
        if (gained <= 0) {
            return;
        }
        record.setProperty(POINTS, before + gained);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(record)));
        chr.write(UserLocal.screenNoticePair(traceLine(mobName, gained), ""));
    }

    static String traceLine(String mobName, int gained) {
        return "You defeated " + (mobName == null ? "the boss" : mobName) + " and absorbed Trace of Darkness x"
                + gained + ".";
    }

    /** Whether a clear counts for the mission: at most party entrants (passParty when all hold the pass), all on the quest. */
    static boolean meetsPartyRule(Stage stage, Collection<Char> chars) {
        if (stage.party() == UNCHECKED) {
            return true;
        }
        boolean allPass = !chars.isEmpty() && chars.stream().allMatch(GenesisPass::applied);
        int allowed = allPass ? Math.max(stage.party(), stage.passParty()) : stage.party();
        return entrants(chars) <= allowed
                && chars.stream().allMatch(chr -> chr.getQuestManager().hasQuestInProgress(stage.quest()));
    }

    private static void credit(Char chr, Stage stage) {
        int recordId = stage.record();
        QuestManager qm = chr.getQuestManager();
        if (!qm.hasQuestInProgress(stage.quest())) {
            return;
        }
        Quest record = qm.getQuestById(recordId);
        if (record == null) {
            record = QuestData.createQuestFromId(recordId);
            qm.addQuest(record);
        }
        String value = String.valueOf(stage.clear());
        boolean changed = false;
        if (!value.equals(record.getProperty(KEY))) {
            record.setProperty(KEY, value);
            changed = true;
        }
        if (recordId != RECORD && record.getIntProperty(POINTS) < stage.points()) {
            record.setProperty(POINTS, stage.points());
            changed = true;
        }
        if (changed) {
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(record)));
        }
        if (stage.remnant() != REMNANT_NONE && !chr.hasItem(stage.remnant())) {
            if (chr.canHold(stage.remnant(), 1)) {
                chr.addItemToInventory(stage.remnant(), 1);
            } else {
                chr.chatMessage("Make room in your Etc inventory: the Black Mage Remnant couldn't be given.");
                return;
            }
        }
        chr.chatMessage(recordId == RECORD ? "[Genesis Weapon] Mission cleared. Report to Grendel the Really Old."
                : "[Destiny Weapon] Battle won. Report back to continue the Destiny Weapon quest.");
    }
}

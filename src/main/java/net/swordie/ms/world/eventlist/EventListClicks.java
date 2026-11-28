package net.swordie.ms.world.eventlist;

import net.swordie.ms.client.character.BurningGifts;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.challenger.ChallengerMissions;
import net.swordie.ms.client.character.challenger.ChallengerWorld;
import net.swordie.ms.client.character.challenger.NewRecruitMissions;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.eventlist.WinterCountdown;
import net.swordie.ms.handlers.life.NpcHandler;
import net.swordie.ms.scripts.ScriptType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** A click on an Event List entry (EVENT_LIST_ENTRY_REQUEST): what GMS v272 answers, per the entry's click column. */
public final class EventListClicks {

    private static final Logger log = LogManager.getLogger(EventListClicks.class);

    private EventListClicks() {
    }

    /** @param participate the entry's Participate button (its action) rather than the entry itself (its open action) */
    public static void onEntry(Char chr, int category, int id, boolean participate) {
        EventList.Entry entry = EventList.find(category, id);
        if (entry == null) {
            log.warn("Event List click on {}/{} by {}: no such entry", category, id, chr.getName());
            return;
        }
        if (RunEntries.onClick(chr, category, id, participate)) {
            return;
        }
        var click = entry.click();
        if (click.kind() == EventList.ClickKind.UI && click.value() == WinterCountdown.WINDOW) {
            // Winter Countdown opens through its own gate (per world and per account), never by the row's action
            WinterCountdown.open(chr);
            return;
        }
        if (participate && entry.action().kind() != EventList.ActionKind.NONE
                && (click.kind() == EventList.ClickKind.NONE || click.kind() == EventList.ClickKind.UI)) {
            runAction(chr, entry.action());
            if (click.kind() == EventList.ClickKind.UI) {
                if (category == 3 && id == 8) {
                    NewRecruitMissions.open(chr);
                }
                openUI(chr, click.value());
            }
            return;
        }
        if (click.kind() == EventList.ClickKind.NONE) {
            // the row itself runs the entry's open action; its action is only the Participate button's. Rows 4/1
            // and 4/2 share the action q102982s but open different windows (1794 and 1796).
            EventList.Action action = entry.openAction().kind() != EventList.ActionKind.NONE
                    ? entry.openAction() : entry.action();
            if (action.kind() != EventList.ActionKind.NONE) {
                runAction(chr, action);
                return;
            }
        }
        switch (click.kind()) {
            case BURNING -> BurningGifts.onEventListEntry(chr);
            case UI -> {
                if (category == 3 && id == 8) {
                    NewRecruitMissions.open(chr);
                }
                openUI(chr, click.value());
            }
            case NPC -> {
                if (!chr.isTalkingToNpc()) {
                    NpcHandler.openNpc(chr, click.value());
                }
            }
            case SCRIPT -> chr.getScriptManager().startScript(click.value(),
                    (participate ? entry.action() : entry.openAction()).value(), ScriptType.Npc);
            case NONE -> log.info("Event List click on {}/{} \"{}\" by {} is not handled (GMS runs {} {})", category, id,
                    entry.title(), chr.getName(), entry.openAction().kind(), entry.openAction().value());
        }
    }

    /** The entry's Participate action: its quest, or its NPC-style script. */
    private static void runAction(Char chr, EventList.Action action) {
        switch (action.kind()) {
            case QUEST -> {
                try {
                    int quest = Integer.parseInt(action.value());
                    if (chr.getQuestManager() == null || !chr.getQuestManager().hasQuestCompleted(quest)) {
                        chr.getScriptManager().startQuest(quest);
                    }
                } catch (NumberFormatException e) {
                    log.warn("Event List quest action \"{}\" is not a quest id", action.value());
                }
            }
            case SCRIPT -> {
                if (!action.value().isBlank()) {
                    chr.getScriptManager().startScript(0, action.value(), ScriptType.Npc);
                }
            }
            case NONE -> {
            }
        }
    }

    /** Opens an event window, with the Challenger World's balances and weekly records current first. */
    private static void openUI(Char chr, int ui) {
        if (ui == ChallengerWorld.WINDOW) {
            ChallengerMissions.syncShopPoints(chr);
            ChallengerWorld.syncWeekly(chr);
            ChallengerMissions.syncSeasonalDone(chr);
        }
        chr.write(FieldPacket.openUI(ui));
    }
}

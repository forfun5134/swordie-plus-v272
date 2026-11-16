package net.swordie.ms.world.eventlist;

import net.swordie.ms.client.character.BurningGifts;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.field.FieldPacket;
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
        var click = entry.click();
        switch (click.kind()) {
            case BURNING -> BurningGifts.onEventListEntry(chr);
            case UI -> chr.write(FieldPacket.openUI(click.value()));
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
}

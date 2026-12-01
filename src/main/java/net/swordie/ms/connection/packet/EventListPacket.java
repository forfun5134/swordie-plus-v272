package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.challenger.ChallengerSeason;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.EventListData.EventListDataRecord;
import net.swordie.ms.world.eventlist.EventList;
import net.swordie.ms.world.eventlist.RunEntries;
import net.swordie.ms.client.character.Char;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.function.IntFunction;
import java.util.function.UnaryOperator;

/** The star menu's Event List: 383 -> 0x145f65350 (groups 0x1410becc0, entries 0x1410bcf50, reset 0x1410bf3e0). */
public final class EventListPacket {
    private EventListPacket() {}

    /**
     * GMS's groups (EventList), then the server's own events, each as a group of one. season dates the Challenger
     * World entries (null: the data's dates).
     */
    public static OutPacket list(ChallengerSeason season, List<EventListDataRecord> events) {
        return list(UnaryOperator.identity(), season, events);
    }

    /** The list as this character's world runs it: run-driven rows take their run's dates ({@link RunEntries}). */
    public static OutPacket list(Char chr, ChallengerSeason season, List<EventListDataRecord> events) {
        Instant now = Instant.now();
        return list(entry -> RunEntries.overlay(chr, entry, now), cat -> RunEntries.injected(chr, cat, now),
                season, events);
    }

    /** @param overlay each GMS entry as the list shows it (null: not listed) */
    public static OutPacket list(UnaryOperator<EventList.Entry> overlay, ChallengerSeason season,
                                List<EventListDataRecord> events) {
        return list(overlay, c -> List.of(), season, events);
    }

    /** @param overlay each GMS entry as the list shows it (null: not listed); {@code extra} adds dynamic entries per category */
    public static OutPacket list(UnaryOperator<EventList.Entry> overlay, IntFunction<List<EventList.Entry>> extra,
                                ChallengerSeason season, List<EventListDataRecord> events) {
        var out = new OutPacket(OutHeader.NEW_EVENT_LIST);
        out.encodeInt(EventList.groups().size() + events.size());
        EventList.encodeGroups(out, season, overlay, extra);
        for (var event : events) {
            group(out, event.id());
            entry(out, event.id(), event.title(), event.description(), date(event.startDate(), event.startTime()),
                    date(event.endDate(), event.endTime()), event.rewardItems() == null ? List.of() : event.rewardItems());
        }
        EventList.reset().encode(out);
        return out;
    }

    public static OutPacket invalidate() { return new OutPacket(OutHeader.UNK_372); }

    private static String date(int date, int time) {
        return date == 0 ? "" : String.format(Locale.ROOT, "%08d%04d", date, time / 100);
    }

    private static void group(OutPacket out, int id) {
        // 140ee4080: empty folder name flattens this single event into the Events tab.
        out.encodeString(""); out.encodeString(""); out.encodeString("");
        out.encodeByte(false); out.encodeInt(id); out.encodeInt(0); out.encodeInt(1);
    }

    private static void entry(OutPacket out, int groupId, String title, String description, String start, String end,
                              List<Integer> rewards) {
        // 140ee2310: strings, actions, cover flags, identifiers, visuals, conditions and rewards.
        out.encodeString(title); out.encodeString(description); out.encodeString("");
        out.encodeString(""); out.encodeString(start); out.encodeString(end); out.encodeString(start);
        out.encodeInt(0); out.encodeString(""); // beforeQuest action
        out.encodeInt(0); out.encodeString("");
        out.encodeByte(false); out.encodeByte(false); out.encodeByte(false);
        out.encodeInt(0); out.encodeInt(0); out.encodeInt(groupId); out.encodeInt(0);
        out.encodeString(""); out.encodeByte(false);
        out.encodeString("UI/UIEventList.img/icon/0"); out.encodeString(""); out.encodeString("");
        out.encodeInt(0); // no level restriction
        out.encodeInt(0); out.encodeInt(0); out.encodeInt(0); // job/rank/world filters
        emptyConditions(out);
        out.encodeInt(0); // state overrides; native default is Start (2)
        emptyConditions(out); // alert
        out.encodeInt(rewards.size()); rewards.forEach(out::encodeInt);
        out.encodeByte(false); out.encodeByte(false);
        out.encodeInt(0);
    }

    private static void emptyConditions(OutPacket out) {
        out.encodeInt(0); // 140edf3a0: terminating condition type
        out.encodeByte(false); // no expression tree
    }
}

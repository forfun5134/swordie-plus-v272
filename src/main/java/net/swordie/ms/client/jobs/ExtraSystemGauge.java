package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.WvsContext;

import java.util.ArrayList;
import java.util.List;

/** The client's three gauge slots (EXTRA_SYSTEM_RESULT type 49): Mo Xuan's arts fill them, and every class gets them cleared on each field entry. */
public final class ExtraSystemGauge {

    public static final int DURATION_MS = 3000;
    static final int SLOT_COUNT = 3;

    public record Message(int slot, int value, int durationMs, boolean on) {
    }

    private ExtraSystemGauge() {
    }

    /** Every slot cleared; the duration counts from the last gauge change. */
    public static List<Message> clearAll(int sinceChangeMs) {
        var messages = new ArrayList<Message>();
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            messages.add(new Message(slot, 0, DURATION_MS - sinceChangeMs, false));
        }
        return messages;
    }

    public static void write(Char chr, Message message) {
        chr.write(WvsContext.extraSystemGauge(message.slot(), message.value(), message.durationMs(), message.on(),
                chr.nextExtraSystemSeq()));
    }

    /** Every slot cleared and then type 48: GMS sends them on each field entry, the login included (393 of 393 in the v272 logs). */
    public static void sendCleared(Char chr) {
        clearAll(chr.getMsSinceGaugeChange()).forEach(message -> write(chr, message));
        chr.write(WvsContext.extraSystemGaugesCleared());
    }
}

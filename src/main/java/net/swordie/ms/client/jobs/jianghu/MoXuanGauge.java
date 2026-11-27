package net.swordie.ms.client.jobs.jianghu;

import net.swordie.ms.client.jobs.ExtraSystemGauge;
import net.swordie.ms.client.jobs.ExtraSystemGauge.Message;

import java.util.ArrayList;
import java.util.List;

/** What Mo Xuan's gauge slots show: the art stage in slot 0 and the Divine power in slot 2. */
final class MoXuanGauge {

    static final int ART_SLOT = 0;
    static final int DIVINE_SLOT = 2;
    static final int DURATION_MS = ExtraSystemGauge.DURATION_MS;

    static final int TIAN_STAGE = 110;
    static final int TIAN_STAGE_CHARGED = 111;
    static final int DI_STAGE = 210;
    static final int DI_STAGE_CHARGED = 211;

    private int artStage;
    private boolean divineShown;

    /** GMS sends either Tian stage after any attack, no pattern: about half of 127 were charged. */
    Message tian(boolean charged) {
        return art(charged ? TIAN_STAGE_CHARGED : TIAN_STAGE);
    }

    /** GMS sends either Di stage after a Di attack, no pattern, and the charged one after a Tian stage. */
    Message di(boolean charged) {
        boolean afterTian = artStage == TIAN_STAGE || artStage == TIAN_STAGE_CHARGED;
        return art(charged || afterTian ? DI_STAGE_CHARGED : DI_STAGE);
    }

    Message art(int stage) {
        artStage = stage;
        return new Message(ART_SLOT, stage, DURATION_MS, true);
    }

    /** The art slot as it stands when the character leaves the map. */
    List<Message> leave(int remainingMs) {
        var messages = new ArrayList<Message>();
        if (artStage != 0) {
            messages.add(new Message(ART_SLOT, artStage, Math.max(0, remainingMs), false));
        }
        artStage = 0;
        divineShown = false;
        return messages;
    }

    Message divine(int power) {
        divineShown = true;
        return new Message(DIVINE_SLOT, power, DURATION_MS, true);
    }

    /** The art slot ends with the stage's low digit; a charged stage keeps the full duration, the other ends just past it. */
    List<Message> end(int overshootMs) {
        var messages = new ArrayList<Message>();
        if (artStage != 0) {
            boolean charged = artStage % 10 == 1;
            messages.add(new Message(ART_SLOT, artStage % 10, charged ? DURATION_MS : -overshootMs, false));
        }
        if (divineShown) {
            messages.add(new Message(DIVINE_SLOT, 0, -overshootMs, false));
        }
        artStage = 0;
        divineShown = false;
        return messages;
    }
}

package net.swordie.ms.world.field.instance.instancehelper.quests;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;

import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/** Resi_23127_: survive the Park Corner, then hand the quest in normally. */
public class ProtectSurlInstanceHelper extends InstanceHelper {
    public static final int PARK_CORNER = 931000441;
    static final int NEGLECTED_PARK = 931000440;
    static final int QUEST = 23127;
    static final int HOLD_SECONDS = 70;

    private final LongSupplier nanoTime;
    private Char participant;
    private Quest attempt;
    private long deadline;
    private boolean interrupted;
    private boolean finished;

    public ProtectSurlInstanceHelper() {
        this(System::nanoTime);
    }

    ProtectSurlInstanceHelper(LongSupplier nanoTime) {
        this.nanoTime = nanoTime;
    }

    @Override
    public boolean usesField(int fieldId) {
        return fieldId == PARK_CORNER;
    }

    @Override
    public synchronized void setup(Instance instance) {
        participant = instance.getChr();
        attempt = participant == null ? null : participant.getQuestManager().getQuestById(QUEST);
        deadline = nanoTime.getAsLong() + TimeUnit.SECONDS.toNanos(HOLD_SECONDS);
        instance.setForcedReturn(NEGLECTED_PARK);
        instance.getField(PARK_CORNER).generateMobs(true);
        // One deadline owns both the visible clock and the return warp; no competing script callback.
        instance.setTimeout(HOLD_SECONDS);
    }

    @Override
    public synchronized void onChrDeath(Char chr) {
        if (chr == participant) interrupted = true;
    }

    @Override
    public synchronized void onLeave(Char chr, Field oldField, Field newField) {
        if (chr == participant) interrupted = true;
    }

    @Override
    public synchronized void onInstanceCleared(Instance instance) {
        if (finished) return;
        finished = true;
        Char chr = participant;
        // clear() also runs on logout, leaving, or failure: only a completed, living attempt earns kept.
        if (!interrupted && nanoTime.getAsLong() - deadline >= 0 && chr != null && chr.isOnline()
                && !chr.isDead() && chr.getInstance() == instance && chr.getFieldID() == PARK_CORNER
                && instance.getChars().contains(chr) && attempt != null
                && chr.getQuestManager().getQuestById(QUEST) == attempt
                && attempt.getStatus() == QuestStatus.Started) {
            attempt.setProperty("kept", "1");
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(attempt)));
        }
        super.onInstanceCleared(instance);
    }
}


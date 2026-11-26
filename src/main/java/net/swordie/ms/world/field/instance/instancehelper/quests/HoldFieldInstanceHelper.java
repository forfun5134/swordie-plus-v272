package net.swordie.ms.world.field.instance.instancehelper.quests;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;

import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/**
 * A quest whose Check.img end needs a field set "kept" (fieldset + fieldsetkeeptime): the player holds out in a solo
 * field for the keep time, then hands the quest in normally. The field's own mobs spawn; staying alive and in the field
 * until the clock runs out earns quest-ex "kept" = 1. Optionally a mob must survive too (the one being protected).
 */
public abstract class HoldFieldInstanceHelper extends InstanceHelper {
    private final int field;
    private final int forcedReturn;
    private final int questId;
    private final int holdSeconds;
    private final int protectedMob;
    private final LongSupplier nanoTime;
    private Char participant;
    private Quest attempt;
    private long deadline;
    private boolean interrupted;
    private boolean finished;

    /** @param protectedMob a mob whose death fails the attempt, 0 for none */
    protected HoldFieldInstanceHelper(int field, int forcedReturn, int questId, int holdSeconds, int protectedMob,
                                      LongSupplier nanoTime) {
        this.field = field;
        this.forcedReturn = forcedReturn;
        this.questId = questId;
        this.holdSeconds = holdSeconds;
        this.protectedMob = protectedMob;
        this.nanoTime = nanoTime;
    }

    @Override
    public boolean usesField(int fieldId) {
        return fieldId == field;
    }

    @Override
    public synchronized void setup(Instance instance) {
        participant = instance.getChr();
        attempt = participant == null ? null : participant.getQuestManager().getQuestById(questId);
        deadline = nanoTime.getAsLong() + TimeUnit.SECONDS.toNanos(holdSeconds);
        instance.setForcedReturn(forcedReturn);
        instance.getField(field).generateMobs(true);
        // One deadline owns both the visible clock and the return warp; no competing script callback.
        instance.setTimeout(holdSeconds);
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
    public synchronized void onMobDeath(Field f, Mob mob) {
        if (protectedMob != 0 && mob != null && mob.getTemplateId() == protectedMob && !interrupted) {
            interrupted = true;
            onProtectedMobLost(participant);
        }
    }

    /** The protected mob died: the attempt can't earn "kept" any more. */
    protected void onProtectedMobLost(Char chr) {
    }

    /** @return whether this attempt earned "kept" (it is set when the instance clears) */
    synchronized boolean isInterrupted() {
        return interrupted;
    }

    @Override
    public synchronized void onInstanceCleared(Instance instance) {
        if (finished) return;
        finished = true;
        Char chr = participant;
        // clear() also runs on logout, leaving, or failure: only a completed, living attempt earns kept.
        if (!interrupted && nanoTime.getAsLong() - deadline >= 0 && chr != null && chr.isOnline()
                && !chr.isDead() && chr.getInstance() == instance && chr.getFieldID() == field
                && instance.getChars().contains(chr) && attempt != null
                && chr.getQuestManager().getQuestById(questId) == attempt
                && attempt.getStatus() == QuestStatus.Started) {
            attempt.setProperty("kept", "1");
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(attempt)));
        }
        super.onInstanceCleared(instance);
    }
}

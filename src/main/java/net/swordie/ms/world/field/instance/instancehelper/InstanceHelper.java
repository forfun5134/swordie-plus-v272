package net.swordie.ms.world.field.instance.instancehelper;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.handlers.MobPatternHandler;
import net.swordie.ms.handlers.PatternHotfixHandler;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.DeathType;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.skill.MobSkill;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.world.field.instance.Instance;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledFuture;

/**
 * Created on 02/02/2022.
 *
 * @author Asura
 */
public class InstanceHelper extends InstanceEvents {
    private List<ScheduledFuture> timers = new ArrayList<>();

    private Instance instance;
    private int currentStage = 1; // stage should always start at 1

    private List<ScheduledFuture> getTimers() {
        return timers;
    }

    protected synchronized ScheduledFuture addTimer(ScheduledFuture sf) {
        getTimers().add(sf);
        return sf;
    }

    protected void stopTimers() {
        if (getTimers() == null) {
            return;
        }

        for (var timer : new ArrayList<>(getTimers())) {
            EventManager.stopTimer(timer);
        }
        getTimers().clear();
    }

    protected Instance getInstance() {
        return instance;
    }

    /** Also set by InstanceHelperFactory when it makes the helper, so events before setup see their instance. */
    void setInstance(Instance instance) {
        this.instance = instance;
    }

    /**
     * Whether this instance's own warps can go to the map. False: a warp there (a GM warp, a script) leaves the
     * instance. Default true, so helpers that don't list their maps keep making instance copies as before.
     */
    public boolean usesField(int fieldId) {
        return true;
    }

    /** Whether the instance's time limit shows as the boss fight clock (elapsed time) instead of a countdown. */
    public boolean usesElapsedClock() {
        return false;
    }

    /** False: the field draws its own timer, so the instance's time limit sends no clock. */
    public boolean showsClock() {
        return true;
    }

    protected int getCurrentStage() {
        return currentStage;
    }

    protected void setCurrentStage(int currentStage) {
        this.currentStage = currentStage;
    }

    protected void increaseStage() {
        increaseStage(1);
    }

    protected void increaseStage(int inc) {
        setCurrentStage(getCurrentStage() + inc);
    }

    protected int getNextStageDelay() {
        return 4000; // ms
    }

    protected Field getField() {
        return getInstance().getField(getInstance().getEnterFieldId());
    }

    /**
     * check that occurs after 'completeStage' and returns true if the instance has been finished and should be warped out.
     * @return
     */
    protected boolean finishedInstance() {
        return false;
    }

    /**
     * Will invoke 'startStage' after the specified delay.
     *
     * Perfect place to place effects that will happen before the actual stage starts
     */
    protected void startStagePreDelay() {
        addTimer(EventManager.addEvent(() -> startStage(), getNextStageDelay()));
    }

    /**
     * Starts the stage based on the current Stage
     */
    protected void startStage() {
        startStage(getCurrentStage());
    }

    /**
     * Starts the stage and prepares everything that has to be done for that stage
     * @param stageNumber
     */
    protected void startStage(int stageNumber) {

    }

    /**
     * Increases the stage and invokes the next stage. If instance has been finished will invoke 'completeInstance'
     */
    protected void completeStage() {
        increaseStage();
        if (finishedInstance()) {
            completeInstance();
        } else {
            startStagePreDelay();
        }
    }

    /**
     * The last stage has been completed and after the specified delay the instance will be cleared.
     *
     * Perfect place for effects such as congratulatory messages about completing the instance
     */
    protected void completeInstance() {
        addTimer(EventManager.addEvent(() -> clearInstance(), getNextStageDelay()));
    }

    /**
     * Clear instance by player actions (NOT TIMER)
     */
    protected void clearInstance() {
        clearInstance(true);
    }

    /**
     * Clear instance by Timer clearInstance = false
     * @param clearInstance
     */
    /**
     * Something a player does in this fight besides attacking (press the altar, sound a statue): where to stand and
     * what to do there. Bots follow it (JourneyBosses).
     *
     * @param x      where to stand
     * @param act    the action, done once the bot stands there (called again each tick while the hint lasts)
     * @param what   for the bot's log
     */
    public record BotHint(int x, int y, Runnable act, String what) {
    }

    /** @return what this character should do now besides attacking, or null */
    public BotHint botHint(net.swordie.ms.client.character.Char chr) {
        return null;
    }

    /** The part of a hit's damage that reaches the mob's HP (a shield in front of it takes the rest). */
    public long onMobHit(Mob mob, Char dealer, long damage) {
        return damage;
    }

    /** HP a mob in this instance actually lost to an attack. */
    public void onMobDamaged(net.swordie.ms.life.mob.Mob mob, net.swordie.ms.client.character.Char dealer, long damage) {
    }

    /** The map objects a pattern run acts on, sent with the run (none by default). */
    public MobPatternHandler.RunObjects patternObjects(Mob mob, PatternHotfixHandler.PatternInfo pattern) {
        return MobPatternHandler.RunObjects.NONE;
    }

    /** A mob of this instance is about to start a pattern the client asked for, before any of the run's packets. */
    public void onPatternStarting(Mob mob, PatternHotfixHandler.PatternInfo pattern) {
    }

    /** A mob of this instance started a pattern the client asked for (MOB_REQUEST use request). */
    public void onPatternStarted(Mob mob, PatternHotfixHandler.PatternInfo pattern) {
    }

    /** A mob of this instance started this skill (MobModule.doSkill). */
    public void onMobSkillStarted(Mob mob, MobSkill skill) {
    }

    /** A character in this instance moved (every USER_MOVE: keep it cheap). */
    public void onCharMove(Char chr) {
    }

    /** A character in this instance was hit by a mob skill the client draws itself (MobSkillModule.onMobSkillHit). */
    public void onChrHitByMobSkill(Char chr, Mob source, int skillId, int slv) {
    }

    public void clearInstance(boolean clearInstance) {
        stopTimers();
        if (clearInstance) {
            getInstance().clear();
        }
    }

    /** The death count every character starts with, shown with the instance's first map entry; 0 for none. */
    public int entryDeathCount() {
        return 0;
    }

    /**
     * Starts the instance and immediately invokes the startStage after the specified delay.
     * @param instance
     */
    public void setup(Instance instance) {
        setInstance(instance);
        startStagePreDelay();
    }

    /**
     * On MobDeath check might have to ignore a few mobs. Such as escort mobs.
     * They are placed here
     * @return list of all template Ids to be ignored
     */
    protected List<Integer> getIgnoredMobs() {
        return new ArrayList<>();
    }

    /**
     * Takes away a boss form that another form replaces. The client keeps a boss bar per template, so the old one is
     * emptied, and the old mob's burns and stats stop, so nothing damages it or shows its bar again.
     */
    protected static void removeReplacedForm(Field field, Mob mob, DeathType leaveType) {
        mob.setBroadcastLeaveField(true);
        field.removeLife(mob.getObjectId());
        mob.setHp(0);
        field.broadcastPacket(FieldPacket.fieldEffect(FieldEffect.mobHPTagFieldEffect(mob)));
        mob.getTemporaryStat().removeAllMobStats(false);
        field.broadcastPacket(MobPool.leaveField(mob.getObjectId(), leaveType));
        mob.clear();
    }
}

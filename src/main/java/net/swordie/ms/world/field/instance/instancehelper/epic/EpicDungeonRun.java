package net.swordie.ms.world.field.instance.instancehelper.epic;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;

/**
 * What a staged Epic Dungeon run (Angler Company, Nightmare Paradise) does the same way: the death count of a boss
 * stage, the portal to the next stage, a failed run (back to the entrance in story mode, else the save zone) and a
 * finished one (story quests done and out to the entrance, else the reward room and the clear window).
 */
public abstract class EpicDungeonRun extends InstanceHelper {

    private static final int CLEAR_WINDOW_DELAY_MS = 1500;
    private static final int FAIL_EXIT_DELAY_MS = 3000;

    private final EpicDungeon.Dungeon dungeon;
    private final int firstStoryQuest;

    protected boolean story;
    protected int stage; // 1-based, 0 = not started
    protected int deathsLeft;
    protected boolean cleared;
    protected boolean finished;

    protected EpicDungeonRun(EpicDungeon.Dungeon dungeon, int firstStoryQuest) {
        this.dungeon = dungeon;
        this.firstStoryQuest = firstStoryQuest;
    }

    /** @return the map of the stage after this one */
    protected abstract int nextStageField();

    protected Char chr() {
        return getInstance().getChr();
    }

    /** pt_edNext1 / pt_edNext2: on to the next stage once this one is cleared */
    public void nextStage(Char chr) {
        if (!cleared || finished) {
            chr.getScriptManager().progressMessageFont("Clear the stage first.");
            chr.dispose();
            return;
        }
        chr.warp(nextStageField());
    }

    protected void finish(Char chr) {
        if (chr.getInstance() != getInstance()) {
            return;
        }
        if (story) {
            var sm = chr.getScriptManager();
            for (int q = firstStoryQuest; q <= dungeon.storyQuest; q++) {
                if (!chr.getQuestManager().hasQuestCompleted(q)) {
                    sm.completeQuestNoRewards(q);
                }
            }
            getInstance().removeChar(chr, dungeon.entrance, 0, true, false);
        } else {
            getInstance().removeChar(chr, dungeon.rewardRoom, 0, true, false);
            // the clear reward window (Out 212); Selazar in the exit room opens it again
            EventManager.addEvent(() -> {
                if (chr.getFieldID() == dungeon.rewardRoom) {
                    EpicDungeon.openClearWindow(chr, dungeon);
                }
            }, CLEAR_WINDOW_DELAY_MS);
        }
    }

    protected void fail(String why) {
        if (finished || cleared) {
            return;
        }
        finished = true;
        Char chr = chr();
        if (chr == null || chr.getInstance() != getInstance()) {
            return;
        }
        chr.getScriptManager().progressMessageFont(why + (story ? "" : " Your progress up to the last cleared stage is kept."));
        addTimer(EventManager.addEvent(() -> {
            if (chr.getInstance() == getInstance()) {
                getInstance().removeChar(chr, story ? dungeon.entrance : dungeon.saveZone, 0, true, false);
            }
        }, FAIL_EXIT_DELAY_MS));
    }

    @Override
    public synchronized void onChrDeath(Char chr) {
        if (finished || stage == 0 || deathsLeft <= 0) {
            return;
        }
        deathsLeft = Math.max(0, deathsLeft - 1);
        chr.write(UserLocal.deathCountInfo2(chr.getId(), deathsLeft));
        if (deathsLeft == 0) {
            fail("You've fallen too many times.");
        }
    }
}

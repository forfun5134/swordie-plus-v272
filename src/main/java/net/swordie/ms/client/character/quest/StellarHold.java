package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.ClassQuestSetupModule;

import java.util.Set;

/**
 * Stellar Detectives chapters whose map script completes them. They are selfComplete with no requirements, so the
 * client asks to complete them the moment they start; the fights (It's Raining Frogs, Fending off the Frogpocalypse,
 * Too Many Turtles, Little Mutant Monster Turtles, The Tiger and the Dragon) would end mid-fight, and A Conspiracy,
 * Continued (no start script: the client accepts it and its scene starts half a second later) before its scene.
 * Their map scripts complete them at the end (completeQuestNoCheck, which doesn't come through here).
 */
public final class StellarHold {

    private static final Set<Integer> SCRIPT_COMPLETED = Set.of(59728, 59729, 59731, 59732, 59734, 59741);
    /** A Conspiracy, Continued: its accept hook (start_59741) plays the ending in this map, which completes it */
    static final int ENDING = 59741;
    static final int ENDING_MAP = 867111039;

    private StellarHold() {
    }

    /** @return whether the client's own complete request for this quest is ignored (its map script completes it) */
    public static boolean refusesClientComplete(int questId) {
        return SCRIPT_COMPLETED.contains(questId);
    }

    /**
     * @return whether the ending should be played again on login: A Conspiracy, Continued is still in progress (the
     * player left before its accept hook ran, so no scene ever opened) and the player is not in the ending's map (whose
     * enter script replays it). The client's complete request is ignored for it, so it would stay in progress.
     */
    static boolean replaysEndingOnLogin(boolean endingInProgress, int fieldId) {
        return endingInProgress && fieldId != ENDING_MAP;
    }

    /** After the character data on login: plays the ending again for a character who never saw it (see above). */
    public static void onLogin(Char chr) {
        QuestManager qm = chr.getQuestManager();
        if (qm != null && replaysEndingOnLogin(qm.hasQuestInProgress(ENDING), chr.getFieldID())) {
            ClassQuestSetupModule.onQuestAccepted(chr, ENDING);
        }
    }
}

package net.swordie.ms.client.character.quest;

import java.util.Set;
import java.util.function.Predicate;

/**
 * Stellar Detectives (59700 to 59757) is being scripted chapter by chapter from the GMS playthroughs. A chapter whose
 * start script (scripts/quest/q&lt;id&gt;s.py) isn't written yet would otherwise be accepted and complete with no story,
 * so it is held back: the client's start request is refused until the script exists. Quests a script starts itself
 * (sm.startQuest, e.g. 59719 from 59718's turn-in) don't go through the request and aren't affected.
 */
public final class StellarHold {

    public static final int FIRST = 59700;
    public static final int LAST = 59757;
    public static final String MESSAGE = "This Stellar Detectives chapter is still being written. Check back soon!";

    /**
     * The ISS Pillager fight chapters (It's Raining Frogs, Fending off the Frogpocalypse, Too Many Turtles, Little
     * Mutant Monster Turtles, The Tiger and the Dragon). They are selfComplete with no requirements, so the client asks
     * to complete them the moment they start, which showed the next chapter's book mid-fight. Their room scripts
     * complete them when the fight is won (completeQuestNoCheck, which doesn't come through here).
     */
    private static final Set<Integer> FIGHT_QUESTS = Set.of(59728, 59729, 59731, 59732, 59734);

    private StellarHold() {
    }

    /** @return whether a start request for this quest is refused, given which quest scripts exist */
    public static boolean isHeld(int questId, Predicate<String> scriptExists) {
        return questId >= FIRST && questId <= LAST && !scriptExists.test("q" + questId + "s");
    }

    /** @return whether the client's own complete request for this quest is ignored (a fight script completes it) */
    public static boolean refusesClientComplete(int questId) {
        return FIGHT_QUESTS.contains(questId);
    }
}

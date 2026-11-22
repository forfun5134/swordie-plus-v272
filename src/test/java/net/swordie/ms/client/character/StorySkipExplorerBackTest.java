package net.swordie.ms.client.character;

import org.junit.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * After the job story skip an Explorer picks a class card, then a job card, which has no back button: No on the
 * confirmation that follows goes back to the class card, so a wrong class no longer means quitting the game.
 */
public class StorySkipExplorerBackTest {

    private static final int WARRIOR_CARD = 1000;
    private static final int THIEF_CARD = 1003;
    private static final int FIRST_JOB_BUTTON = 1000;

    @Test
    public void noOnTheConfirmationGoesBackToTheClassCard() {
        Deque<Integer> classAnswers = new ArrayDeque<>(List.of(WARRIOR_CARD, THIEF_CARD));
        Deque<Boolean> confirmAnswers = new ArrayDeque<>(List.of(false, true));
        List<Integer> jobScreensShown = new ArrayList<>();
        List<Integer> confirmed = new ArrayList<>();

        int finalJob = StorySkipModule.pickExplorerJob(classAnswers::pop,
                screen -> {
                    jobScreensShown.add(screen[0]);
                    return screen[FIRST_JOB_BUTTON - 1000 + 1];
                },
                job -> {
                    confirmed.add(job);
                    return confirmAnswers.pop();
                });

        assertEquals(List.of(3, 6), jobScreensShown); // warrior job card, then (after No) the thief one
        assertEquals(List.of(112, 422), confirmed); // Hero declined, Night Lord kept
        assertEquals(422, finalJob);
    }

    @Test
    public void yesKeepsTheFirstPick() {
        Deque<Integer> classAnswers = new ArrayDeque<>(List.of(WARRIOR_CARD));
        int finalJob = StorySkipModule.pickExplorerJob(classAnswers::pop, screen -> screen[1], job -> true);
        assertEquals(112, finalJob);
    }
}

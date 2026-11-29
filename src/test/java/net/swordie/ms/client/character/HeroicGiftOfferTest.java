package net.swordie.ms.client.character;

import net.swordie.ms.client.character.HeroicGiftOffer.Claim;
import net.swordie.ms.client.character.HeroicGiftOffer.Progress;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The Heroic Gift Box offer and refusals, from an account's progress in its world. */
public class HeroicGiftOfferTest {
    private static final int CLAIMER = 53;
    private static final int NEWCOMER = 56;
    private static final int QUEST = HeroicGiftRewards.acquisitionQuestId();
    private static final List<HeroicGiftRewards.Stage> STAGES = HeroicGiftRewards.stages();
    private static final HeroicGiftRewards.Stage LAST = STAGES.getLast();

    /** The account's ledger after one character collected and used the first boxes. */
    private static Progress used(int stages, String name) {
        List<Claim> claims = new ArrayList<>();
        for (int stage = 1; stage <= stages; stage++) {
            claims.add(new Claim(stage, true, CLAIMER, name));
            claims.add(new Claim(stage, false, CLAIMER, name));
        }
        return new Progress(stages * 2, claims);
    }

    private static Char character() {
        Char chr = MockUtil.createChar();
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    private static int nextLevel(int usedStages) {
        return STAGES.get(usedStages).minimumLevel();
    }

    @Test
    public void anotherCharactersEarlierBoxesAreNamedWithTheNextLevel() {
        Progress p = used(3, "Arixal");

        assertEquals("This world's earlier Heroic boxes were claimed by Arixal. The next box opens at Lv. "
                + nextLevel(3) + ".", p.reason(NEWCOMER, nextLevel(3) - 1));
    }

    @Test
    public void theClaimerItselfIsOnlyToldTheNextLevel() {
        Progress p = used(3, "Arixal");

        assertEquals("The next Heroic box opens at Lv. " + nextLevel(3) + ".", p.reason(CLAIMER, nextLevel(3) - 1));
        assertNull(p.reason(CLAIMER, nextLevel(3)));
    }

    @Test
    public void aDeletedClaimerIsNotNamed() {
        Progress p = used(1, null);

        assertTrue(p.reason(NEWCOMER, 1), p.reason(NEWCOMER, 1).startsWith(
                "This world's earlier Heroic boxes were claimed by a deleted character."));
    }

    @Test
    public void aCollectedBoxHasToBeOpenedFirst() {
        Progress p = new Progress(1, List.of(new Claim(1, true, CLAIMER, "Arixal")));

        assertEquals("Arixal collected Heroic Gift Box <Stage 1>: open it first.", p.reason(NEWCOMER, LAST.minimumLevel()));
        assertEquals("Open your Heroic Gift Box <Stage 1> first.", p.reason(CLAIMER, LAST.minimumLevel()));
        assertFalse(p.offers(LAST.minimumLevel()));
    }

    @Test
    public void everyBoxClaimedNamesWhoClaimedThem() {
        Progress p = used(STAGES.size(), "Arixal");

        assertEquals("This world's Heroic boxes were all claimed by Arixal.", p.reason(NEWCOMER, LAST.minimumLevel()));
        assertFalse(p.offers(LAST.minimumLevel()));
    }

    @Test
    public void theOfferFollowsTheNextStagesLevel() {
        assertTrue(Progress.NONE.offers(1));
        assertFalse(used(3, "Arixal").offers(nextLevel(3) - 1));
        assertTrue(used(3, "Arixal").offers(nextLevel(3)));
    }

    @Test
    public void aCharacterThatCantTakeTheNextBoxHasTheQuestCompletedAndGetsItBack() {
        GameDataAssume.wz();
        Char chr = character();
        chr.setId(NEWCOMER);
        chr.getAvatarData().getCharacterStat().setLevel(nextLevel(3) - 1);

        HeroicGiftOffer.apply(chr, used(3, "Arixal"));

        Quest quest = chr.getQuestManager().getQuestById(QUEST);
        assertEquals(QuestStatus.Completed, quest.getStatus());

        chr.getAvatarData().getCharacterStat().setLevel(nextLevel(3));
        HeroicGiftOffer.apply(chr, used(3, "Arixal"));

        assertNull(chr.getQuestManager().getQuestById(QUEST));
    }

    @Test
    public void anAccountWithoutProgressKeepsItsOffer() {
        Char chr = character();
        chr.getAvatarData().getCharacterStat().setLevel(1);

        HeroicGiftOffer.apply(chr, Progress.NONE);

        assertNull(chr.getQuestManager().getQuestById(QUEST));
    }

    @Test
    public void aCollectedButUnopenedRecordIsHiddenUntilTheBoxIsUsed() {
        Char chr = character();
        chr.setId(CLAIMER);
        chr.getAvatarData().getCharacterStat().setLevel(LAST.minimumLevel());
        Quest collected = new Quest(QUEST, QuestStatus.NotStarted);
        collected.setQrValue("1");
        chr.getQuestManager().getQuests().put(QUEST, collected);

        HeroicGiftOffer.apply(chr, new Progress(1, List.of(new Claim(1, true, CLAIMER, "Arixal"))));

        assertEquals(QuestStatus.Completed, chr.getQuestManager().getQuestById(QUEST).getStatus());
    }
}

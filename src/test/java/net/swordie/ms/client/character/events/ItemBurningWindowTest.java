package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.challenger.ItemBurningPlus;
import net.swordie.ms.client.character.events.EventBossEncounters.Encounter;
import net.swordie.ms.client.character.events.ItemBurningMissions.Target;
import net.swordie.ms.client.character.events.ItemBurningWindow.Quests;
import net.swordie.ms.client.character.events.ItemBurningWindow.View;
import net.swordie.ms.connection.packet.ItemBurningPlusPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.world.events.BurningEventTestProfile;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

/** What the client's Item Burning Plus window (UIMake 1740) is told: the shipped profile's stage quests and its ids. */
public class ItemBurningWindowTest {
    private static final int RECORD = 102705;
    private static final int FIRST_LEVEL_QUEST = 102707;
    private static final int FIRST_BOSS_QUEST = 102715;
    private static final int FIRST_CREST_QUEST = 102790;
    private static final int STAGES = 8;
    private static final int CREST_STAGES = 4;

    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private final BurningEventData shipped = BurningEventData.load();

    @Test
    public void theShippedProfileNamesTheWindowsRecordAndEveryStagesQuests() {
        Quests quests = ItemBurningWindow.quests(shipped).orElseThrow();
        assertEquals(RECORD, quests.record());
        assertEquals(STAGES, quests.level().size());
        assertEquals(STAGES, quests.boss().size());
        assertEquals(CREST_STAGES, quests.crest().size());
        assertEquals(FIRST_LEVEL_QUEST, (int) quests.level().get(0));
        assertEquals(FIRST_BOSS_QUEST, (int) quests.boss().get(0));
        assertEquals(FIRST_CREST_QUEST, (int) quests.crest().get(0));
    }

    private final List<Target> targets = ItemBurningMissions.targets(shipped);

    private View view(int level, List<Encounter> proofs, int claimed, int crests) {
        return ItemBurningWindow.view(targets, ItemBurningWindow.quests(shipped).orElseThrow(), level, proofs,
                claimed, crests);
    }

    private Encounter clear(int stage) {
        Target t = targets.get(stage);
        return new Encounter(t.boss(), t.difficulty());
    }

    @Test
    public void everyStageHasItsQuestsAndTheCrestQuestsAreTheStagesThatSpendCrests() {
        assertEquals(STAGES, targets.size());
        assertEquals(CREST_STAGES, targets.stream().filter(t -> t.crests() > 0).count());
    }

    @Test
    public void aProfileNamingFewerQuestsThanItsStagesGivesNoWindow() throws Exception {
        Path dir = folder.getRoot().toPath();
        BurningEventTestProfile.writeForMissions(dir, false);
        Path rules = dir.resolve(BurningEventData.PROFILE_ID + "-rules.tsv");
        Files.writeString(rules, Files.readString(rules) + String.join("\n",
                ItemBurningWindow.RECORD_RULE + "\t" + RECORD + "\tRESOLVED\tI-02",
                ItemBurningWindow.LEVEL_QUESTS_RULE + "\t102707-102713\tRESOLVED\tI-02",
                ItemBurningWindow.BOSS_QUESTS_RULE + "\t102715-102722\tRESOLVED\tI-02") + "\n");
        BurningEventData shortOfQuests = BurningEventData.read(dir, BurningEventData.PROFILE_ID);

        assertEquals(STAGES, ItemBurningMissions.targets(shortOfQuests).size());
        assertTrue("seven level quests for eight stages", ItemBurningWindow.quests(shortOfQuests).isEmpty());
    }

    @Test
    public void aNewParticipantStandsOnTheFirstStageWithOnlyItsLevelTicked() {
        View v = view(targets.get(0).level(), List.of(), 0, 0);
        assertEquals(Map.of(ItemBurningWindow.STARTED, "1", ItemBurningWindow.STEP, "0"), v.record());
        assertEquals(Set.of(FIRST_LEVEL_QUEST), v.done());
    }

    @Test
    public void aSoloClearTicksItsStagesBossAndALowerLevelTicksNothing() {
        View v = view(targets.get(0).level() - 1, List.of(clear(0)), 0, 0);
        assertEquals(Set.of(FIRST_BOSS_QUEST), v.done());
    }

    @Test
    public void aReceivedStageIsMarkedAndFullyTickedAndTheNextBecomesCurrent() {
        View v = view(targets.get(0).level(), List.of(clear(0)), 1, 0);
        assertEquals("1", v.record().get(ItemBurningWindow.RECEIVED + 0));
        assertNull(v.record().get(ItemBurningWindow.RECEIVED + 1));
        assertEquals("1", v.record().get(ItemBurningWindow.STEP));
        assertEquals(Set.of(FIRST_LEVEL_QUEST, FIRST_BOSS_QUEST), v.done());
    }

    @Test
    public void aCrestStageTicksItsCrestQuestOnlyWithEnoughCrests() {
        int stage = STAGES - CREST_STAGES;
        Target t = targets.get(stage);
        assertFalse(view(t.level(), List.of(), stage, t.crests() - 1).done().contains(FIRST_CREST_QUEST));
        assertTrue(view(t.level(), List.of(), stage, t.crests()).done().contains(FIRST_CREST_QUEST));
        assertTrue("spent crests still show a received stage ticked",
                view(t.level(), List.of(), stage + 1, 0).done().contains(FIRST_CREST_QUEST));
    }

    @Test
    public void afterTheLastStageTheStepStaysOnItAndEveryStageIsReceived() {
        View v = view(targets.get(STAGES - 1).level(), List.of(), STAGES, 0);
        assertEquals(Integer.toString(STAGES - 1), v.record().get(ItemBurningWindow.STEP));
        for (int stage = 0; stage < STAGES; stage++) {
            assertEquals("1", v.record().get(ItemBurningWindow.RECEIVED + stage));
        }
        assertEquals(STAGES + STAGES + CREST_STAGES, v.done().size());
    }

    @Test
    public void theWindowHasItsOwnListenerAndOpenRequest() {
        assertEquals(1740, ItemBurningWindow.UI);
        assertEquals(0, ItemBurningWindow.LISTENER);
        assertEquals(119, ItemBurningWindow.RUN_SCRIPT_STAGES);
        assertNotEquals("window 1798 listens on its own key", ItemBurningWindow.LISTENER,
                ItemBurningPlus.LISTENER);
    }

    @Test
    public void theStageButtonsAreDecodedByGroupAndStage() {
        assertEquals(ItemBurningWindow.Button.ABLE, ItemBurningWindow.button(2003).orElseThrow().kind());
        assertEquals(3, ItemBurningWindow.button(2003).orElseThrow().stage());
        assertEquals(ItemBurningWindow.Button.PROGRESS, ItemBurningWindow.button(2017).orElseThrow().kind());
        assertEquals(ItemBurningWindow.Button.COMPLETE, ItemBurningWindow.button(2020).orElseThrow().kind());
        assertEquals(ItemBurningWindow.Button.PREVIOUS, ItemBurningWindow.button(2035).orElseThrow().kind());
        assertTrue(ItemBurningWindow.button(1999).isEmpty());
        assertTrue(ItemBurningWindow.button(2040).isEmpty());
    }

    @Test
    public void otherWindowsAreNotTheItemBurningWindows() {
        assertFalse(ItemBurningWindow.onButton(null, 1798, 2000));
        assertFalse(ItemBurningWindow.onButton(null, 1346, 2000));
    }

    @Test
    public void theResetPacketIsOnlyTheListenerKey() {
        assertEquals(OutHeader.ITEM_BURNING_PLUS_RESET.getValue(),
                Short.toUnsignedInt(ByteBuffer.wrap(ItemBurningPlusPacket.reset(0).getData())
                        .order(ByteOrder.LITTLE_ENDIAN).getShort()));
    }
}

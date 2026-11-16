package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestMapTags;
import net.swordie.ms.connection.OutPacket;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.List;

/** The quest-named map tags the server shows while their quest is in progress (resources/data/quest-map-tags.tsv). */
public class QuestMapTagsGoldenTest {

    private static final int LAB_AREA_B1 = 261020200;
    private static final int LIFE_ALCHEMY = 3314;
    private static final int MISSING_ALCHEMIST_HOME = 261000001;
    private static final int WEBS = 3311;
    private static final int PICTURE_FRAME = 3322;
    private static final int MAPLE_TREE_HILL = 10000;
    private static final int SUGAR_THE_MIGHTY = 36302;
    private static final int SIX_PATH_CROSSWAY = 104020000;
    private static final int RONDOS_HAT = 36326;

    /** Night Walker 3.txt 17:16:43.363 (shown, 3314 in progress) and 17:20:11.415 (hidden after it was completed). */
    private static final String Q3314_SHOWN = "81 00 01 0500 7133333134 01 00000000 00000000";
    private static final String Q3314_HIDDEN = "81 00 01 0500 7133333134 00 00000000 00000000";

    private static Char chrIn(int fieldId, int... questsInProgress) {
        Char chr = Mockito.mock(Char.class);
        Mockito.when(chr.getFieldID()).thenReturn(fieldId);
        for (int quest : questsInProgress) {
            Mockito.when(chr.hasQuestInProgress(quest)).thenReturn(true);
        }
        return chr;
    }

    private static List<OutPacket> sent(Char chr, int times) {
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        Mockito.verify(chr, Mockito.times(times)).write(sent.capture());
        return sent.getAllValues();
    }

    @Test
    public void enteringWithTheQuestInProgressShowsItsTagAsOnGms() {
        Char chr = chrIn(LAB_AREA_B1, LIFE_ALCHEMY);
        QuestMapTags.onEnter(chr);
        PacketBytes.assertBytes(Q3314_SHOWN, sent(chr, 1).get(0));
    }

    @Test
    public void enteringAfterTheQuestIsDoneHidesItsTagAsOnGms() {
        Char chr = chrIn(LAB_AREA_B1);
        QuestMapTags.onEnter(chr);
        PacketBytes.assertBytes(Q3314_HIDDEN, sent(chr, 1).get(0));
    }

    @Test
    public void completingTheQuestOnItsMapHidesTheTag() {
        Char chr = chrIn(LAB_AREA_B1, LIFE_ALCHEMY);
        QuestMapTags.onEnter(chr);
        Mockito.when(chr.hasQuestInProgress(LIFE_ALCHEMY)).thenReturn(false);
        QuestMapTags.onQuestChanged(chr, LIFE_ALCHEMY);
        List<OutPacket> packets = sent(chr, 2);
        PacketBytes.assertBytes(Q3314_SHOWN, packets.get(0));
        PacketBytes.assertBytes(Q3314_HIDDEN, packets.get(1));
    }

    /** Night Walker 3.txt 17:32:56.563: the three web tags shown and the picture frame hidden, one packet each. */
    @Test
    public void everyQuestTagOfTheMapGoesOutOnEntryShownOrHidden() {
        Char chr = chrIn(MISSING_ALCHEMIST_HOME, WEBS);
        QuestMapTags.onEnter(chr);
        List<OutPacket> packets = sent(chr, 4);
        PacketBytes.assertBytes("81 00 01 0700 71333331315F61 01 00000000 00000000", packets.get(0));
        PacketBytes.assertBytes("81 00 01 0700 71333331315F62 01 00000000 00000000", packets.get(1));
        PacketBytes.assertBytes("81 00 01 0700 71333331315F63 01 00000000 00000000", packets.get(2));
        PacketBytes.assertBytes("81 00 01 0500 7133333232 00 00000000 00000000", packets.get(3));
    }

    @Test
    public void anotherQuestChangingLeavesTheTagsAlone() {
        Char chr = chrIn(MISSING_ALCHEMIST_HOME, WEBS);
        QuestMapTags.onQuestChanged(chr, LIFE_ALCHEMY);
        Mockito.verify(chr, Mockito.never()).write(Mockito.any(OutPacket.class));
        QuestMapTags.onQuestChanged(chr, PICTURE_FRAME);
        PacketBytes.assertBytes("81 00 01 0500 7133333232 00 00000000 00000000", sent(chr, 1).get(0));
    }

    /**
     * Quest 36302 names q36302 in QuestInfo/showLayerTag: the client shows its arrows and key hints on Maple Tree Hill
     * by itself, and GMS sends no tag on entry or completion (2026-11-07 083730 8585-63368.txt 08:40:17.319).
     */
    @Test
    public void mapleTreeHillHintsAreLeftToTheClient() {
        Char chr = chrIn(MAPLE_TREE_HILL, SUGAR_THE_MIGHTY);
        QuestMapTags.onEnter(chr);
        QuestMapTags.onQuestChanged(chr, SUGAR_THE_MIGHTY);
        Mockito.verify(chr, Mockito.never()).write(Mockito.any(OutPacket.class));
    }

    /** Tag 2618 on Six Path Crossway is quest 2618's showLayerTag: the client's, not Rondo's Hat's. */
    @Test
    public void sixPathCrosswayTagsAreLeftToTheClient() {
        Char chr = chrIn(SIX_PATH_CROSSWAY, RONDOS_HAT);
        QuestMapTags.onEnter(chr);
        QuestMapTags.onQuestChanged(chr, RONDOS_HAT);
        Mockito.verify(chr, Mockito.never()).write(Mockito.any(OutPacket.class));
    }
}

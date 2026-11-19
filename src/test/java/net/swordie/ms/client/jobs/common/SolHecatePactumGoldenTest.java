package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.QuestData;
import org.junit.After;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** HEXA_SOL_HECATE_PACTUM_REQUEST (In 1146) and the skill command record GMS answers with. */
public class SolHecatePactumGoldenTest {

    /** GMS Mushroom Shrine Tales.txt 12:19:30.174: value 42001003, slot 2 (272 0x1425fe9b0 writes the same two ints). */
    private static final String GMS_REQUEST = "6BE28002" + "02000000";
    /** GMS Mushroom Shrine Tales.txt 12:19:30.211, the only answer: MESSAGE 13, record 21770, "500001009_2=42001003". */
    private static final String GMS_ANSWER = "0D" + "0A550000" + "1400" + "3530303030313030395F323D3432303031303033";
    /** GMS v272 friend-lethe 2026-11-11 1621 Channel 1 (2).txt 16:21:42.582, SET_FIELD: this character's record 21770. */
    private static final String GMS_V272_RECORD = "500001000=500001002;sw0=0;500001009_2=181121042";
    private static final String SLOT_1_REQUEST = "6BE28002" + "01000000";

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);

    public SolHecatePactumGoldenTest() {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
    }

    @After
    public void restore() {
        questData.close();
    }

    private static Char sixthJobChar(boolean hasSolHecate) {
        Char chr = mock(Char.class, RETURNS_DEEP_STUBS);
        when(chr.hasSkill(anyInt())).thenReturn(true);
        when(chr.hasSkill(HexaSkillHandler.SOL_HECATE)).thenReturn(hasSolHecate);
        when(chr.getQuestManager()).thenReturn(new QuestManager(chr));
        return chr;
    }

    private static List<OutPacket> sent(Char chr) {
        ArgumentCaptor<OutPacket> out = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeastOnce()).write(out.capture());
        return out.getAllValues();
    }

    private static String body(OutPacket packet) {
        byte[] data = packet.getData();
        StringBuilder sb = new StringBuilder();
        for (int i = Short.BYTES; i < data.length; i++) {
            sb.append(String.format("%02X", data[i]));
        }
        return sb.toString();
    }

    private static byte[] bytes(String hex) {
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    private static Set<String> pairs(String record) {
        return new HashSet<>(Arrays.asList(record.split(";")));
    }

    @Test
    public void aFirstBindingIsAnsweredWithTheRecordAloneAsGmsSendsIt() {
        Char chr = sixthJobChar(true);
        HexaSkillHandler.handleSolHecatePactumRequest(chr, new InPacket(bytes(GMS_REQUEST)));
        List<OutPacket> sent = sent(chr);
        assertEquals(1, sent.size());
        assertEquals(GMS_ANSWER, body(sent.get(0)));
        assertEquals("500001009_2=42001003",
                chr.getQuestManager().getQuestById(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID).getQRValue());
    }

    @Test
    public void aBindingOnARecordLoadedFromTheDatabaseKeepsItsOtherKeys() {
        Char chr = sixthJobChar(true);
        Quest loaded = new Quest(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID, QuestStatus.Started);
        loaded.setQrValue(GMS_V272_RECORD);
        chr.getQuestManager().getQuests().put(loaded.getQRKey(), loaded);

        HexaSkillHandler.handleSolHecatePactumRequest(chr, new InPacket(bytes(SLOT_1_REQUEST)));

        Set<String> expected = pairs(GMS_V272_RECORD);
        expected.add("500001009_1=42001003");
        assertEquals(expected, pairs(loaded.getQRValue()));
        String answer = body(sent(chr).get(0));
        assertEquals(expected, pairs(new String(bytes(answer.substring(14)))));
    }

    @Test
    public void withoutSolHecateNothingIsKept() {
        Char chr = sixthJobChar(false);
        HexaSkillHandler.handleSolHecatePactumRequest(chr, new InPacket(bytes(GMS_REQUEST)));
        assertNull(chr.getQuestManager().getQuestById(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID));
    }
}

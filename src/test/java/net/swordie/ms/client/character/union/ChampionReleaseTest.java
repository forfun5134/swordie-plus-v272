package net.swordie.ms.client.character.union;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.DatabaseException;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Releasing a Legion Champion. The 272 client sends UNION_CHAMPION_REQUEST (sender 0x141a44110: int 1, byte slot,
 * byte n, n x (byte has, [long])) only when the slot's cid is the logged-in character (0x1410c7d80, code 7 =
 * SID_UNION_CHAMPION_UNREGISTER_ALERT_NOTCURRENTCHAR otherwise) and reads UNION_CHAMPION_RESULT type 1 as one int code
 * (reader 0x142b32c40).
 */
public class ChampionReleaseTest {

    private static final AtomicInteger ACCOUNTS = new AtomicInteger(940_001);
    private static final int A = 2, B = 1;

    private MockedStatic<DatabaseManager> db;
    private MockedStatic<EtcData> etc;
    private int accId;
    private Account acc;
    private Char first;
    private Char second;
    private ScriptManagerImpl firstScripts;
    private Skill firstAllStat, firstAtt, secondAllStat, secondAtt;

    @Before
    public void setup() {
        db = mockStatic(DatabaseManager.class);
        etc = mockStatic(EtcData.class);
        etc.when(EtcData::getChampionSlotUnlockGrades).thenReturn(List.of(0, 0, A, A, A, 3));
        accId = ACCOUNTS.getAndIncrement();
        List<Map<String, Object>> rows = new ArrayList<>();
        rows.add(Map.of("s", 0, "c", 101, "r", A, "t", 1_700_000_000_000L));
        rows.add(Map.of("s", 1, "c", 102, "r", B, "t", 1_700_000_100_000L));
        db.when(() -> DatabaseManager.queryRows(anyString(), any())).thenReturn(rows);

        acc = mock(Account.class);
        when(acc.getId()).thenReturn(accId);
        when(acc.getCompletedAccountQuests()).thenReturn(new HashSet<>(Set.of(ChampionModule.PATH_QUEST)));
        firstScripts = mock(ScriptManagerImpl.class);
        firstAllStat = skill(2);
        firstAtt = skill(1);
        first = champion(101, firstScripts, firstAllStat, firstAtt);
        secondAllStat = skill(2);
        secondAtt = skill(1);
        second = champion(102, mock(ScriptManagerImpl.class), secondAllStat, secondAtt);
        Set<Char> chars = new LinkedHashSet<>(List.of(first, second));
        when(acc.getCharacters()).thenReturn(chars);
        when(acc.getCharById(anyInt())).thenAnswer(i -> Util.findWithPred(chars,
                c -> c.getId() == (int) i.getArgument(0)));
    }

    @After
    public void close() {
        etc.close();
        db.close();
    }

    @Test
    public void theChampionReleasesItselfAndTheInsigniaFollow() {
        ChampionModule.handleRequest(first, release(0));

        db.verify(() -> DatabaseManager.executeQuery(startsWith("DELETE FROM union_champions"), eq(accId), eq(0)));
        assertBytes("6A02 01000000 00000000", result(first));
        assertNull(ChampionModule.getSlots(acc)[0]);
        verify(firstScripts).setQRValue(ChampionModule.SLOT_QUEST_BASE, "cid", "0");
        verify(firstScripts).setQRValue(ChampionModule.SLOT_QUEST_BASE, "rank", "-1");
        verify(firstScripts).setQRValue(ChampionModule.TRIAL_RECORD, "isChampion", "0");
        verify(first).removeSkillAndSendPacket(ChampionInsignia.FIRST_SKILL);
        verify(first).removeSkillAndSendPacket(ChampionInsignia.FIRST_SKILL + 1);
        verify(secondAllStat).setCurrentLevel(1);
        verify(second).removeSkillAndSendPacket(ChampionInsignia.FIRST_SKILL + 1);
    }

    @Test
    public void theReleaseHoldsAtTheNextLogin() {
        ChampionModule.handleRequest(first, release(0));
        reset(firstScripts);

        ChampionModule.sendRecords(first);

        verify(firstScripts).setQRValue(ChampionModule.SLOT_QUEST_BASE, "cid", "0");
        verify(firstScripts).setQRValue(ChampionModule.SLOT_QUEST_BASE + 1, "cid", "102");
        verify(firstScripts).setQRValue(ChampionModule.TRIAL_RECORD, "isChampion", "0");
        assertEquals(-1, ChampionModule.getSlotOf(first));
    }

    @Test
    public void anotherCharacterIsRefusedAsTheClientDoes() {
        ChampionModule.handleRequest(second, release(0));

        assertBytes("6A02 01000000 07000000", result(second));
        db.verify(() -> DatabaseManager.executeQuery(anyString(), any(), any()), never());
        assertEquals(0, ChampionModule.getSlotOf(first));
    }

    @Test
    public void aRefusedDeleteKeepsTheChampion() {
        db.when(() -> DatabaseManager.executeQuery(anyString(), any(), any()))
                .thenThrow(new DatabaseException("query failed"));

        ChampionModule.handleRequest(first, release(0));

        assertBytes("6A02 01000000 63000000", result(first));
        assertEquals(0, ChampionModule.getSlotOf(first));
        verify(first, never()).removeSkillAndSendPacket(anyInt());
    }

    private static InPacket release(int slot) {
        return new InPacket(new byte[]{
                1, 0, 0, 0, (byte) slot,
                2,
                1, 0x10, 0x27, 0, 0, 0, 0, 0, 0,
                1, 0x20, 0x4E, 0, 0, 0, 0, 0, 0});
    }

    private Char champion(int id, ScriptManagerImpl scripts, Skill allStat, Skill att) {
        Char chr = mock(Char.class);
        QuestManager quests = mock(QuestManager.class);
        when(quests.hasQuestCompleted(ChampionModule.PATH_QUEST)).thenReturn(true);
        when(chr.getId()).thenReturn(id);
        when(chr.getAccount()).thenReturn(acc);
        when(chr.getQuestManager()).thenReturn(quests);
        when(chr.getScriptManager()).thenReturn(scripts);
        when(chr.getClient()).thenReturn(mock(Client.class));
        when(chr.getField()).thenReturn(mock(Field.class));
        when(chr.getSkill(ChampionInsignia.FIRST_SKILL)).thenReturn(allStat);
        when(chr.getSkill(ChampionInsignia.FIRST_SKILL + 1)).thenReturn(att);
        return chr;
    }

    private static Skill skill(int level) {
        Skill skill = mock(Skill.class);
        when(skill.getCurrentLevel()).thenReturn(level);
        return skill;
    }

    private static OutPacket result(Char chr) {
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeastOnce()).write(sent.capture());
        return sent.getAllValues().stream().filter(p -> p.getHeader() == OutHeader.UNION_CHAMPION_RESULT.getValue())
                .findFirst().orElseThrow();
    }
}

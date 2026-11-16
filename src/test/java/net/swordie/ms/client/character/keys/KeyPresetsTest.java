package net.swordie.ms.client.character.keys;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.QuestStatus;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Each key preset keeps its own map; the Custom layout lives in its world-share records. */
public class KeyPresetsTest {

    @Test
    public void eachPresetGetsItsOwnMap() {
        Char chr = mock(Char.class, CALLS_REAL_METHODS);
        chr.setFuncKeyMap(new ArrayList<>(List.of(new FuncKeyMap(true))));
        FuncKeyMap third = KeyPresets.map(chr, 2);
        Assert.assertEquals(3, chr.getFuncKeyMap().size());
        Assert.assertSame(third, chr.getFuncKeyMap().get(2));
        Assert.assertNotSame(chr.getFuncKeyMap().get(0), third);
        Assert.assertNull(KeyPresets.map(chr, KeyPresets.COUNT));
        Assert.assertNull(KeyPresets.map(chr, -1));
    }

    @Test
    public void customSaveWritesTheKeyRecord() {
        Char chr = charWith(1, record(532, ""), record(533, ""));
        Map<Integer, Quest> changed = new LinkedHashMap<>();
        CustomKeyRecords.setKey(chr, changed, 43, FuncKeyRules.TYPE_MENU, 9);
        CustomKeyRecords.setKey(chr, changed, 88, FuncKeyRules.TYPE_MENU, 2);
        CustomKeyRecords.setKey(chr, changed, CustomKeyRecords.KEYS, FuncKeyRules.TYPE_MENU, 9); // out of range: ignored
        Assert.assertEquals(Set.of(532), changed.keySet());
        Assert.assertEquals("9", changed.get(532).getProperty("43"));
        Assert.assertEquals("2", changed.get(532).getProperty("88"));
    }

    @Test
    public void keysSplitOverOlderRecordsMoveIntoTheKeyRecord() {
        Char chr = charWith(1, record(532, "1=46;"), record(533, "43=9;"), record(535, "88=2;"));
        Map<Integer, Quest> changed = new LinkedHashMap<>();
        CustomKeyRecords.setKey(chr, changed, 22, FuncKeyRules.TYPE_MENU, 0);
        Assert.assertEquals("46", changed.get(532).getProperty("1"));
        Assert.assertEquals("9", changed.get(532).getProperty("43"));
        Assert.assertEquals("2", changed.get(532).getProperty("88"));
        Assert.assertEquals("0", changed.get(532).getProperty("22"));
        Assert.assertEquals("", changed.get(533).getQRValue());
        Assert.assertEquals("", changed.get(535).getQRValue());
    }

    @Test
    public void aSavedCustomReachesTheAccountsOtherCharacters() {
        Char chr = charWith(1, record(532, "1=46;22=0;"), record(537, "0=42;"));
        Char stale = charWith(2, record(532, "1=10;"), record(533, "43=9;"), record(537, ""));
        List<Quest> copied = CustomKeyRecords.copy(chr.getQuestManager(), stale.getQuestManager());
        Assert.assertEquals(3, copied.size());
        Assert.assertEquals("1=46;22=0;", stale.getQuestManager().getQuestById(532).getQRValue());
        Assert.assertEquals("", stale.getQuestManager().getQuestById(533).getQRValue());
        Assert.assertEquals("0=42;", stale.getQuestManager().getQuestById(537).getQRValue());
        Assert.assertTrue(CustomKeyRecords.copy(chr.getQuestManager(), stale.getQuestManager()).isEmpty());
    }

    @Test
    public void anEmptiedCustomKeyIsTakenOut() {
        // 22 (U) holds Equipment (menu 0); emptied, it must not stay as 22=0, which the client reads as Equipment
        Char chr = charWith(1, record(532, "1=46;22=0;"));
        Map<Integer, Quest> changed = new LinkedHashMap<>();
        CustomKeyRecords.setKey(chr, changed, 22, FuncKeyRules.TYPE_NONE, 0);
        CustomKeyRecords.setKey(chr, changed, 21, FuncKeyRules.TYPE_NONE, 0); // already empty: nothing to take out
        Assert.assertEquals("1=46", changed.get(532).getQRValue());
        CustomKeyRecords.setKey(chr, changed, 21, FuncKeyRules.TYPE_MENU, 0); // Equipment on Y
        Assert.assertEquals("0", changed.get(532).getProperty("21"));
    }

    @Test
    public void aCharacterWithoutCustomStartsFromTheAccount() {
        Char chr = charWith(1, record(532, ""));
        Char other = charWith(2, record(532, "1=46;"));
        Account account = mock(Account.class);
        when(account.getCharacters()).thenReturn(new LinkedHashSet<>(List.of(chr, other)));
        when(chr.getAccount()).thenReturn(account);

        List<Quest> records = CustomKeyRecords.forWorldShare(chr);
        Assert.assertEquals(1, records.size());
        Assert.assertEquals("1=46;", records.get(0).getQRValue());
    }

    @Test
    public void aCharacterKeepsItsOwnCustom() {
        Char chr = charWith(1, record(532, "1=10;"));
        Char other = charWith(2, record(532, "1=46;"));
        Account account = mock(Account.class);
        when(account.getCharacters()).thenReturn(new LinkedHashSet<>(List.of(other, chr)));
        when(chr.getAccount()).thenReturn(account);

        Assert.assertEquals("1=10;", CustomKeyRecords.forWorldShare(chr).get(0).getQRValue());
    }

    private static Quest record(int id, String value) {
        Quest q = new Quest(id, QuestStatus.Started);
        q.setQrValue(value);
        return q;
    }

    private static Char charWith(int id, Quest... quests) {
        Char chr = mock(Char.class);
        QuestManager qm = new QuestManager(chr);
        for (Quest q : quests) {
            qm.getQuests().put(q.getQRKey(), q);
        }
        when(chr.getId()).thenReturn(id);
        when(chr.getQuestManager()).thenReturn(qm);
        return chr;
    }
}

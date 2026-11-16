package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.QuestStatus;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The Quick Menu layout goes in each character's record 1955; Apply to All writes the account's other characters. */
public class QuickMenuLayoutTest {

    private static final List<Integer> LAYOUT = List.of(1001, 0, 4, 21, 11, 17, 1007, 1005, -1);

    @Test
    public void saveSetsEverySlotAndKeepsTheRest() {
        Quest q = record("date=261031190938;0=5;");
        QuestManager qm = managerWith(mock(Char.class), q);
        Assert.assertSame(q, QuickMenuLayout.write(qm, LAYOUT));
        Assert.assertEquals("261031190938", q.getProperty("date"));
        for (int i = 0; i < QuickMenuLayout.SLOTS; i++) {
            Assert.assertEquals(String.valueOf(LAYOUT.get(i)), q.getProperty(String.valueOf(i)));
        }
    }

    @Test
    public void withoutApplyToAllOnlyThisCharacterChanges() {
        Char chr = charWith(1, record(""));
        Char other = charWith(2, record("0=7;"));
        onAccount(chr, other);
        Assert.assertTrue(QuickMenuLayout.writeOthers(chr, new QuickMenuLayout.Request(false, LAYOUT)).isEmpty());
        Assert.assertEquals("7", other.getQuestManager().getQuestById(QuickMenuLayout.RECORD).getProperty("0"));
    }

    @Test
    public void applyToAllWritesTheOtherCharacters() {
        Char chr = charWith(1, record(""));
        Char twin = charWith(1, record("0=9;")); // the account's copy of the playing character: left alone
        Char other = charWith(2, record("0=7;"));
        onAccount(chr, twin, other);
        List<Char> written = QuickMenuLayout.writeOthers(chr, new QuickMenuLayout.Request(true, LAYOUT));
        Assert.assertEquals(List.of(other), written);
        Assert.assertEquals("1001", other.getQuestManager().getQuestById(QuickMenuLayout.RECORD).getProperty("0"));
        Assert.assertEquals("-1", other.getQuestManager().getQuestById(QuickMenuLayout.RECORD).getProperty("8"));
        Assert.assertEquals("9", twin.getQuestManager().getQuestById(QuickMenuLayout.RECORD).getProperty("0"));
    }

    @Test
    public void requestKeepsItsOwnCopy() {
        List<Integer> kinds = new ArrayList<>(LAYOUT);
        QuickMenuLayout.Request request = new QuickMenuLayout.Request(true, kinds);
        kinds.set(0, 3);
        Assert.assertEquals(LAYOUT, request.kinds());
    }

    @Test
    public void replyIsTheRecordAsQuestEx() {
        Quest q = record("");
        QuickMenuLayout.write(managerWith(mock(Char.class), q), LAYOUT);
        // MESSAGE, quest ex (13), int 1955, string "0=1001;1=0;2=4;3=21;4=11;5=17;6=1007;7=1005;8=-1", no ';' after the last (GMS: lethe-friend 1928 19:28:31.752)
        PacketBytes.assertBytes("B5000DA30700003000303D313030313B313D303B323D343B333D32313B343D31313B353D3137"
                + "3B363D313030373B373D313030353B383D2D31", WvsContext.message(MessagePacket.questRecordExMessage(q)));
    }

    private static Quest record(String value) {
        Quest q = new Quest(QuickMenuLayout.RECORD, QuestStatus.Started);
        q.setQrValue(value);
        return q;
    }

    private static QuestManager managerWith(Char chr, Quest q) {
        QuestManager qm = new QuestManager(chr);
        qm.getQuests().put(q.getQRKey(), q);
        return qm;
    }

    private static Char charWith(int id, Quest q) {
        Char chr = mock(Char.class);
        QuestManager qm = managerWith(chr, q);
        when(chr.getId()).thenReturn(id);
        when(chr.getQuestManager()).thenReturn(qm);
        return chr;
    }

    private static void onAccount(Char chr, Char... others) {
        Account account = mock(Account.class);
        LinkedHashSet<Char> chars = new LinkedHashSet<>(List.of(others));
        chars.add(chr);
        when(account.getCharacters()).thenReturn(chars);
        when(chr.getAccount()).thenReturn(account);
    }
}

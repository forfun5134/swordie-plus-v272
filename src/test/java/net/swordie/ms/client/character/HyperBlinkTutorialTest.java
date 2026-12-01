package net.swordie.ms.client.character;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The Hyper Blink Tutorial window (UI 1802) as GMS v272 answers it: its icon (button 1002) opens it, Spiegelette's
 * greeting only the first time (OPEN_UI 1802, 102620 guide=1 and
 * her Say; OPEN_UI alone); the end of Hyper Blink: Spiegelette's Spirit in her greeting is Etc.wz's
 * (2/9/2027 (Tue) 11:59 PM).
 */
public class HyperBlinkTutorialTest {

    private static Char character() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setLevel(200);
        chr.getAvatarData().setCharacterStat(cs);
        chr.setId(1000004);
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().addCustomQuest(new Quest(HyperBlinkTutorial.GUIDE_RECORD, QuestStatus.NotStarted));
        return chr;
    }

    private static List<OutPacket> listen(Char chr) {
        List<OutPacket> sent = new ArrayList<>();
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                sent.add((OutPacket) message);
                promise.setSuccess();
            }
        });
        Client client = new Client(channel, new byte[4], new byte[4]);
        client.setChr(chr);
        client.setFieldTestGate(true);
        chr.setClient(client);
        return sent;
    }

    @Test
    public void aGreetedCharactersIconOnlyOpensTheWindow() {
        Char chr = character();
        chr.getScriptManager().setQRValue(HyperBlinkTutorial.GUIDE_RECORD, HyperBlinkTutorial.GUIDE_KEY, "1");
        List<OutPacket> sent = listen(chr);
        assertTrue(HyperBlinkTutorial.onButton(chr, HyperBlinkTutorial.WINDOW, HyperBlinkTutorial.BUTTON_OPEN));
        assertEquals(1, sent.size());
        assertBytes("FE04" + "0A070000", sent.get(0));
    }

    @Test
    public void otherWindowsAreNotItsOwn() {
        Char chr = character();
        List<OutPacket> sent = listen(chr);
        assertFalse(HyperBlinkTutorial.onButton(chr, BurningGifts.GiftWindow.QUANAH_BURNING.ui(), HyperBlinkTutorial.BUTTON_OPEN));
        assertTrue(sent.isEmpty());
    }

    @Test
    public void spiritEndsAsEtcWzSays() {
        assertEquals("2/9/2027 (Tue) 11:59 PM", HyperBlinkTutorial.spiritEndText());
    }

    @Test
    public void aGreaterPowerDetailsButtonRunsEntry27() {
        int aGreaterPowerEntry = 27;
        int spiegelette = 9063744;
        Char chr = mock(Char.class);
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        when(chr.getScriptManager()).thenReturn(sm);

        assertTrue(HyperBlinkTutorial.onButton(chr, HyperBlinkTutorial.WINDOW,
                HyperBlinkTutorial.BUTTON_DETAILS + aGreaterPowerEntry));
        verify(sm).startScript(spiegelette, "hyperBlinkTutorial", ScriptType.Npc,
                Map.of("action", "details", "entry", aGreaterPowerEntry));
    }

    @Test
    public void monsterParkAndYumYumButtonsAndReplayRouteToScript() {
        int monsterPark = 9;
        int yumYum = 10;
        int vMatrix = 1;
        int spiegelette = 9063744;
        Char chr = mock(Char.class);
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        when(chr.getScriptManager()).thenReturn(sm);

        assertTrue(HyperBlinkTutorial.onButton(chr, HyperBlinkTutorial.WINDOW,
                HyperBlinkTutorial.BUTTON_DETAILS + monsterPark));
        assertTrue(HyperBlinkTutorial.onButton(chr, HyperBlinkTutorial.WINDOW,
                HyperBlinkTutorial.BUTTON_DETAILS + yumYum));
        assertTrue(HyperBlinkTutorial.onButton(chr, HyperBlinkTutorial.WINDOW,
                HyperBlinkTutorial.BUTTON_REPLAY + monsterPark));
        assertTrue(HyperBlinkTutorial.onButton(chr, HyperBlinkTutorial.WINDOW,
                HyperBlinkTutorial.BUTTON_REPLAY + vMatrix));

        verify(sm).startScript(spiegelette, "hyperBlinkTutorial", ScriptType.Npc,
                Map.of("action", "details", "entry", yumYum));
        verify(sm).startScript(spiegelette, "hyperBlinkTutorial", ScriptType.Npc,
                Map.of("action", "details", "entry", vMatrix));
        verify(sm, times(2)).startScript(spiegelette, "hyperBlinkTutorial", ScriptType.Npc,
                Map.of("action", "details", "entry", monsterPark));
    }

    private static List<String> runScript(int entry, Char chr, boolean answerYes) {
        List<String> sent = new ArrayList<>();
        try (var py = new PythonInterpreter()) {
            py.execfile("src/test/resources/flows/script_stand_in.py");
            py.exec(String.join("\n",
                    "def run_blink(out, player, entry, yes):",
                    "    sm = StandIn(out, player, {}, {}, set())",
                    "    sm.records = set([102619])",
                    "    sm.answers = [('yesno', ['>yes' if yes else '>no'], yes)]",
                    "    try:",
                    "        execfile('scripts/npc/hyperBlinkTutorial.py', {'sm': sm, 'chr': player, 'action': 'details', 'entry': entry})",
                    "    except StopScript:",
                    "        pass",
                    "    if sm.warp_to is not None:",
                    "        sm.line('field', sm.warp_to)"));
            py.set("out", sent);
            py.set("player", chr);
            py.set("entry", entry);
            py.set("yes", answerYes);
            py.exec("run_blink(out, player, entry, yes)");
        }
        return sent;
    }

    private static Char withQuests(int[] started, int[] completed) {
        Char chr = mock(Char.class);
        QuestManager qm = mock(QuestManager.class);
        when(chr.getQuestManager()).thenReturn(qm);
        for (int q : started) {
            when(qm.hasQuestInProgress(q)).thenReturn(true);
        }
        for (int q : completed) {
            when(qm.hasQuestCompleted(q)).thenReturn(true);
        }
        return chr;
    }

    @Test
    public void monsterParkScriptPlaysVideoAndMarksRecord() {
        List<String> out = runScript(9, character(), true);
        assertTrue("expected Monster Park video: " + out,
                out.contains("video\thttps://g.nexonstatic.com/maplestory/cms/v1/ms-hyper-blink-monster-park-igv"));
        assertTrue("expected 102619 m10=2: " + out, out.contains("ex\t102619\tm10=2"));
    }

    @Test
    public void yumYumIslandScriptWarpsAcrossQuestStates() {
        List<String> needsChuChu = runScript(10, withQuests(new int[]{}, new int[]{34120}), true);
        assertTrue("needs Chu Chu -> 450002021: " + needsChuChu, needsChuChu.contains("field\t450002021"));

        List<String> notStarted = runScript(10, withQuests(new int[]{}, new int[]{34120, 34218}), true);
        assertTrue("not started -> Back of Skywhale 450002025: " + notStarted, notStarted.contains("field\t450002025"));

        List<String> inFirstQuest = runScript(10, withQuests(new int[]{37701}, new int[]{34120, 34218}), true);
        assertTrue("37701 started -> 450002025: " + inFirstQuest, inFirstQuest.contains("field\t450002025"));

        List<String> inMushbud = runScript(10, withQuests(new int[]{}, new int[]{34120, 34218, 37701, 37702}), true);
        assertTrue("37702 done -> Mushbud Forest 1 450015020: " + inMushbud, inMushbud.contains("field\t450015020"));

        List<String> inVillage = runScript(10, withQuests(new int[]{}, new int[]{34120, 34218, 37701, 37702, 37707}), true);
        assertTrue("37707 done -> Yum Yum Village 450015060: " + inVillage, inVillage.contains("field\t450015060"));

        List<String> completed = runScript(10, withQuests(new int[]{}, new int[]{34120, 34218, 37726}), true);
        assertTrue("completed -> no output: " + completed, completed.isEmpty());
    }
}

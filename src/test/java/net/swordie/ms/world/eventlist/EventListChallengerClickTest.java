package net.swordie.ms.world.eventlist;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;

/** Event List clicks of the Challenger World list as GMS v272 answers them (1117-evening Challenger World 4 Events). */
public class EventListChallengerClickTest {

    @Test
    public void bothHyperBurningMaxEntriesOpenTheGiftWindow() {
        assertEquals(EventList.ClickKind.BURNING, EventList.find(2, 1).click().kind());
        assertEquals(EventList.ClickKind.BURNING, EventList.find(2, 8).click().kind());
    }

    /** 18:28:58.042 EVENT_LIST_ENTRY_REQUEST 3/8, 18:28:58.085 OPEN_UI 1803 and nothing else. */
    @Test
    public void newRecruitMissionsOpensItsWindow() {
        Player chr = new Player();
        EventListClicks.onEntry(chr, 3, 8, false);
        assertEquals(1, chr.sent.size());
        assertBytes("FD04" + "0B070000", chr.sent.get(0));
        assertEquals(List.of(), chr.scripts.scripts);
        assertEquals(List.of(), chr.scripts.quests);
    }

    /**
     * GMS 2026-11-19 14:52:19: the 4/0 Participate runs q103101s. Its click is empty, so the entry click alone is
     * only logged; the action must be the one that runs.
     */
    @Test
    public void operationUltimaParticipateRunsItsScript() {
        Player chr = new Player();
        EventListClicks.onEntry(chr, 4, 0, true);
        assertEquals(List.of("q103101s"), chr.scripts.scripts);
        assertEquals(0, chr.sent.size());
    }

    /** GMS 2026-11-19 14:51:49: 3/8 Participate starts quest 103126, then opens 1803. */
    @Test
    public void newRecruitParticipateStartsQuestAndOpensTheWindow() {
        Player chr = new Player();
        EventListClicks.onEntry(chr, 3, 8, true);
        assertEquals(List.of(103126), chr.scripts.quests);
        assertEquals(1, chr.sent.size());
        assertBytes("FD04" + "0B070000", chr.sent.get(0));
    }

    /** GMS 2026-11-19 14:50:50: the 1/0 Participate runs q103060s, then opens 1799. */
    @Test
    public void challengerWorldParticipateRunsItsScriptAndOpensTheWindow() {
        Player chr = new Player();
        EventListClicks.onEntry(chr, 1, 0, true);
        assertEquals(List.of("q103060s"), chr.scripts.scripts);
        assertEquals(1, chr.sent.size());
        assertBytes("FD04" + "07070000", chr.sent.get(0));
    }

    private static class Player extends Char {
        final List<OutPacket> sent = new ArrayList<>();
        final RecordingScriptManager scripts;

        Player() {
            setAvatarData(new AvatarData());
            getAvatarData().setCharacterStat(new CharacterStat(true));
            setQuestManager(new QuestManager(this));
            scripts = new RecordingScriptManager(this);
            EmbeddedChannel channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
                @Override
                public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                    sent.add((OutPacket) message);
                    promise.setSuccess();
                }
            });
            Client client = new Client(channel, new byte[4], new byte[4]);
            client.setChr(this);
            client.setFieldTestGate(true);
            setClient(client);
        }

        @Override
        public ScriptManagerImpl getScriptManager() {
            return scripts;
        }
    }

    private static class RecordingScriptManager extends ScriptManagerImpl {
        final List<String> scripts = new ArrayList<>();
        final List<Integer> quests = new ArrayList<>();

        RecordingScriptManager(Char chr) {
            super(chr);
        }

        @Override
        public void startScript(int parentID, String scriptName, ScriptType scriptType) {
            scripts.add(scriptName);
        }

        @Override
        public void startQuest(int id) {
            quests.add(id);
        }

        @Override
        public void setQRValue(int questId, String key, String value) {
        }

        @Override
        public void setQuestEx(int questId, java.util.Map<?, ?> values) {
        }
    }
}

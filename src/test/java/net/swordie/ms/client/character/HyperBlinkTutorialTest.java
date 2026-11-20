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
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The Hyper Blink Tutorial window (UI 1802) as GMS v272 answers it: its icon (button 1002) opens it, Spiegelette's
 * greeting only the first time (gms-1115-v272-bowmaster 1355 Channel 1 15:06:19.955 OPEN_UI 1802, 102620 guide=1 and
 * her Say; 15:06:58.896 OPEN_UI alone); the end of Hyper Blink: Spiegelette's Spirit in her greeting is Etc.wz's
 * (2/9/2027 (Tue) 11:59 PM at 15:06:20.094).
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
}

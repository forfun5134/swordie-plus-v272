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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Spiegelmann's record on entering Henesys and Nameless Town (1111-night log 11-11 22:37:33.356 and 11-12 00:19:57.524). */
public class HyperBlinkNpcTest {

    private static final int HENESYS = 100000000;
    private static final int NAMELESS_TOWN = 450001000;
    private static final int ELLINIA = 101000000;

    private static Char character(int level, int burningType, int fieldId) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setLevel(level);
        cs.setBurningType(burningType);
        cs.setPosMap(fieldId);
        chr.getAvatarData().setCharacterStat(cs);
        chr.setId(1000001);
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().addCustomQuest(new Quest(HyperBlink.ENTRY_QUEST, QuestStatus.NotStarted));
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
    public void henesysShowsHimToAHyperBurningCharacterOnce() {
        Char chr = character(15, BurningModule.TYPE_HYPER_CHALLENGER, HENESYS);
        List<OutPacket> sent = listen(chr);
        HyperBlink.onFieldEnter(chr);
        HyperBlink.onFieldEnter(chr);
        assertEquals(1, sent.size());
        assertEquals("0", chr.getScriptManager().getQRValue(HyperBlink.ENTRY_QUEST, HyperBlink.NPC_KEY));
    }

    @Test
    public void namelessTownMovesHimThere() {
        Char chr = character(200, BurningModule.TYPE_HYPER_MAX, HENESYS);
        listen(chr);
        HyperBlink.onFieldEnter(chr);
        chr.getAvatarData().getCharacterStat().setPosMap(NAMELESS_TOWN);
        HyperBlink.onFieldEnter(chr);
        assertEquals("1", chr.getScriptManager().getQRValue(HyperBlink.ENTRY_QUEST, HyperBlink.NPC_KEY));
    }

    @Test
    public void noRecordElsewhereOrForOthers() {
        Char elsewhere = character(15, BurningModule.TYPE_HYPER_MAX, ELLINIA);
        List<OutPacket> sentElsewhere = listen(elsewhere);
        HyperBlink.onFieldEnter(elsewhere);
        Char tooLow = character(9, BurningModule.TYPE_HYPER_MAX, HENESYS);
        List<OutPacket> sentTooLow = listen(tooLow);
        HyperBlink.onFieldEnter(tooLow);
        Char notBurning = character(30, 0, HENESYS);
        List<OutPacket> sentNotBurning = listen(notBurning);
        HyperBlink.onFieldEnter(notBurning);
        assertTrue(sentElsewhere.isEmpty());
        assertTrue(sentTooLow.isEmpty());
        assertTrue(sentNotBurning.isEmpty());
    }
}

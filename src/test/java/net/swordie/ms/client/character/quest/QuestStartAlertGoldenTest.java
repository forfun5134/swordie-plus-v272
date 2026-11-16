package net.swordie.ms.client.character.quest;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import org.junit.After;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;

/** Quest-ex 1099 names a newly started quest: after the start record for a Quest.wz accept, before it for a script. */
public class QuestStartAlertGoldenTest {

    private static final int PATH_TO_THE_PAST = 3500;
    private static final int A_CRY_FOR_HELP = 1600;

    private final List<Integer> registered = new ArrayList<>();
    private final List<QuestInfo> saved = new ArrayList<>();

    @After
    public void restore() {
        for (int i = 0; i < registered.size(); i++) {
            if (saved.get(i) == null) {
                QuestData.getBaseQuests().remove(registered.get(i));
            } else {
                QuestData.getBaseQuests().put(registered.get(i), saved.get(i));
            }
        }
    }

    private void register(int questId) {
        registered.add(questId);
        saved.add(QuestData.getBaseQuests().get(questId));
        QuestInfo qi = new QuestInfo();
        qi.setQuestID(questId);
        QuestData.getBaseQuests().put(questId, qi);
    }

    private static Char newChar() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setId(1000001);
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().getQuests().put(QuestConstants.QUEST_ALERT,
                new Quest(QuestConstants.QUEST_ALERT, QuestStatus.Started));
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

    /** 2026-11-11 2356 Channel 1.txt 23:57:48.069 and 23:57:48.160: accepting 3500 sends the record, then 1099. */
    @Test
    public void acceptedQuestSendsTheRecordThenTheAlert() {
        register(PATH_TO_THE_PAST);
        Char chr = newChar();
        List<OutPacket> sent = listen(chr);

        chr.getQuestManager().acceptQuest(new Quest(PATH_TO_THE_PAST, QuestStatus.Started));

        assertEquals(2, sent.size());
        assertBytes("B500 01 AC0D0000 01 0000", sent.get(0));
        assertBytes("B500 0D 4B040000 0800 7169643D33353030", sent.get(1));
    }

    /** 2026-11-11 2356 Channel 1.txt 24:02:47.089: Jake's script starts 1600, 1099 goes before the record. */
    @Test
    public void scriptStartedQuestSendsTheAlertThenTheRecord() {
        register(A_CRY_FOR_HELP);
        Char chr = newChar();
        List<OutPacket> sent = listen(chr);

        chr.getQuestManager().addQuest(new Quest(A_CRY_FOR_HELP, QuestStatus.Started));

        assertEquals(2, sent.size());
        assertBytes("B500 0D 4B040000 0800 7169643D31363030", sent.get(0));
        assertBytes("B500 01 40060000 01 0000", sent.get(1));
    }
}

package net.swordie.ms.client.character;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.MissionGuideRequest;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.script.QuestHandler;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * World Inside the Hat's mission guides (lethe-friend 1928 Channel 1): the client's MISSION_GUIDE_REQUEST once a
 * watched record is met (19:33:25.078, Potions Are Essential!) and the guide step it moves on.
 */
public class MissionGuideTest {

    private static final int POTION_QUEST = 102429;
    private static final int HAT_FIELD = 993236800;

    private static byte[] bytes(String hex) {
        String h = hex.replace(" ", "");
        byte[] data = new byte[h.length() / 2];
        for (int i = 0; i < data.length; i++) {
            data[i] = (byte) Integer.parseInt(h.substring(i * 2, i * 2 + 2), 16);
        }
        return data;
    }

    private static Char character() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setLevel(30);
        cs.setPosMap(HAT_FIELD);
        chr.getAvatarData().setCharacterStat(cs);
        chr.setId(1000001);
        chr.setQuestManager(new QuestManager(chr));
        Quest quest = new Quest(POTION_QUEST, QuestStatus.Started);
        quest.setProperty(HyperBlink.STEP_KEY, "1");
        chr.getQuestManager().getQuests().put(quest.getQRKey(), quest);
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
    public void theClientsStepRequestDecodes() {
        Optional<MissionGuideRequest> r = MissionGuideRequest.decode(new InPacket(bytes("05000000 00000000 1D900100 01000000")));
        assertTrue(r.isPresent());
        assertEquals(MissionGuideRequest.Type.STEP_MET, r.get().type());
        assertEquals(POTION_QUEST, r.get().questId());
        assertEquals(1, r.get().step());
    }

    @Test
    public void theSkipCarriesNoStep() {
        Optional<MissionGuideRequest> r = MissionGuideRequest.decode(new InPacket(bytes("06000000 00000000 1F900100")));
        assertTrue(r.isPresent());
        assertEquals(MissionGuideRequest.Type.SKIP, r.get().type());
        assertEquals(102431, r.get().questId());
        assertEquals(0, r.get().step());
    }

    @Test
    public void unknownOrShortRequestsAreRefused() {
        assertFalse(MissionGuideRequest.decode(new InPacket(bytes("07000000 00000000 1D900100 01000000"))).isPresent());
        assertFalse(MissionGuideRequest.decode(new InPacket(bytes("05000000 00000000"))).isPresent());
    }

    @Test
    public void theWatchedStepMovesOnOnce() {
        Char chr = character();
        List<OutPacket> sent = listen(chr);
        HyperBlink.watch(chr, POTION_QUEST, "potion");
        assertBytes("4806" + "4097333B" + "01000000" + "1D900100" + "0600706F74696F6E" + "010031", sent.get(sent.size() - 1));
        assertFalse(HyperBlink.advanceGuide(chr, POTION_QUEST, 2));
        assertTrue(HyperBlink.advanceGuide(chr, POTION_QUEST, 1));
        assertEquals("2", chr.getScriptManager().getQRValue(POTION_QUEST, HyperBlink.STEP_KEY));
        assertEquals(0, chr.getGuideWatchQuestId());
        assertFalse(HyperBlink.advanceGuide(chr, POTION_QUEST, 1));
    }

    @Test
    public void aWatchedPartLeavesTheStepToTheClient() {
        Char chr = character();
        listen(chr);
        HyperBlink.watch(chr, POTION_QUEST, "potion");
        HyperBlink.meet(chr, POTION_QUEST, "potion");
        assertEquals("1", chr.getScriptManager().getQRValue(POTION_QUEST, "potion"));
        assertEquals("1", chr.getScriptManager().getQRValue(POTION_QUEST, HyperBlink.STEP_KEY));
    }

    @Test
    public void confirmingSkipClearsTheWatchAndKeepsMissionProgress() {
        Char chr = character();
        chr.setField(new Field(HAT_FIELD));
        List<OutPacket> sent = listen(chr);
        HyperBlink.watch(chr, POTION_QUEST, "potion");
        chr.getScriptManager().setQRValue(POTION_QUEST, "potion", "0");
        QuestInfo questInfo = new QuestInfo();
        questInfo.setQuestID(POTION_QUEST);
        QuestInfo previous = QuestData.getBaseQuests().put(POTION_QUEST, questInfo);
        try {
            assertSkip(chr, sent);
        } finally {
            if (previous == null) {
                QuestData.getBaseQuests().remove(POTION_QUEST);
            } else {
                QuestData.getBaseQuests().put(POTION_QUEST, previous);
            }
        }
    }

    private static void assertSkip(Char chr, List<OutPacket> sent) {
        QuestHandler.handleMissionGuideRequest(chr, new InPacket(bytes("06000000 00000000 1D900100")));
        assertEquals("skip", chr.getScriptManager().getQRValue(POTION_QUEST, HyperBlink.STEP_KEY));
        assertEquals("0", chr.getScriptManager().getQRValue(POTION_QUEST, "potion"));
        assertTrue(chr.getQuestManager().hasQuestInProgress(POTION_QUEST));
        assertEquals(0, chr.getGuideWatchQuestId());
        assertFalse(HyperBlink.advanceGuide(chr, POTION_QUEST, 1));
        assertBytes("4806 4097333B 04000000", sent.get(3));
        assertBytes("FE04 1A060000", sent.get(4));
        assertBytes("FD04 1A060000", sent.get(5));
        assertBytes("0205 1A060000 1E000000 96000000", sent.get(6));
        int size = sent.size();
        QuestHandler.handleMissionGuideRequest(chr, new InPacket(bytes("06000000 00000000 1D900100")));
        assertEquals(size, sent.size());
    }

    @Test
    public void aNewFieldEndsTheWatch() {
        Char chr = character();
        listen(chr);
        HyperBlink.watch(chr, POTION_QUEST, "potion");
        HyperBlink.onFieldEnter(chr);
        assertEquals(0, chr.getGuideWatchQuestId());
    }
}

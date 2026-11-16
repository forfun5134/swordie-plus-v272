package net.swordie.ms.client.character;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The Hat's 3rd and 4th job missions for a character that already has that advancement, as GMS v272 runs them: the
 * dialog ends before "I'll pop you into the outside world now!", nobody is sent out, and the client completes the
 * mission at once (Quest.wz jobLevelDemand 3 and 4). 3rd job: gms-1111-v272-1111-night 2356 Channel 1 00:12:32.407-
 * 00:12:36.082 and gms-1111-v272-lethe-friend 1928 Channel 1 19:44:14.837-19:44:18.975; 4th job: 2356 Channel 1
 * 00:12:45.832-00:12:49.945, where Spiegelmann's notice shows before the completion (00:12:49.793). A character
 * without it is sent out (gms-1115-v272-bowmaster 1355 Channel 1 14:42:34.598 SET_FIELD 100000000).
 */
public class HyperBlinkJobMissionTest {

    private static final int THIRD_JOB_QUEST = 102436;
    private static final int FOURTH_JOB_QUEST = 102439;
    private static final int RANGER = 310;
    private static final int BOWMASTER_THIRD = 311;
    private static final int BOWMASTER = 312;
    private static final String BLOW_WEATHER = "3603";
    private static final String EFFECT = "EE04";

    private static Char character(int job) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setLevel(165);
        cs.setJob(job);
        chr.getAvatarData().setCharacterStat(cs);
        chr.setId(1000002);
        chr.setQuestManager(new QuestManager(chr));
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
    public void aCharacterWithTheAdvancementStaysInTheHat() {
        assertTrue(HyperBlink.hasAdvancement(character(BOWMASTER_THIRD), THIRD_JOB_QUEST));
        assertTrue(HyperBlink.hasAdvancement(character(BOWMASTER), THIRD_JOB_QUEST));
        assertTrue(HyperBlink.hasAdvancement(character(BOWMASTER), FOURTH_JOB_QUEST));
    }

    @Test
    public void aCharacterThatStillNeedsItIsSentOut() {
        assertFalse(HyperBlink.hasAdvancement(character(RANGER), THIRD_JOB_QUEST));
        assertFalse(HyperBlink.hasAdvancement(character(BOWMASTER_THIRD), FOURTH_JOB_QUEST));
    }

    @Test
    public void otherMissionsAskForNoAdvancement() {
        assertFalse(HyperBlink.hasAdvancement(character(BOWMASTER), HyperBlink.AP_QUEST));
    }

    @Test
    public void theFourthJobNoticeAsGmsShowsIt() {
        Char chr = character(BOWMASTER);
        List<OutPacket> sent = listen(chr);
        HyperBlink.notice(chr, FOURTH_JOB_QUEST);
        assertEquals(3, sent.size());
        assertBytes(BLOW_WEATHER + "00000000 00", sent.get(0));
        assertBytes(BLOW_WEATHER + "F3204E00 5700 596F7527766520636F6D706C6574656420796F757220347468204A6F622041"
                + "6476616E63656D656E742E2054616C6B20746F20537069656765 6C6D616E6E20746F20636F6D706C657465207468"
                + "65206D697373696F6E21 04000000 00 01", sent.get(1));
        assertBytes(EFFECT + "0F FFFFFFFF", sent.get(2));
    }
}

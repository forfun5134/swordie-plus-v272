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
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.enums.QuestStatus;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** GMS v272 in World Inside the Hat's last missions (1111-night log 11-12 00:13:05-00:15:52). */
public class HyperBlinkMissionsGoldenTest {

    private static String hex(String text) {
        StringBuilder sb = new StringBuilder();
        for (byte b : text.getBytes(StandardCharsets.US_ASCII)) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }

    private static String str(String text) {
        return String.format("%02X%02X", text.length() & 0xFF, text.length() >> 8) + hex(text);
    }

    /** 00:14:46.875 0x0907 as the waves end; 00:14:57.878 0x0908 as the Black Knight dies. */
    @Test
    public void theEliteBossBgmAndItsEnd() {
        assertBytes("0809" + str(HyperBlinkMissions.BOSS_BGM), FieldPacket.eliteBossBgm(HyperBlinkMissions.BOSS_BGM));
        assertBytes("0909", FieldPacket.eliteBossBgmEnd());
    }

    /** 00:14:40.384: the mission window opens at (30, 150). */
    @Test
    public void theMissionWindowPosition() {
        assertBytes("0305" + "1A060000" + "1E000000" + "96000000",
                FieldPacket.uiWindowPosition(HyperBlinkMissions.MISSION_UI, HyperBlinkMissions.MISSION_UI_X,
                        HyperBlinkMissions.MISSION_UI_Y));
    }

    /** 00:15:25.007 at 95% of the door's HP, 00:15:50.006 as it breaks: Spiegelmann (9063173) for 3 s. */
    @Test
    public void spiegelmannsDoorPopups() {
        String tail = "2C01000001000000000000";
        assertBytes("7D05" + "054B8A00" + "B80B0000" + str(HyperBlinkMissions.DOOR_HELP_POPUP) + "0000" + "00" + tail,
                UserLocal.addPopupSay(9063173, 3000, HyperBlinkMissions.DOOR_HELP_POPUP, "", false));
        assertBytes("7D05" + "054B8A00" + "B80B0000" + str(HyperBlinkMissions.DOOR_OPEN_POPUP) + "0000" + "01" + tail,
                UserLocal.addPopupSay(9063173, 3000, HyperBlinkMissions.DOOR_OPEN_POPUP, "", true));
    }

    /** 00:14:07.657: the wave's leftovers leave as the Elite Monster comes. */
    @Test
    public void aClearedWaveMonsterLeaves() {
        assertBytes("C506" + "882B8E00" + "01" + "01" + "000000000000000000000000",
                MobPool.leaveFieldCleared(0x008E2B88));
    }

    /** 00:14:03.248-00:14:45.796: every wave monster stands on x -600..600 in steps of 100. */
    @Test
    public void theWavesSpawnOnTheHundreds() {
        Set<Integer> xs = new HashSet<>();
        for (int step = 0; step < HyperBlinkMissions.SPAWN_STEPS; step++) {
            xs.add(HyperBlinkMissions.spawnX(step));
        }
        assertEquals(Set.of(-600, -500, -400, -300, -200, -100, 0, 100, 200, 300, 400, 500, 600), xs);
    }

    private static Char character() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setId(1000001);
        chr.setQuestManager(new QuestManager(chr));
        Quest quest = new Quest(HyperBlink.STAR_FORCE_QUEST, QuestStatus.Started);
        quest.setProperty("ruc", "0");
        quest.setProperty("step", "skip");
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

    /** 00:13:23.051 a success (curStar, then success), 00:13:37.631 a failure at 4 stars (fail alone). */
    @Test
    public void theNecklaceCountsStarsSuccessesAndFailures() {
        Char chr = character();
        List<OutPacket> sent = listen(chr);
        HyperBlink.onStarForce(chr, HyperBlink.ORDINARY_NECKLACE, true, 1);
        assertEquals(2, sent.size());
        HyperBlink.onStarForce(chr, HyperBlink.ORDINARY_NECKLACE, false, 1);
        assertEquals(3, sent.size());
        Quest quest = chr.getQuestManager().getQuestById(HyperBlink.STAR_FORCE_QUEST);
        assertEquals("1", quest.getProperty("curStar"));
        assertEquals("1", quest.getProperty("success"));
        assertEquals("1", quest.getProperty("fail"));
        assertTrue(sent.stream().allMatch(p -> p.getHeader() == 0x00B5));

        HyperBlink.onStarForce(chr, 1122000, true, 2);
        assertEquals(3, sent.size());
        assertNull(chr.getQuestManager().getQuestById(HyperBlink.STAR_FORCE_QUEST).getProperty("unused"));
    }
}

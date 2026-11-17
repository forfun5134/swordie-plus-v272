package net.swordie.ms.client.character;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.QuestConstants;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;

/** The worn title lives in quest record 7290 as GMS keeps it, and a title change is answered with 0. */
public class TitleRecordGoldenTest {

    private static final int BURNING_BEYOND = 3700807;

    private static Char player(List<OutPacket> sent) {
        Char chr = new Char();
        chr.setSkills(java.util.Set.of());
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(1000001);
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
        return chr;
    }

    /** Chaos Root Abyss.txt 20:43:59.593 and Kanna_Login.txt 19:59:49.074: the answer to every title change. */
    @Test
    public void aTitleChangeIsAnsweredWithZero() {
        assertBytes("D901 00000000", WvsContext.nickSkillExpired(false));
    }

    /** Kanna_Login.txt 19:59:49.074: QuestRecord 7290 started "3700807". */
    @Test
    public void wearingATitleWritesItsRecord() {
        List<OutPacket> sent = new ArrayList<>();
        Char chr = player(sent);

        chr.setNickItem(BURNING_BEYOND);

        assertEquals(BURNING_BEYOND, chr.getNickItem());
        assertBytes("B500 01 7A1C0000 01 0700 33373030383037", sent.get(sent.size() - 1));
    }

    /** 271 Erel Light Login.txt 12:07:00.153: QuestRecord 7290 started "0" once the title is off. */
    @Test
    public void takingTheTitleOffWritesZero() {
        List<OutPacket> sent = new ArrayList<>();
        Char chr = player(sent);
        chr.setNickItem(BURNING_BEYOND);

        chr.setNickItem(0);

        assertEquals(0, chr.getNickItem());
        assertBytes("B500 01 7A1C0000 01 0100 30", sent.get(sent.size() - 1));
    }

    /** Chaos Root Abyss.txt 20:43:59.593: 0, record 7290, then stat change points 14 and 15 (102 of 104 changes: two with a title, one without). */
    @Test
    public void wearingATitleIsAnsweredWithTwoStatChangePoints() {
        List<OutPacket> sent = new ArrayList<>();
        Char chr = player(sent);
        skipStatChangePoints(chr, 13);
        TitleActivation.syncPreset(chr);
        sent.clear();
        chr.setLastFieldSwitchTime();

        chr.wearTitle(BURNING_BEYOND);

        assertEquals(7, sent.size());
        assertBytes("D901 00000000", sent.get(0));
        assertBytes("A602 00000000 00000000 47783800", sent.get(1));
        assertBytes("B500 01 7A1C0000 01 0700 33373030383037", sent.get(2));
        assertBytes("A400 00 00 01 0000000000000000 01 0E 00", sent.get(3));
        assertBytes("A400 00 00 01 0000000000000000 01 0F 00", sent.get(4));
    }

    /** 271 Erel Light Login.txt 12:07:00.153: no title, one stat change point (10) after the record. */
    @Test
    public void takingTheTitleOffIsAnsweredWithOneStatChangePoint() {
        List<OutPacket> sent = new ArrayList<>();
        Char chr = player(sent);
        skipStatChangePoints(chr, 9);
        TitleActivation.syncPreset(chr);
        sent.clear();
        chr.setLastFieldSwitchTime();

        chr.wearTitle(0);

        assertEquals(5, sent.size());
        assertBytes("B500 01 7A1C0000 01 0100 30", sent.get(2));
        assertBytes("A400 00 00 01 0000000000000000 01 0A 00", sent.get(3));
    }

    private static void skipStatChangePoints(Char chr, int count) {
        for (int i = 0; i < count; i++) {
            chr.nextStatChangePoint();
        }
    }

    @Test
    public void aTitleKeptTheOldWayIsStillWorn() {
        Char chr = player(new ArrayList<>());
        Quest old = new Quest(QuestConstants.ACTIVE_TITLE_QUEST_ID, QuestStatus.Started);
        old.setProperty("nickItem", BURNING_BEYOND);
        chr.getQuestManager().getQuests().put(QuestConstants.ACTIVE_TITLE_QUEST_ID, old);

        assertEquals(BURNING_BEYOND, chr.getNickItem());
    }
}

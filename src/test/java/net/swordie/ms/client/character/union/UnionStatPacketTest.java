package net.swordie.ms.client.character.union;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.CUIHandler;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.user.UnionHandler;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** UNION_STAT_RESULT and UNION_STAT_REQUEST against the GMS v272 bytes. */
public class UnionStatPacketTest {

    /** lethe-friend 1619 16:20:12.034: preset 0 saved with STR 15, ATT 15, Crit Dmg 40, Crit Rate 8, Normal 40, IED 40. */
    private static final String SAVED = "0602 64000000 00000000 0F000000 0F000000 28000008 00280028";
    /**
     * lethe-friend 1619 16:20:11.989, between the save request and the reply: no stat, only the next stat change point
     * (GMS 0x2D there; the third byte is 02 in that session, the writer's 01 elsewhere).
     */
    private static final String STAT_CHANGE_POINT_1 = "A400 000001 0000000000000000 0101 00";

    private final Set<Char> chars = new HashSet<>();
    private Union union;

    @Before
    public void setup() {
        EtcData.setUnionStatTable(EtcData.readUnionStatTable(
                new WzFile("src/test/resources/legion-v272/Etc.wz").getChild("mapleUnion.img")));
        Account account = mock(Account.class);
        when(account.getCharacters()).thenReturn(chars);
        union = new Union();
        union.setAccount(account);
        union.setUnionBoards(new ArrayList<>());
        union.setStatPresets(new ArrayList<>());
    }

    @After
    public void restore() {
        EtcData.setUnionStatTable(null);
    }

    /** 1111-night 2229 22:29:36.345: a login with no Legion members, no points and the 10 empty presets. */
    @Test
    public void infoWithoutMembersIsTheGmsLogin() {
        String presets = "00".repeat(UnionStatPreset.STAT_COUNT * 10);
        PacketBytes.assertBytes("0602 C8000000 00000000 00000000 00000000 0000000000000000 00 00 00 00 0000000000000000"
                + " 0A00000000000000 " + presets, CUIHandler.unionStatResult(UnionStatResult.info(union, null, 0)));
    }

    @Test
    public void saveEchoesThePresetAsGmsDid() {
        UnionStatPreset preset = new UnionStatPreset();
        preset.setLevels(bytes("0F000000 0F000000 28000008 00280028"));
        PacketBytes.assertBytes(SAVED, CUIHandler.unionStatResult(UnionStatResult.save(0, preset)));
    }

    /** lethe-friend 1619 16:19:37.067: the window opened on the stats tab with 900 unclaimed raid coins. */
    @Test
    public void openWindowIsTheTabThenTheCoins() {
        PacketBytes.assertBytes("0602 67000000 00 84030000", CUIHandler.unionStatResult(UnionStatResult.openWindow(false, 900)));
    }

    /** 1111-night 2234 22:56:14.739 (Lv. 60, job 19210, CP 6857; the id and name here are the test's own). */
    @Test
    public void memberUpdateCarriesNoRank() {
        Char chr = spy(MockUtil.createChar());
        chr.setId(0x109E33);
        chr.getAvatarData().getCharacterStat().setName("Alpha");
        chr.getAvatarData().getCharacterStat().setLevel(60);
        chr.getAvatarData().getCharacterStat().setJob(19210);
        doReturn(6857L).when(chr).getCombatPower();
        doReturn(0).when(chr).getTotalChuc();
        PacketBytes.assertBytes("0602 C9000000 339E1000 3C000000 0A4B0000 00000000 00000000 C91A000000000000 0500 416C706861"
                + " 01000000 FFFFFFFF", CUIHandler.unionStatResult(UnionStatResult.memberUpdate(chr)));
    }

    @Test
    public void errorIsADroppedIntThenTheCode() {
        PacketBytes.assertBytes("0602 2C010000 00000000 87000000",
                CUIHandler.unionStatResult(UnionStatResult.error(UnionStatError.NAME_SEMICOLON)));
    }

    /** lethe-friend 1619 16:20:11.927 (the account and character ids here are the test's own). */
    @Test
    public void theGmsSaveRequestStoresThePresetAndGetsTheGmsReply() {
        union.setUnionRank(505);
        for (int i = 0; i < 45; i++) {
            Char member = MockUtil.createChar();
            member.setId(i + 1);
            member.getAvatarData().getCharacterStat().setLevel(250);
            member.getAvatarData().getCharacterStat().setJob(112);
            chars.add(member);
        }
        Char chr = spy(MockUtil.createChar());
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().getQuests().put(QuestConstants.UNION_START_QUEST,
                new Quest(QuestConstants.UNION_START_QUEST, QuestStatus.Completed));
        doReturn(union).when(chr).getUnion();
        doNothing().when(chr).write(any(OutPacket.class));

        UnionHandler.handleUnionStatRequest(chr, new InPacket(bytes("64000000 01000000 02000000 00000000"
                + " 0F000000 0F000000 28000008 00280028")));

        assertEquals(158, union.getStatPreset(0).getPointsUsed());
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeastOnce()).write(sent.capture());
        List<OutPacket> packets = sent.getAllValues();
        assertEquals(List.of((int) OutHeader.STAT_CHANGED.getValue(), (int) OutHeader.UNION_STAT_RESULT.getValue()),
                packets.stream().map(OutPacket::getHeader).toList());
        PacketBytes.assertBytes(STAT_CHANGE_POINT_1, packets.get(0));
        PacketBytes.assertBytes(SAVED, packets.get(1));
    }

    /** The same request with a level past the Basic cap: nothing is stored and the reply echoes the stored levels. */
    @Test
    public void aRefusedSaveEchoesTheStoredPresetWithoutAStatChange() {
        union.setUnionRank(505);
        for (int i = 0; i < 45; i++) {
            Char member = MockUtil.createChar();
            member.setId(i + 1);
            member.getAvatarData().getCharacterStat().setLevel(250);
            member.getAvatarData().getCharacterStat().setJob(112);
            chars.add(member);
        }
        Char chr = spy(MockUtil.createChar());
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().getQuests().put(QuestConstants.UNION_START_QUEST,
                new Quest(QuestConstants.UNION_START_QUEST, QuestStatus.Completed));
        doReturn(union).when(chr).getUnion();
        doNothing().when(chr).write(any(OutPacket.class));

        UnionHandler.handleUnionStatRequest(chr, new InPacket(bytes("64000000 01000000 02000000 00000000"
                + " 10000000 00000000 00000000 00000000")));

        assertEquals(0, union.getStatPreset(0).getPointsUsed());
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeastOnce()).write(sent.capture());
        assertEquals(1, sent.getAllValues().size());
        PacketBytes.assertBytes("0602 64000000 00000000 " + "00".repeat(UnionStatPreset.STAT_COUNT), sent.getValue());
    }

    static byte[] bytes(String hex) {
        String h = hex.replaceAll("\\s+", "");
        byte[] out = new byte[h.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(h.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }
}

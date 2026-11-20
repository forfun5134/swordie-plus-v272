package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.field.FieldEntryStates;
import net.swordie.ms.connection.packet.field.FieldPacket;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mockito;

import java.util.List;
import java.util.Map;

/** The states GMS sends on every field entry (Mihile 2.txt 21:06:39.491, 271 Akechi Normal.txt 17:55:28.244). */
public class FieldEntryStatesGoldenTest {

    private static final String[] GMS = {
            "0C 01 11000000 00000000 00000000 0000000000000000 01 00",
            "0C 01 41000000 00000000 00000000 0000000000000000 01 00",
            "0C 01 31000000 00000000 00000000 0000000000000000 01 00",
            "0C 01 0C000000 00000000 00000000 0000000000000000 01 01",
            "0C 01 0D000000 00000000 00000000 0000000000000000 01 01",
            "0C 01 0F000000 00000000 00000000 0000000000000000 01 01",
            "0C 01 10000000 00000000 00000000 0000000000000000 01 01",
            "82 03 9E04000000",
            "82 03 6C07000000",
            "82 03 0705000000",
            "82 03 8E04000000",
            "82 03 2A05000000",
            "82 03 9304000000",
            "82 03 9704000000",
            "83 03 0000000000",
            "83 03 0100000000",
            "83 03 0300000000",
    };

    @Test
    public void fieldEntryClearsTheBonusExpRatesAndEventStatesInTheOrderGmsSendsThem() {
        Char chr = Mockito.mock(Char.class);
        FieldEntryStates.send(chr);
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        Mockito.verify(chr, Mockito.times(GMS.length)).write(sent.capture());
        List<OutPacket> packets = sent.getAllValues();
        for (int i = 0; i < GMS.length; i++) {
            Assert.assertEquals("packet " + i, GMS[i].replace(" ", ""), PacketBytes.hex(packets.get(i)).replace(" ", ""));
        }
    }

    /**
     * Adele 2.txt 18:58:05.767: after the field's users and NPCs; the 2748 and 2723 records from v272 Lethe up to 250.txt
     * 20:25:02.761; the gauge clears from v272 lethe 2.txt 19:12:27.666.
     */
    private static final String[] GMS_AFTER_USERS = {
            "4102310000004BBEC4044CBEC4044DBEC40459BFC404CBBFC404CCBFC404CDBFC404D9BFC404C3C0C404C4C0C404AFC1C404"
                    + "CBC2C404CCC2C404CDC2C404CEC2C404CFC2C404D0C2C404D1C2C404D2C2C404D3C2C404D4C2C404D5C2C404D6C2C404"
                    + "D7C2C404D8C2C404D9C2C404DAC2C404DBC2C404DCC2C404DFC2C404EBC2C404ECC2C404EDC2C404EEC2C404EFC2C404"
                    + "01C3C4041EC3C4041FC3C40420C3C40424C3C40445C3C40461C3C40402C4C4041BC4C40433C4C40434C4C40435C4C404"
                    + "36C4C40437C4C404",
            "BD 0A 00",
            "AE 03 0000000000",
            "AF 03 00000000",
            "A4 0A 00000000",
            "F8 03 00000000",
            "2F 02 B3247D3F 3100 00 00000000 F53715F8 00000000 01 AB07 00 0000 01",
            "2F 02 B3247D3F 3100 01 00000000 F53715F8 00000000 01 AB07 01 0000 02",
            "2F 02 B3247D3F 3100 02 00000000 F53715F8 00000000 01 AB07 02 0000 03",
            "2F 02 B3247D3F 3000",
    };
    private static final int GMS_MS_SINCE_GAUGE_CHANGE = 132830147;

    @Test
    public void afterTheUsersTheKeptBuffSkillsAndTheEmptyListsGoOutAsOnGms() {
        Char chr = Mockito.mock(Char.class);
        Mockito.when(chr.getMsSinceGaugeChange()).thenReturn(GMS_MS_SINCE_GAUGE_CHANGE);
        Mockito.when(chr.nextExtraSystemSeq()).thenReturn(1, 2, 3);
        FieldEntryStates.sendAfterUsers(chr);
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        Mockito.verify(chr, Mockito.times(GMS_AFTER_USERS.length)).write(sent.capture());
        List<OutPacket> packets = sent.getAllValues();
        for (int i = 0; i < GMS_AFTER_USERS.length; i++) {
            Assert.assertEquals("packet " + i, GMS_AFTER_USERS[i].replace(" ", ""),
                    PacketBytes.hex(packets.get(i)).replace(" ", ""));
        }
    }

    @Test
    public void eachWriterMatchesItsGmsPacket() {
        Assert.assertEquals(GMS_AFTER_USERS[0], PacketBytes.hex(WvsContext.keptBuffSkillSet(new int[]{80002635, 80002636,
                80002637, 80002905, 80003019, 80003020, 80003021, 80003033, 80003267, 80003268, 80003503, 80003787,
                80003788, 80003789, 80003790, 80003791, 80003792, 80003793, 80003794, 80003795, 80003796, 80003797,
                80003798, 80003799, 80003800, 80003801, 80003802, 80003803, 80003804, 80003807, 80003819, 80003820,
                80003821, 80003822, 80003823, 80003841, 80003870, 80003871, 80003872, 80003876, 80003909, 80003937,
                80004098, 80004123, 80004147, 80004148, 80004149, 80004150, 80004151})).replace(" ", ""));
        PacketBytes.assertBytes(GMS_AFTER_USERS[1], FieldPacket.fieldFlag2748Off());
        PacketBytes.assertBytes(GMS_AFTER_USERS[2], FieldPacket.unk915Off());
        PacketBytes.assertBytes(GMS_AFTER_USERS[3], FieldPacket.unk916());
        PacketBytes.assertBytes(GMS_AFTER_USERS[4], FieldPacket.fieldRecords2723None());
        PacketBytes.assertBytes(GMS_AFTER_USERS[5], UserPool.userPairList(List.of()));
    }

    /** v272 Quanah World Start.txt 21:45:10.724: the two stat resets, then 1486 right before SET_FIELD. */
    @Test
    public void beforeTheSetFieldTheTwoStatsAreResetThen1486AsOnGms() {
        Char chr = Mockito.mock(Char.class);
        TemporaryStatManager tsm = Mockito.mock(TemporaryStatManager.class);
        Mockito.when(chr.getTemporaryStatManager()).thenReturn(tsm);
        FieldEntryStates.sendBeforeSetField(chr);
        InOrder order = Mockito.inOrder(tsm, chr);
        order.verify(tsm).resetOnClient(CharacterTemporaryStat.IncMobRateDummy);
        order.verify(tsm).resetOnClient(CharacterTemporaryStat.MobZoneState);
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        order.verify(chr).write(sent.capture());
        PacketBytes.assertBytes("CF 05 00000000", sent.getValue());
        PacketBytes.assertBytes("CF 05 00000000", FieldPacket.unkLocalInt1486());
    }

    /** v272 Lethe up to 250.txt 20:25:03.287, the answer to the client's In 1414 after the field loaded. */
    @Test
    public void fieldTagValuesAnswerTheFieldLoadedNoticeAsOnGms() {
        PacketBytes.assertBytes("32 03 00000000", FieldPacket.fieldTagIntInit(Map.of()));
    }

    @Test
    public void unfinishedMidnightRestIsAnnouncedAfterTheFieldEntryStates() {
        Char chr = Mockito.mock(Char.class);
        Mockito.when(chr.getQuestManager()).thenReturn(Mockito.mock(QuestManager.class));
        FieldEntryStates.sendQuestsArrived(chr);
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        Mockito.verify(chr).write(sent.capture());
        String hex = PacketBytes.hex(sent.getValue()).replace(" ", "");
        Assert.assertTrue(hex, hex.startsWith("C705"));
        Assert.assertTrue(hex, hex.endsWith("010000001B1E0000"));
        Assert.assertEquals(2 + 8 + 4 + 4, hex.length() / 2);
    }
}

package net.swordie.ms.client.character;

import net.swordie.ms.handlers.user.GameSettingHandler;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.WvsContext;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** The Skills store from In 433 is kept as sent and goes back out in Out 636. */
public class SkillSequencesTest {

    private static final String EMPTY_ROW_SAVE = "01 0000" + "00000000".repeat(15) + "010F00";

    private static InPacket packet(String hex) {
        String bytes = hex.replace(" ", "");
        byte[] data = new byte[bytes.length() / 2];
        for (int i = 0; i < data.length; i++) {
            data[i] = (byte) Integer.parseInt(bytes.substring(i * 2, i * 2 + 2), 16);
        }
        return new InPacket(data);
    }

    private static SkillSequences.Store sample() {
        List<Integer> skills = new ArrayList<>(List.of(1001005, 1101011, 1111003));
        while (skills.size() < SkillSequences.SKILLS_PER_ROW) {
            skills.add(0);
        }
        return new SkillSequences.Store(List.of(new SkillSequences.Row("a,b;c|d", skills)), List.of(1, 15, 0));
    }

    @Test
    public void decodesTheClientsSave() {
        SkillSequences.Store store = SkillSequences.decode(packet(EMPTY_ROW_SAVE)).orElseThrow();
        Assert.assertEquals(1, store.rows().size());
        Assert.assertEquals("", store.rows().get(0).name());
        Assert.assertEquals(SkillSequences.SKILLS_PER_ROW, store.rows().get(0).skills().size());
        Assert.assertEquals(List.of(1, 15, 0), store.tail());
    }

    @Test
    public void refusesWrongSizes() {
        Assert.assertTrue(SkillSequences.decode(packet("0B")).isEmpty());
        Assert.assertTrue(SkillSequences.decode(packet("01 00 00 00")).isEmpty());
        Assert.assertTrue(SkillSequences.decode(packet("00 01 0F 00 00")).isEmpty());
    }

    @Test
    public void textRoundTrip() {
        SkillSequences.Store store = sample();
        Assert.assertEquals(store, SkillSequences.fromText(SkillSequences.toText(store)));
        Assert.assertEquals(SkillSequences.Store.empty(),
                SkillSequences.fromText(SkillSequences.toText(SkillSequences.Store.empty())));
    }

    @Test
    public void emptyStoreIsTheLoginDefault() {
        PacketBytes.assertBytes("85 02 00 00 00 00", WvsContext.skillSequenceSkills(SkillSequences.Store.empty()));
    }

    @Test
    public void storeBytes() {
        OutPacket out = WvsContext.skillSequenceSkills(sample());
        PacketBytes.assertBytes("85 02 01 07 00 61 2C 62 3B 63 7C 64 "
                + "2D 46 0F 00 D3 CC 10 00 DB F3 10 00" + " 00 00 00 00".repeat(12) + " 01 0F 00", out);
    }

    @Test
    public void readsTheRunStartAndStopGmsClientsSend() {
        Assert.assertEquals(new SkillSequences.Run(true, SkillSequences.RUN_SKILLS, 1),
                GameSettingHandler.decodeSkillSequenceRun(packet("01 0C000000 01000000")).orElseThrow());
        Assert.assertEquals(SkillSequences.Run.STOP, GameSettingHandler.decodeSkillSequenceRun(packet("00")).orElseThrow());
        Assert.assertEquals(new SkillSequences.Run(true, SkillSequences.RUN_SKILLS_AND_ITEMS, 12),
                GameSettingHandler.decodeSkillSequenceRun(packet("01 0D000000 0C000000")).orElseThrow());
    }

    @Test
    public void refusesARunOutsideTheLayout() {
        Assert.assertTrue(GameSettingHandler.decodeSkillSequenceRun(packet("01")).isEmpty());
        Assert.assertTrue(GameSettingHandler.decodeSkillSequenceRun(packet("01 0C000000")).isEmpty());
        Assert.assertTrue(GameSettingHandler.decodeSkillSequenceRun(packet("01 0B000000 00000000")).isEmpty());
        Assert.assertTrue(GameSettingHandler.decodeSkillSequenceRun(packet("01 0C000000 0A000000")).isEmpty());
        Assert.assertTrue(GameSettingHandler.decodeSkillSequenceRun(packet("01 0D000000 FFFFFFFF")).isEmpty());
        Assert.assertTrue(GameSettingHandler.decodeSkillSequenceRun(packet("00 0C000000 00000000")).isEmpty());
    }
}

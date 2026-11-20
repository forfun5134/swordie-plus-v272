package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobSpeech;
import net.swordie.ms.world.field.Field;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.stream.Collectors;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** MOB_SPEAKING and the client's numbering of a template's speak entries, checked against GMS. */
public class MobSpeakingGoldenTest {

    private static final int MOB_OID = 0x00123456;

    @Test
    public void speakingBytes() {
        assertBytes("E806 56341200 03000000 00000000", MobPool.speaking(MOB_OID, 3, 0));
        assertBytes("E806 56341200 04000000 01000000", MobPool.speaking(MOB_OID, 4, 1));
    }

    @Test
    public void hillaCurseIsEntryThree() {
        Assert.assertEquals(3, MobSpeech.get(8870000, "skill4").index());
        Assert.assertEquals(0, MobSpeech.get(8870000, "attack3").index());
        Assert.assertEquals(1, MobSpeech.get(8870000, "attack5").index());
    }

    @Test
    public void papulatusRiftIsEntryTwo() {
        Assert.assertEquals(0, MobSpeech.get(8500021, "skill1").index());
        Assert.assertEquals(2, MobSpeech.get(8500021, "skill5").index());
    }

    @Test
    public void entriesFollowTheClientActionTable() {
        Assert.assertEquals(0, MobSpeech.get(8220023, "move").index());
        Assert.assertEquals(4, MobSpeech.get(8220023, "attack1").index());
        Assert.assertEquals(2, MobSpeech.get(8220023, "attack1").lines());
        Assert.assertEquals(8, MobSpeech.get(8220023, "attack5").index());
        Assert.assertEquals(9, MobSpeech.get(8220023, "skill1").index());
    }

    @Test
    public void infoEntriesComeFirst() {
        Assert.assertEquals(2, MobSpeech.get(9600318, "attack2").index());
        Assert.assertEquals(3, MobSpeech.get(9600318, "attack3").index());
    }

    private static List<String> sent(Field field) {
        ArgumentCaptor<OutPacket> out = ArgumentCaptor.forClass(OutPacket.class);
        verify(field, atLeast(0)).broadcastPacket(out.capture());
        return out.getAllValues().stream().map(p -> PacketBytes.hex(p).replace(" ", "")).collect(Collectors.toList());
    }

    /** Dodo (8220004) says its info line once when a hit takes it to 5,500,000 HP or below (GMS: 39% to 37%). */
    @Test
    public void infoLineSpeaksWhenHpPassesItsValue() {
        Field field = mock(Field.class);
        Mob mob = new Mob(8220004);
        mob.setObjectId(MOB_OID);
        mob.setField(field);
        MobSpeech.onHpDrop(mob, 5_700_000, 5_600_000);
        MobSpeech.onHpDrop(mob, 5_600_000, 5_400_000);
        MobSpeech.onHpDrop(mob, 5_400_000, 5_000_000);
        MobSpeech.onHpDrop(mob, 5_600_000, 0);
        Assert.assertEquals(List.of("E806" + "56341200" + "00000000" + "00000000"), sent(field));
    }

    @Test
    public void bothInfoLinesOfOneMobKeepTheirValues() {
        Field field = mock(Field.class);
        Mob mob = new Mob(9600318);
        mob.setObjectId(MOB_OID);
        mob.setField(field);
        MobSpeech.onHpDrop(mob, 40_000_000, 20_000_000);
        Assert.assertEquals(List.of("E806" + "56341200" + "00000000" + "00000000",
                "E806" + "56341200" + "01000000" + "00000000"), sent(field));
    }
}

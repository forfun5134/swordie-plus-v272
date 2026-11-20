package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.spy;

/** Quanah's lives, Quanah World Bosses.txt 22:03:57.306 (life 2 -> 1) and 22:04:58.672 (1 -> 0). */
public class EmergencyEscapeTest {

    @Test
    public void blessingEffectAsGmsSendsIt() {
        assertBytes("EF04 04 55DDC404 01 FFFFFFFF", UserPacket.effect(Effect.skillAffected(EmergencyEscape.MAPAE_BLESSING,
                EmergencyEscape.BLESSING_LEVEL, EmergencyEscape.NO_HP_SHOWN)));
    }

    @Test
    public void livesComeFromTheInspectorRecord() {
        Char chr = MockUtil.createChar();
        QuestManager qm = new QuestManager(chr);
        assertEquals("a new Inspector has both lives (GMS: life=2 at the first login)", 2, EmergencyEscape.lives(qm));
        qm.getOrCreateExRecord(DimensionalMissions.INSPECTOR)
                .setQrValue("exp=55200;level=5;rscoremaxr=0;life=1;pscore=750;rscore=50;rscoremax=50");
        assertEquals(1, EmergencyEscape.lives(qm));
    }

    @Test
    public void onlyQuanahFieldsHaveTheMapae() {
        assertTrue(EmergencyEscape.isQuanahField(693111006));
        assertTrue(EmergencyEscape.isQuanahField(EmergencyEscape.ESCAPE_FIELD));
        assertFalse(EmergencyEscape.isQuanahField(350160240));
    }

    @Test
    public void firstEntryGivesBothLivesAsGms() {
        List<OutPacket> sent = new ArrayList<>();
        Char chr = spy(MockUtil.createChar());
        doAnswer(call -> sent.add(call.getArgument(0))).when(chr).write(any(OutPacket.class));
        QuestManager qm = new QuestManager(chr);
        EmergencyEscape.giveFirstLives(chr, qm);
        assertEquals(1, sent.size());
        assertBytes("B500 0D 87BA0700 0600 6C6966653D32", sent.get(0));
        EmergencyEscape.giveFirstLives(chr, qm);
        assertEquals("the lives are given once", 1, sent.size());
    }

    @Test
    public void livesAlreadyCountedAreKept() {
        List<OutPacket> sent = new ArrayList<>();
        Char chr = spy(MockUtil.createChar());
        doAnswer(call -> sent.add(call.getArgument(0))).when(chr).write(any(OutPacket.class));
        QuestManager qm = new QuestManager(chr);
        qm.getOrCreateExRecord(DimensionalMissions.INSPECTOR).setQrValue("exp=0;level=5;life=0;run=1");
        EmergencyEscape.giveFirstLives(chr, qm);
        assertTrue(sent.isEmpty());
        assertEquals(0, EmergencyEscape.lives(qm));
    }
}

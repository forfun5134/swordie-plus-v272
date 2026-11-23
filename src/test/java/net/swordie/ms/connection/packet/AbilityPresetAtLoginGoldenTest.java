package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The saved Inner Ability preset goes out at login (client 0x146096260: unlock flag, then the preset index). */
public class AbilityPresetAtLoginGoldenTest {

    @Test
    public void theLoginPresetDoesNotAnswerARequest() {
        assertBytes("4001" + "00" + "02", WvsContext.characterPotentialChangePreset(2, false));
    }

    @Test
    public void aPresetChangeAnswersTheRequest() {
        assertBytes("4001" + "01" + "01", WvsContext.characterPotentialChangePreset(1));
    }
}

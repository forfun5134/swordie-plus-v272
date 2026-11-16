package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.Stat;
import org.junit.Test;

import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class TraitExpMessageGoldenTest {

    @Test
    public void severalTraitsInOneMessage() {
        assertBytes("B50013" + "0000D004" + "00000000" + "010000000300000005000000",
                WvsContext.message(MessagePacket.incNonCombatStatEXPMessage(
                        Map.of(Stat.craftEXP, 5, Stat.charismaEXP, 1, Stat.willEXP, 3))));
    }

    @Test
    public void traitBoostPotionLeavesTheDayLimitOut() {
        // gms-1113-v272-lethe-skip-arcane 2022 Channel 1 20:44:35.046
        assertBytes("B50013" + "00001000" + "00000000" + "202B0000",
                WvsContext.message(MessagePacket.incNonCombatStatEXPMessage(Map.of(Stat.charismaEXP, 11040), false)));
    }

    @Test
    public void oneTrait() {
        assertBytes("B50013" + "00004004" + "00000000" + "08000000",
                WvsContext.message(MessagePacket.incNonCombatStatEXPMessage(Stat.willEXP, 8)));
    }
}

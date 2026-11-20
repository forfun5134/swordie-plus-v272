package net.swordie.ms.connection.packet.field;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** BOSS_FIELD_SKILL_COOLTIME against GMS bytes. */
public class BossFieldSkillCooltimeGoldenTest {

    /** First Adversary Easy 22:19:01.276: Enduring Will cast. */
    @Test
    public void enduringWillStartsItsSixSecondCooltime() {
        assertBytes("760936C3C404701700000000000001", FieldPacket.bossFieldSkillCooltime(80003894, 6000, true));
    }

    /** Bosses 20261023 17:24:38.182: Hard Realities cast by the Awakened. */
    @Test
    public void hardRealitiesCastStartsThirtySeconds() {
        assertBytes("7609CEC3C404307500000000000001", FieldPacket.bossFieldSkillCooltime(80004046, 30000, true));
    }

    /** Bosses 20261023 17:24:38.483: after the swap, Fictious Visions waits 30 s (set by the fight, flag 0). */
    @Test
    public void fictiousVisionsAfterTheSwapIsSetByTheFight() {
        assertBytes("7609CFC3C404307500000000000000", FieldPacket.bossFieldSkillCooltime(80004047, 30000, false));
    }
}

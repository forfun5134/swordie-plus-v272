package net.swordie.ms.connection.packet;

import net.swordie.ms.life.mob.skill.MobCastingBarSkill;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** A boss's cast bar (Out 1800): it starts, then ends with a skill or an attack, as GMS v272 sends them. */
public class MobCastingBarGoldenTest {

    /** 2026-11-15 1355 Channel 1.txt 15:13:46.847: a Zakum arm's Petrified Regeneration, gauge 13 for 19.5 s. */
    @Test
    public void zakumRegenerationStarts() {
        assertBytes("0807 FB0D2B05 00 0D000000 2C4C0000 00 00 00",
                MobPool.castingBarSkill(0x052B0DFB, MobCastingBarSkill.start(13, 19500, false, false)));
    }

    /** Quanah Lethe.txt 18:11:10.296: the bar ends in skill 170 level 51 (action 30, skill1). */
    @Test
    public void endWithASkillSendsTheSkillAndLevel() {
        assertBytes("0807 FC298101 01 00 1E000000 AA000000 33000000",
                MobPool.castingBarSkill(0x018129FC, MobCastingBarSkill.end(false, 30, 170, 51, 0)));
    }

    /** Quanah World Bosses.txt 22:29:57.211: the bar ends in an attack (action 13, attack1), index 6. */
    @Test
    public void endWithAnAttackSendsTheAttackIndex() {
        assertBytes("0807 F5A21000 01 01 0D000000 06000000",
                MobPool.castingBarSkill(0x0010A2F5, MobCastingBarSkill.end(true, 13, 0, 0, 6)));
    }

    @Test
    public void endWithAnotherActionSendsNothingMore() {
        assertBytes("0807 F5A21000 01 01 00000000",
                MobPool.castingBarSkill(0x0010A2F5, MobCastingBarSkill.end(true, 0, 170, 51, 6)));
    }

    @Test
    public void aSuccessfulDuringSendsOnlyTheFlag() {
        assertBytes("0807 F5A21000 02 01",
                MobPool.castingBarSkill(0x0010A2F5, MobCastingBarSkill.during(true, 30, 170, 51)));
    }

    @Test
    public void reduceSendsTheReduceType() {
        assertBytes("0807 F5A21000 03 E8030000",
                MobPool.castingBarSkill(0x0010A2F5, MobCastingBarSkill.reduce(1000)));
    }
}

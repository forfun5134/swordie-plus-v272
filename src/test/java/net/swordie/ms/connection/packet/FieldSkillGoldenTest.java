package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.life.mob.skill.FieldSkillID;
import net.swordie.ms.world.field.fieldskill.FieldSkill;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** Field skill removal and the obstacle key that boss fields send around their field skills. */
public class FieldSkillGoldenTest {

    @Test
    public void fieldSkillClear() {
        assertBytes("8B03", FieldPacket.fieldSkillClear());
    }

    @Test
    public void fieldSkillRemove() {
        assertBytes("8903 B4860100 03000000",
                FieldPacket.fieldSkillRemove(new FieldSkill(FieldSkillID.GloomTentacle, 3)));
    }

    @Test
    public void obstacleSuppressKeyCleared() {
        assertBytes("6503 00000000", FieldPacket.obstacleSuppressKey(0));
    }
}

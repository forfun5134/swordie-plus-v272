package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.Summoned;
import net.swordie.ms.life.Summon;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * SUMMONED_SEQUENCE_ATTACK as the 272 client reads it (0x144673450: owner, summon object id; 0x1445e8520: type, skill,
 * level). It is not known on GMS yet, so the layout is the client's.
 */
public class ArachnidAttackModeTest {

    private static Summon spider(int ownerId, int objectId) {
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(ownerId);
        Summon spider = new Summon(-1);
        spider.setChr(owner);
        spider.setObjectId(objectId);
        spider.setSkillID(Job.TRUE_ARACHNID_REFLECTION_SUMMON_1);
        spider.setSlv(30);
        return spider;
    }

    @Test
    public void attackModeStartsWithTypeOne() {
        assertBytes("B206 20010000 39300000 01000000 1088D717 1E000000", Summoned.sequenceAttack(spider(288, 12345), true));
    }

    @Test
    public void attackModeEndsWithTypeTwo() {
        assertBytes("B206 20010000 39300000 02000000 1088D717 1E000000", Summoned.sequenceAttack(spider(288, 12345), false));
    }

    @Test
    public void aSpiderOutsideAFieldHasNoAttackMode() {
        assertFalse(ArachnidAttackMode.isOut(spider(288, 12345)));
    }
}

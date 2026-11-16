package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.EnterType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.Summon;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Lure Beacon's SUMMONED_CREATED as GMS sends it: no assist, no template, the standing device. */
public class LureBeaconGoldenTest {

    private static final int LURE_BEACON = 33121005;

    @Test
    public void lureBeaconSummonMatchesGms() {
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(0x10976A);
        Summon summon = new Summon(-1);
        summon.setChr(owner);
        summon.setObjectId(266113);
        summon.setSkillID(LURE_BEACON);
        summon.setCharLevel(200);
        summon.setSlv(10);
        summon.setSummonTerm(66);
        summon.setPosition(new Position(102, -336));
        summon.setMoveAction((byte) 4);
        summon.setMoveAbility(MoveAbility.Stop);
        summon.setAssistType(AssistType.None);
        summon.setTemplateId(0);
        summon.setBeforeFirstAttack(true);
        summon.setAttackActive(true);
        summon.setFlip(true);
        summon.setMaxWalkDistance(0);
        String expected = "8D066A971000810F0400ED62F901C80000000A0000006600B0FE040000000001000000000001000000000000000000D00101000100000000000000000000000000000000000000000000000000FFFFFFFF000000000000";
        assertEquals(expected.toLowerCase(), PacketBytes.hex(Summoned.summonedCreated(summon, EnterType.Animation)).replace(" ", "").toLowerCase());
    }

    @Test
    public void lureBeaconAreaEndsOneSecondBeforeTheBeacon() {
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(0x10976A);
        AffectedArea aa = new AffectedArea(LURE_BEACON);
        aa.setObjectId(2);
        aa.setOwner(owner);
        aa.setSkillID(LURE_BEACON);
        aa.setSlv(10);
        aa.setDelay((short) 10);
        aa.setRect(new Rect(-498, -586, 702, -86));
        aa.setPosition(new Position(102, -336));
        aa.setDuration(66000 - 10 * 100);
        assertBytes("8107 02 00 00 00 00 6A 97 10 00 ED 62 F9 01 0A 00 0A 00 0E FE FF FF B6 FD FF FF BE 02 00 00 AA FF FF FF"
                        + " 00 00 00 00 66 00 B0 FE 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00"
                        + " E8 FD 00 00 00 00 00 00 00 00 00 00 00 01 00 00 00 00 00",
                FieldPacket.affectedAreaCreated(aa));
    }
}

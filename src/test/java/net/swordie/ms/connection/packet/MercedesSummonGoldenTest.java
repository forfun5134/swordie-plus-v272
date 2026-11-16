package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.EnterType;
import net.swordie.ms.enums.LeaveType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.life.Summon;
import net.swordie.ms.util.Position;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Mercedes's summons as GMS sends them: Spirit of Elluel's SUMMONED_CREATED head, Unfading Glory's spirit moved. */
public class MercedesSummonGoldenTest {

    private static final int OPCODE_CHARS = 4;
    private static final int HEAD_CHARS = 88;
    private static final int SPIRIT_OF_ELLUEL = 400031007;
    private static final int UNFADING_GLORY_SPIRIT = 23141501;

    @Test
    public void spiritOfElluelHeadMatchesGms() {
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(0xCCDC84);
        Summon summon = new Summon(-1);
        summon.setChr(owner);
        summon.setObjectId(0xBBC3E0);
        summon.setSkillID(SPIRIT_OF_ELLUEL);
        summon.setCharLevel(261);
        summon.setSlv(13);
        summon.setPosition(new Position(1248, 110));
        summon.setMoveAction((byte) 4);
        summon.setMoveAbility(MoveAbility.WalkClone);
        summon.setAssistType(AssistType.None);
        summon.setBeforeFirstAttack(true);
        String actual = PacketBytes.hex(Summoned.summonedCreated(summon, EnterType.Animation)).replace(" ", "");
        assertEquals("84dccc00e0c3bb001ffdd717050100000d000000e0046e000400000800010000000000010000000000000000", actual.substring(OPCODE_CHARS, OPCODE_CHARS + HEAD_CHARS).toLowerCase());
    }

    @Test
    public void unfadingGloryMovedSpiritMatchesGms() {
        Summon spirit = unfadingGlorySpirit(0xB77C54);
        spirit.setPosition(new Position(32, 134));
        spirit.setSummonTermMs(38922);
        String actual = PacketBytes.hex(Summoned.summonedCreated(spirit, EnterType.Replaced)).replace(" ", "");
        assertEquals("8D0684DCCC00547CB7007D1C61010501000001000000200086000400000001030000000000010000000000000000000A9800000101000000000000000000000000000000000000000000000000FFFFFFFF000000000000", actual);
    }

    @Test
    public void unfadingGlorySpiritTakenOffForTheMoveMatchesGms() {
        Summon spirit = unfadingGlorySpirit(0xB77C4B);
        spirit.setReplaced(true);
        String actual = PacketBytes.hex(Summoned.summonedRemoved(spirit, LeaveType.REPLACED)).replace(" ", "");
        assertEquals("980684DCCC004B7CB70012", actual);
    }

    private static Summon unfadingGlorySpirit(int objectId) {
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(0xCCDC84);
        Summon spirit = new Summon(-1);
        spirit.setChr(owner);
        spirit.setObjectId(objectId);
        spirit.setSkillID(UNFADING_GLORY_SPIRIT);
        spirit.setCharLevel(261);
        spirit.setSlv(1);
        spirit.setMoveAction((byte) 4);
        spirit.setMoveAbility(MoveAbility.Stop);
        spirit.setAssistType(AssistType.Attack);
        spirit.setBeforeFirstAttack(true);
        spirit.setAttackActive(true);
        return spirit;
    }
}

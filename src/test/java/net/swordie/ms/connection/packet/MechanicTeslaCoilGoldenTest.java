package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.EnterType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.life.Summon;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Rock 'n Shock coils: each coil carries its own term, and the third one joins the three into a Tesla triangle. */
public class MechanicTeslaCoilGoldenTest {

    private static final int OWNER_ID = 1000001;
    private static final int ROCK_N_SHOCK = 35111002;

    private static Summon coil(Char owner, int objectId) {
        Summon summon = new Summon(-1);
        summon.setChr(owner);
        summon.setObjectId(objectId);
        summon.setSkillID(ROCK_N_SHOCK);
        summon.setCharLevel(200);
        summon.setSlv(10);
        summon.setMoveAction((byte) 4);
        summon.setMoveAbility(MoveAbility.Stop);
        summon.setAssistType(AssistType.None);
        summon.setTemplateId(0);
        summon.setBeforeFirstAttack(true);
        summon.setAttackActive(true);
        summon.setFlip(true);
        return summon;
    }

    private static Char owner() {
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(OWNER_ID);
        return owner;
    }

    @Test
    public void coilCarriesItsTermAndNoWalkDistance() {
        Summon summon = coil(owner(), 272125);
        summon.setPosition(new Position(-551, 154));
        summon.setCurFoothold((short) 134);
        summon.setSummonTermMs(97500);
        String expected = "8D0641420f00fd2604005ac01702c80000000a000000d9fd9a0004860000000100000000000100000000"
                + "000000000000dc7c01000100000000000000000000000000000000000000000000000000ffffffff000000000000";
        assertEquals(expected.toLowerCase(),
                PacketBytes.hex(Summoned.summonedCreated(summon, EnterType.Animation)).replace(" ", "").toLowerCase());
    }

    @Test
    public void triangleNamesTheCoilsOldestFirst() {
        Char owner = owner();
        List<Summon> coils = new ArrayList<>();
        coils.add(coil(owner, 272125));
        coils.add(coil(owner, 272128));
        coils.add(coil(owner, 272132));
        assertEquals("120441420f00fd26040000270400" + "04270400",
                PacketBytes.hex(UserPool.teslaTriangle(OWNER_ID, coils)).replace(" ", "").toLowerCase());
    }
}

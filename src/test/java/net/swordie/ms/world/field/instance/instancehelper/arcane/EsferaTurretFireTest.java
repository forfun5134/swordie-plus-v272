package net.swordie.ms.world.field.instance.instancehelper.arcane;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.user.EsferaGuardianHandler;
import net.swordie.ms.life.FieldAttackObj;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The turret's Erda goes when it fires, hit or miss: the client sends ESFERA_GUARDIAN_REQUEST on the key press and the
 * shell's attack only when it hits (272.3 0x1418d6ad0). Taking it from the attack let a missed shell cost nothing.
 */
public class EsferaTurretFireTest {

    private static final int CHAR_ID = 2;
    private static final int TURRET = 0x0F425E;
    /** the client's own, one per A press (console-20261127-0909.log): turret, rider, action 4, 1 */
    private static final String ERDA_SHELL = "5E 42 0F 00 02 00 00 00 04 00 00 00 01";
    private static final String SUPER_ERDA_SHELL = "5E 42 0F 00 02 00 00 00 05 00 00 00 01";

    private EsferaGuardianInstanceHelper helper;
    private Char chr;

    private static InPacket in(String hex) {
        String[] parts = hex.split(" ");
        byte[] b = new byte[parts.length];
        for (int i = 0; i < parts.length; i++) {
            b[i] = (byte) Integer.parseInt(parts[i], 16);
        }
        return new InPacket(b);
    }

    @Before
    public void setUp() {
        helper = new EsferaGuardianInstanceHelper();
        helper.setErda(60);
        Instance instance = mock(Instance.class);
        when(instance.getInstanceHelper()).thenReturn(helper);
        FieldAttackObj turret = new FieldAttackObj(18, 0, new Position(2300, 100), true);
        turret.setReserveID(CHAR_ID);
        Field field = mock(Field.class);
        when(field.getLifeByObjectID(TURRET)).thenReturn(turret);
        chr = mock(Char.class);
        when(chr.getId()).thenReturn(CHAR_ID);
        when(chr.getInstance()).thenReturn(instance);
        when(chr.getField()).thenReturn(field);
        when(chr.getScriptManager()).thenReturn(mock(ScriptManagerImpl.class));
    }

    @Test
    public void anErdaShellTakesItsSlotWhenFired() {
        EsferaGuardianHandler.handleEsferaGuardianRequest(chr, in(ERDA_SHELL));
        assertEquals(45, helper.getErda());
    }

    @Test
    public void aSuperErdaShellTakesThreeSlotsWhenFired() {
        EsferaGuardianHandler.handleEsferaGuardianRequest(chr, in(SUPER_ERDA_SHELL));
        assertEquals(15, helper.getErda());
    }

    @Test
    public void theShellsHitTakesNothingMore() {
        EsferaGuardianHandler.handleEsferaGuardianRequest(chr, in(ERDA_SHELL));
        AttackInfo hit = new AttackInfo();
        hit.skillId = EsferaGuardianInstanceHelper.SHELL;
        helper.onAttackAccepted(chr, hit);
        assertEquals(45, helper.getErda());
    }

    @Test
    public void anotherPlayersTurretFiresNothingHere() {
        EsferaGuardianHandler.handleEsferaGuardianRequest(chr, in("5E 42 0F 00 09 00 00 00 04 00 00 00 01"));
        assertEquals(60, helper.getErda());
    }

    /** The client only fires with the Erda for the shell; a shot the gauge can't pay for takes nothing. */
    @Test
    public void aShellTheGaugeCantPayForTakesNothing() {
        helper.setErda(10);
        EsferaGuardianHandler.handleEsferaGuardianRequest(chr, in(ERDA_SHELL));
        assertEquals(10, helper.getErda());
    }

    /** Only the turret's two attacks are shells (actions 4 and 5); any other action is no shot. */
    @Test
    public void anotherTurretActionTakesNothing() {
        EsferaGuardianHandler.handleEsferaGuardianRequest(chr, in("5E 42 0F 00 02 00 00 00 01 00 00 00 01"));
        assertEquals(60, helper.getErda());
    }
}

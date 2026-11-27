package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.arcane.EsferaGuardianInstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.arcane.HungryMutoInstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.arcane.MidnightChaserInstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.arcane.RanheimDefenseInstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.arcane.SpiritSaviorInstanceHelper;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The Arcane River games' exit button. The 272.3 client (sender 0x144b3e8a0) sends int type, int field type - the
 * bytes below are its own - so a check against the map id dropped every press.
 */
public class ArcaneGameExitTest {

    private static final int IN_A_GAME_MAP = 921170050;

    private static InPacket exit(int type, int fieldType) {
        byte[] b = new byte[8];
        for (int i = 0; i < 4; i++) {
            b[i] = (byte) (type >>> (8 * i));
            b[4 + i] = (byte) (fieldType >>> (8 * i));
        }
        return new InPacket(b);
    }

    private static void press(InstanceHelper helper, int type, int fieldType, int exitMap) throws Exception {
        Instance instance = mock(Instance.class);
        Field f = InstanceHelper.class.getDeclaredField("instance");
        f.setAccessible(true);
        f.set(helper, instance);
        when(instance.getInstanceHelper()).thenReturn(helper);
        List<Char> chars = new ArrayList<>();
        when(instance.getChars()).thenReturn(chars);
        Char chr = mock(Char.class);
        chars.add(chr);
        when(chr.getInstance()).thenReturn(instance);
        when(chr.getFieldID()).thenReturn(IN_A_GAME_MAP);
        when(chr.getScriptManager()).thenReturn(mock(ScriptManagerImpl.class));
        when(chr.getTemporaryStatManager()).thenReturn(mock(TemporaryStatManager.class));

        SpecialGameExitHandler.handleSpecialGameExit(chr, exit(type, fieldType));

        verify(instance).removeChar(chr, exitMap, 0, true, false);
        verify(chr, never()).dispose();
    }

    @Test
    public void hungryMutoLeaves() throws Exception {
        press(new HungryMutoInstanceHelper(), 13, 148, HungryMutoInstanceHelper.EXIT);
    }

    @Test
    public void hungryMutoIsNoLongerInGame() throws Exception {
        HungryMutoInstanceHelper helper = new HungryMutoInstanceHelper();
        Instance instance = mock(Instance.class);
        Field f = InstanceHelper.class.getDeclaredField("instance");
        f.setAccessible(true);
        f.set(helper, instance);
        when(instance.getChars()).thenReturn(new ArrayList<>());
        Char chr = mock(Char.class);
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        when(chr.getScriptManager()).thenReturn(sm);
        helper.leave(chr);
        verify(sm).setQRValue(eq(HungryMutoInstanceHelper.WEEKLY_QR), eq("inGame"), eq("0"));
    }

    @Test
    public void midnightChaserLeaves() throws Exception {
        press(new MidnightChaserInstanceHelper(), 12, 318, MidnightChaserInstanceHelper.EXIT);
    }

    @Test
    public void spiritSaviorLeaves() throws Exception {
        press(new SpiritSaviorInstanceHelper(), 3, 168, SpiritSaviorInstanceHelper.EXIT);
    }

    @Test
    public void ranheimDefenseLeaves() throws Exception {
        press(new RanheimDefenseInstanceHelper(), 12, 286, RanheimDefenseInstanceHelper.EXIT);
    }

    @Test
    public void esferaGuardianLeaves() throws Exception {
        press(new EsferaGuardianInstanceHelper(), 12, 282, EsferaGuardianInstanceHelper.EXIT);
    }
}

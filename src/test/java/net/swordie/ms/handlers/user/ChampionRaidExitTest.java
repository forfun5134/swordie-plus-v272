package net.swordie.ms.handlers.user;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.union.ChampionRaid;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.world.field.instance.Instance;
import org.junit.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Map;

import static org.junit.Assert.assertFalse;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The Champion Raid's exit button (Etc.wz ExitButton field type 409, "Do you want to leave the Champion Raid?"). The
 * client sends int type, int field type, so the map check every other field passes dropped the press.
 */
public class ChampionRaidExitTest {

    private static final int RAID_FIELD_TYPE = 409;
    /** The button's own type number: the raid is told apart by its map, so any number leaves. */
    private static final int ANY_TYPE = 7;

    private static InPacket exit(int type, int fieldType) {
        byte[] b = new byte[8];
        for (int i = 0; i < 4; i++) {
            b[i] = (byte) (type >>> (8 * i));
            b[4 + i] = (byte) (fieldType >>> (8 * i));
        }
        return new InPacket(b);
    }

    private static Char inRaid(int fieldId, Instance instance, Client client, ScriptManagerImpl sm) {
        Char chr = mock(Char.class);
        when(chr.getFieldID()).thenReturn(fieldId);
        when(chr.getInstance()).thenReturn(instance);
        when(chr.getClient()).thenReturn(client);
        when(chr.getScriptManager()).thenReturn(sm);
        return chr;
    }

    @SuppressWarnings("unchecked")
    private static Map<Client, Object> runsByClient() throws Exception {
        Field f = ChampionRaid.class.getDeclaredField("runsByClient");
        f.setAccessible(true);
        return (Map<Client, Object>) f.get(null);
    }

    @Test
    public void theExitButtonEndsTheRunAndLeavesToTheExit() throws Exception {
        Instance instance = mock(Instance.class);
        Client client = mock(Client.class);
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char owner = inRaid(ChampionRaid.STAGES[2], instance, client, sm);
        Class<?> runClass = Class.forName(ChampionRaid.class.getName() + "$Run");
        Constructor<?> ctor = runClass.getDeclaredConstructor(Char.class, Instance.class);
        ctor.setAccessible(true);
        runsByClient().put(client, ctor.newInstance(owner, instance));

        SpecialGameExitHandler.handleSpecialGameExit(owner, exit(ANY_TYPE, RAID_FIELD_TYPE));

        verify(sm).warpInstanceOut(ChampionRaid.EXIT, 0);
        verify(owner, never()).dispose();
        assertFalse("the run is over", runsByClient().containsKey(client));
    }

    @Test
    public void withoutARunTheButtonStillLeaves() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = inRaid(ChampionRaid.STAGES[0], mock(Instance.class), mock(Client.class), sm);

        SpecialGameExitHandler.handleSpecialGameExit(chr, exit(ANY_TYPE, RAID_FIELD_TYPE));

        verify(sm).warpInstanceOut(ChampionRaid.EXIT, 0);
        verify(chr, never()).dispose();
    }

    @Test
    public void outsideTheRaidTheButtonIsNotTheRaids() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = inRaid(ChampionRaid.CABIN, mock(Instance.class), mock(Client.class), sm);

        SpecialGameExitHandler.handleSpecialGameExit(chr, exit(ANY_TYPE, RAID_FIELD_TYPE));

        verify(sm, never()).warpInstanceOut(anyInt(), anyInt());
        verify(chr).dispose();
    }
}

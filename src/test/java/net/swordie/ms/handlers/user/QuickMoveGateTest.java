package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.life.android.Android;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import org.junit.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A Quick Move click runs only an entry the current map offers: both the click by code (USER_QUICK_MOVE_SCRIPT, as
 * GMS v272 sends it from the town list) and the click by NPC (MAKE_ENTER_FIELD_PACKET_FOR_QUICK_MOVE).
 */
public class QuickMoveGateTest {

    private static final int HENESYS = 100000000;
    private static final int HILL_NORTH_OF_HENESYS = 100010000;
    private static final int MONSTER_PARK_CODE = 111;
    private static final int MONSTER_PARK_NPC = 9071003;
    private static final String MONSTER_PARK_SCRIPT = "mParkShuttle";

    private final ScriptManagerImpl scripts = mock(ScriptManagerImpl.class);

    private Char chrIn(int fieldId, boolean inInstance) {
        Char chr = mock(Char.class);
        Field field = mock(Field.class);
        when(field.getId()).thenReturn(fieldId);
        when(field.isChannelField()).thenReturn(!inInstance);
        when(chr.getField()).thenReturn(field);
        when(chr.getFieldID()).thenReturn(fieldId);
        when(chr.getInstance()).thenReturn(inInstance ? mock(Instance.class) : null);
        when(chr.getLevel()).thenReturn((short) 200);
        when(chr.getQuestManager()).thenReturn(mock(QuestManager.class));
        when(chr.getScriptManager()).thenReturn(scripts);
        return chr;
    }

    private static InPacket intPacket(int value) {
        return new InPacket(new byte[]{(byte) value, (byte) (value >> 8), (byte) (value >> 16), (byte) (value >> 24)});
    }

    private void clickByCode(Char chr) {
        MigrationHandler.handleUserQuickMoveScript(chr, intPacket(MONSTER_PARK_CODE));
    }

    private void clickByNpc(Char chr) {
        MigrationHandler.handleMakeEnterFieldPacketForQuickMove(chr, intPacket(MONSTER_PARK_NPC));
    }

    private void assertRan() {
        verify(scripts).startScript(MONSTER_PARK_NPC, MONSTER_PARK_NPC, MONSTER_PARK_SCRIPT, ScriptType.Npc);
    }

    private void assertRejected(Char chr) {
        verify(scripts, never()).startScript(anyInt(), anyInt(), anyString(), any(ScriptType.class));
        verify(chr).dispose();
    }

    @Test
    public void byCodeRunsInHenesys() {
        clickByCode(chrIn(HENESYS, false));
        assertRan();
    }

    @Test
    public void byCodeRejectedOnHuntingMap() {
        Char chr = chrIn(HILL_NORTH_OF_HENESYS, false);
        clickByCode(chr);
        assertRejected(chr);
    }

    @Test
    public void byCodeRejectedInInstance() {
        Char chr = chrIn(HENESYS, true);
        clickByCode(chr);
        assertRejected(chr);
    }

    @Test
    public void longerPacketOpensNoShop() {
        Char chr = chrIn(HENESYS, false);
        when(chr.getAndroid()).thenReturn(mock(Android.class));
        MigrationHandler.handleUserQuickMoveScript(chr, new InPacket(new byte[4 * Integer.BYTES]));
        verify(scripts, never()).openShop(anyInt());
        verify(scripts, never()).startScript(anyInt(), anyInt(), anyString(), any(ScriptType.class));
        verify(chr).dispose();
    }

    @Test
    public void byNpcRunsInHenesys() {
        clickByNpc(chrIn(HENESYS, false));
        assertRan();
    }

    @Test
    public void byNpcRejectedOnHuntingMap() {
        Char chr = chrIn(HILL_NORTH_OF_HENESYS, false);
        clickByNpc(chr);
        assertRejected(chr);
    }

    @Test
    public void byNpcRejectedInInstance() {
        Char chr = chrIn(HENESYS, true);
        clickByNpc(chr);
        assertRejected(chr);
    }
}

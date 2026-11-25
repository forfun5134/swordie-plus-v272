package net.swordie.ms.scripts;

import net.swordie.ms.client.character.BlueberryFarm;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.field.Field;
import org.junit.Rule;
import org.junit.Test;
import org.python.util.PythonInterpreter;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Miho at the Blueberry Farm (the pass: EventRewardItemScriptsRuntimeTest), run on a mocked script manager with GMS v272's dialog (Hayato ToO Quests Boss Kai.txt). */
public class BlueberryFarmScriptsTest {

    static final int HENESYS = 100000000;
    static final String PASS = "scripts/item/consume_2832350.py";
    private static final String MIHO = "scripts/npc/npc_9063600.py";

    @Rule
    public StandInDatabase database = new StandInDatabase();

    private static void run(ScriptManagerImpl sm, Char chr, String file) {
        try (PythonInterpreter py = new PythonInterpreter()) {
            py.set("sm", sm);
            py.set("chr", chr);
            py.set("parentID", 2832350);
            py.execfile(file);
        }
    }

    static Char player(int fieldId, int job) {
        Char chr = MockUtil.createChar();
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().getCharacterStat().setLevel(270);
        chr.getAvatarData().getCharacterStat().setJob(job);
        chr.setField(new Field(fieldId));
        // the farm's record as the login loads it (an ex record), so no quest data is read
        chr.getQuestManager().getQuests().put(BlueberryFarm.RECORD, new Quest(BlueberryFarm.RECORD, QuestStatus.Started));
        return chr;
    }

    static ScriptManagerImpl sm(int fieldId) {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        when(sm.getFieldID()).thenReturn(fieldId);
        when(sm.sendAskYesNo(anyString())).thenReturn(true);
        return sm;
    }

    static String value(Char chr, String key) {
        return chr.getQuestManager().getQuestById(BlueberryFarm.RECORD).getProperty(key);
    }

    @Test
    public void mihoLetsAPassHolderIntoItsOwnFarm() {
        Char chr = player(BlueberryFarm.ENTRANCE, 112);
        BlueberryFarm.openPass(chr, System.currentTimeMillis());
        ScriptManagerImpl sm = sm(BlueberryFarm.ENTRANCE);
        when(sm.sendNext(anyString())).thenReturn(1);

        run(sm, chr, MIHO);

        verify(sm).sendNext(startsWith("The Blueberries have grown way too vicious...\nI wish someone would help me out..."));
        verify(sm).warpInstanceIn(BlueberryFarm.FARM, 0);
    }

    @Test
    public void mihoKeepsOutACharacterWithoutAPass() {
        Char chr = player(BlueberryFarm.ENTRANCE, 112);
        ScriptManagerImpl sm = sm(BlueberryFarm.ENTRANCE);
        when(sm.sendNext(anyString())).thenReturn(1);

        run(sm, chr, MIHO);

        verify(sm, never()).warpInstanceIn(anyInt(), anyInt());
    }

    /** GMS: the five Says in order, then the menu again. */
    @Test
    public void mihoTellsTheRulesThenAsksAgain() {
        Char chr = player(BlueberryFarm.ENTRANCE, 112);
        ScriptManagerImpl sm = sm(BlueberryFarm.ENTRANCE);
        when(sm.sendNext(anyString())).thenReturn(2, 1, 99);

        run(sm, chr, MIHO);

        verify(sm).sendNext(BlueberryFarm.RULES);
        verify(sm).sendSay(contains("Once harvest progress reaches 100%, you will leave the map"));
        verify(sm).sendSay(contains("Multi KOs will not occur!"));
        verify(sm).sendSay(contains("your progress will be saved"));
        verify(sm).sendSay("Then, I'm counting on you!");
        verify(sm, times(2)).sendNext(startsWith("The Blueberries have grown way too vicious"));
        verify(sm, never()).warpInstanceIn(anyInt(), anyInt());
    }
}

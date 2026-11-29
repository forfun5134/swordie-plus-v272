package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.ext.ServerHooks;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.python.core.PyException;
import org.python.util.PythonInterpreter;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * An automated character's shortcut through the goddesses (quest 1461) only runs once the quest really starts: one
 * under its level gets no 5th job and no V skills.
 */
public class FifthJobGoddessesAutomatedTest {
    private static final String SCRIPT = "scripts/quest/q1461s.py";

    private final Char chr = mock(Char.class);
    private final Job job = mock(Job.class);
    private final ServerHooks.Hooks automated = new ServerHooks.Hooks() {
        @Override public boolean isAutomated(Char c) {
            return c == chr;
        }
    };

    @Before public void setUp() {
        Inventory consume = mock(Inventory.class);
        when(consume.getEmptySlots()).thenReturn(10);
        when(chr.getInventoryByType(InvType.CONSUME)).thenReturn(consume);
        when(chr.getJobHandler()).thenReturn(job);
        ServerHooks.register(automated);
    }

    @After public void tearDown() {
        ServerHooks.unregister(automated);
    }

    private String run(boolean startable) {
        try (var py = new PythonInterpreter()) {
            py.exec("class Stop(Exception):\n"
                    + "    pass\n"
                    + "class Sm:\n"
                    + "    def __init__(self):\n"
                    + "        self.calls = []\n"
                    + "    def hasQuest(self, q): return False\n"
                    + "    def hasQuestCompleted(self, q): return False\n"
                    + "    def startQuestIfAble(self, q):\n"
                    + "        self.calls.append('startQuestIfAble')\n"
                    + "        return " + (startable ? "True" : "False") + "\n"
                    + "    def dispose(self):\n"
                    + "        raise Stop()\n"
                    + "    def __getattr__(self, name):\n"
                    + "        def call(*args):\n"
                    + "            self.calls.append(name)\n"
                    + "        return call\n"
                    + "sm = Sm()\n"
                    + "parentID = 1461\n");
            py.set("chr", chr);
            try {
                py.execfile(SCRIPT);
            } catch (PyException e) {
                if (!e.toString().contains("Stop")) {
                    throw e;
                }
            }
            return py.eval("','.join(sm.calls)").toString();
        }
    }

    @Test public void oneUnderTheLevelGetsNoFifthJob() {
        String calls = run(false);
        verify(job, never()).GiveVSkills(any());
        assertEquals("startQuestIfAble", calls);
    }

    @Test public void oneThatStartsTheQuestGetsTheShortcut() {
        String calls = run(true);
        verify(job, times(1)).GiveVSkills(chr);
        assertEquals("startQuestIfAble,completeQuestNoCheck,completeQuestNoCheck,completeQuestNoCheck,completeQuest,"
                + "completeQuestNoCheck", calls);
    }
}

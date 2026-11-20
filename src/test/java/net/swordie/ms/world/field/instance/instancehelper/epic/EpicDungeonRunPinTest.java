package net.swordie.ms.world.field.instance.instancehelper.epic;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.invocation.Invocation;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ScheduledFuture;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;

/**
 * What Angler Company and Nightmare Paradise send and do on a death, the next-stage portal, a failed run and a
 * finished run (story and normal), every packet by its bytes, pinned before the two share their run steps.
 */
public class EpicDungeonRunPinTest {

    private static final int CHAR_ID = 7;

    private final List<Runnable> timers = new ArrayList<>();
    private Char chr;
    private Instance instance;
    private ScriptManagerImpl sm;
    private QuestManager qm;

    private static void set(Object o, String name, Object value) throws ReflectiveOperationException {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (f.getName().equals(name)) {
                    f.setAccessible(true);
                    f.set(o, value);
                    return;
                }
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static void call(Object o, String name, Class<?> type, Object arg) throws ReflectiveOperationException {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) {
                if (m.getName().equals(name) && Arrays.equals(m.getParameterTypes(), new Class<?>[]{type})) {
                    m.setAccessible(true);
                    m.invoke(o, arg);
                    return;
                }
            }
        }
        throw new NoSuchMethodException(name);
    }

    private static String arg(Object a) {
        if (a instanceof OutPacket p) {
            return Arrays.toString(p.getData());
        }
        if (a instanceof Char) {
            return "chr";
        }
        return String.valueOf(a);
    }

    private String transcript() {
        List<Invocation> calls = new ArrayList<>();
        for (Object mock : new Object[]{chr, sm, qm, instance}) {
            calls.addAll(Mockito.mockingDetails(mock).getInvocations());
            Mockito.clearInvocations(mock);
        }
        calls.sort(Comparator.comparingInt(Invocation::getSequenceNumber));
        List<String> lines = new ArrayList<>();
        for (Invocation i : calls) {
            String name = i.getMethod().getName();
            if (!name.startsWith("get") && !name.startsWith("has")) {
                lines.add(i.getMock().getClass().getSimpleName().split("\\$")[0] + "." + name + "("
                        + Arrays.stream(i.getArguments()).map(EpicDungeonRunPinTest::arg)
                        .collect(Collectors.joining(", ")) + ")");
            }
        }
        return String.join("\n", lines);
    }

    private InstanceHelper helper(InstanceHelper h, boolean story, int stage, int deathsLeft, boolean cleared)
            throws ReflectiveOperationException {
        chr = Mockito.mock(Char.class);
        instance = Mockito.mock(Instance.class);
        sm = Mockito.mock(ScriptManagerImpl.class);
        qm = Mockito.mock(QuestManager.class);
        Mockito.when(chr.getId()).thenReturn(CHAR_ID);
        Mockito.when(chr.getInstance()).thenReturn(instance);
        Mockito.when(chr.getScriptManager()).thenReturn(sm);
        Mockito.when(chr.getQuestManager()).thenReturn(qm);
        Mockito.when(instance.getChr()).thenReturn(chr);
        set(h, "instance", instance);
        set(h, "story", story);
        set(h, "stage", stage);
        set(h, "deathsLeft", deathsLeft);
        set(h, "cleared", cleared);
        return h;
    }

    private String run(InstanceHelper h, boolean story) throws ReflectiveOperationException {
        StringBuilder out = new StringBuilder();
        try (MockedStatic<EventManager> events = Mockito.mockStatic(EventManager.class)) {
            events.when(() -> EventManager.addEvent(Mockito.any(Runnable.class), Mockito.anyLong())).thenAnswer(a -> {
                timers.add(a.getArgument(0));
                return Mockito.mock(ScheduledFuture.class);
            });

            helper(h, story, 2, 2, false);
            h.onChrDeath(chr);
            out.append("death 1:\n").append(transcript());
            h.onChrDeath(chr);
            out.append("\ndeath 2:\n").append(transcript());
            runTimers();
            out.append("\nfail timer:\n").append(transcript());
            h.onChrDeath(chr);
            out.append("\ndeath after the end:\n").append(transcript());

            helper(h, story, 2, 0, false);
            set(h, "finished", false);
            call(h, "nextStage", Char.class, chr);
            out.append("\nportal before the clear:\n").append(transcript());
            set(h, "cleared", true);
            call(h, "nextStage", Char.class, chr);
            out.append("\nportal after the clear:\n").append(transcript());
            call(h, "fail", String.class, "Time's up!");
            out.append("\nfail after the clear:\n").append(transcript());

            helper(h, story, 2, 0, false);
            set(h, "finished", false);
            call(h, "finish", Char.class, chr);
            out.append("\nfinish:\n").append(transcript());
            runTimers();
            out.append("\nfinish timer:\n").append(transcript());
        }
        return out.toString();
    }

    private void runTimers() {
        List<Runnable> due = new ArrayList<>(timers);
        timers.clear();
        due.forEach(Runnable::run);
    }

    @Test
    public void anglerCompany() throws ReflectiveOperationException {
        assertEquals(ANGLER_NORMAL, run(new AnglerCompanyInstanceHelper(), false));
        assertEquals(ANGLER_STORY, run(new AnglerCompanyInstanceHelper(), true));
    }

    @Test
    public void nightmareParadise() throws ReflectiveOperationException {
        assertEquals(NIGHTMARE_NORMAL, run(new NightmareParadiseInstanceHelper(), false));
        assertEquals(NIGHTMARE_STORY, run(new NightmareParadiseInstanceHelper(), true));
    }

    private static final String ANGLER_NORMAL = ""
            + "death 1:\n"
            + "Char.write([52, 5, 7, 0, 0, 0, 1, 0, 0, 0])\n"
            + "death 2:\n"
            + "Char.write([52, 5, 7, 0, 0, 0, 0, 0, 0, 0])\n"
            + "ScriptManagerImpl.progressMessageFont(You've fallen too many times. Your progress up to the last cleared stage is kept.)\n"
            + "fail timer:\n"
            + "Instance.removeChar(chr, 993253200, 0, true, false)\n"
            + "death after the end:\n"
            + "\n"
            + "portal before the clear:\n"
            + "ScriptManagerImpl.progressMessageFont(Clear the stage first.)\n"
            + "Char.dispose()\n"
            + "portal after the clear:\n"
            + "Char.warp(993250800)\n"
            + "fail after the clear:\n"
            + "\n"
            + "finish:\n"
            + "Instance.removeChar(chr, 993253250, 0, true, false)\n"
            + "finish timer:\n"
            + "";
    private static final String ANGLER_STORY = ""
            + "death 1:\n"
            + "Char.write([52, 5, 7, 0, 0, 0, 1, 0, 0, 0])\n"
            + "death 2:\n"
            + "Char.write([52, 5, 7, 0, 0, 0, 0, 0, 0, 0])\n"
            + "ScriptManagerImpl.progressMessageFont(You've fallen too many times.)\n"
            + "fail timer:\n"
            + "Instance.removeChar(chr, 410007000, 0, true, false)\n"
            + "death after the end:\n"
            + "\n"
            + "portal before the clear:\n"
            + "ScriptManagerImpl.progressMessageFont(Clear the stage first.)\n"
            + "Char.dispose()\n"
            + "portal after the clear:\n"
            + "Char.warp(993254200)\n"
            + "fail after the clear:\n"
            + "\n"
            + "finish:\n"
            + "ScriptManagerImpl.completeQuestNoRewards(27112)\n"
            + "ScriptManagerImpl.completeQuestNoRewards(27113)\n"
            + "ScriptManagerImpl.completeQuestNoRewards(27114)\n"
            + "Instance.removeChar(chr, 410007000, 0, true, false)\n"
            + "finish timer:\n"
            + "";
    private static final String NIGHTMARE_NORMAL = ""
            + "death 1:\n"
            + "Char.write([52, 5, 7, 0, 0, 0, 1, 0, 0, 0])\n"
            + "death 2:\n"
            + "Char.write([52, 5, 7, 0, 0, 0, 0, 0, 0, 0])\n"
            + "ScriptManagerImpl.progressMessageFont(You've fallen too many times. Your progress up to the last cleared stage is kept.)\n"
            + "fail timer:\n"
            + "Instance.removeChar(chr, 993271400, 0, true, false)\n"
            + "death after the end:\n"
            + "\n"
            + "portal before the clear:\n"
            + "ScriptManagerImpl.progressMessageFont(Clear the stage first.)\n"
            + "Char.dispose()\n"
            + "portal after the clear:\n"
            + "Char.warp(993270400)\n"
            + "fail after the clear:\n"
            + "\n"
            + "finish:\n"
            + "Instance.removeChar(chr, 993271450, 0, true, false)\n"
            + "finish timer:\n"
            + "";
    private static final String NIGHTMARE_STORY = ""
            + "death 1:\n"
            + "Char.write([52, 5, 7, 0, 0, 0, 1, 0, 0, 0])\n"
            + "death 2:\n"
            + "Char.write([52, 5, 7, 0, 0, 0, 0, 0, 0, 0])\n"
            + "ScriptManagerImpl.progressMessageFont(You've fallen too many times.)\n"
            + "fail timer:\n"
            + "Instance.removeChar(chr, 410007520, 0, true, false)\n"
            + "death after the end:\n"
            + "\n"
            + "portal before the clear:\n"
            + "ScriptManagerImpl.progressMessageFont(Clear the stage first.)\n"
            + "Char.dispose()\n"
            + "portal after the clear:\n"
            + "Char.warp(993274200)\n"
            + "fail after the clear:\n"
            + "\n"
            + "finish:\n"
            + "ScriptManagerImpl.completeQuestNoRewards(27141)\n"
            + "ScriptManagerImpl.completeQuestNoRewards(27142)\n"
            + "ScriptManagerImpl.completeQuestNoRewards(27143)\n"
            + "Instance.removeChar(chr, 410007520, 0, true, false)\n"
            + "finish timer:\n"
            + "";
}

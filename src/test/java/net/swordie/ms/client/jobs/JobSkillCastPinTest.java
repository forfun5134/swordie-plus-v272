package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.adventurer.BeastTamer;
import net.swordie.ms.client.jobs.adventurer.PinkBean;
import net.swordie.ms.client.jobs.adventurer.magician.Bishop;
import net.swordie.ms.client.jobs.anima.Lara;
import net.swordie.ms.client.jobs.flora.Illium;
import net.swordie.ms.client.jobs.resistance.BattleMage;
import net.swordie.ms.client.jobs.resistance.Mechanic;
import net.swordie.ms.client.jobs.resistance.Xenon;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.Answers;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.invocation.Invocation;
import org.mockito.invocation.InvocationOnMock;
import org.mockito.stubbing.Answer;

import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.TreeSet;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;
import java.util.concurrent.ScheduledFuture;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;

/**
 * Every skill id a class names, cast through its handleSkill on a stand-in character (every getter answers, the
 * skill data answers by stat, chance rolls lost, timers kept): every call on the character, its buffs and its map,
 * in one digest per class, pinned before the classes' skill switches were split.
 */
public class JobSkillCastPinTest {

    private static String arg(Object a) {
        if (a instanceof OutPacket p) {
            return Arrays.toString(p.getData());
        }
        if (a instanceof Option o) {
            return "opt(n" + o.nOption + " r" + o.rOption + " t" + o.tOption + " x" + o.xOption + ")";
        }
        if (a == null) {
            return "null";
        }
        if (Mockito.mockingDetails(a).isMock()) {
            return "stand-in";
        }
        if (a.getClass().isArray()) {
            return a.getClass().getSimpleName();
        }
        String text = String.valueOf(a);
        return text.matches("(?s).*@[0-9a-f]+$") ? a.getClass().getSimpleName() : text;
    }

    /** A cast that keeps calling (a loop on a stand-in that never empties): stopped, and written down as such. */
    private static final class EndlessCast extends RuntimeException {
    }

    /** Answers every call: zeros, empty collections, and one quiet stand-in per type that records nothing. */
    private static final class StandIn implements Answer<Object> {
        private static final int CALLS_PER_CAST = 5000;
        private final Map<Class<?>, Object> made = new HashMap<>();
        private int calls;

        @Override
        public Object answer(InvocationOnMock invocation) {
            if (++calls > CALLS_PER_CAST) {
                throw new EndlessCast();
            }
            return valueOf(invocation.getMethod().getReturnType());
        }

        private Object valueOf(Class<?> type) {
            if (type == void.class) {
                return null;
            }
            if (type.isPrimitive()) {
                if (type == boolean.class) {
                    return false;
                }
                if (type == long.class) {
                    return 0L;
                }
                if (type == double.class) {
                    return 0D;
                }
                if (type == float.class) {
                    return 0F;
                }
                if (type == short.class) {
                    return (short) 0;
                }
                if (type == byte.class) {
                    return (byte) 0;
                }
                if (type == char.class) {
                    return (char) 0;
                }
                return 0;
            }
            if (type == String.class) {
                return "";
            }
            if (type == Optional.class) {
                return Optional.empty();
            }
            if (List.class.isAssignableFrom(type) || type == Collection.class || type == Iterable.class) {
                return new ArrayList<>();
            }
            if (Set.class.isAssignableFrom(type)) {
                return new HashSet<>();
            }
            if (Map.class.isAssignableFrom(type)) {
                return new HashMap<>();
            }
            if (Stream.class.isAssignableFrom(type)) {
                return Stream.empty();
            }
            if (type.isArray() || type.isEnum() || Number.class.isAssignableFrom(type) || type == Boolean.class) {
                return null;
            }
            if (!made.containsKey(type)) {
                Object m;
                try {
                    m = Mockito.mock(type, Mockito.withSettings().stubOnly().defaultAnswer(this));
                } catch (RuntimeException e) {
                    m = null;
                }
                made.put(type, m);
            }
            return made.get(type);
        }
    }

    /** One use of a skill id by the class on the stand-in character. */
    interface Use {
        void run(Job job, Char chr, TemporaryStatManager tsm, int id, StandInFactory standIns) throws Exception;
    }

    /** Makes stand-ins that answer like the character's. */
    interface StandInFactory {
        <T> T make(Class<T> type);
    }

    static String castAll(Class<? extends Job> cls, boolean inOrder) throws Exception {
        return useAll(cls, inOrder, (job, chr, tsm, id, standIns) ->
                job.handleSkill(chr, tsm, id, 1, new InPacket(new byte[0]), new SkillUseInfo()));
    }

    static String useAll(Class<? extends Job> cls, boolean inOrder, Use use) throws Exception {
        return useAll(cls, cls, inOrder, use);
    }

    /** As {@link #useAll(Class, boolean, Use)}, with the skill ids named by {@code idsFrom} (Job's shared skills). */
    static String useAll(Class<? extends Job> cls, Class<?> idsFrom, boolean inOrder, Use use) throws Exception {
        TreeSet<Integer> ids = new TreeSet<>();
        for (var f : idsFrom.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers()) && Modifier.isFinal(f.getModifiers()) && f.getType() == int.class) {
                f.setAccessible(true);
                int v = f.getInt(null);
                if (v >= 10_000) {
                    ids.add(v);
                }
            }
        }
        StandIn standIn = new StandIn();
        Char chr = Mockito.mock(Char.class, standIn);
        TemporaryStatManager tsm = Mockito.mock(TemporaryStatManager.class, standIn);
        Field field = Mockito.mock(Field.class, standIn);
        Mockito.when(chr.getField()).thenReturn(field);
        Mockito.when(chr.getTemporaryStatManager()).thenReturn(tsm);
        Mockito.when(tsm.getChr()).thenReturn(chr);
        SkillInfo si = Mockito.mock(SkillInfo.class, Mockito.withSettings().stubOnly().defaultAnswer(standIn));
        Skill skill = Mockito.mock(Skill.class, Mockito.withSettings().stubOnly().defaultAnswer(standIn));
        int[] asked = new int[1];
        Mockito.when(skill.getSkillId()).thenAnswer(a -> asked[0]);
        Mockito.when(skill.getCurrentLevel()).thenReturn(1);
        Mockito.when(si.getValue(Mockito.any(SkillStat.class), Mockito.anyInt()))
                .thenAnswer(a -> ((SkillStat) a.getArgument(0)).ordinal() + 2 * (int) a.getArgument(1));
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        String dumpPath = System.getenv("CAST_PIN_DUMP");
        StringBuilder dump = new StringBuilder();
        try (MockedStatic<SkillData> skills = Mockito.mockStatic(SkillData.class, standIn);
             MockedStatic<Util> util = Mockito.mockStatic(Util.class, Answers.CALLS_REAL_METHODS);
             MockedStatic<EventManager> events = Mockito.mockStatic(EventManager.class)) {
            skills.when(() -> SkillData.getSkillInfoById(Mockito.anyInt())).thenReturn(si);
            skills.when(() -> SkillData.getSkillDeepCopyById(Mockito.anyInt())).thenAnswer(a -> {
                asked[0] = a.getArgument(0);
                return skill;
            });
            util.when(() -> Util.succeedProp(Mockito.anyInt())).thenReturn(false);
            util.when(() -> Util.succeedProp(Mockito.anyInt(), Mockito.anyInt())).thenReturn(false);
            util.when(Util::getCurrentTime).thenReturn(1_000_000);
            util.when(Util::getCurrentTimeLong).thenReturn(1_000_000L);
            events.when(() -> EventManager.addEvent(Mockito.any(Runnable.class), Mockito.anyLong()))
                    .thenAnswer(a -> Mockito.mock(ScheduledFuture.class));
            events.when(() -> EventManager.addEvent(Mockito.any(Runnable.class), Mockito.anyLong(), Mockito.any()))
                    .thenAnswer(a -> Mockito.mock(ScheduledFuture.class));
            events.when(() -> EventManager.addFixedRateEvent(Mockito.any(Runnable.class), Mockito.anyLong(), Mockito.anyLong()))
                    .thenAnswer(a -> Mockito.mock(ScheduledFuture.class));
            Job job = cls.getConstructor(Char.class).newInstance(chr);
            for (int id : ids) {
                Mockito.clearInvocations(chr, tsm, field);
                standIn.calls = 0;
                Util.random.setSeed(id);
                String result = "ok";
                try (MockedConstruction<Random> dice = Mockito.mockConstruction(Random.class,
                        Mockito.withSettings().defaultAnswer(a -> a.getMethod().getName().equals("nextInt")
                                && a.getArguments().length == 1 ? (int) a.getArgument(0) / 2 : standIn.answer(a)))) {
                    use.run(job, chr, tsm, id, new StandInFactory() {
                        @Override
                        public <T> T make(Class<T> type) {
                            return Mockito.mock(type, standIn);
                        }
                    });
                } catch (RuntimeException e) {
                    result = e.getClass().getSimpleName();
                }
                List<Invocation> calls = new ArrayList<>();
                for (Object m : new Object[]{chr, tsm, field}) {
                    calls.addAll(Mockito.mockingDetails(m).getInvocations());
                }
                calls.sort(Comparator.comparingInt(Invocation::getSequenceNumber));
                var steps = calls.stream()
                        .filter(i -> !i.getMethod().getName().startsWith("get")
                                && !i.getMethod().getName().startsWith("has")
                                && !i.getMethod().getName().startsWith("is"))
                        .map(i -> i.getMethod().getName() + Arrays.stream(i.getArguments())
                                .map(JobSkillCastPinTest::arg).collect(Collectors.joining(",", "(", ")")));
                String line = id + ": " + result + (inOrder ? steps : steps.sorted()).collect(Collectors.joining(" ", " ", ""));
                digest.update(line.getBytes(StandardCharsets.UTF_8));
                dump.append(line).append('\n');
            }
        }
        if (dumpPath != null) {
            Files.writeString(Path.of(dumpPath + "-" + cls.getSimpleName() + ".txt"), dump);
        }
        return ids.size() + " " + HexFormat.of().formatHex(digest.digest());
    }

    @Test
    public void illium() throws Exception {
        assertEquals(ILLIUM, castAll(Illium.class, true));
    }

    @Test
    public void beastTamer() throws Exception {
        assertEquals(BEAST_TAMER, castAll(BeastTamer.class, true));
    }

    @Test
    public void mechanic() throws Exception {
        assertEquals(MECHANIC, castAll(Mechanic.class, true));
    }

    @Test
    public void battleMage() throws Exception {
        assertEquals(BATTLE_MAGE, castAll(BattleMage.class, true));
    }

    @Test
    public void bishop() throws Exception {
        assertEquals(BISHOP, castAll(Bishop.class, true));
    }

    @Test
    public void lara() throws Exception {
        // the eruption sets of Lara's spirits are Set.of, whose order changes from run to run
        assertEquals(LARA, castAll(Lara.class, false));
    }

    @Test
    public void pinkBean() throws Exception {
        assertEquals(PINK_BEAN, castAll(PinkBean.class, true));
    }

    @Test
    public void xenon() throws Exception {
        assertEquals(XENON, castAll(Xenon.class, true));
    }

    // Wings of Glory lets the spirits it counted go from one list, so the stand-in field no longer keeps it casting
    private static final String ILLIUM = "79 fcaa118e042f8406abde0956e18757e0b40f00c0f982d259bc7fac4c0693b216";
    private static final String BEAST_TAMER = "88 6d7a6b1605ae5fef4711bcca171412724cf9092c2034b9b917b25c95932c6dd6";
    private static final String MECHANIC = "50 4e6718d670df78cc6ac2c4da6abb4afecba2a269a89871f62430b4adcfa4a039";
    private static final String BATTLE_MAGE = "39 08b3d2377404ceb1e142555dd6ea06e6cd75c53f9e590678f6606d0940f1063c";
    private static final String BISHOP = "67 a5bc6c6af7647f034e3859ef65a79e1dc754772baf1fb705e1b807168d32e328";
    private static final String LARA = "111 935f2e881f35f0444078b6946c5bfdb539a96bd4fcdaf821c5259cadd0323bbb";
    private static final String PINK_BEAN = "27 7c9b2b7409d11d47b8efffd0a2d2744c9c13af99559e36234fc90ad7ca490a98";
    private static final String XENON = "58 f3adc3a56337f51bf7bc842cd901b625a41f57c37264e10859fb9ffdf06f3df9";
}

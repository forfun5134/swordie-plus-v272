package net.swordie.ms.world.field.instance.instancehelper.pq;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.partyquests.towerofoz.OzTowerModule;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.OzConstants;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;
import net.swordie.ms.world.field.instance.Instance;
import org.junit.Test;
import org.mockito.Answers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.invocation.Invocation;

import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.HexFormat;
import java.util.concurrent.ScheduledFuture;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;

/**
 * Every Tower of Oz floor's answer to a monster hit or kill: each Oz monster and an outside one, the floor cleared or
 * not, counts at nothing or past the goal, chance rolls won or lost, a heroic world or not. Every packet by its bytes
 * and every call, folded into one digest, pinned before onMobDamaged was split.
 */
public class TowerOfOzMobDamagedPinTest {

    private static final int OUTSIDE_MOB = 100100;
    private static final int BIG = 1_000_000;
    private static final int LAST_FLOOR = 50;

    private final Map<String, Object> props = new HashMap<>();
    private final List<String> statics = new ArrayList<>();

    private static String arg(Object a) {
        if (a instanceof OutPacket p) {
            return Arrays.toString(p.getData());
        }
        if (a instanceof Drop d) {
            return "drop " + d.getItem().getItemId();
        }
        if (a instanceof Collection<?> c) {
            return c.stream().map(String::valueOf).sorted().collect(Collectors.toList()).toString();
        }
        if (a instanceof Char) {
            return "chr";
        }
        if (a instanceof Instance) {
            return "instance";
        }
        if (a instanceof Mob || a instanceof Foothold) {
            return a.getClass().getSimpleName().split("\\$")[0];
        }
        return String.valueOf(a);
    }

    private static List<Integer> ozMobs() throws IllegalAccessException {
        TreeSet<Integer> ids = new TreeSet<>();
        for (var f : OzConstants.class.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers()) && f.getType() == int.class) {
                f.setAccessible(true);
                int v = f.getInt(null);
                if (v >= 8_000_000 && v < 10_000_000) {
                    ids.add(v);
                }
            }
        }
        ids.add(OUTSIDE_MOB);
        return new ArrayList<>(ids);
    }

    @Test
    public void everyFloorAnswersAsBefore() throws Exception {
        Instance instance = Mockito.mock(Instance.class);
        Field field = Mockito.mock(Field.class);
        Mob mob = Mockito.mock(Mob.class);
        Char attacker = Mockito.mock(Char.class);
        ScriptManagerImpl sm = Mockito.mock(ScriptManagerImpl.class);
        Foothold fh = Mockito.mock(Foothold.class);
        World world = Mockito.mock(World.class);
        Mockito.when(world.getWorldType()).thenReturn(WorldType.Reboot);
        Mockito.when(instance.getProperty(Mockito.anyString())).thenAnswer(a -> props.get((String) a.getArgument(0)));
        Mockito.when(instance.hasProperty(Mockito.anyString())).thenAnswer(a -> props.containsKey((String) a.getArgument(0)));
        Mockito.doAnswer(a -> props.put(a.getArgument(0), a.getArgument(1))).when(instance)
                .addProperty(Mockito.anyString(), Mockito.any());
        Mockito.when(mob.getField()).thenReturn(field);
        Mockito.when(mob.getPosition()).thenReturn(new Position(10, 20));
        Mockito.when(mob.getX()).thenReturn(10);
        Mockito.when(mob.getY()).thenReturn(20);
        int[] template = new int[1];
        Position[] at = new Position[1];
        World[] inWorld = new World[1];
        Mockito.when(mob.getTemplateId()).thenAnswer(a -> template[0]);
        Mockito.when(attacker.getPosition()).thenAnswer(a -> at[0]);
        Mockito.when(attacker.getWorld()).thenAnswer(a -> inWorld[0]);
        Mockito.when(attacker.getInstance()).thenReturn(instance);
        Mockito.when(attacker.getScriptManager()).thenReturn(sm);
        Mockito.when(field.getRandomWalkableFoothold()).thenReturn(fh);
        Mockito.when(field.getNonWallFootholdsWithinRect(Mockito.any())).thenAnswer(a -> List.of(fh));
        Mockito.when(fh.getRandomPositionFromEdges(Mockito.anyInt())).thenReturn(new Position(1, 2));
        Mockito.when(fh.getRandomPosition()).thenReturn(new Position(3, 4));

        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        String dumpPath = System.getenv("OZ_PIN_DUMP");
        StringBuilder dump = dumpPath == null ? null : new StringBuilder();
        int runs = 0;
        boolean[] prop = new boolean[1];
        try (MockedStatic<OzTowerModule> oz = Mockito.mockStatic(OzTowerModule.class, Answers.CALLS_REAL_METHODS);
             MockedStatic<Util> util = Mockito.mockStatic(Util.class, Answers.CALLS_REAL_METHODS);
             MockedStatic<ItemData> items = Mockito.mockStatic(ItemData.class);
             MockedStatic<EventManager> events = Mockito.mockStatic(EventManager.class)) {
            events.when(() -> EventManager.addEvent(Mockito.any(Runnable.class), Mockito.anyLong(), Mockito.any()))
                    .thenAnswer(a -> {
                        statics.add("event " + a.getArgument(1));
                        return Mockito.mock(ScheduledFuture.class);
                    });
            events.when(() -> EventManager.addEvent(Mockito.any(Runnable.class), Mockito.anyLong()))
                    .thenAnswer(a -> {
                        statics.add("event " + a.getArgument(1));
                        return Mockito.mock(ScheduledFuture.class);
                    });
            oz.when(() -> OzTowerModule.clearStage(Mockito.any(Instance.class), Mockito.any(Char.class)))
                    .thenAnswer(a -> statics.add("clearStage"));
            oz.when(() -> OzTowerModule.selectRandomF38Mob(Mockito.any())).thenReturn(OUTSIDE_MOB);
            util.when(() -> Util.succeedProp(Mockito.anyInt())).thenAnswer(a -> prop[0]);
            util.when(() -> Util.succeedProp(Mockito.anyInt(), Mockito.anyInt())).thenAnswer(a -> prop[0]);
            items.when(() -> ItemData.getItemDeepCopy(Mockito.anyInt())).thenAnswer(a -> {
                Item item = Mockito.mock(Item.class);
                Mockito.when(item.getItemId()).thenReturn(a.getArgument(0));
                return item;
            });
            TowerOfOzInstanceHelper helper = new TowerOfOzInstanceHelper();
            for (int floor = 1; floor <= LAST_FLOOR; floor++) {
                int fieldId = OzTowerModule.getFieldByFloor(floor);
                if (fieldId <= 0 || OzTowerModule.getFloorOfMainField(fieldId) != floor) {
                    continue;
                }
                Mockito.when(field.getId()).thenReturn(fieldId);
                for (int templateId : ozMobs()) {
                    for (int state = 0; state < 32; state++) {
                        boolean dead = (state & 1) != 0;
                        boolean cleared = (state & 2) != 0;
                        int count = (state & 4) != 0 ? BIG : 0;
                        prop[0] = (state & 8) != 0;
                        boolean heroic = (state & 16) != 0;
                        props.clear();
                        props.put(OzConstants.UNLOCKED_FLOOR, cleared ? floor + 1 : floor);
                        for (String key : List.of(OzConstants.KILL_COUNT, OzConstants.F4_BALANCE_POINTS,
                                OzConstants.F28_KILL_COUNT_BELLAMOA, OzConstants.F28_KILL_COUNT_PLEAD,
                                OzConstants.F37_MEERKAT_KILLS, OzConstants.F37_KIYO_KILLS,
                                OzConstants.F37_SAND_RAT_KILLS, OzConstants.F37_SCORPION_KILLS,
                                OzConstants.F42_BEETLE_KILLS, OzConstants.F42_DUAL_BEETLE_KILLS,
                                OzConstants.F42_HARP_KILLS, OzConstants.F42_BLOOD_HARP_KILLS)) {
                            props.put(key, count);
                        }
                        props.put(OzConstants.F38_CUR_DARKNESS, count);
                        props.put(OzConstants.F4_CUR_SIDE, prop[0] ? "Right" : "Left");
                        if (heroic) {
                            props.put(OzConstants.F38_CUR_MOB, prop[0] ? templateId : OUTSIDE_MOB);
                        }
                        template[0] = templateId;
                        at[0] = prop[0] ? new Position(5000, 0) : new Position(-5000, 0);
                        inWorld[0] = heroic ? world : null;
                        Mockito.clearInvocations(instance, field, sm, mob, attacker, world);
                        statics.clear();

                        helper.onMobDamaged(attacker, mob, 1, 1, dead ? 0 : 1);

                        List<Invocation> calls = new ArrayList<>();
                        for (Object m : new Object[]{instance, field, sm}) {
                            calls.addAll(Mockito.mockingDetails(m).getInvocations());
                        }
                        calls.sort(Comparator.comparingInt(Invocation::getSequenceNumber));
                        StringBuilder line = new StringBuilder(floor + " " + templateId + " " + state + ":");
                        for (Invocation i : calls) {
                            String name = i.getMethod().getName();
                            if (!name.startsWith("get") && !name.startsWith("has")) {
                                line.append(' ').append(name).append(Arrays.stream(i.getArguments())
                                        .map(TowerOfOzMobDamagedPinTest::arg).collect(Collectors.joining(",", "(", ")")));
                            }
                        }
                        line.append(" statics ").append(statics).append(" props ").append(new TreeMap<>(props));
                        digest.update(line.toString().getBytes(StandardCharsets.UTF_8));
                        if (dump != null) {
                            dump.append(line).append('\n');
                        }
                        runs++;
                    }
                }
            }
        }
        if (dump != null) {
            Files.writeString(Path.of(dumpPath), dump);
        }
        assertEquals(PINNED, runs + " " + HexFormat.of().formatHex(digest.digest()));
    }

    private static final String PINNED = "70400 01d2cf68d9d146c1270f779ca92125ba53fc1101d1fb8f2cb02ba503f2c12557";
}

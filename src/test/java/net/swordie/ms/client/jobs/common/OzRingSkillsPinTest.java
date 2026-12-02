package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.EquipBaseStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.Answers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.invocation.Invocation;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;

/**
 * Every Tower of Oz ring (80001455-80001479, 80000299-80000304) cast by a warrior, a magician, a thief, a Demon
 * Avenger and a no-MP class, with and without a weapon, the chance roll won or lost: every call and option, one
 * digest, pinned before the rings shared their steps.
 */
public class OzRingSkillsPinTest {

    private static final int[] JOBS = {JobEnum.HERO.getJobId(), JobEnum.BISHOP.getJobId(),
            JobEnum.NIGHT_LORD.getJobId(), JobEnum.DEMON_AVENGER_4.getJobId(), JobEnum.DEMON_SLAYER_4.getJobId()};

    private static String arg(Object a) {
        if (a instanceof OutPacket p) {
            return Arrays.toString(p.getData());
        }
        if (a instanceof Option o) {
            return "opt(n" + o.nOption + " r" + o.rOption + " t" + o.tOption + ")";
        }
        if (a != null && a.getClass().getName().contains("Mockito")) {
            return a.getClass().getSimpleName().split("\\$")[0];
        }
        return String.valueOf(a);
    }

    @Test
    public void everyRingCastsAsBefore() throws Exception {
        List<Integer> rings = new ArrayList<>();
        for (int id = 80001455; id <= 80001479; id++) {
            rings.add(id);
        }
        for (int id = 80000299; id <= 80000304; id++) {
            rings.add(id);
        }
        Char chr = Mockito.mock(Char.class);
        TemporaryStatManager tsm = Mockito.mock(TemporaryStatManager.class);
        Field field = Mockito.mock(Field.class);
        Inventory equipped = Mockito.mock(Inventory.class);
        Equip weapon = Mockito.mock(Equip.class);
        SkillInfo si = Mockito.mock(SkillInfo.class);
        Mockito.when(si.getValue(Mockito.any(SkillStat.class), Mockito.anyInt()))
                .thenAnswer(a -> ((SkillStat) a.getArgument(0)).ordinal() + 3 * (int) a.getArgument(1));
        Mockito.when(chr.getField()).thenReturn(field);
        Mockito.when(chr.getEquippedInventory()).thenReturn(equipped);
        Mockito.when(chr.getMaxMP()).thenReturn(9000);
        Mockito.when(chr.getLevel()).thenReturn((short) 213);
        Mockito.when(chr.getHPPerc(Mockito.anyInt())).thenAnswer(a -> 100 * (int) a.getArgument(0));
        Mockito.when(chr.getMPPerc(Mockito.anyInt())).thenAnswer(a -> 90 * (int) a.getArgument(0));
        Mockito.when(chr.getTotalStat(Mockito.any(BaseStat.class))).thenAnswer(a -> 37 + 11 * ((BaseStat) a.getArgument(0)).ordinal());
        Mockito.when(weapon.getTotalStat(EquipBaseStat.iPAD)).thenReturn(150);
        Mockito.when(weapon.getTotalStat(EquipBaseStat.iMAD)).thenReturn(210);
        short[] job = new short[1];
        boolean[] armed = new boolean[1];
        boolean[] roll = new boolean[1];
        Mockito.when(chr.getJob()).thenAnswer(a -> job[0]);
        Mockito.when(equipped.getFirstItemByBodyPart(BodyPart.Weapon)).thenAnswer(a -> armed[0] ? weapon : null);

        OzSkillHandler handler = new OzSkillHandler(chr);
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        String dumpPath = System.getenv("OZRING_PIN_DUMP");
        StringBuilder dump = new StringBuilder();
        int runs = 0;
        try (MockedStatic<SkillData> skills = Mockito.mockStatic(SkillData.class);
             MockedStatic<Util> util = Mockito.mockStatic(Util.class, Answers.CALLS_REAL_METHODS)) {
            skills.when(() -> SkillData.getSkillInfoById(Mockito.anyInt())).thenReturn(si);
            util.when(() -> Util.succeedProp(Mockito.anyInt())).thenAnswer(a -> roll[0]);
            for (int ring : rings) {
                for (int j : JOBS) {
                    for (int state = 0; state < 4; state++) {
                        job[0] = (short) j;
                        armed[0] = (state & 1) != 0;
                        roll[0] = (state & 2) != 0;
                        Mockito.clearInvocations(chr, tsm, field);
                        String result = "ok";
                        try {
                            handler.handleSkill(chr, tsm, ring, 4, new InPacket(new byte[0]), null);
                        } catch (RuntimeException e) {
                            result = e.getClass().getSimpleName();
                        }
                        List<Invocation> calls = new ArrayList<>();
                        for (Object m : new Object[]{chr, tsm, field}) {
                            calls.addAll(Mockito.mockingDetails(m).getInvocations());
                        }
                        calls.sort(Comparator.comparingInt(Invocation::getSequenceNumber));
                        String line = ring + " " + j + " " + state + ": " + result + calls.stream()
                                .filter(i -> !i.getMethod().getName().startsWith("get")
                                        && !i.getMethod().getName().startsWith("has"))
                                .map(i -> i.getMethod().getName() + Arrays.stream(i.getArguments())
                                        .map(OzRingSkillsPinTest::arg).collect(Collectors.joining(",", "(", ")")))
                                .collect(Collectors.joining(" ", " ", ""));
                        digest.update(line.getBytes(StandardCharsets.UTF_8));
                        if (dumpPath != null) {
                            dump.append(line).append('\n');
                        }
                        runs++;
                    }
                }
            }
        }
        if (dumpPath != null) {
            Files.writeString(Path.of(dumpPath), dump);
        }
        assertEquals(PINNED, runs + " " + HexFormat.of().formatHex(digest.digest()));
    }

    // re-pinned: a Ring of Restraint cast now also puts the zone icon (IndieBuffIcon, IndieFloating, 80003878) and its bonus carries the zone time
    private static final String PINNED = "620 8bb1fdf1e4b8f62df7061aa9bc4f64cb0c956c4f95cd7836049486d8b8763f66";
}

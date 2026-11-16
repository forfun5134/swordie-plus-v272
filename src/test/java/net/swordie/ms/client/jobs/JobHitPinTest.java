package net.swordie.ms.client.jobs;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.cygnus.WindArcher;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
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
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;
import static org.junit.Assert.assertEquals;

/**
 * The job-side part of a hit (Job.handleHit with the packet): every on/off mix of the buffs it looks at, a hit or a
 * miss, the client's number or the server's, with and without MP. Every call on the character, its buffs and its
 * map and the hit's HP and MP damage, in one digest, pinned before the method was split.
 */
public class JobHitPinTest {

    private static final List<CharacterTemporaryStat> BUFFS = List.of(EtherealForm, GaleBarrier, RhoAias,
            ImpenetrableSkin, HolyMagicShell, MichaelSoulLink, LW_Nobility);
    private static final int MAX_HP = 10000;

    private static String arg(Object a) {
        if (a instanceof OutPacket p) {
            return Arrays.toString(p.getData());
        }
        if (a instanceof Option o) {
            return "opt(n" + o.nOption + " r" + o.rOption + " t" + o.tOption + " x" + o.xOption + ")";
        }
        if (a != null && a.getClass().getName().contains("Mockito")) {
            return a.getClass().getSimpleName().split("\\$")[0];
        }
        return String.valueOf(a);
    }

    @Test
    public void everyBuffMixTakesTheHitAsBefore() throws Exception {
        Char chr = Mockito.mock(Char.class);
        QuestManager qm = Mockito.mock(QuestManager.class);
        Mockito.when(chr.getQuestManager()).thenReturn(qm);
        Client c = Mockito.mock(Client.class);
        TemporaryStatManager tsm = Mockito.mock(TemporaryStatManager.class);
        Field field = Mockito.mock(Field.class);
        Skill skill = Mockito.mock(Skill.class);
        SkillInfo si = Mockito.mock(SkillInfo.class);
        WindArcher windArcher = Mockito.mock(WindArcher.class);
        Mockito.when(c.getChr()).thenReturn(chr);
        Mockito.when(chr.getTemporaryStatManager()).thenReturn(tsm);
        Mockito.when(chr.getField()).thenReturn(field);
        Mockito.when(chr.hasSkill(Mockito.anyInt())).thenReturn(true);
        Mockito.when(chr.getSkill(Mockito.anyInt())).thenReturn(skill);
        Mockito.when(chr.getMaxHP()).thenReturn(MAX_HP);
        Mockito.when(chr.getJobHandler()).thenReturn(windArcher);
        Mockito.when(chr.getId()).thenReturn(7);
        Mockito.when(skill.getSkillId()).thenReturn(Job.IMPENETRABLE_SKIN);
        Mockito.when(skill.getCurrentLevel()).thenReturn(1);
        Mockito.when(si.getValue(Mockito.any(), Mockito.anyInt())).thenReturn(5);
        Mockito.when(field.getAffectedAreas()).thenAnswer(a -> new ArrayList<>());
        Mockito.when(tsm.getRemainingTime(Mockito.any(), Mockito.anyInt())).thenReturn(1000L);

        Set<CharacterTemporaryStat> on = new java.util.HashSet<>();
        int[] mp = new int[1];
        int[] guard = new int[1];
        int[] shield = new int[1];
        Mockito.when(tsm.hasStat(Mockito.any())).thenAnswer(a -> on.contains((CharacterTemporaryStat) a.getArgument(0)));
        Mockito.when(tsm.hasStatBySkillId(Mockito.anyInt())).thenAnswer(a -> on.contains(IndieMHPR));
        Mockito.when(tsm.getOption(Mockito.any())).thenAnswer(a -> new Option(10, 2, 3000));
        Mockito.when(tsm.getProtectiveShields()).thenAnswer(a -> shield[0] > 0 ? List.of(ProtectiveShield) : List.of());
        Mockito.when(tsm.getOptions(Mockito.any())).thenAnswer(a -> {
            Option o = new Option(100, 3, 5000);
            return new ArrayList<>(List.of(o));
        });
        Mockito.when(chr.getMP()).thenAnswer(a -> mp[0]);
        Mockito.when(chr.getStat(Stat.mp)).thenAnswer(a -> mp[0]);
        Mockito.when(chr.getTotalStat(Mockito.any())).thenAnswer(a -> {
            BaseStat bs = a.getArgument(0);
            return bs == BaseStat.magicGuard ? guard[0] : bs == BaseStat.protectiveShield ? shield[0]
                    : bs == BaseStat.dmgReduce ? 10 : 0;
        });
        Map<BaseStat, Long> base = new HashMap<>(Map.of(BaseStat.dmgReduce, 5L));
        Mockito.when(chr.getBaseStats()).thenReturn(base);

        Job job = Mockito.mock(Job.class, Mockito.withSettings().useConstructor(chr).defaultAnswer(Mockito.CALLS_REAL_METHODS));
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        String dumpPath = System.getenv("HIT_PIN_DUMP");
        StringBuilder dump = new StringBuilder();
        int runs = 0;
        try (MockedStatic<SkillData> skills = Mockito.mockStatic(SkillData.class)) {
            skills.when(() -> SkillData.getSkillInfoById(Mockito.anyInt())).thenReturn(si);
            for (int mask = 0; mask < 1 << (BUFFS.size() + 3); mask++) {
                for (int dmg : new int[]{0, 500, 20000}) {
                    for (int client : new int[]{-1, 500}) {
                        on.clear();
                        for (int b = 0; b < BUFFS.size(); b++) {
                            if ((mask & 1 << b) != 0) {
                                on.add(BUFFS.get(b));
                            }
                        }
                        if ((mask & 1 << BUFFS.size()) != 0) {
                            on.add(IndieMHPR);
                        }
                        guard[0] = (mask & 1 << (BUFFS.size() + 1)) != 0 ? 30 : 0;
                        shield[0] = (mask & 1 << (BUFFS.size() + 2)) != 0 ? 1 : 0;
                        mp[0] = dmg == 20000 ? 0 : 1000;
                        HitInfo hit = new HitInfo();
                        hit.hpDamage = dmg;
                        hit.clientHpDamage = client;
                        Mockito.clearInvocations(chr, tsm, field, windArcher);
                        String result;
                        try {
                            job.handleHit(c, new InPacket(new byte[0]), hit);
                            result = "hp " + hit.hpDamage + " mp " + hit.mpDamage;
                        } catch (RuntimeException e) {
                            result = e.getClass().getSimpleName();
                        }
                        List<Invocation> calls = new ArrayList<>();
                        for (Object m : new Object[]{chr, tsm, field, windArcher}) {
                            calls.addAll(Mockito.mockingDetails(m).getInvocations());
                        }
                        calls.sort(Comparator.comparingInt(Invocation::getSequenceNumber));
                        String line = mask + " " + dmg + " " + client + ": " + result + calls.stream()
                                .filter(i -> !i.getMethod().getName().startsWith("get")
                                        && !i.getMethod().getName().startsWith("has"))
                                .map(i -> i.getMethod().getName() + Arrays.stream(i.getArguments())
                                        .map(JobHitPinTest::arg).collect(Collectors.joining(",", "(", ")")))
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

    private static final String PINNED = "6144 369f3c455623162fb6b20bd48865314dfe15f66c2bfb594c2f4c39669def7375";
}

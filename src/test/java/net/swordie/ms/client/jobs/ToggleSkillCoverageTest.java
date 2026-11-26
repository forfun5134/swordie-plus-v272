package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.ToggleSkillMemory;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.jobs.adventurer.warrior.Warrior;
import net.swordie.ms.connection.InPacket;
import org.junit.Test;
import org.mockito.Mockito;
import org.mockito.invocation.Invocation;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;

/** Every toggle skill of String.wz has a verdict in toggle-skills.tsv, and every one kept by a login cast is a toggle. */
public class ToggleSkillCoverageTest {

    private static final Path WZ_TOGGLES = Path.of("src", "test", "resources", "toggle-skills-wz.tsv");
    private static final String PUT = "putCharacterStatValue";
    private static final String REMOVE = "removeStatsBySkill";

    @Test
    public void everyWzToggleSkillHasARow() throws Exception {
        Map<Integer, ToggleSkillMemory.Row> rows = ToggleSkillMemory.rows();
        List<Integer> missing = new ArrayList<>();
        for (String line : Files.readAllLines(WZ_TOGGLES, StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#") || line.startsWith("skill")) {
                continue;
            }
            int id = Integer.parseInt(line.split("\t")[0].trim());
            if (!rows.containsKey(id)) {
                missing.add(id);
            }
        }
        assertEquals("toggle skills without a row in resources/data/toggle-skills.tsv", List.of(), missing);
    }

    @Test
    public void everyKeptToggleIsOnUntilCastAgain() throws Exception {
        Set<Integer> toggles = new HashSet<>();
        JobSkillCastPinTest.Use use = (job, chr, tsm, id, standIns) -> {
            try {
                job.handleSkill(chr, tsm, id, 1, new InPacket(new byte[0]), new SkillUseInfo());
            } finally {
                for (Invocation call : Mockito.mockingDetails(tsm).getInvocations()) {
                    if (isToggleCall(call, id)) {
                        toggles.add(id);
                    }
                }
            }
        };
        java.lang.reflect.Field classes = JobManager.class.getDeclaredField("jobClasses");
        classes.setAccessible(true);
        for (Class<?> cls : (Class<?>[]) classes.get(null)) {
            @SuppressWarnings("unchecked")
            Class<? extends Job> jobClass = (Class<? extends Job>) cls;
            JobSkillCastPinTest.useAll(jobClass, true, use);
        }
        JobSkillCastPinTest.useAll(Warrior.class, Job.class, true, use);
        List<Integer> notToggles = new ArrayList<>();
        for (ToggleSkillMemory.Row row : ToggleSkillMemory.rows().values()) {
            if (row.store() == ToggleSkillMemory.Store.tsm && !toggles.contains(row.skill())) {
                notToggles.add(row.skill());
            }
        }
        assertEquals("tsm rows whose cast puts nothing without a duration and removes nothing", List.of(), notToggles);
    }

    private static boolean isToggleCall(Invocation call, int id) {
        String name = call.getMethod().getName();
        if (name.equals(REMOVE)) {
            return call.getArguments().length > 0 && Integer.valueOf(id).equals(call.getArguments()[0]);
        }
        if (name.equals(PUT)) {
            for (Object arg : call.getArguments()) {
                if (arg instanceof Option o && o.rOption == id && o.tOption <= 0) {
                    return true;
                }
            }
        }
        return false;
    }
}

package net.swordie.ms.loaders;

import org.junit.Assert;
import org.junit.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class OtherJobsSkillsTest {
    private static final int COMMON = 4;

    @Test
    public void keepsOwnAndSharedDropsOthers() {
        // job 322 (Marksman): core 10 skill 100; job 4112 (Hayato): core 20 skill 200; both list common core 40
        Map<Integer, Map<Integer, List<Integer>>> jobCores = Map.of(
                322, Map.of(1, List.of(10), COMMON, List.of(40)),
                4112, Map.of(1, List.of(20), COMMON, List.of(40)));
        Map<Integer, List<Integer>> coreSkills = Map.of(10, List.of(100), 20, List.of(200), 40, List.of(400));
        Assert.assertEquals(Set.of(200), HexaCoreData.otherJobsSkills(jobCores, coreSkills, 322, COMMON));
        Assert.assertEquals(Set.of(100), HexaCoreData.otherJobsSkills(jobCores, coreSkills, 4112, COMMON));
    }

    @Test
    public void aSkillTwoClassesShareStays() {
        Map<Integer, Map<Integer, List<Integer>>> jobCores = Map.of(
                322, Map.of(1, List.of(10)),
                321, Map.of(1, List.of(11)));
        Map<Integer, List<Integer>> coreSkills = Map.of(10, List.of(100, 101), 11, List.of(100));
        Assert.assertEquals(Set.of(), HexaCoreData.otherJobsSkills(jobCores, coreSkills, 322, COMMON));
    }
}

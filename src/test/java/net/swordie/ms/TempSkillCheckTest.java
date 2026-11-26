package net.swordie.ms;

import net.swordie.ms.loaders.SkillData;
import org.junit.Test;

/** Throwaway check: does the loaded skill data know the Shadow Supplies skill? */
public class TempSkillCheckTest {

    @Test
    public void theSkillLoads() {
        var info = SkillData.getSkillInfoById(80004175);
        System.out.println("SKILL 80004175: " + (info == null ? "null"
                : "maxLevel=" + info.getMaxLevel() + " stats=" + info.getSkillStatInfo().size()));
        var base = SkillData.getSkillInfoById(80004164);
        System.out.println("SKILL 80004164: " + (base == null ? "null" : "maxLevel=" + base.getMaxLevel()));
    }
}

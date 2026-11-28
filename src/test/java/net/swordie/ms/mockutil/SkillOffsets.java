package net.swordie.ms.mockutil;

import net.swordie.ms.loaders.SkillData;

import java.lang.reflect.Field;
import java.util.Map;

/**
 * The skill table's offsets for a test that puts stand-in skills over them. Read before the swap, so a job that loads
 * while the stand-ins are in still finds all of its own skills (a job loads once per JVM).
 */
public final class SkillOffsets {

    private SkillOffsets() {
    }

    @SuppressWarnings("unchecked")
    public static Map<Integer, Integer> real() throws ReflectiveOperationException {
        SkillData.getSkillInfoById(0);
        Field offsets = SkillData.class.getDeclaredField("skillOffsets");
        offsets.setAccessible(true);
        return (Map<Integer, Integer>) offsets.get(null);
    }
}

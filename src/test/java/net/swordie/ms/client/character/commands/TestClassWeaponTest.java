package net.swordie.ms.client.character.commands;

import net.swordie.ms.client.character.JobStarterKit;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * !testclass given a class by name (LETHE is the beginner 19000) or a 1st job lands on the job its kit row uses, so
 * the class's weapon goes on and the previous class's weapon does not stay.
 */
public class TestClassWeaponTest {
    private static final Set<JobEnum> NOT_CLASSES = Set.of(JobEnum.BEGINNER, JobEnum.ADDITIONAL_SKILLS,
            JobEnum.EMPTY_0, JobEnum.MANAGER, JobEnum.GM, JobEnum.SUPER_GM);
    private static final List<String> NOT_CLASS_PREFIXES = List.of("V_SKILLS", "PINK_BEAN", "YETI");

    @Before
    public void setUp() {
        GameDataAssume.wz();
    }

    private static boolean hasWeapon(int job) {
        for (Item item : JobStarterKit.getKit(job)) {
            if (ItemConstants.isEquip(item.getItemId())
                    && ItemConstants.getBodyPartFromItem(item.getItemId(), 0) == BodyPart.Weapon.getVal()) {
                return true;
            }
        }
        return false;
    }

    @Test
    public void letheBeginnerResolvesToItsLastJob() {
        assertEquals(JobEnum.LETHE_4.getJobId(), JobStarterKit.classJob(JobEnum.LETHE.getJobId()));
    }

    @Test
    public void everyClassNamedResolvesToAKitWithAWeapon() {
        List<String> failures = new ArrayList<>();
        for (JobEnum job : JobEnum.values()) {
            if (NOT_CLASSES.contains(job) || NOT_CLASS_PREFIXES.stream().anyMatch(job.name()::startsWith)) {
                continue;
            }
            int resolved = JobStarterKit.classJob(job.getJobId());
            if (!hasWeapon(resolved)) {
                failures.add(job.name() + " " + job.getJobId() + " -> " + resolved);
            }
        }
        assertTrue("no kit weapon: " + failures, failures.isEmpty());
    }
}

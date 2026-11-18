package net.swordie.ms.client.character;

import net.swordie.ms.loaders.DataTable;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** @job offers every class the creation screen offers, in a group the menu lists (Lynn's Jianghu and Sia's Shine were left out). */
public class JobPathChoicesTest {

    private static final int ZERO = 10112;

    @Test
    public void everyCreatableClassIsAChoice() {
        List<String> missing = new ArrayList<>();
        for (DataTable.Row r : DataTable.read("creatable-classes").rows()) {
            int finalJob = r.i("final_job");
            if (CreatableClasses.isFinalJob(finalJob) && finalJob != ZERO && JobPathModule.getChoice(finalJob) == null) {
                missing.add(r.str("class"));
            }
        }
        Assert.assertEquals(List.of(), missing);
    }

    @Test
    public void everyChoiceHasAListedGroup() {
        List<String> groups = List.of(JobPathModule.GROUPS);
        for (JobPathModule.ClassChoice c : JobPathModule.getAllChoices()) {
            Assert.assertTrue(c.getName() + " is in " + c.getGroup(), groups.contains(c.getGroup()));
        }
    }

    @Test
    public void lynnAndTheOtherRecentClassesAreListed() {
        List<String> groups = List.of(JobPathModule.GROUPS);
        for (int job : new int[]{17212, 17512, 15412, 18212, 18112, 19212}) {
            var choice = JobPathModule.getChoice(job);
            Assert.assertNotNull("job " + job, choice);
            Assert.assertTrue(choice.getName() + " group " + choice.getGroup(), groups.contains(choice.getGroup()));
        }
    }
}

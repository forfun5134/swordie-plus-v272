package net.swordie.ms.client.character;

import org.junit.Assert;
import org.junit.Test;

/** The job advance chat puts "an" before Ark and Angelic Buster and "a" before Hero. */
public class JobAdvanceArticleTest {

    @Test
    public void vowelNamesTakeAn() {
        Assert.assertEquals("an Ark", JobPathModule.withArticle("Ark"));
        Assert.assertEquals("an Angelic Buster", JobPathModule.withArticle("Angelic Buster"));
        Assert.assertEquals("an Evan", JobPathModule.withArticle("Evan"));
    }

    @Test
    public void consonantAndYouSoundsTakeA() {
        Assert.assertEquals("a Hero", JobPathModule.withArticle("Hero"));
        Assert.assertEquals("a Xenon", JobPathModule.withArticle("Xenon"));
        Assert.assertEquals("a Unicorn", JobPathModule.withArticle("Unicorn"));
        Assert.assertEquals("a Eunwol", JobPathModule.withArticle("Eunwol"));
    }

    @Test
    public void everyClassNameGetsTheRightArticle() {
        for (JobPathModule.ClassChoice c : JobPathModule.getAllChoices()) {
            String n = c.getName();
            boolean an = "AEIOU".indexOf(n.charAt(0)) >= 0;
            Assert.assertEquals(n, (an ? "an " : "a ") + n, JobPathModule.withArticle(n));
        }
    }
}

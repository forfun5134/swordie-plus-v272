package net.swordie.ms.client.character;

import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants;
import org.junit.Assert;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

/** !allclasses: every class gets a valid, unique name, and a job path to advance along (Zero levels on its own). */
public class ClassBatchModuleTest {

    @Test
    public void namesFollowTheClass() {
        Assert.assertEquals("IceLightning", ClassBatchModule.nameFor("Arch Mage (Ice, Lightning)"));
        Assert.assertEquals("FirePoison", ClassBatchModule.nameFor("Arch Mage (Fire, Poison)"));
        Assert.assertEquals("Shadower", ClassBatchModule.nameFor("Shadower"));
        Assert.assertEquals("NightLord", ClassBatchModule.nameFor("Night Lord"));
        Assert.assertEquals("Arkk", ClassBatchModule.nameFor("Ark"));
        Assert.assertEquals("Renn", ClassBatchModule.nameFor("Ren"));
        Assert.assertEquals("ThunderBreak", ClassBatchModule.nameFor("Thunder Breaker"));
        Assert.assertEquals("HoYoung", ClassBatchModule.nameFor("Hoyoung"));
    }

    @Test
    public void legionRanksAndLevels() {
        var s = ClassBatchModule.parseTarget("s");
        Assert.assertEquals(140, s.level());
        Assert.assertEquals(180, s.zeroLevel());
        Assert.assertEquals(250, ClassBatchModule.parseTarget("SSS").level());
        Assert.assertEquals(210, ClassBatchModule.parseTarget("210").level());
        Assert.assertNull(ClassBatchModule.parseTarget("5"));
        Assert.assertNull(ClassBatchModule.parseTarget("x"));
    }

    @Test
    public void shownJobFollowsTheAdvancementLevels() {
        Assert.assertEquals(0, ClassBatchModule.jobAtLevel(422, 0, 9));
        Assert.assertEquals(400, ClassBatchModule.jobAtLevel(422, 0, 10));
        Assert.assertEquals(420, ClassBatchModule.jobAtLevel(422, 0, 59));
        Assert.assertEquals(421, ClassBatchModule.jobAtLevel(422, 0, 60));
        Assert.assertEquals(422, ClassBatchModule.jobAtLevel(422, 0, 250));
        Assert.assertEquals(430, ClassBatchModule.jobAtLevel(434, 0, 20)); // Dual Blade: Blade Recruit at 20
        Assert.assertEquals(432, ClassBatchModule.jobAtLevel(434, 0, 45));
        Assert.assertEquals(2217, ClassBatchModule.jobAtLevel(2217, 2001, 140)); // Evan
    }

    @Test
    public void everyClassHasAValidUniqueNameAndAPath() {
        Set<String> names = new HashSet<>();
        Assert.assertFalse(ClassBatchModule.classes().isEmpty());
        for (var row : ClassBatchModule.classes()) {
            String name = row.charName();
            Assert.assertTrue(row.className() + ": " + name + " isn't a valid name", GameConstants.isValidName(name));
            Assert.assertTrue(row.className() + ": " + name + " twice", names.add(name.toLowerCase()));
            if (!JobConstants.isZero(row.finalJob())) {
                Assert.assertNotNull(row.className() + " has no job path", JobPathModule.getChoice(row.finalJob()));
            }
        }
        Assert.assertTrue(names.size() + " classes, more than an account's slots",
                names.size() <= net.swordie.ms.ServerConstants.MAX_CHARACTERS);
    }
}

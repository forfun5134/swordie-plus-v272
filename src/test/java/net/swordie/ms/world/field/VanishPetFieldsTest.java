package net.swordie.ms.world.field;

import net.swordie.ms.loaders.DataTable;
import org.junit.Assert;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

public class VanishPetFieldsTest {

    @Test
    public void middleOfTheStraitVanishesPets() {
        Assert.assertTrue(VanishPetFields.vanishesPets(141060000));
        Assert.assertFalse(VanishPetFields.vanishesPets(100000000));
        Assert.assertFalse(VanishPetFields.vanishesPets((Field) null));
    }

    @Test
    public void everyRowIsAMapId() {
        Set<Integer> seen = new HashSet<>();
        for (var r : DataTable.read("vanish-pet-fields").rows()) {
            Assert.assertTrue("map id at line " + r.line(), r.i("field") > 0);
            Assert.assertTrue("duplicate at line " + r.line(), seen.add(r.i("field")));
        }
        Assert.assertTrue(seen.size() > 1000);
    }
}

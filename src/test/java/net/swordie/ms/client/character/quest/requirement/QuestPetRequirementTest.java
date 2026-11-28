package net.swordie.ms.client.character.quest.requirement;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.PetItem;
import net.swordie.ms.life.pet.Pet;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.RandomAccessFile;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class QuestPetRequirementTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();

    @Test public void floraSetRequiresThreeDifferentMembersAndAcceptsClientVariantsAfterCacheRoundTrip() throws Exception {
        var source = new QuestPetRequirement(List.of(Set.of(5002665, 5002674, 5002815), Set.of(5002666, 5002675, 5002816),
                Set.of(5002667, 5002676, 5002817)), 0, true);
        try (var file = new RandomAccessFile(temp.newFile(), "rw")) {
            source.write(file);
            file.seek(0);
            var requirement = (QuestPetRequirement) source.load(file);
            var chr = new Char();
            var florian = new Pet(5002674, 1);
            var florence = new Pet(5002816, 1);
            chr.setPets(List.of(florian, florence));
            assertFalse(requirement.hasRequirements(chr));
            chr.setPets(List.of(florian, florence, new Pet(5002665, 1)));
            assertFalse(requirement.hasRequirements(chr));
            chr.setPets(List.of(florian, florence, new Pet(5002667, 1)));
            assertTrue(requirement.hasRequirements(chr));
        }
    }

    @Test public void normalPetRequirementsStillAcceptOneSummonedPetWithEnoughCloseness() {
        var chr = new Char();
        var pet = new Pet(5002674, 1);
        var item = new PetItem();
        pet.setItem(item);
        var anyPet = new QuestPetRequirement(List.of(), 5, false);
        var matchingPet = new QuestPetRequirement(List.of(Set.of(5002665, 5002674)), 5, false);
        item.setTameness((short) 4);
        chr.setPets(List.of(pet));
        assertFalse(anyPet.hasRequirements(chr));
        assertFalse(matchingPet.hasRequirements(chr));
        item.setTameness((short) 5);
        assertTrue(anyPet.hasRequirements(chr));
        assertTrue(matchingPet.hasRequirements(chr));
    }
}

package net.swordie.ms.client.character.quest.requirement;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.union.Union;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.RandomAccessFile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class QuestStartUnionLevelRequirementTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();

    @Test public void refusesBelowTheLegionLevelAndPassesAtIt() {
        var requirement = new QuestStartUnionLevelRequirement(8000);
        assertFalse(requirement.hasRequirements(charWithLegion(7999)));
        assertTrue(requirement.hasRequirements(charWithLegion(8000)));
        assertTrue(requirement.hasRequirements(charWithLegion(8500)));
    }

    @Test public void refusesAnAccountWithoutALegion() {
        var requirement = new QuestStartUnionLevelRequirement(500);
        assertFalse(requirement.hasRequirements(new Char()));
        assertFalse(requirement.meets(mock(Account.class)));
    }

    @Test public void survivesTheQuestCacheRoundTrip() throws Exception {
        var source = new QuestStartUnionLevelRequirement(8000);
        try (var file = new RandomAccessFile(temp.newFile(), "rw")) {
            file.writeByte(QuestStartRequirementType.getQPRTByObj(source).getVal());
            source.write(file);
            file.seek(0);
            var type = QuestStartRequirementType.getQPRTByVal(file.readByte());
            var loaded = (QuestStartUnionLevelRequirement) type.load(file);
            assertEquals(8000, loaded.getLevel());
        }
    }

    private static Char charWithLegion(int legionLevel) {
        var union = mock(Union.class);
        when(union.getUnionLevel()).thenReturn(legionLevel);
        var account = mock(Account.class);
        when(account.getUnion()).thenReturn(union);
        var chr = new Char();
        chr.setAccount(account);
        return chr;
    }
}

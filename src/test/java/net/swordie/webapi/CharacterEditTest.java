package net.swordie.webapi;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ClientErrorException;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.constants.GameConstants;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;
import java.util.Map;

public class CharacterEditTest {

    private static final CharacterEdit.Rules RULES = new CharacterEdit.Rules(job -> job == 112, map -> map == 100000000,
            name -> name.equals("Taken"));

    private static CharacterStat stat() {
        CharacterStat stat = new CharacterStat("Original", 0);
        stat.setName("Original");
        stat.setLevel(10);
        return stat;
    }

    @Test
    public void validValuesAreWritten() {
        CharacterStat stat = stat();
        List<String> changed = CharacterEdit.apply(stat, Map.of("level", 200, "job", 112, "map", 100000000, "str", 999,
                "meso", GameConstants.MAX_MONEY, "name", "Fresh"), RULES);
        Assert.assertEquals(6, changed.size());
        Assert.assertEquals(200, stat.getLevel());
        Assert.assertEquals(112, stat.getJob());
        Assert.assertEquals(100000000, stat.getPosMap());
        Assert.assertEquals(999, stat.getStr());
        Assert.assertEquals(GameConstants.MAX_MONEY, stat.getMoney());
        Assert.assertEquals("Fresh", stat.getName());
    }

    @Test
    public void oneBadValueChangesNothing() {
        CharacterStat stat = stat();
        try {
            CharacterEdit.apply(stat, Map.of("level", 50, "meso", GameConstants.MAX_MONEY + 1), RULES);
            Assert.fail();
        } catch (BadRequestException expected) {
            Assert.assertEquals(10, stat.getLevel());
        }
    }

    @Test(expected = BadRequestException.class)
    public void levelAboveTheMaximumIsRefused() {
        CharacterEdit.apply(stat(), Map.of("level", GameConstants.MAX_CHAR_LEVEL + 1), RULES);
    }

    @Test(expected = BadRequestException.class)
    public void unknownJobIsRefused() {
        CharacterEdit.apply(stat(), Map.of("job", 9999), RULES);
    }

    @Test(expected = BadRequestException.class)
    public void unknownMapIsRefused() {
        CharacterEdit.apply(stat(), Map.of("map", 1), RULES);
    }

    @Test(expected = BadRequestException.class)
    public void unknownFieldIsRefused() {
        CharacterEdit.apply(stat(), Map.of("exp", 1), RULES);
    }

    @Test(expected = BadRequestException.class)
    public void fractionsAreRefused() {
        CharacterEdit.apply(stat(), Map.of("str", 1.5), RULES);
    }

    @Test(expected = BadRequestException.class)
    public void invalidNameIsRefused() {
        CharacterEdit.apply(stat(), Map.of("name", "a b"), RULES);
    }

    @Test(expected = ClientErrorException.class)
    public void takenNameIsRefused() {
        CharacterEdit.apply(stat(), Map.of("name", "Taken"), RULES);
    }

    @Test
    public void onlineAccountIsRefusedWithConflict() {
        try {
            CharacterEdit.requireOffline(true);
            Assert.fail();
        } catch (ClientErrorException e) {
            Assert.assertEquals(409, e.getResponse().getStatus());
        }
        CharacterEdit.requireOffline(false);
    }
}

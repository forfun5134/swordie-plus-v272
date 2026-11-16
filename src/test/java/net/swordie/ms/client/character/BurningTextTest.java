package net.swordie.ms.client.character;

import net.swordie.ms.client.character.commands.PlayerCommands;
import net.swordie.ms.constants.ServerFeatures;
import org.junit.Assert;
import org.junit.Test;

/**
 * What players and admins are told about the limit on Burning characters has to match the limit that's enforced.
 */
public class BurningTextTest {

    private static final String LIMIT = BurningModule.MAX_BURNING_PER_ACCOUNT + " characters at once per account";

    @Test
    public void theRulesPlayersSeeNameTheRealLimit() {
        String rules = BurningModule.getRules();

        Assert.assertTrue(rules, rules.contains(LIMIT));
        Assert.assertFalse(rules, rules.contains("Two characters"));
    }

    @Test
    public void theGamePageNamesTheRealLimit() {
        String help = ServerFeatures.Feature.BURNING.getDescription();

        Assert.assertTrue(help, help.contains(LIMIT));
        Assert.assertFalse(help, help.contains("two characters"));
    }

    @Test
    public void theBurningCommandsDoNotSoundLikeOneCharacterPerAccount() {
        Assert.assertFalse(ServerFeatures.Feature.CMD_BURNING.getDescription().contains("account's Burning character"));
        boolean listed = false;
        for (String[] command : PlayerCommands.getHelpCommandList()) {
            if (command[0].equals("@burning")) {
                listed = true;
                Assert.assertFalse(command[1], command[1].contains("account's Burning character"));
            }
        }
        Assert.assertTrue(listed);
    }
}

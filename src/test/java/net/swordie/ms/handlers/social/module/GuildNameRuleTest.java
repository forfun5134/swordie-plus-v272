package net.swordie.ms.handlers.social.module;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The v272 client's guild name check (0x14138ac50), which the name box runs before it sends GUILD_REQUEST 2. */
public class GuildNameRuleTest {

    @Test
    public void fourIOrLInAllIsRefusedAsTheClientDoes() {
        assertFalse(GuildModule.isValidGuildName("DrvIllGld"));
        assertFalse(GuildModule.isValidGuildName("IllGld5"));
        assertFalse(GuildModule.isValidGuildName("IlIl"));
        assertTrue(GuildModule.isValidGuildName("Ill1"));
        assertTrue(GuildModule.isValidGuildName("DrvGuild5"));
        assertTrue(GuildModule.isValidGuildName("iiiiLLLL"));
    }

    @Test
    public void fourToTwelveLettersAndNumbers() {
        assertFalse(GuildModule.isValidGuildName("Abc"));
        assertTrue(GuildModule.isValidGuildName("Abcd"));
        assertTrue(GuildModule.isValidGuildName("Abcdefgh1234"));
        assertFalse(GuildModule.isValidGuildName("Abcdefgh12345"));
        assertFalse(GuildModule.isValidGuildName("Ab cd"));
        assertFalse(GuildModule.isValidGuildName("Abc_d"));
        assertFalse(GuildModule.isValidGuildName(null));
    }
}

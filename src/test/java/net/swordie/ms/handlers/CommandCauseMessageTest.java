package net.swordie.ms.handlers;

import net.swordie.ms.handlers.social.ChatHandler;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class CommandCauseMessageTest {

    @Test
    public void missingArgumentsNamesTheCommand() {
        assertEquals("Missing arguments for !item.",
                ChatHandler.causeMessage(new ArrayIndexOutOfBoundsException("Index 1 out of bounds for length 1"), "!item"));
    }

    @Test
    public void notANumberKeepsItsText() {
        assertEquals("Not a number: \"abc\"",
                ChatHandler.causeMessage(new NumberFormatException("For input string: \"abc\""), "!sp"));
    }

    @Test
    public void otherErrorsAreNotHandled() {
        assertNull(ChatHandler.causeMessage(new IllegalStateException("x"), "!npc"));
        assertNull(ChatHandler.causeMessage(null, "!npc"));
    }
}

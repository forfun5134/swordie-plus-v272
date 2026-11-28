package net.swordie.ms.handlers.social;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class EmoticonChatParseTest {
    @Test
    public void readsTheIdOfAnEmoticonChat() {
        assertEquals(1008001, ChatHandler.parseEmoticonId(":1008001:"));
    }

    @Test
    public void badTextGivesZeroInsteadOfThrowing() {
        assertEquals(0, ChatHandler.parseEmoticonId(""));
        assertEquals(0, ChatHandler.parseEmoticonId("hello"));
        assertEquals(0, ChatHandler.parseEmoticonId(":Happy:"));
        assertEquals(0, ChatHandler.parseEmoticonId("::"));
    }
}

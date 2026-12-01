package net.swordie.ms.client.character.home;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Construction templates are the client's keys, not the Home instance field ID. */
public class HomeTemplateSelectionTest {

    @Test
    public void acceptsKnownSmallAndCozyMushroomLayouts() {
        assertEquals(1, Home.configuredTemplate(1));
        assertEquals(2, Home.configuredTemplate(2));
        assertEquals(3, Home.configuredTemplate(3));
        assertEquals(4, Home.configuredTemplate(4));
        assertEquals(18, Home.configuredTemplate(18));
    }

    @Test
    public void rejectsUnknownTemplatesBeforeActorCreation() {
        assertEquals(Home.FIRST_TEMPLATE, Home.configuredTemplate(0));
        assertEquals(Home.FIRST_TEMPLATE, Home.configuredTemplate(-1));
        assertEquals(Home.FIRST_TEMPLATE, Home.configuredTemplate(999));
    }
}

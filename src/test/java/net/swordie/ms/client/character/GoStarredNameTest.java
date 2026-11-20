package net.swordie.ms.client.character;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** KB1958: @go with letters the client's chat filter starred out (Etc.wz Curse.img: "ass" in "morass"). */
public class GoStarredNameTest {

    @Test
    public void aStarStandsForOneLetter() {
        assertEquals(6, MenuModule.starredMatchScore("morass", "arcane river: morass", "mor***"));
        assertEquals(4, MenuModule.starredMatchScore("morass", "arcane river: morass", "mor**"));
        assertEquals(2, MenuModule.starredMatchScore("trueffet", "morass: trueffet", "mor***"));
        assertEquals(0, MenuModule.starredMatchScore("henesys", "victoria road: henesys", "mor***"));
    }

    @Test
    public void otherLettersAreLiteral() {
        assertEquals(0, MenuModule.starredMatchScore("morass", "morass", "m.r***"));
    }
}

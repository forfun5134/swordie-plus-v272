package net.swordie.ms.client.character;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** KB1958: @go with letters the client's chat filter starred out (Etc.wz Curse.img: "ass" in "morass"). */
public class GoStarredNameTest {

    @Test
    public void aStarStandsForOneLetter() {
        assertEquals(6, MenuModule.starredMatchScore("morass", "arcane river: morass", null, "mor***"));
        assertEquals(4, MenuModule.starredMatchScore("morass", "arcane river: morass", null, "mor**"));
        assertEquals(2, MenuModule.starredMatchScore("trueffet", "morass: trueffet", null, "mor***"));
        assertEquals(0, MenuModule.starredMatchScore("henesys", "victoria road: henesys", null, "mor***"));
    }

    /** 450006130 is "Morass : Trueffet Square": the town is found by its area's name, as @go moras finds it. */
    @Test
    public void theAreaNameCountsLikeTheTownName() {
        assertEquals(6, MenuModule.starredMatchScore("trueffet square", "morass : trueffet square", "morass", "mor***"));
        assertEquals(4, MenuModule.starredMatchScore("trueffet square", "morass : trueffet square", "morass", "mor**"));
    }

    @Test
    public void otherLettersAreLiteral() {
        assertEquals(0, MenuModule.starredMatchScore("morass", "morass", null, "m.r***"));
    }
}

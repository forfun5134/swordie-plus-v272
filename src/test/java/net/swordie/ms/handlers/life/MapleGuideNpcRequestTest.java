package net.swordie.ms.handlers.life;

import org.junit.Assert;
import org.junit.Test;

/**
 * The Maple Guide's Monster Park button sends USER_SELECT_NPC with the Dimensional Mirror's template id (9010064, from
 * Etc/ContentsGuide.img) where a map NPC's object id goes, and -2 where a click on one has -1.
 */
public class MapleGuideNpcRequestTest {

    private static final int GUIDE_MIRROR_NPC = 9010064;

    @Test
    public void theGuidesMirrorRequestIsRecognised() {
        Assert.assertTrue(NpcHandler.isMapleGuideMirrorRequest(GUIDE_MIRROR_NPC, -2));
    }

    @Test
    public void aClickOnAMapNpcIsNotAGuideRequest() {
        Assert.assertFalse(NpcHandler.isMapleGuideMirrorRequest(1000002, -1));
    }

    @Test
    public void onlyTheMirrorCanBeOpenedThisWay() {
        Assert.assertFalse(NpcHandler.isMapleGuideMirrorRequest(9010000, -2));
    }

    @Test
    public void theMirrorsIdAloneIsNotAGuideRequest() {
        Assert.assertFalse(NpcHandler.isMapleGuideMirrorRequest(GUIDE_MIRROR_NPC, -1));
    }
}

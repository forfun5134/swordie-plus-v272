package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.life.android.Android;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.*;

/** v271 0x1450a9610: the owner's client reads one flag after ANDROID_MODIFIED's look; the others stop at the look. */
public class AndroidModifiedLookTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    private static final int ANDROID = 1662000;
    private static final short SKIN = 0, HAIR = 0, FACE = 0;

    @Test public void onlyTheOwnersCopyCarriesTheFlag() {
        Char chr = WorldTestUtil.player(WorldType.Reboot);
        Android android = new Android(ANDROID, chr, SKIN, HAIR, FACE, "Robo");
        byte[] others = AndroidPacket.modifiedLook(android, false).getData();
        byte[] owner = AndroidPacket.modifiedLook(android, true).getData();
        assertEquals(others.length + 1, owner.length);
        assertEquals(0, owner[owner.length - 1]);
    }
}

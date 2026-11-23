package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.android.Android;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

/**
 * An android item carries its android's look (272 0x1407d9e70: short skin, int hair, int face, name, ...) once it was
 * first equipped; the client shows its iconD face for it instead of the box.
 */
public class AndroidItemInfoTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    private static final int ANDROID = 1662000;
    private static final short SKIN = 3;
    private static final int HAIR = 30000, FACE = 20000;

    private static byte[] itemInfo(Char owner) {
        OutPacket out = new OutPacket();
        Android.encodeItemAndroidInfo(out, owner, ANDROID);
        return out.getData();
    }

    private static byte[] defaultInfo() {
        OutPacket out = new OutPacket();
        Android.encodeDefaultAndroidInfo(out);
        return out.getData();
    }

    @Test public void anAndroidNeverEquippedCarriesTheDefault() {
        assertArrayEquals(defaultInfo(), itemInfo(WorldTestUtil.player(WorldType.Reboot)));
        assertArrayEquals(defaultInfo(), itemInfo(null));
    }

    @Test public void anEquippedAndroidsItemCarriesItsLook() {
        Char chr = WorldTestUtil.player(WorldType.Reboot);
        Android android = new Android(ANDROID, chr, SKIN, (short) 0, (short) 0, "Android");
        android.setHair(HAIR); // the short constructor can't hold full hair ids
        android.setFace(FACE);
        chr.getQuestManager().getQuests().put(Android.ANDROID_LOOK_QR, new Quest(Android.ANDROID_LOOK_QR, QuestStatus.Started));
        android.saveLook(); // what the first equip saves

        byte[] info = itemInfo(chr);
        assertEquals(defaultInfo().length, info.length);
        assertEquals(SKIN, (info[0] & 0xff) | (info[1] & 0xff) << 8);
        assertEquals(HAIR, le32(info, 2));
        assertEquals(FACE, le32(info, 6));
    }

    private static int le32(byte[] b, int at) {
        return (b[at] & 0xff) | (b[at + 1] & 0xff) << 8 | (b[at + 2] & 0xff) << 16 | (b[at + 3] & 0xff) << 24;
    }
}

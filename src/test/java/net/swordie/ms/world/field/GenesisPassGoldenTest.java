package net.swordie.ms.world.field;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.QuestStatus;
import org.junit.Assert;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/**
 * The Genesis Pass being applied as GMS v272 sent it (right after the
 * confirm).
 */
public class GenesisPassGoldenTest {
    private static final int GMS_CHARACTER = 13115878;
    private static final int GMS_WORLD = 52;
    private static final String GMS_USE_TIME = "2611180323";

    @Test
    public void passWindowIsGmsBytes() {
        assertBytes("F4 00 00 00 00 00", GenesisPass.passWindow(0));
    }

    @Test
    public void keyedRecordIsGmsBytes() {
        assertBytes("B5 00 20 0F 00 00 00 10 00 70 61 73 73 49 74 65 6D 3D 35 36 38 31 34 37 38",
                WvsContext.message(MessagePacket.keyedRecordMessage(15, "passItem=5681478")));
    }

    @Test
    public void usedUpLineIsGmsBytes() {
        assertBytes("B5 00 0C 06 00 00 00 27 00 59 6F 75 20 75 73 65 64 20 75 70 20 31 20 47 65 6E 65 73 69 73 20 50"
                        + " 61 73 73 20 69 74 65 6D 2E 20 28 43 61 73 68 29",
                WvsContext.message(MessagePacket.colorChatMessage(ChatType.GameDesc,
                        "You used up 1 Genesis Pass item. (Cash)")));
    }

    @Test
    public void appliedLineIsGmsText() {
        Assert.assertEquals("2/16/2027 (Tue) 11:59 PM", GenesisPass.periodText());
        Assert.assertEquals("The Genesis Pass has been applied. Defeat the afterimages of the Commanders to collect "
                + "Traces of Darkness used to awaken the Genesis Weapon. Perks from the Genesis Pass last until "
                + "2/16/2027 (Tue) 11:59 PM .", GenesisPass.appliedLine());
    }

    @Test
    public void itemTakenEffectIsGmsBytes() {
        assertBytes("EF 04 08 01 46 B1 56 00 FF FF FF FF 00 FF FF FF FF",
                UserPacket.effect(Effect.gainQuestItem(GenesisPass.ITEM, -1)));
    }

    @Test
    public void questCompleteEffectIsGmsBytes() {
        assertBytes("EF 04 0F FF FF FF FF", UserPacket.effect(Effect.questCompleteEffect()));
    }

    @Test
    public void passRecordKeysInGmsOrder() {
        Quest record = new Quest(GenesisPass.RECORD, QuestStatus.Started);
        record.setProperty("passItem", "5681478");
        Assert.assertEquals("passItem=5681478", record.getQRValue());
        record.setProperty("passUse", GMS_USE_TIME);
        Assert.assertEquals("passUse=2611180323;passItem=5681478", record.getQRValue());
    }

    @Test
    public void plusRecordKeysInGmsOrder() {
        Quest record = new Quest(GenesisPass.PLUS_RECORD, QuestStatus.Started);
        record.setProperty("CID", GMS_CHARACTER);
        record.setProperty("WID", GMS_WORLD);
        Assert.assertEquals("CID=13115878;WID=52", record.getQRValue());
        record.setProperty("canStart", 1);
        Assert.assertEquals("CID=13115878;canStart=1;WID=52", record.getQRValue());
    }
}

package net.swordie.ms.client.character;

import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.NpcNoticePacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/**
 * GMS v272 when a Challenger World Hyper Burning MAX starts: the quest-ex records, the start effect and the notice
 * (Challenger-Heroic world 52, a Lv. 1 Lethe started at character select); the Maple Administrator's notice after the
 * greeting from gms-1112-v272-friend1112 4.txt 17:20:53.883.
 */
public class HyperBurningStartGoldenTest {

    private static final String MESSAGE = "B500";
    private static final String QUEST_EX = "0D";
    private static final String SYSTEM = "0B";

    private static String text(String s) {
        byte[] b = s.getBytes(StandardCharsets.US_ASCII);
        return String.format("%02X%02X", b.length & 0xFF, b.length >> 8) + HexFormat.of().withUpperCase().formatHex(b);
    }

    private static OutPacket record(int quest, String value) {
        return WvsContext.message(MessagePacket.questRecordExMessage(quest, value));
    }

    @Test
    public void theStartLevelRecordCarriesTheSeason() {
        String value = BurningModule.startRecordValue(BurningWindows.of(Kind.HYPER_CHALLENGER), 1);
        assertBytes(MESSAGE + QUEST_EX + "7A8B0100" + text("season=202606;startlevel=1"), record(101242, value));
    }

    @Test
    public void theExpiryRecordNamesTheChallengerAndHyperTypes() {
        String value = BurningModule.expiryValue(BurningWindows.of(Kind.HYPER_CHALLENGER), BurningWindows.of(Kind.HYPER));
        assertBytes(MESSAGE + QUEST_EX + "31900100" + "2300" + "3130303D32372F30332F30392F32332F35393B353D32372F30332F30392F32332F3539",
                record(102449, value));
    }

    @Test
    public void theGiftAndProgressRecords() {
        assertBytes(MESSAGE + QUEST_EX + "978C0100" + "0700" + "73746172743D31", record(101527, "start=1"));
        assertBytes(MESSAGE + QUEST_EX + "30900100" + "0700" + "66696E616C3D30",
                record(102448, "final=0"));
        assertBytes(MESSAGE + QUEST_EX + "2F8C0100" + "0800" + "6265666F72653D31", record(101423, "before=1"));
    }

    @Test
    public void theStartEffectAndNotice() {
        assertBytes("2E03" + "17" + text("Effect/EventEffect2.img/HyperBurningMax/startEff") + "00000000" + "FFFFFFFF",
                FieldPacket.fieldEffect(BurningModule.startEffect()));
        assertBytes(MESSAGE + SYSTEM + "7000" + HexFormat.of().withUpperCase().formatHex(("You have logged in as a Hyper "
                        + "Burninator character. You can receive the 1+4 Level Up benefit from Lv. 10 to 260.")
                        .getBytes(StandardCharsets.US_ASCII)),
                WvsContext.message(MessagePacket.systemMessage(BurningModule.greeting())));
    }

    @Test
    public void theMapleAdministratorNoticeAfterTheGreeting() {
        assertBytes("A002" + "00000000" + "507B8900" + "0000" + "10270000" + text("You have logged in as a #rHyper Burning "
                        + "MAX character#k. Go experience unlimited growth with the #b1+4 Level Up#k perk until you reach "
                        + "#rLv. 260#k!") + "00000000" + "00000000" + "64000000" + "000000" + "00000000" + "00",
                NpcNoticePacket.show(BurningModule.greetingNotice()));
    }
}

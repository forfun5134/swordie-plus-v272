package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.WonderPets;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.header.InHeader;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The gachapon reveal window's Skip box. The layout is the 272.3 client's: In 1123
 * from 0x14608e980 (int box id, byte Skip), sent when the box differs from what 0x14608e930 reads: world-share 685
 * under the box's key from 0x1409b3fe0 ("skip" for the style boxes, "wonderBerrySkip" for the Wonderberries), read as
 * an int. MESSAGE 14 (int record, string value) replaces that record (0x1407c9d00 in 272.1).
 */
public class CashGachaponSkipTest {

    private static final int BLACK_FRIDAY_BOX = 5222145;
    private static final int NO_SKIP_BOX = 5222061;

    private static String hex(byte[] data) {
        StringBuilder sb = new StringBuilder();
        for (byte b : data) {
            sb.append(String.format("%02X", b & 0xff));
        }
        return sb.toString();
    }

    private static Char player() {
        Char chr = new Char();
        QuestManager qm = new QuestManager(chr);
        chr.setQuestManager(qm);
        qm.getQuests().put(ClientRecordHandler.CASH_GACHAPON_SKIP_RECORD,
                new Quest(ClientRecordHandler.CASH_GACHAPON_SKIP_RECORD, QuestStatus.Started));
        return chr;
    }

    @Test
    public void headerPassesTheFieldGate() {
        assertEquals(1123, InHeader.CASH_GACHAPON_SKIP_REQUEST.getValue());
        assertTrue(NettyClient.FIELD_TEST_IN_ALLOW.contains("CASH_GACHAPON_SKIP_REQUEST"));
    }

    /** The 272.3 client's request after ticking Skip on a Black Friday Surprise Style Box. */
    @Test
    public void clientRequestIsBoxIdThenSkip() {
        InPacket in = new InPacket(new byte[]{0x01, (byte) 0xAF, 0x4F, 0x00, 0x01});
        assertEquals(BLACK_FRIDAY_BOX, in.decodeInt());
        assertEquals(1, in.decodeByte());
        assertEquals(0, in.getUnreadAmount());
    }

    /** Each box keeps the key the client gives it: the style boxes share skip, the Wonderberries wonderBerrySkip. */
    @Test
    public void eachBoxKeepsItsOwnKey() {
        assertEquals("skip", ClientRecordHandler.cashGachaponSkipKey(BLACK_FRIDAY_BOX));
        assertEquals("skip", ClientRecordHandler.cashGachaponSkipKey(ItemConstants.SURPRISE_STYLE_BOX));
        assertEquals("wonderBerrySkip", ClientRecordHandler.cashGachaponSkipKey(WonderPets.WONDERBERRY));
        assertEquals("wonderBerrySkip", ClientRecordHandler.cashGachaponSkipKey(WonderPets.WONDERBERRY_2));
        assertNull(ClientRecordHandler.cashGachaponSkipKey(NO_SKIP_BOX));
    }

    @Test
    public void styleBoxesShareOneKey() {
        Char chr = player();
        ClientRecordHandler.setCashGachaponSkip(chr, ItemConstants.SURPRISE_STYLE_BOX, true);
        Quest record = ClientRecordHandler.setCashGachaponSkip(chr, WonderPets.WONDERBERRY, true);
        assertEquals("skip=1;wonderBerrySkip=1", record.getQRValue());
        record = ClientRecordHandler.setCashGachaponSkip(chr, BLACK_FRIDAY_BOX, false);
        assertEquals("skip=0;wonderBerrySkip=1", record.getQRValue());
        assertNull(ClientRecordHandler.setCashGachaponSkip(chr, NO_SKIP_BOX, true));
        assertEquals("skip=0;wonderBerrySkip=1", record.getQRValue());
    }

    @Test
    public void recordGoesOutAsWorldShare() {
        Quest record = ClientRecordHandler.setCashGachaponSkip(player(), BLACK_FRIDAY_BOX, true);
        String data = hex(WvsContext.message(MessagePacket.worldShareRecordMessage(record)).getData());
        assertTrue(data, data.endsWith("0E" + "AD020000" + "0600" + hex("skip=1".getBytes())));
    }
}

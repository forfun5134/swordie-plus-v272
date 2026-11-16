package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.user.GameSettingHandler;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.orm.dao.QuestDao;
import org.junit.*;

import java.lang.reflect.Proxy;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/** Skill Alarm requests, replies and saved slots in the v272 client's layouts (the same as 271.5's). */
public class SkillAlarmsTest {
    private static final int DRAGON_FLASH = 22111012;
    private static final String FLASH = "24635101";
    @Rule public StandInDatabase database = new StandInDatabase();
    private QuestInfo previous;

    @Before public void recordInfo() {
        QuestInfo qi = new QuestInfo();
        qi.setQuestID(SkillAlarms.RECORD);
        previous = QuestData.getBaseQuests().put(SkillAlarms.RECORD, qi);
    }
    @After public void restoreInfo() {
        if (previous == null) QuestData.getBaseQuests().remove(SkillAlarms.RECORD);
        else QuestData.getBaseQuests().put(SkillAlarms.RECORD, previous);
    }

    private static InPacket packet(String hex) {
        return new InPacket(java.util.HexFormat.of().parseHex(hex.replace(" ", "")));
    }
    private static SkillAlarms.Request request(String hex) {
        return GameSettingHandler.decodeSkillAlarm(packet(hex)).orElseThrow();
    }
    private static String assignment(int type, int slot, boolean enabled) {
        return String.format("%08x", Integer.reverseBytes(type)) + FLASH
                + String.format("%08x", Integer.reverseBytes(slot)) + (enabled ? "01" : "00") + "ffffffff";
    }
    private static class Player extends Char {
        final List<OutPacket> sent = new ArrayList<>();
        Player() { setQuestManager(new QuestManager(this)); }
        @Override public void write(OutPacket packet) { sent.add(packet); }
    }

    @Test public void opcodesMatchClientDispatchAndSender() {
        assertEquals(1106, InHeader.USER_SKILL_ALARM_REQUEST.getValue());
        assertEquals(600, OutHeader.SKILL_ALARM_RESULT.getValue());
    }

    @Test public void dragAssignProducesTheResultTheClientWaitsFor() {
        var req = request(assignment(0, 2, true));
        assertEquals(new SkillAlarms.Slot(DRAGON_FLASH, true, -1), req.changes().get(0).slot());
        PacketBytes.assertBytes("5802 00000000 24635101 02000000 01 ffffffff", SkillAlarms.result(req));
    }

    @Test public void repliesAsGmsDoes() {
        for (String body : List.of("00000000 3D078302 00000000 01 FFFFFFFF", "00000000 19D6D717 05000000 01 FFFFFFFF",
                "02000000 00000000")) {
            PacketBytes.assertBytes("5802 " + body, SkillAlarms.result(request(body)));
        }
    }

    @Test public void togglePreservesTheSkillAndSequenceKey() {
        Player chr = new Player();
        GameSettingHandler.handleSkillAlarm(chr, packet(assignment(0, 0, true)));
        GameSettingHandler.handleSkillAlarm(chr, packet(assignment(1, 0, false)));
        assertEquals(new SkillAlarms.Slot(DRAGON_FLASH, false, -1), SkillAlarms.load(chr).slots().get(0));
        PacketBytes.assertBytes("5802 01000000 24635101 00000000 00 ffffffff", chr.sent.get(1));
    }

    @Test public void removeResetsAllThreeFieldsAndRepliesWithOnlyTheSlot() {
        var old = SkillAlarms.apply(SkillAlarms.Store.empty(), request(assignment(0, 5, true)));
        var req = request("02000000 05000000");
        assertEquals(SkillAlarms.Store.empty(), SkillAlarms.apply(old, req));
        PacketBytes.assertBytes("5802 02000000 05000000", SkillAlarms.result(req));
    }

    @Test public void draggingToAnotherSlotChangesBothEntriesInOneResult() {
        var old = SkillAlarms.apply(SkillAlarms.Store.empty(), request(assignment(0, 0, true)));
        var req = request("03000000 00000000 00000000 00 ffffffff 24635101 05000000 01 ffffffff");
        var updated = SkillAlarms.apply(old, req);
        assertEquals(SkillAlarms.Slot.empty(), updated.slots().get(0));
        assertEquals(old.slots().get(0), updated.slots().get(5));
        PacketBytes.assertBytes("5802 03000000 00000000 00000000 00 ffffffff 24635101 05000000 01 ffffffff",
                SkillAlarms.result(req));
    }

    @Test public void swappingTwoSkillsPreservesEachEntriesEnabledFlag() {
        var req = request("03000000 01000000 00000000 00 ffffffff 24635101 01000000 01 ffffffff");
        var updated = SkillAlarms.apply(SkillAlarms.Store.empty(), req);
        assertFalse(updated.slots().get(0).enabled());
        assertEquals(DRAGON_FLASH, updated.slots().get(1).skillId());
    }

    @Test public void skillSequencesUseTheKeyInsteadOfASkillId() {
        var req = request("00000000 00000000 03000000 01 09000000");
        assertEquals(new SkillAlarms.Slot(0, true, 9), req.changes().get(0).slot());
        PacketBytes.assertBytes("5802 00000000 00000000 03000000 01 09000000", SkillAlarms.result(req));
    }

    @Test public void loginUsesThreeArraysRatherThanInterleavedSlots() {
        var store = SkillAlarms.apply(SkillAlarms.Store.empty(), request(assignment(0, 2, true)));
        OutPacket out = new OutPacket();
        store.encode(out);
        PacketBytes.assertBytes("00000000 00000000 24635101 00000000 00000000 00000000"
                + " 00 00 01 00 00 00" + " ffffffff".repeat(6), out);
        assertEquals(54, out.getData().length);
    }

    @Test public void defaultLoginLayoutIsUnchanged() {
        OutPacket out = new OutPacket();
        SkillAlarms.Store.empty().encode(out);
        PacketBytes.assertBytes("00".repeat(30) + "ffffffff".repeat(6), out);
    }

    @Test public void allTruncatedRequestsAreRejectedWithoutReadingPastThePacket() {
        for (String body : List.of(assignment(0, 0, true), assignment(1, 0, false), "0200000000000000",
                "03000000000000000000000000ffffffff246351010500000001ffffffff")) {
            for (int bytes = 0; bytes < body.length() / 2; bytes++) {
                assertTrue(GameSettingHandler.decodeSkillAlarm(packet(body.substring(0, bytes * 2))).isEmpty());
            }
            assertTrue(GameSettingHandler.decodeSkillAlarm(packet(body)).isPresent());
        }
    }

    @Test public void invalidSlotsFlagsKeysAndTrailingBytesAreRejected() {
        for (String bad : List.of(assignment(0, -1, true), assignment(0, 6, true),
                assignment(0, 0, true) + "00", "0400000000000000", "02000000ffffffff",
                "00000000246351010000000002ffffffff", "000000000000000000000000010a000000",
                "00000000ffffffff0000000001ffffffff", "00000000000000000000000001ffffffff",
                "0000000024635101000000000100000000")) {
            assertTrue(bad, GameSettingHandler.decodeSkillAlarm(packet(bad)).isEmpty());
        }
    }

    @Test public void aTwoEntryMoveCannotWriteTheSameSlotTwice() {
        assertTrue(GameSettingHandler.decodeSkillAlarm(packet("03000000000000000000000000ffffffff246351010000000001ffffffff")).isEmpty());
    }

    @Test public void persistenceRoundTripsAllSixSlotsIncludingDisabledAndSequences() {
        var store = SkillAlarms.apply(SkillAlarms.Store.empty(), request(assignment(0, 5, false)));
        store = SkillAlarms.apply(store, request("0000000000000000000000000100000000"));
        assertEquals(store, SkillAlarms.fromText(SkillAlarms.toText(store)));
    }

    @Test public void malformedSavedSlotDoesNotLoseOtherValidSlots() {
        var store = SkillAlarms.apply(SkillAlarms.Store.empty(), request(assignment(0, 5, true)));
        String text = SkillAlarms.toText(store).replaceFirst("0,0,-1", "bad");
        assertEquals(store, SkillAlarms.fromText(text));
        assertEquals(SkillAlarms.Store.empty(), SkillAlarms.fromText("garbage"));
        assertEquals(SkillAlarms.Store.empty(), SkillAlarms.fromText(null));
    }

    @Test public void handlerPersistsBeforeAcknowledgementAndOtherCharactersRemainEmpty() {
        Player chr = new Player() {
            @Override public void write(OutPacket out) {
                assertEquals(DRAGON_FLASH, SkillAlarms.load(this).slots().get(0).skillId());
                super.write(out);
            }
        };
        GameSettingHandler.handleSkillAlarm(chr, packet(assignment(0, 0, true)));
        assertEquals(1, chr.sent.size());
        assertTrue(chr.getQuestManager().getEx().isEmpty());
        assertTrue(chr.getQuestManager().getQuestsInProgress().isEmpty());
        assertEquals(SkillAlarms.Store.empty(), SkillAlarms.load(new Player()));
    }

    @Test public void malformedMoveDoesNotPartiallyChangeOrAcknowledgeAnEntry() {
        Player chr = new Player();
        GameSettingHandler.handleSkillAlarm(chr, packet(assignment(0, 0, true)));
        var old = SkillAlarms.load(chr);
        GameSettingHandler.handleSkillAlarm(chr, packet("03000000000000000000000000ffffffff246351010600000001ffffffff"));
        assertEquals(old, SkillAlarms.load(chr));
        assertEquals(1, chr.sent.size());
    }

    @Test public void storedRecordUsesTheNormalQuestDaoAndReloadsForANewCharacterObject() throws Exception {
        Player chr = new Player();
        GameSettingHandler.handleSkillAlarm(chr, packet(assignment(0, 2, true)));
        Quest q = chr.getQuestManager().getQuestById(SkillAlarms.RECORD);
        QuestDao dao = new QuestDao();
        Object[] args = dao.createQueryHolder(chr.getQuestManager(), q).getArgs();
        assertEquals(SkillAlarms.RECORD, args[0]);
        assertEquals(SkillAlarms.toText(SkillAlarms.load(chr)), args[1]);
        Map<String, Object> row = Map.of("q.id", 42L, "q.qrkey", args[0], "q.qrvalue", args[1], "q.status", args[3]);
        ResultSet rs = (ResultSet) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{ResultSet.class},
                (p, m, a) -> row.get((String) a[0]));
        Quest restored = dao.fromResultSet(rs, "q");
        assertNotNull(restored);
        Player reconnected = new Player();
        reconnected.getQuestManager().getQuests().put(SkillAlarms.RECORD, restored);
        assertEquals(SkillAlarms.load(chr), SkillAlarms.load(reconnected));
        restored.setLastSavedHash();
        GameSettingHandler.handleSkillAlarm(reconnected, packet("0200000002000000"));
        assertFalse(restored.isClean());
        assertEquals(SkillAlarms.Store.empty(), SkillAlarms.load(reconnected));
    }
}

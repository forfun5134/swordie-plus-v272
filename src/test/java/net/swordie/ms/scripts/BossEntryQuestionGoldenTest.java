package net.swordie.ms.scripts;

import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.ScriptMan;
import net.swordie.ms.life.npc.NpcMessageType;
import net.swordie.ms.life.npc.NpcScriptInfo;
import net.swordie.ms.loaders.DataTable;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

/** The waiting rooms' entry question against GMS v272 (first int scrubbed: GMS numbers the dialog itself). */
public class BossEntryQuestionGoldenTest {

    private static final String HEAD = "AD09 00000000 ";
    private static final String QUESTION = "236223653C426F737320426174746C65204D617020456E7472793E236E236B0D0A0D0A"
            + "45766572797468696E672069732072656164792E20236B236E446F20796F752077616E7420746F20626567696E2074686520";
    private static final int ADOBIS = 3007011;
    private static final int KAIAND_ROOM_NPC = 3007151;
    private static final String MARKER = "<Boss Battle Map Entry>";

    private static NpcScriptInfo asked(int template, boolean npcAsks, String name, String entryLine) {
        NpcScriptInfo nsi = new NpcScriptInfo();
        nsi.setTemplateID(template);
        nsi.setParam((short) 0x25);
        nsi.setColor((byte) 1);
        ScriptManagerImpl.setBossEntryLook(nsi, npcAsks);
        nsi.setText(ScriptManagerImpl.bossEntryQuestion(name, entryLine));
        return nsi;
    }

    /** friend-lethe 2016 Channel 1 20:25:50.369: Adobis in the Zakum Chaos waiting room. */
    @Test
    public void adobisAsksAsHimselfWithSpeakerType4() {
        PacketBytes.assertBytes(HEAD + "04 23E22D00 00 03 1000 00 6200 " + QUESTION + "5A616B756D20626174746C653F",
                ScriptMan.scriptMessage(asked(ADOBIS, true, "Zakum", null), NpcMessageType.AskYesNo));
    }

    /** Erel Light 18:58:11.318: the ptBossIn portal asks with no NPC, speaker type 8. */
    @Test
    public void thePortalAsksWithNoSpeaker() {
        PacketBytes.assertBytes(HEAD + "08 00000000 00 03 1000 00 6D00 " + QUESTION
                        + "436F6D6D616E6465722044616D69656E20626174746C653F",
                ScriptMan.scriptMessage(asked(0, false, "Commander Damien", null), NpcMessageType.AskYesNo));
    }

    /** 272 End Bosses 18:40:11.213: Kaiand's question names it "Kai and" and adds the Awakener line after a lone \r. */
    @Test
    public void kaiandAddsTheAwakenerLine() {
        String name = DataTable.read("boss-waiting-rooms").rows().stream()
                .filter(r -> r.i("room") == 410031900).findFirst().orElseThrow().str("name").trim();
        PacketBytes.assertBytes(HEAD + "04 AFE22D00 00 03 1000 00 CA00 " + QUESTION
                        + "4B616920616E6420626174746C653F0D23722A204966206E6F204177616B656E65722068617320"
                        + "6265656E2064657369676E617465642075706F6E20656E7472792C20746865207061727479206C65"
                        + "616465722077696C6C2062652073656C656374656420617320746865204177616B656E65722E",
                ScriptMan.scriptMessage(asked(KAIAND_ROOM_NPC, true, name,
                        ScriptManagerImpl.ENTRY_LINES.get("Awakener")), NpcMessageType.AskYesNo));
    }

    @Test
    public void everyWaitingRoomNamesItsBoss() {
        for (DataTable.Row r : DataTable.read("boss-waiting-rooms").rows()) {
            assertFalse("room " + r.i("room") + " has no name for its entry question", r.str("name").isBlank());
        }
    }

    /** A script writing the question itself skips the GMS speaker type and parameter: it calls sm.askBossEntry. */
    @Test
    public void noScriptWritesTheEntryQuestionItself() throws IOException {
        List<String> hits;
        try (Stream<Path> files = Files.walk(Path.of("scripts"))) {
            hits = files.filter(p -> p.toString().endsWith(".py")).filter(p -> {
                try {
                    return new String(Files.readAllBytes(p), StandardCharsets.ISO_8859_1).contains(MARKER);
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            }).map(Path::toString).toList();
        }
        assertEquals(List.of(), hits);
    }
}

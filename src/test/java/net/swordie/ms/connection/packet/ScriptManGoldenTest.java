package net.swordie.ms.connection.packet;

import net.swordie.ms.life.npc.NpcMessageType;
import net.swordie.ms.life.npc.NpcScriptInfo;
import org.junit.Test;

/** A script menu spoken by an NPC through the inner speaker id (parameter bit 4) carries no override template. */
public class ScriptManGoldenTest {

    private static final int ADMINISTRATOR = 9010000;
    private static final int HAEZEL = 3007122;
    private static final String MENU = "\r\nI see that #b#i2636320:# #t2636320:##k you have there. #bx1#k .\r\n\r\n\r\n"
            + "#L2# #e#bCombine all Symbols in inventory with equipped Symbols#n#k#l\r\n"
            + "#L1# #e#bCombine with Equipped Symbol#n#k#l\r\n"
            + "#L0# #b#eReceive Equipment Item in Inventory#n#k#l";

    @Test
    public void menuWithInnerSpeakerHasNoOverride() {
        NpcScriptInfo nsi = new NpcScriptInfo();
        nsi.setSpeakerType((byte) 3);
        nsi.setTemplateID(0);
        nsi.setParam((short) 4);
        nsi.setColor((byte) 0);
        nsi.setInnerOverrideSpeakerTemplateID(ADMINISTRATOR);
        nsi.setText(MENU);
        PacketBytes.assertBytes("AC090000000003000000000006040000"
                + "507B8900ED000D0A4920736565207468"
                + "61742023622369323633363332303A23"
                + "202374323633363332303A23236B2079"
                + "6F7520686176652074686572652E2023"
                + "627831236B202E0D0A0D0A0D0A234C32"
                + "232023652362436F6D62696E6520616C"
                + "6C2053796D626F6C7320696E20696E76"
                + "656E746F727920776974682065717569"
                + "707065642053796D626F6C73236E236B"
                + "236C0D0A234C31232023652362436F6D"
                + "62696E65207769746820457175697070"
                + "65642053796D626F6C236E236B236C0D"
                + "0A234C30232023622365526563656976"
                + "652045717569706D656E74204974656D"
                + "20696E20496E76656E746F7279236E23"
                + "6B236C", ScriptMan.scriptMessage(nsi, NpcMessageType.AskMenu));
    }

    @Test
    public void storySkipScreenHasNoSpeakerAndTheKeyHint() {
        NpcScriptInfo nsi = new NpcScriptInfo();
        nsi.setSpeakerType((byte) 0);
        nsi.setTemplateID(2007);
        nsi.setParam((short) 1);
        nsi.setColor((byte) 0);
        nsi.setText("UI/StoryUI.img/tutoskipUI/12");
        nsi.setType((byte) 1);
        nsi.setHintText("key");
        PacketBytes.assertBytes("AC090000000003000000000100000000"
                + "1B0100001C0055492F53746F72795549"
                + "2E696D672F7475746F736B697055492F"
                + "31320103006B6579", ScriptMan.scriptMessage(nsi, NpcMessageType.AskStoryUI));
    }

    /** gms-1111-v272-1111-night 2234 Channel 1 22:34:22.688 (first int scrubbed): asked after a scene line's box. */
    @Test
    public void storySkipScreenIsNotCancellableWhateverTheLastBox() {
        NpcScriptInfo nsi = new NpcScriptInfo();
        nsi.setParam((short) 0x25);
        nsi.setColor((byte) 1);
        nsi.setText("UI/StoryUI.img/tutoskipUI/0");
        nsi.setType((byte) 1);
        nsi.setHintText("key");
        PacketBytes.assertBytes("AC09 00000000 03 00000000 01 00000000 1B 0100 00"
                + " 1B00 55492F53746F727955492E696D672F7475746F736B697055492F30 01 0300 6B6579",
                ScriptMan.scriptMessage(nsi, NpcMessageType.AskStoryUI));
    }

    /** gms-1111-v272-1111-night 2234 Channel 1 22:34:31.071 (first int scrubbed): the story UI closed after PLAY. */
    @Test
    public void closeStoryUiCarriesOnlyTheKey() {
        NpcScriptInfo nsi = new NpcScriptInfo();
        nsi.setParam((short) 0x25);
        nsi.setColor((byte) 1);
        nsi.setHintText("key");
        PacketBytes.assertBytes("AC09 00000000 03 00000000 01 00000000 1C 0000 00 0300 6B6579",
                ScriptMan.scriptMessage(nsi, NpcMessageType.CloseStoryUI));
    }

    /**
     * A scene line as GMS v272 sends it in in-game direction mode: the override flag with no template, and the line's
     * number in its script (Lethe's awakening, 2234 Channel 1 22:35:36.668, Haezel's first line there).
     */
    @Test
    public void sceneLineCarriesTheOverrideFlagAndItsNumber() {
        NpcScriptInfo nsi = new NpcScriptInfo();
        nsi.setSpeakerType((byte) 3);
        nsi.setTemplateID(0);
        nsi.setParam((short) 0x21);
        nsi.setColor((byte) 1);
        nsi.setInnerOverrideSpeakerTemplateID(HAEZEL);
        nsi.setText("#face0#..ominus!");
        nsi.setInDirectionMode(true);
        nsi.setSayIndex(1);
        PacketBytes.assertBytes("AC09 00000000 03 00000000 01 00000000 00 2500 01 01000000 92E22D00"
                + " 1000 236661636530232E2E6F6D696E757321 00 01 00000000 00", ScriptMan.scriptMessage(nsi, NpcMessageType.SayNext));
    }

    /** Quanah Main Hall elevator (portal Quanah_elevator): gms-1117-v272-quanah-lethe 17:56:18.871 and 17:59:33.982. */
    @Test
    public void quanahElevatorMenuAndInfirmaryQuestion() {
        NpcScriptInfo nsi = new NpcScriptInfo();
        nsi.setSpeakerType((byte) 8);
        nsi.setTemplateID(0);
        nsi.setParam((short) 16);
        nsi.setColor((byte) 0);
        nsi.setText("Elevator operational. Select a destination.\r\n#b#L0#Libae's Laboratory#l \r\n#b#L1#Dongheon#l \r\n"
                + "#b#L2#Inspector General's Office#l \r\n#b#L3#Healing Tree Infirmary#l");
        PacketBytes.assertBytes("AC090000000008000000000006100000"
                + "A000456C657661746F72206F70657261"
                + "74696F6E616C2E2053656C6563742061"
                + "2064657374696E6174696F6E2E0D0A23"
                + "62234C30234C696261652773204C6162"
                + "6F7261746F7279236C200D0A2362234C"
                + "3123446F6E6768656F6E236C200D0A23"
                + "62234C3223496E73706563746F722047"
                + "656E6572616C2773204F666669636523"
                + "6C200D0A2362234C33234865616C696E"
                + "67205472656520496E6669726D617279"
                + "236C", ScriptMan.scriptMessage(nsi, NpcMessageType.AskMenu));
        nsi.setParam((short) 2);
        nsi.setText("Enter Healing Tree Infirmary? ");
        PacketBytes.assertBytes("AC090000000008000000000003020000"
                + "1E00456E746572204865616C696E6720"
                + "5472656520496E6669726D6172793F20", ScriptMan.scriptMessage(nsi, NpcMessageType.AskYesNo));
    }
}

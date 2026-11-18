package net.swordie.ms.client.character.avatar;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.user.ClientRecordHandler;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Decoration Inventory Effect Settings. No GMS log has the request or its answer yet, so the layouts are the 272
 * client's: In 1124 from 0x145f5c1b0 (ten bytes through 0x1407f2420) and Out 1100 read by 0x14576e5a0 after the user
 * table 0x145bdf5c0 takes the char id. The look's ten flags sit after the weapon motion; a new look has all ten on,
 * as in the GMS USER_ENTER_FIELD weapon block of WeaponMotionLookGoldenTest. The local user's own flags come from
 * quest-ex 27044 in SET_FIELD (0x1407d2930 / 0x1407f1f40), the record GMS carries there.
 */
public class ItemEffectSettingTest {

    private static final int EMPTY_LOOK_PREFIX = 22;
    private static final int WEAPON_BLOCK_BEFORE_FLAGS = 26;
    private static final int FLAGS_AT = EMPTY_LOOK_PREFIX + WEAPON_BLOCK_BEFORE_FLAGS;

    private static String hex(byte[] data) {
        return hex(data, 0, data.length);
    }

    private static String hex(byte[] data, int from, int len) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < from + len; i++) {
            sb.append(String.format("%02X", data[i] & 0xff));
        }
        return sb.toString();
    }

    private static byte[] look(AvatarLook al) {
        OutPacket out = new OutPacket();
        al.encode(out);
        return out.getData();
    }

    private static AvatarLook newLook() {
        AvatarLook al = new AvatarLook(true);
        al.setEarStyle(EarStyle.Normal);
        return al;
    }

    @Test
    public void headersPassTheFieldGate() {
        assertEquals(1124, InHeader.USER_ITEM_EFFECT_SETTING_REQUEST.getValue());
        assertEquals(1100, OutHeader.USER_ITEM_EFFECT_SETTING.getValue());
        assertTrue(NettyClient.FIELD_TEST_IN_ALLOW.contains("USER_ITEM_EFFECT_SETTING_REQUEST"));
        assertTrue(NettyClient.FIELD_TEST_OUT_ALLOW.contains("USER_ITEM_EFFECT_SETTING"));
    }

    @Test
    public void requestBytesBecomeTheMask() {
        byte[] body = {0, 0, 0, 0, 1, 1, 0, 1, 1, 0};
        int mask = ClientRecordHandler.decodeItemEffectSetting(new InPacket(body));
        assertEquals(0b0110110000, mask);
    }

    @Test
    public void answerIsCharIdThenTheTenFlags() {
        byte[] data = UserPacket.itemEffectSetting(0x00CB60E8, 0b0110110000).getData();
        assertEquals("4C04" + "E860CB00" + "00000000010100010100", hex(data, 0, data.length));
    }

    @Test
    public void newLookShowsEveryEffect() {
        assertEquals("01010101010101010101", hex(look(newLook()), FLAGS_AT, ItemEffectSetting.FLAGS));
    }

    @Test
    public void savedSettingGoesOutWithTheLook() {
        AvatarLook al = newLook();
        al.setEffectSetting(0b1000101000);
        byte[] data = look(al);
        assertEquals("00000001000100000001", hex(data, FLAGS_AT, ItemEffectSetting.FLAGS));
        assertEquals(look(newLook()).length, data.length);
    }

    @Test
    public void settingSurvivesTheLookCopyAndDropsUnknownBits() {
        AvatarLook al = newLook();
        al.setEffectSetting(0xFC00 | 0b11);
        assertEquals(0b11, al.getEffectSetting());
        assertEquals(0b11, al.deepCopy().getEffectSetting());
    }

    /** v272 friend-lethe 2026-11-11 1621 Channel 1 (2).txt 16:21:42.582 SET_FIELD, its quest-ex entry 27044. */
    private static final String GMS_SET_FIELD_ENTRY = "A4690000" + "2A00"
            + "77705F6A756D703D313B77705F6E6F726D616C3D313B636170653D303B77705F7061727469636C653D31";
    private static final int CAPE = 3;

    private static Char charWithRecord(String value) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setJob(2412);
        chr.getAvatarData().setCharacterStat(cs);
        chr.getAvatarData().setAvatarLook(newLook());
        QuestManager qm = new QuestManager(chr);
        chr.setQuestManager(qm);
        if (value != null) {
            Quest quest = new Quest(ItemEffectSetting.QUEST_EX, QuestStatus.Started);
            quest.setQrValue(value);
            qm.getQuests().put(ItemEffectSetting.QUEST_EX, quest);
        }
        return chr;
    }

    private static byte[] bytes(String hex) {
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    @Test
    public void gmsSetFieldRecordTurnsTheCapeOffInTheOwnLook() {
        InPacket entry = new InPacket(bytes(GMS_SET_FIELD_ENTRY));
        assertEquals(ItemEffectSetting.QUEST_EX, entry.decodeInt());
        Char chr = charWithRecord(entry.decodeString());
        assertEquals(ItemEffectSetting.ALL_SHOWN & ~(1 << CAPE), ItemEffectSetting.of(chr));
        chr.rebuildAvatarLook();
        assertEquals("01010100010101010101",
                hex(look(chr.getAvatarData().getAvatarLook()), FLAGS_AT, ItemEffectSetting.FLAGS));
    }

    @Test
    public void ourRecordGoesOutInTheGmsEntryShape() {
        Quest quest = new Quest(ItemEffectSetting.QUEST_EX, QuestStatus.Started);
        quest.setQrValue("wp_jump=1;wp_normal=1;cape=0;wp_particle=1");
        String data = hex(WvsContext.message(MessagePacket.questRecordExMessage(quest)).getData());
        assertTrue(data.endsWith(GMS_SET_FIELD_ENTRY));
    }

    /** 271.5 GMS gms-1104-183142_8585-erel-tutorial-henesys.txt 19:34:51.656 CHARACTER_INFO, nine keys. */
    @Test
    public void everyKeyIsReadAndAMissingOneIsOn() {
        int mask = ItemEffectSetting.fromRecord(
                "floating=1;cap=1;wp_hide=0;wp_jump=0;pet_giant=1;wp_normal=0;cape=1;wp_particle=1;pet_angry=1");
        assertEquals(ItemEffectSetting.ALL_SHOWN & ~0b10011, mask);
        assertEquals(ItemEffectSetting.ALL_SHOWN, ItemEffectSetting.fromRecord(null));
        assertEquals(ItemEffectSetting.ALL_SHOWN, ItemEffectSetting.fromRecord("cape=x;wp_jump"));
        assertEquals(ItemEffectSetting.ALL_SHOWN, ItemEffectSetting.of(charWithRecord(null)));
    }

    @Test
    public void requestRecordHoldsAllTenKeysInFlagOrder() {
        int mask = 0b0110110000;
        assertEquals("wp_normal=0;wp_jump=0;wp_particle=0;cape=0;wp_hide=1;cap=1;floating=0;pet_giant=1;"
                + "pet_angry=1;pet_particle=0", ItemEffectSetting.recordValue(mask));
        for (int m : new int[]{0, mask, ItemEffectSetting.ALL_SHOWN, 1 << 9}) {
            assertEquals(m, ItemEffectSetting.fromRecord(ItemEffectSetting.recordValue(m)));
        }
    }
}

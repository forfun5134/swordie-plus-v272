package net.swordie.ms.client.character.avatar;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.QuestStatus;
import org.junit.Assert;
import org.junit.Test;

/**
 * The look's weapon block (sticker, weapon, sub weapon, ear, hue, two bytes, weapon motion, 9 part flags), byte for
 * byte against a GMS USER_ENTER_FIELD of a cane with a cash weapon on gun motion.
 */
public class WeaponMotionLookGoldenTest {

    private static final String GMS_WEAPON_BLOCK = "4AFD1900E5C81400ADA114000000000000000000000003000000010101010101010101";
    private static final int EMPTY_LOOK_PREFIX = 22;

    private static String hex(byte[] data, int from, int len) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < from + len; i++) {
            sb.append(String.format("%02X", data[i] & 0xff));
        }
        return sb.toString();
    }

    @Test
    public void gunMotionOnCashWeapon() {
        AvatarLook al = new AvatarLook(true);
        al.setGender(1);
        al.setJob(2412);
        al.setEarStyle(EarStyle.Normal);
        al.setWeaponStickerId(1703242);
        al.setWeaponId(1362149);
        al.setSubWeaponId(1352109);
        al.setWeaponMotion(3);
        OutPacket out = new OutPacket();
        al.encode(out);
        byte[] data = out.getData();
        Assert.assertEquals(GMS_WEAPON_BLOCK, hex(data, EMPTY_LOOK_PREFIX, GMS_WEAPON_BLOCK.length() / 2));
    }

    @Test
    public void motionSurvivesTheLookCopy() {
        AvatarLook al = new AvatarLook(true);
        al.setEarStyle(EarStyle.Normal);
        al.setWeaponMotion(2);
        Assert.assertEquals(2, al.deepCopy().getWeaponMotion());
    }

    @Test
    public void onlyTheFourListMotionsAreValid() {
        Assert.assertTrue(WeaponMotion.isValid(0));
        Assert.assertTrue(WeaponMotion.isValid(3));
        Assert.assertFalse(WeaponMotion.isValid(4));
        Assert.assertFalse(WeaponMotion.isValid(-1));
        Assert.assertEquals("use=3", WeaponMotion.recordValue(3));
    }

    @Test
    public void listEntryCarriesTheSavedMotionWithoutShiftingTheLook() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setJob(2412);
        chr.getAvatarData().setCharacterStat(cs);
        AvatarLook al = new AvatarLook(true);
        al.setEarStyle(EarStyle.Normal);
        chr.getAvatarData().setAvatarLook(al);
        QuestManager qm = new QuestManager(chr);
        chr.setQuestManager(qm);
        Quest quest = new Quest(WeaponMotion.QUEST_EX, QuestStatus.Started);
        quest.setQrValue(WeaponMotion.recordValue(3));
        qm.getQuests().put(WeaponMotion.QUEST_EX, quest);

        chr.rebuildAvatarLook();
        al.setWeaponMotion(0);
        OutPacket before = new OutPacket();
        al.encode(before);
        chr.rebuildAvatarLook();
        OutPacket after = new OutPacket();
        al.encode(after);

        byte[] a = before.getData();
        byte[] b = after.getData();
        Assert.assertEquals(a.length, b.length);
        int diffs = 0;
        for (int i = 0; i < a.length; i++) {
            if (a[i] != b[i]) {
                diffs++;
                Assert.assertEquals(3, b[i]);
            }
        }
        Assert.assertEquals(1, diffs);
        Assert.assertEquals(3, al.getWeaponMotion());
    }
}

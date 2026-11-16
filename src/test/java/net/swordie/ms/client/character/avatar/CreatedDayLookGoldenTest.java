package net.swordie.ms.client.character.avatar;

import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.util.FileTime;
import org.junit.Assert;
import org.junit.Test;

import java.time.Instant;

/**
 * The character's creation day (days since 1601-01-01) in the look's tail and in the character list block before the
 * look, byte for byte against GMS v272 (CREATE_NEW_CHARACTER_RESULT 2233 Login 22:33:51.863, a character made that
 * day: 155543; the same tail in USER_ENTER_FIELD and REMOTE_AVATAR_MODIFIED, 2234 Channel 1 22:34:48.719).
 */
public class CreatedDayLookGoldenTest {

    private static final String GMS_LOOK_TAIL = "975F020000000000FF7F0000FF7F0000FF7F0000FF7F0000";
    private static final String GMS_AVATAR_EXTRA_TAIL = "975F0200" + "00".repeat(21);
    private static final int NAME_AND_AFTER_BYTES = 13 + 66;
    private static final long MADE_ON_2026_11_12 = Instant.parse("2026-11-12T12:00:00Z").toEpochMilli();

    private static String hex(byte[] data) {
        StringBuilder sb = new StringBuilder();
        for (byte b : data) {
            sb.append(String.format("%02X", b & 0xff));
        }
        return sb.toString();
    }

    private static CharacterStat madeOnGmsDay() {
        CharacterStat cs = new CharacterStat("Tester", 0);
        cs.setCreatedTime(FileTime.fromEpochMillis(MADE_ON_2026_11_12));
        return cs;
    }

    @Test
    public void creationDayIsDaysSince1601() {
        Assert.assertEquals(155543, madeOnGmsDay().getCreatedDay());
    }

    @Test
    public void unknownCreationIsDayZero() {
        CharacterStat cs = new CharacterStat(false);
        Assert.assertEquals(0, cs.getCreatedDay());
    }

    @Test
    public void lookEndsWithTheCreationDayLikeGms() {
        AvatarData ad = new AvatarData();
        ad.setCharacterStat(madeOnGmsDay());
        AvatarLook al = new AvatarLook(true);
        al.setEarStyle(EarStyle.Normal);
        ad.setAvatarLook(al);
        ad.labelLooks();
        OutPacket out = new OutPacket();
        al.encode(out);
        String look = hex(out.getData());
        int tailEnd = look.length() - NAME_AND_AFTER_BYTES * 2;
        Assert.assertEquals(GMS_LOOK_TAIL, look.substring(tailEnd - GMS_LOOK_TAIL.length(), tailEnd));
    }

    @Test
    public void characterListBlockCarriesTheCreationDayLikeGms() {
        OutPacket out = new OutPacket();
        madeOnGmsDay().encodeAvatarExtra(out);
        String block = hex(out.getData());
        Assert.assertEquals(GMS_AVATAR_EXTRA_TAIL, block.substring(block.length() - GMS_AVATAR_EXTRA_TAIL.length()));
    }
}

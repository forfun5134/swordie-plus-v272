package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.skills.shootobject.ShootObject;
import net.swordie.ms.client.character.skills.shootobject.ShootObjectSkillInfo;
import net.swordie.ms.util.Position;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** A plain hit is GMS v272's packet; the reflect, type -12 and shoot object cases follow the v272 client's read order. */
public class RemoteHitShootObjectV272Test {
    private static final int CHAR_ID = 0x1234;

    private static Char owner() {
        Char chr = new Char();
        chr.setId(CHAR_ID);
        return chr;
    }

    /** GMS v272, a monster's touch hitting another player for 9 (the character's id is the test's). */
    @Test
    public void plainHitMatchesGms() {
        HitInfo hit = new HitInfo();
        hit.hpDamage = 9;
        hit.templateID = 5130101;
        hit.action = 1;
        hit.mobID = 8961654;
        hit.specialEffectSkill = 1;
        assertBytes("A304 34120000 FF 09000000 00 00 00 75474E00 01 76BE8800 00000000 00000000 00 01 00000000 09000000",
                UserRemote.hit(owner(), hit));
    }

    /** GMS v272 2026-11-13 2046 Channel 1 (2).txt 20:50:26.548: a monster's touch for 0 goes out in full, not as a miss. */
    @Test
    public void zeroDamageHitMatchesGms() {
        HitInfo hit = new HitInfo();
        hit.hpDamage = 0;
        hit.templateID = 8641000;
        hit.action = 1;
        hit.mobID = 48411300;
        assertBytes("A304 34120000 FF 00000000 00 00 00 E8D98300 01 A4B2E202 00000000 00000000 00 00 00000000",
                UserRemote.hit(owner(), hit));
    }

    /** 0x145c11f60: the reflect block reads byte, int, int (0x145c122bf, a byte in 271.5), short, short. */
    @Test
    public void reflectedHitCarriesItsActionAsTheIntTheV272ClientReads() {
        HitInfo hit = new HitInfo();
        hit.type = 0;
        hit.hpDamage = 7;
        hit.templateID = 100100;
        hit.action = 1;
        hit.mobID = 1000;
        hit.reflectDamage = 3;
        hit.hitAction = 2;
        assertBytes("A304 34120000 00 07000000 00 00 00 04870100 01 E8030000 00000000 03000000 00"
                + " 00 E8030000 02000000 0000 0000 00 07000000", UserRemote.hit(owner(), hit));
    }

    /** 0x145c12675 - 0x145c126b1: type -12 reads int, int, byte, int, int and one more int (five values in 271.5). */
    @Test
    public void typeMinusTwelveHitEndsWithTheIntTheV272ClientReads() {
        HitInfo hit = new HitInfo();
        hit.type = -12;
        hit.hpDamage = 5;
        assertBytes("A304 34120000 F4 05000000 00 00 00 00000000 00000000 00 00000000 00000000 00000000 05000000",
                UserRemote.hit(owner(), hit));
    }

    /**
     * 0x145c33a90: the optional record (0x1410fbe40) ends with byte, int (0x1410fbeec) and each object (0x1410fb4d0)
     * with one more int (0x1410fb60d).
     */
    @Test
    public void shootObjectRecordAndObjectsEndWithTheIntsTheV272ClientReads() {
        Char chr = owner();
        ShootObjectSkillInfo info = new ShootObjectSkillInfo(chr);
        info.setSkillId(5211020);
        info.setSlv(10);
        info.setAction(3);
        info.setActionSpeed(4);
        info.setEncodeExtra(true);
        info.getShootObjects().add(new ShootObject(chr, 5211020, 10, 1, (short) 0, new Position(-225, 418), 330, true,
                false, null));
        assertBytes("D704 34120000 8C834F00 0A000000 03000000 04000000 00 00000000"
                + " 01 00000000 00000000 00000000 00000000 00000000 00000000 00 00000000 00 0000000000000000"
                + " 00000000 00000000 00 00000000"
                + " 01000000"
                + " 8C834F00 0A000000 01000000 00000000 0000 1FFF A201 1FFF A201 4A010000 01 00000000 00 00"
                + " 00000000 00000000 00000000", UserRemote.shootObject(info));
    }
}

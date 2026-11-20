package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.concurrent.ConcurrentHashMap;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** Remote attack bytes against what GMS sends other players for the same skills. */
public class RemoteAttackGoldenTest {
    private static final int FAN_ATTACK_TYPE = 16;
    private static final int ETHER_SWORD_ATTACK_TYPE = 17;

    private static Char owner(int id, int level, int mastery) {
        Char chr = new Char() {
            @Override
            public int getTotalStat(BaseStat stat) {
                return mastery;
            }
        };
        chr.setId(id);
        chr.setSkills(ConcurrentHashMap.newKeySet());
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setLevel(level);
        chr.setTemporaryStatManager(new TemporaryStatManager(chr));
        return chr;
    }

    private static AttackInfo attack(int skillId, int slv, int hits, int action, int attackType, int speed) {
        AttackInfo ai = new AttackInfo();
        ai.sui = new SkillUseInfo();
        ai.attackHeader = OutHeader.REMOTE_MELEE_ATTACK;
        ai.skillId = skillId;
        ai.slv = slv;
        ai.hits = (byte) hits;
        ai.attackAction = (short) action;
        ai.attackActionType = (byte) attackType;
        ai.attackSpeed = (byte) speed;
        ai.pos = new Position();
        return ai;
    }

    @Test
    public void adeleAttackSendsNoWeaponAttackType() {
        AttackInfo ai = attack(15141003, 30, 12, 0x0EC0, ETHER_SWORD_ATTACK_TYPE, 0);
        ai.someMask = 8;
        assertBytes("9D04 FCA68900 00 0C 23010000 1E000000 8B08E700 08 00 00000000 00000000 00000000 00 C00E FF 0000 0000 00 00 00 47 00000000 00 01000000",
                UserRemote.attack(owner(0x89A6FC, 291, 71), ai));
    }

    @Test
    public void kannaAttackSendsNoWeaponAttackType() {
        AttackInfo ai = attack(42141000, 1, 6, 0x0DAA, FAN_ATTACK_TYPE, 4);
        assertBytes("9D04 121C7400 00 06 18010000 01000000 48058302 00 00 00000000 00000000 00000000 00 AA0D FF 0000 0000 00 00 04 00 00000000 00000000 00000000 0000 00 01000000",
                UserRemote.attack(owner(0x741C12, 280, 0), ai));
    }

    @Test
    public void attackEndsWithAnExtraSection() {
        AttackInfo ai = attack(42141000, 1, 6, 0x0DAA, FAN_ATTACK_TYPE, 4);
        org.junit.Assert.assertTrue(UserRemote.attack(owner(0x741C12, 280, 0), ai).hasExtraSection());
    }

    private static MobAttackInfo mob(int id, int hitAction, long... damages) {
        MobAttackInfo mai = new MobAttackInfo();
        mai.mobId = id;
        mai.hitAction = hitAction;
        mai.damages = damages;
        return mai;
    }

    @Test
    public void refPointBlockMatchesGms() {
        // GMS ren-verne channel log 19:54:12.039, client read 0x14569a243
        AttackInfo ai = attack(15121052, 1, 14, 0x0330, 0, 2);
        ai.left = true;
        ai.someMask = 8;
        ai.ptAttackRefPoint = new Position(984, 5);
        assertBytes("9D04 C6A5BA00 00 0E E7000000 01000000 9CBAE600 08 00 00000000 00000000 00000000 00 3083 FF 0000 0000 00 00 02 46 00000000 D8030000 05000000 00 01000000",
                UserRemote.attack(owner(0xBAA5C6, 231, 70), ai));
    }

    @Test
    public void shootObjectBlockMatchesGms() {
        // GMS ren-verne channel log 20:04:10.065: the int and byte the client reads at
        // 0x14569ad72 for a skill with Skill.wz process type 4 (0x141023570), as for Vortex Sphere
        AttackInfo ai = attack(182101003, 20, 4, 0x0CA4, 0, 3);
        ai.attackHeader = OutHeader.REMOTE_MAGIC_ATTACK;
        ai.left = true;
        ai.someMask = 0x40;
        ai.mobCount = 2;
        ai.mobAttackInfo.add(mob(0x0B4E649C, 7, 0x65AE, 0x52A8, 0x546C, 0x61C1));
        ai.mobAttackInfo.add(mob(0x0B4E649E, 7, 0x6ADF, 0x6021, 0x601E, 0x5A90));
        ai.shootObjId = 31;
        assertBytes("9F04 E5D6D300 00 24 46000000 14000000 0BA4DA0A 40 00 00000000 00000000 00000000 00 A48C FF 0000 0000 00 00 03 32 00000000"
                        + " 9C644E0B 07000000 00 00 0000 00000000 00000000 AE65000000000000 A852000000000000 6C54000000000000 C161000000000000"
                        + " 9E644E0B 07000000 00 00 0000 00000000 00000000 DF6A000000000000 2160000000000000 1E60000000000000 905A000000000000"
                        + " 1F000000 00 00 01000000",
                UserRemote.attack(owner(0xD3D6E5, 70, 50), ai));
    }

    @Test
    public void vortexSphereSendsItsShootObjectBlock() {
        // Vortex Sphere has process type 4: the client reads an int and a byte after the hit list (0x14569ad72); the
        // packet without them made other players' clients throw ZException 38
        AttackInfo ai = attack(400031058, 1, 1, 100, 0, 0);
        ai.mobCount = 1;
        ai.mobAttackInfo.add(mob(1000, 0, 100));
        assertBytes("9D04 34120000 00 11 FA000000 01000000 52FDD717 00 00 00000000 00000000 00000000 00 6400 FF 0000 0000 00 00 00 00 00000000"
                        + " E8030000 00000000 00 00 0000 00000000 00000000 6400000000000000 00000000 00 00 01000000",
                UserRemote.attack(owner(0x1234, 250, 0), ai));
    }

    @Test
    public void pathOfFionnFlagBlockMatchesGms() {
        // Mercedes start of 6th job, Root Abyss quests.txt 19:10:39.371: flag 1 and a position (0x14569a75f)
        AttackInfo ai = attack(181121009, 20, 6, 0x0CB4, 0, 2);
        ai.left = true;
        ai.clientTail = new byte[]{1, 0x29, 0, 0, 0, 0x22, 0, 0, 0};
        assertBytes("9D04 990DCE00 00 06 06010000 14000000 F1AFCB0A 00 00 00000000 00000000 00000000 00 B48C FF 0000 0000 00 00 02 47 00000000 01 29000000 22000000 00 01000000",
                UserRemote.attack(owner(0xCE0D99, 262, 71), ai));
    }

    @Test
    public void levelUpAttackHasNoHitsLikeGms() {
        // Balrog Fight 2.txt 08:54:54.177: GMS sends other players the Level Up! attack with no mob; ours had the
        // request's mob count with fewer hits listed, and the client read past the end (Error 38)
        AttackInfo ai = attack(80001770, 1, 1, 0x0629, 0, 5);
        ai.left = true;
        ai.mobCount = 3;
        ai.mobAttackInfo.add(mob(1000, 0, 100));
        assertBytes("9D04 2AAB1000 00 01 26000000 01000000 EABAC404 00 00 00000000 00000000 00000000 00 2986 FF 0000 0000 00 00 05 0E 00000000 00 01000000",
                UserRemote.attack(owner(0x10AB2A, 38, 14), ai));
    }

    @Test
    public void hitActionIsAnIntLikeGms() {
        // GMS v272-1111-night 2234 Channel 1 22:45:04.959: each mob's hit action is an int on 272
        AttackInfo ai = attack(24001000, 18, 2, 0x0191, 0, 5);
        ai.left = true;
        ai.mobCount = 1;
        MobAttackInfo mai = mob(0x0088C61D, 7, 0x088C, 0x10C3);
        mai.idk6 = 0x70;
        ai.mobAttackInfo.add(mai);
        assertBytes("9D04 A502C700 00 12 1A000000 12000000 E8396E01 00 00 00000000 00000000 00000000 00 9181 FF 0000 0000 00 00 05 00 00000000"
                        + " 1DC68800 07000000 00 00 7000 00000000 00000000 8C08000000000000 C310000000000000 00 01000000",
                UserRemote.attack(owner(0xC702A5, 26, 0), ai));
    }

    @Test
    public void mobCountIsTheHitsSent() {
        AttackInfo ai = attack(15101021, 1, 1, 100, 0, 0);
        ai.mobCount = 3;
        ai.mobAttackInfo.add(mob(1000, 0, 100));
        byte[] data = UserRemote.attack(owner(0x1234, 250, 0), ai).getData();
        org.junit.Assert.assertEquals(0x11, data[7]);
    }
}

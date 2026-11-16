package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.jobs.adventurer.pirate.Corsair;
import net.swordie.ms.client.jobs.resistance.demon.Lethe;
import net.swordie.ms.life.Summon;
import net.swordie.ms.util.Position;
import org.junit.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * SUMMONED_ATTACK as the v272 client reads it (0x1445df290): an int hit action after each mob id, nothing more for a
 * mob id of 0, the attack skill only when it is not the summon's own, the owner's position, and one byte more for
 * Lethe's vassals. Bytes from GMS v272 logs.
 */
public class SummonedAttackGoldenTest {

    private static final int HIT_ACTION = 7;
    private static final long CRITICAL = Long.MIN_VALUE;
    private static final int RIFT_OF_DAMNATION = 400011065;
    private static final int ELDER_CRYSTAL = 152101000;
    private static final int CRYSTAL_SKILL = 152110001;

    private static Summon summon(int objectId, int skillId, int level, Position pos, Position ownerPos) {
        Char owner = mock(Char.class);
        when(owner.getPosition()).thenReturn(ownerPos);
        Summon summon = new Summon(-1);
        summon.setChr(owner);
        summon.setObjectId(objectId);
        summon.setSkillID(skillId);
        summon.setCharLevel(level);
        summon.setPosition(pos);
        return summon;
    }

    private static MobAttackInfo mob(int mobId, long... damages) {
        MobAttackInfo mai = new MobAttackInfo();
        mai.mobId = mobId;
        mai.hitAction = HIT_ACTION;
        mai.damages = damages;
        return mai;
    }

    private static AttackInfo attack(Summon summon, int skillId, boolean left, int action, int hits,
                                     MobAttackInfo... mobs) {
        AttackInfo ai = new AttackInfo();
        ai.summon = summon;
        ai.skillId = skillId;
        ai.left = left;
        ai.attackActionType = (byte) action;
        ai.hits = (byte) hits;
        for (MobAttackInfo mai : mobs) {
            ai.mobAttackInfo.add(mai);
        }
        return ai;
    }

    /** 2026-11-11 2234 Channel 1.txt 22:36:54.459: Beckon: Fel hits two monsters twice, the last hit critical. */
    @Test
    public void aVassalsAttackCarriesHitActionsAndTheVassalByte() {
        Summon fel = summon(0x0BF5D5, Lethe.BECKON_FEL_3, 31, new Position(586, 432), new Position(711, 455));
        AttackInfo ai = attack(fel, Lethe.BECKON_FEL_3, false, 10, 2,
                mob(0x871C85, 2188, 1867), mob(0x871C86, 2813, 5031 | CRITICAL));
        PacketBytes.assertBytes("9A 06 11 10 C7 00 D5 F5 0B 00 1F 00 00 00 0A 22 85 1C 87 00 07 00 00 00 8C 08 00 00 "
                + "00 00 00 00 4B 07 00 00 00 00 00 00 86 1C 87 00 07 00 00 00 FD 0A 00 00 00 00 00 00 A7 13 00 00 00 00 "
                + "00 80 00 00 4A 02 B0 01 00 00 00 00 00 C7 02 C7 01 00 00", Summoned.summonedAttack(0xC71011, ai, false));
    }

    /** 2026-11-11 2234 Channel 1.txt 22:37:03.642: two targets gone before the hit are sent as mob id 0 alone. */
    @Test
    public void aMobIdOfZeroIsSentWithoutItsHits() {
        Summon fel = summon(0x0BF5D7, Lethe.BECKON_FEL_2, 31, new Position(770, -434), new Position(865, -395));
        AttackInfo ai = attack(fel, Lethe.BECKON_FEL_2, false, 10, 2, mob(0, 0, 0), mob(0, 0, 0));
        PacketBytes.assertBytes("9A 06 11 10 C7 00 D7 F5 0B 00 1F 00 00 00 0A 22 00 00 00 00 00 00 00 00 00 00 02 03 "
                + "4E FE 00 00 00 00 00 61 03 75 FE 00 00", Summoned.summonedAttack(0xC71011, ai, false));
    }

    /** gms-1115-v272-bowmaster, 2026-11-15 1355 Channel 1.txt 14:26:16.707: an attack with no target. */
    @Test
    public void anAttackWithoutTargets() {
        Summon rift = summon(0x750810, RIFT_OF_DAMNATION, 260, new Position(2992, 334), new Position(3055, 334));
        AttackInfo ai = attack(rift, RIFT_OF_DAMNATION, false, 37, 6);
        PacketBytes.assertBytes("9A 06 A7 82 C6 00 10 08 75 00 04 01 00 00 25 06 00 00 B0 0B 4E 01 00 00 00 00 00 EF "
                + "0B 4E 01 00", Summoned.summonedAttack(0xC682A7, ai, false));
    }

    /** 2026-11-11 2234 Channel 1.txt 23:12:12.304: Elder Crystal attacking with a Crystal Skill names that skill. */
    @Test
    public void anAttackWithAnotherSkillNamesIt() {
        Summon crystal = summon(0x0CCA15, ELDER_CRYSTAL, 90, new Position(-200, 315), new Position(-457, 315));
        AttackInfo ai = attack(crystal, CRYSTAL_SKILL, false, 10, 4,
                mob(0x8F44A7, 0x1A09F | CRITICAL, 0xCE2F, 0x24A68 | CRITICAL, 0x20143 | CRITICAL));
        PacketBytes.assertBytes("9A 06 09 14 C7 00 15 CA 0C 00 5A 00 00 00 0A 14 A7 44 8F 00 07 00 00 00 9F A0 01 00 "
                + "00 00 00 80 2F CE 00 00 00 00 00 00 68 4A 02 00 00 00 00 80 43 01 02 00 00 00 00 80 00 00 38 FF 3B 01 "
                + "B1 03 11 09 01 37 FE 3B 01 00", Summoned.summonedAttack(0xC71409, ai, false));
    }

    /** gms-1113-v272-lethe-skip-arcane, 2026-11-13 2046 Channel 1 (2).txt 20:50:33.426: Corsair's Broadside. */
    @Test
    public void broadsideHitsOneMonsterThreeTimes() {
        Summon broadside = summon(0x43C2D7, Corsair.BROADSIDE_BLACK_BARK, 200, new Position(518, 5), new Position(-314, -651));
        AttackInfo ai = attack(broadside, Corsair.BROADSIDE_BLACK_BARK, false, 10, 3,
                mob(0x02E2BBE7, 0x2A66B86 | CRITICAL, 0x274625E | CRITICAL, 0x29A4BEC | CRITICAL));
        PacketBytes.assertBytes("9A 06 EC BA C7 00 D7 C2 43 00 C8 00 00 00 0A 13 E7 BB E2 02 07 00 00 00 86 6B A6 02 "
                + "00 00 00 80 5E 62 74 02 00 00 00 80 EC 4B 9A 02 00 00 00 80 00 00 06 02 05 00 00 00 00 00 00 C6 FE 75 FD "
                + "00", Summoned.summonedAttack(0xC7BAEC, ai, false));
    }
}

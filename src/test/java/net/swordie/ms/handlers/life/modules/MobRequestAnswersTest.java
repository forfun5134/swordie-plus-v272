package net.swordie.ms.handlers.life.modules;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.MobPatternHandler;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobSkillMove;
import net.swordie.ms.life.mob.skill.MobSkill;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Qiongqi 8880900's MOB_REQUEST attacks and skill move arrivals, answered as GMS does in Bosses 20261023.txt
 * (object 0x139657E5, controller 0x00CB60E8).
 */
public class MobRequestAnswersTest {

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int QIONGQI = 8880900;
    private static final int LOTUS = 8881100;
    private static final int OBJECT = 0x139657E5;
    private static final int CONTROLLER = 0x00CB60E8;
    private static final String HEADER = "4407" + "E5579613";

    private final List<OutPacket> sent = new ArrayList<>();
    private Field field;
    private Char chr;
    private Mob mob;

    @Before
    public void qiongqiInItsField() {
        MobInfo info = new MobInfo(QIONGQI);
        for (int idx = 0; idx < 3; idx++) {
            MobSkill attack = new MobSkill();
            attack.setSkillIdx(idx);
            info.addAttack(attack);
        }
        MobData.addMob(info);
        field = new Field(410008040) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
                sent.add(outPacket);
            }
        };
        chr = new Char() {
            @Override
            public Field getField() {
                return field;
            }
        };
        chr.setId(CONTROLLER);
        mob = new Mob(QIONGQI);
        mob.setObjectId(OBJECT);
        mob.setMaxHp(2100000000L);
        mob.setHp(2100000000L);
        mob.setField(field);
        field.getLifes().put(OBJECT, mob);
        field.getLifeToControllers().put(mob, chr);
    }

    @After
    public void forgetQiongqi() {
        MobData.getMobs().remove(QIONGQI);
        MobData.getMobs().remove(LOTUS);
    }

    private static String hex(OutPacket p) {
        return HexFormat.of().withUpperCase().formatHex(p.getData());
    }

    private static int type(OutPacket p) {
        byte[] d = p.getData();
        return d[6] & 0xFF;
    }

    @Test
    public void anAttackInTheSameFacingIsAnsweredAlone() {
        // 17:19:07.205 request 1 (action 13, right) after a right-facing order -> 17:19:07.263
        mob.setOrderedLeft(false);
        mob.setPosition(new Position(673, 106));
        MobModule.answerAttackRequest(chr, mob, 13, false, 1);
        assertEquals(1, sent.size());
        assertEquals(HEADER + "01000000" + "0D000000" + "00000000" + "0000000000000000" + "A1020000" + "6A000000"
                + "02000000", hex(sent.get(0)));
    }

    @Test
    public void anAttackThatTurnsTheMobFirstGetsAMoveOrder() {
        // 17:19:08.834 request 2 (action 14, left) -> 17:19:08.889 move order mode 1, then the attack
        mob.setOrderedLeft(false);
        mob.setPosition(new Position(680, 106));
        MobModule.answerAttackRequest(chr, mob, 14, true, 2);
        assertEquals(2, sent.size());
        assertEquals(0, type(sent.get(0)));
        assertTrue(hex(sent.get(0)).startsWith(HEADER + "00000000" + "04838700" + "E860CB00" + "00000000"
                + "01000000" + "A8020000" + "6A000000"));
        assertEquals(HEADER + "01000000" + "0E000000" + "01000000" + "0000000000000000" + "A8020000" + "6A000000"
                + "03000000", hex(sent.get(1)));
    }

    @Test
    public void theClientsAttackRequestIsReadPastItsPrefix() {
        // 17:19:07.205, a 6-byte prefix
        mob.setOrderedLeft(false);
        mob.setPosition(new Position(673, 106));
        MobPatternHandler.handleMobRequest(chr, new InPacket(HexFormat.of().parseHex(
                "3AF984DA76428A" + "E5579613" + "01000000" + "0D000000" + "00000000" + "0000000000000000"
                        + "FA050000" + "00" + "0000000000000000" + "01000000")));
        assertEquals(1, sent.size());
        assertTrue(hex(sent.get(0)).endsWith("A1020000" + "6A000000" + "02000000"));
    }

    @Test
    public void theClientsArrivalReportIsReadPastItsPrefix() {
        // 17:19:23.997, a 14-byte prefix
        mob.setSkillMove(new MobSkillMove.Pending(5, new Position(-430, -212), 2));
        MobPatternHandler.handleMobRequest(chr, new InPacket(HexFormat.of().parseHex(
                "89FF44851F9E3D624E1ACD969DA7" + "E5579613" + "06000000" + "05000000" + "02000000" + "52FEFFFF"
                        + "2CFFFFFF")));
        assertEquals(1, sent.size());
        assertEquals(HEADER + "16000000" + "34000000" + "52FEFFFF" + "2CFFFFFF", hex(sent.get(0)));
    }

    @Test
    public void anAttackTheMobDoesntHaveIsNotAnswered() {
        MobModule.answerAttackRequest(chr, mob, 13 + 3, false, 0);
        assertTrue(sent.isEmpty());
    }

    @Test
    public void anAttackFromAnotherCharacterIsNotAnswered() {
        Char other = new Char();
        other.setId(CONTROLLER + 1);
        MobModule.answerAttackRequest(other, mob, 13, false, 0);
        assertTrue(sent.isEmpty());
    }

    @Test
    public void theSkillMoveArrivalLandsTheMobOnce() {
        // 17:19:20.419 move 5 to -430,-212 (274 level 2, action 2); 17:19:23.997 arrival -> 17:19:24.063
        mob.setPosition(new Position(1193, 106));
        mob.setSkillMove(new MobSkillMove.Pending(5, new Position(-430, -212), 2));
        MobModule.answerSkillMoveArrival(chr, mob, 5);
        MobModule.answerSkillMoveArrival(chr, mob, 5);
        assertEquals(1, sent.size());
        assertEquals(HEADER + "16000000" + "34000000" + "52FEFFFF" + "2CFFFFFF", hex(sent.get(0)));
        assertEquals(-430, mob.getPosition().getX());
        assertEquals(-212, mob.getPosition().getY());
    }

    @Test
    public void aPatternBossAttackRequestIsNotAnswered() {
        // Lotus runs Mob.wz patterns (info/patternSys) and its client never asks with sub 1
        MobInfo info = new MobInfo(LOTUS);
        MobSkill attack = new MobSkill();
        attack.setSkillIdx(0);
        info.addAttack(attack);
        MobData.addMob(info);
        Mob lotus = new Mob(LOTUS);
        lotus.setObjectId(OBJECT + 1);
        lotus.setMaxHp(2100000000L);
        lotus.setHp(2100000000L);
        lotus.setField(field);
        lotus.setPosition(new Position(0, 0));
        field.getLifes().put(OBJECT + 1, lotus);
        field.getLifeToControllers().put(lotus, chr);
        MobModule.answerAttackRequest(chr, lotus, 13, false, 0);
        assertTrue(sent.isEmpty());
    }

    @Test
    public void anAttackRequestWhileTheLastAttackRunsIsNotAnswered() {
        // GMS's client asked again 1.585 s after a 1530 ms attack at the soonest; one right away gets no answer
        mob.setOrderedLeft(false);
        mob.setPosition(new Position(673, 106));
        MobModule.answerAttackRequest(chr, mob, 13, false, 1);
        MobModule.answerAttackRequest(chr, mob, 14, false, 2);
        assertEquals(1, sent.size());
        assertTrue(hex(sent.get(0)).endsWith("02000000"));
    }

    @Test
    public void anAttackRequestForAMobWithoutAPositionIsNotAnswered() {
        mob.setPosition(null);
        MobModule.answerAttackRequest(chr, mob, 13, false, 1);
        assertTrue(sent.isEmpty());
    }

    @Test
    public void anArrivalFromAnotherCharacterIsNotAnswered() {
        Char other = new Char();
        other.setId(CONTROLLER + 1);
        mob.setSkillMove(new MobSkillMove.Pending(5, new Position(-430, -212), 2));
        MobModule.answerSkillMoveArrival(other, mob, 5);
        assertTrue(sent.isEmpty());
        // the controller's own report still lands it
        MobModule.answerSkillMoveArrival(chr, mob, 5);
        assertEquals(1, sent.size());
    }

    @Test
    public void anArrivalForAnotherMoveIsNotAnswered() {
        mob.setSkillMove(new MobSkillMove.Pending(5, new Position(-430, -212), 2));
        MobModule.answerSkillMoveArrival(chr, mob, 4);
        assertTrue(sent.isEmpty());
    }
}

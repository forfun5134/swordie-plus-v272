package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.Summon;
import net.swordie.ms.loaders.FinalAttackData;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GMS answers every attack that a final attack can follow with one request, a missed roll included (272 Bowmaster log
 * 2026-11-15 1355 Channel 1.txt: 3,405 requests, 1,498 of them misses; 271.5 Mihile Skills.txt 14:11:30.828 and
 * 14:11:31.516 miss, 14:11:32.206 hit).
 */
public class FinalAttackRequestTest {

    private static final int ARROW_BLOW = 3001004;
    private static final int BOW_FINAL_ATTACK = 3100001;
    private static final int RAGING_BLOW = 1120017;
    private static final int HEXA_RAGING_BLOW = 1141000;
    private static final int SWORD_ILLUSION_SLASH = 400011125;
    private static final int HERO_FINAL_ATTACK = 1100002;
    private static final int BLITZ_BURST = 500001016;
    private static final int LEARNED = 20;
    private static final int HIT_MOB = 7;
    private static final int OPCODE_BYTES = 2;
    private static final int TIME_BYTES = 4;
    /** 272 2026-11-15 1355 Channel 1.txt 14:15:45.600, after the 5E 6C 25 09 time. */
    private static final String GMS_ARROW_BLOW_MISS = "00000000acca2d00000000000000000000000000";

    private Char chr;
    private Job job;

    @Before
    public void aCharacterWhoseRollMisses() {
        chr = mock(Char.class);
        job = mock(Job.class);
        when(chr.getJobHandler()).thenReturn(job);
        when(job.getFinalAttackSkill(any(AttackInfo.class))).thenReturn(0);
    }

    private void learns(int skillId) {
        when(chr.getSkillLevel(anyInt())).thenAnswer(call -> (Integer) call.getArgument(0) == skillId ? LEARNED : 0);
    }

    private static AttackInfo attack(int skillId) {
        AttackInfo ai = new AttackInfo();
        ai.skillId = skillId;
        MobAttackInfo mai = new MobAttackInfo();
        mai.mobId = HIT_MOB;
        ai.mobAttackInfo.add(mai);
        return ai;
    }

    private List<OutPacket> sentAfter(AttackInfo ai) {
        AttackHandler.sendFinalAttackRequest(chr, ai);
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeast(0)).write(sent.capture());
        return sent.getAllValues();
    }

    private static String afterTheTime(OutPacket packet) {
        byte[] data = packet.getData();
        StringBuilder sb = new StringBuilder();
        for (int i = OPCODE_BYTES + TIME_BYTES; i < data.length; i++) {
            sb.append(String.format("%02x", data[i] & 0xff));
        }
        return sb.toString();
    }

    @Test
    public void aMissedRollIsAnsweredAsGmsDoes() {
        learns(BOW_FINAL_ATTACK);
        List<OutPacket> sent = sentAfter(attack(ARROW_BLOW));
        assertEquals(1, sent.size());
        assertEquals(OutHeader.FINAL_ATTACK_REQUEST.getValue(), sent.get(0).getHeader());
        assertEquals(GMS_ARROW_BLOW_MISS, afterTheTime(sent.get(0)));
    }

    @Test
    public void everyHeroAttackBlitzBurstFollowsIsAnswered() {
        learns(HERO_FINAL_ATTACK);
        int[] attacks = {RAGING_BLOW, HEXA_RAGING_BLOW, SWORD_ILLUSION_SLASH};
        for (int skillId : attacks) {
            assertTrue(skillId + " names Final Attack", FinalAttackData.after(skillId).contains(HERO_FINAL_ATTACK));
            AttackHandler.sendFinalAttackRequest(chr, attack(skillId));
        }
        verify(chr, times(attacks.length)).write(any(OutPacket.class));
    }

    @Test
    public void anAttackNoFinalAttackFollowsIsNotAnswered() {
        learns(HERO_FINAL_ATTACK);
        assertTrue(FinalAttackData.after(BLITZ_BURST).isEmpty());
        assertTrue(sentAfter(attack(BLITZ_BURST)).isEmpty());
        assertTrue(sentAfter(attack(ARROW_BLOW)).isEmpty());
    }

    @Test
    public void aSummonsAttackIsNotAnswered() {
        learns(HERO_FINAL_ATTACK);
        AttackInfo ai = attack(RAGING_BLOW);
        ai.summon = mock(Summon.class);
        assertTrue(sentAfter(ai).isEmpty());
    }
}

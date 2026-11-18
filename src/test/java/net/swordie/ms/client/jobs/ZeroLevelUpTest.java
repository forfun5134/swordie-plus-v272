package net.swordie.ms.client.jobs;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.SkillData;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Zero's own level-up and attack still run what every class gets: the level's quests, the exp rate, the heal, the shared attack work. */
public class ZeroLevelUpTest {

    private static final int MAX_HP = 18228;
    private static final int MAX_MP = 100;

    private static Char zeroAtLevel(int level, QuestManager qm) {
        Char chr = mock(Char.class, RETURNS_DEEP_STUBS);
        when(chr.getLevel()).thenReturn((short) level);
        when(chr.getQuestManager()).thenReturn(qm);
        when(chr.getMaxHP()).thenReturn(MAX_HP);
        when(chr.getMaxMP()).thenReturn(MAX_MP);
        return chr;
    }

    @Test
    public void levelUpRefreshesTheExpRate() {
        Char chr = zeroAtLevel(150, mock(QuestManager.class));
        Zero zero = new Zero(chr);
        clearInvocations(chr);
        zero.handleLevelUp();
        verify(chr).updateExpRate();
    }

    @Test
    public void levelUpRunsTheSharedLevelMilestones() {
        QuestManager qm = mock(QuestManager.class);
        Char chr = zeroAtLevel(140, qm);
        Zero zero = new Zero(chr);
        clearInvocations(qm);
        zero.handleLevelUp();
        verify(qm).completeQuest(QuestConstants.VOYAGE_PRE_QUEST);
    }

    @Test
    public void levelUpHealsTheFormInUseToFull() {
        Char chr = zeroAtLevel(150, mock(QuestManager.class));
        Zero zero = new Zero(chr);
        clearInvocations(chr);
        zero.handleLevelUp();
        verify(chr).heal(eq(MAX_HP), eq(false), eq(false), eq(0), anyMap());
        verify(chr).healMP(eq(MAX_MP), eq(0), anyMap());
    }

    @Test
    public void expLevelUpAddsZerosStatsToTheOneBatchedStatChange() {
        Char chr = zeroAtLevel(150, mock(QuestManager.class));
        Map<Stat, Object> batch = new HashMap<>();
        when(chr.getLevelUpStats()).thenReturn(batch);
        Zero zero = new Zero(chr);
        clearInvocations(chr);
        zero.handleLevelUp();
        assertTrue(batch.keySet().containsAll(List.of(Stat.mhp, Stat.mmp, Stat.ap, Stat.sp)));
        verify(chr).heal(eq(MAX_HP), eq(false), eq(false), eq(0), same(batch));
        verify(chr).healMP(eq(MAX_MP), eq(0), same(batch));
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeastOnce()).write(sent.capture());
        assertTrue(sent.getAllValues().stream().noneMatch(p -> p.getHeader() == OutHeader.STAT_CHANGED.getValue()));
    }

    @Test
    public void shadowFlashAttackWithoutItsTileStillRunsTheSharedAttackWork() {
        Char chr = zeroAtLevel(200, mock(QuestManager.class));
        Client client = mock(Client.class);
        when(client.getChr()).thenReturn(chr);
        when(chr.isOnline()).thenReturn(true);
        AttackInfo attack = new AttackInfo();
        attack.skillId = Zero.SHADOW_FLASH_ALPHA_ATTACK;
        try (var skills = mockStatic(SkillData.class)) {
            new Zero(chr).handleAttack(client, attack);
        }
        verify(chr.getSpecialNode()).onAttack(chr, attack);
    }
}

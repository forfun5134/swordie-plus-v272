package net.swordie.ms.handlers.user;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.vmatrix.SpecialNode;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.adventurer.warrior.Hero;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.VCoreInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.World;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class SpecialNodeTriggerTest {
    private static final int WAR_LEAP = 1001008;
    private static final int FATAL_STRIKE_BUFF = 400007013;
    private static final int FATAL_STRIKE_COOLTIME = 30_000;

    private static VCoreInfo fatalStrike() {
        var core = new VCoreInfo();
        core.setType("cooltime");
        core.setEffectType("selfbuff");
        core.setSkillID(FATAL_STRIKE_BUFF);
        core.setSlv(1);
        core.setCooltime(FATAL_STRIKE_COOLTIME);
        return core;
    }

    private static Char wearer(boolean heroic, Job job) {
        Char chr = mock(Char.class);
        World world = mock(World.class);
        when(world.isReboot()).thenReturn(heroic);
        when(chr.getWorld()).thenReturn(world);
        when(chr.getActiveSpecialNode()).thenReturn(fatalStrike());
        when(chr.getJobHandler()).thenReturn(job);
        when(chr.getField()).thenReturn(mock(Field.class));
        when(chr.getTemporaryStatManager()).thenReturn(mock(TemporaryStatManager.class));
        return chr;
    }

    @Test
    public void warLeapSkillUseDoesNotReachTheSpecialNode() {
        for (int skillId : new int[]{WAR_LEAP, Hero.UPWARD_CHARGE}) {
            Client client = mock(Client.class);
            Char chr = mock(Char.class);
            TemporaryStatManager tsm = mock(TemporaryStatManager.class);
            Skill skill = mock(Skill.class);
            when(skill.getCurrentLevel()).thenReturn(1);
            when(chr.getSkill(skillId)).thenReturn(skill);
            when(client.getChr()).thenReturn(chr);
            when(chr.getField()).thenReturn(mock(Field.class));
            when(chr.getTemporaryStatManager()).thenReturn(tsm);
            when(tsm.getChr()).thenReturn(chr);
            when(chr.getPosition()).thenReturn(new Position(0, 0));
            when(chr.payForSkill(eq(skillId), eq(1), any(), any(), eq(SkillUseSource.SkillUseRequest))).thenReturn(true);
            SpecialNode node = mock(SpecialNode.class);
            when(chr.getSpecialNode()).thenReturn(node);
            Hero hero = new Hero(chr);
            when(chr.getJobHandler()).thenReturn(hero);
            try (var skills = mockStatic(SkillData.class)) {
                skills.when(() -> SkillData.getSkillInfoById(skillId)).thenReturn(new SkillInfo());
                SkillHandler.useSkill(client, chr, null, skillId, 1, new SkillUseInfo());
            }
            verifyNoInteractions(node);
        }
    }

    @Test
    public void attackFiresFatalStrikeEvenWithoutAHit() {
        for (boolean heroic : new boolean[]{false, true}) {
            Job job = mock(Job.class);
            Char chr = wearer(heroic, job);
            new SpecialNode().onAttack(chr, new AttackInfo());
            verify(chr).addSkillCoolTime(FATAL_STRIKE_BUFF, FATAL_STRIKE_COOLTIME);
            verify(job).handleSkill(eq(chr), any(), eq(FATAL_STRIKE_BUFF), eq(1), isNull(), any());
        }
    }

    @Test
    public void beingHitOrKillingDoesNotFireFatalStrike() {
        for (boolean heroic : new boolean[]{false, true}) {
            Job job = mock(Job.class);
            Char chr = wearer(heroic, job);
            var node = new SpecialNode();
            node.onHit(chr);
            node.onKill(chr);
            node.onRune(chr);
            verify(chr, never()).addSkillCoolTime(anyInt(), anyInt());
            verifyNoInteractions(job);
        }
    }

    @Test
    public void fatalStrikeWaitsForItsCooltime() {
        Job job = mock(Job.class);
        Char chr = wearer(false, job);
        when(chr.hasSkillOnCooldown(FATAL_STRIKE_BUFF)).thenReturn(true);
        new SpecialNode().onAttack(chr, new AttackInfo());
        verify(chr, never()).addSkillCoolTime(anyInt(), anyInt());
    }
}

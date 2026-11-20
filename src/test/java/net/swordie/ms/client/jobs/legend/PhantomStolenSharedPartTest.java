package net.swordie.ms.client.jobs.legend;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.vmatrix.SpecialNode;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.events.Events;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * A Phantom's attack and cast run every stolen job's own part, but the shared Job part only once, through the
 * Phantom's own super call: the Explorer branch handlers leave it out for a Phantom.
 */
public class PhantomStolenSharedPartTest {

    private static final int NO_SKILL = 0;
    private static final int SLV = 1;

    private Char chr;
    private Client c;
    private TemporaryStatManager tsm;
    private SpecialNode specialNode;

    @Before
    public void setUp() {
        chr = Mockito.mock(Char.class);
        c = Mockito.mock(Client.class);
        tsm = Mockito.mock(TemporaryStatManager.class);
        specialNode = Mockito.mock(SpecialNode.class);
        Mockito.when(c.getChr()).thenReturn(chr);
        Mockito.when(chr.isOnline()).thenReturn(true);
        Mockito.when(chr.getUser()).thenReturn(Mockito.mock(User.class));
        Mockito.when(chr.getQuestManager()).thenReturn(Mockito.mock(QuestManager.class));
        Mockito.when(chr.getTemporaryStatManager()).thenReturn(tsm);
        Mockito.when(chr.getSpecialNode()).thenReturn(specialNode);
        Field field = Mockito.mock(Field.class);
        Mockito.when(field.getAffectedAreas()).thenAnswer(a -> new ArrayList<>());
        Mockito.when(chr.getField()).thenReturn(field);
        Mockito.when(chr.getJob()).thenReturn((short) JobEnum.PHANTOM_4.getJobId());
        Mockito.when(chr.getBaseStats()).thenReturn(new HashMap<>());
    }

    @Test
    public void attackSharedPartOnce() {
        try (MockedStatic<SkillData> ignored = Mockito.mockStatic(SkillData.class)) {
            Phantom phantom = new Phantom(chr);
            AttackInfo attack = new AttackInfo();
            attack.skillId = NO_SKILL;
            phantom.handleAttack(c, attack);
            Mockito.verify(specialNode, Mockito.times(1)).onAttack(chr, attack);
        }
    }

    @Test
    public void skillSharedPartOnce() {
        try (MockedStatic<SkillData> ignored = Mockito.mockStatic(SkillData.class);
             MockedStatic<Events> events = Mockito.mockStatic(Events.class)) {
            Phantom phantom = new Phantom(chr);
            phantom.handleSkill(chr, tsm, NO_SKILL, SLV, new InPacket(new byte[0]), new SkillUseInfo());
            events.verify(() -> Events.onSkillUse(chr, NO_SKILL, SLV), Mockito.times(1));
        }
    }
}

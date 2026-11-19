package net.swordie.ms.client.character.skills.vmatrix;

import org.junit.Test;
import net.swordie.ms.client.character.skills.info.*;
import net.swordie.ms.loaders.containerclasses.VCoreInfo;
import static org.junit.Assert.*;

public class V271SpecialNodesTest {
    @Test public void extensionMatchesNativeThirtyDayTargetAndMinuteCeiling() {
        long now=1_800_000_000_000L,day=86_400_000L;
        assertEquals(48,V271SpecialNodes.extensionCost(now-1,now));
        assertEquals(37,V271SpecialNodes.extensionCost(now+7*day,now));
        assertEquals(0,V271SpecialNodes.extensionCost(now+30*day,now));
        assertEquals(0,V271SpecialNodes.extensionCost(now+30*day-3_599_999L,now));
        assertEquals(1,V271SpecialNodes.extensionCost(now+30*day-3_600_000L,now));
    }
    private VCoreInfo condition(String type,int count){var c=new VCoreInfo();c.setType(type);c.setCount(count);c.setValidTime(30_000);return c;}
    private AttackInfo attack(boolean dies,int mob){
        var attack=new AttackInfo();var hit=new MobAttackInfo();hit.mobDies=dies;hit.mobId=mob;hit.damages=new long[]{1,1,1};attack.mobAttackInfo.add(hit);return attack;
    }
    @Test public void killThresholdTriggersImmediatelyWithinWindowAndResetsAfterTimeout(){
        var state=new SpecialNode();var core=condition("killCount",2);
        assertFalse(state.heroicConditionMet(core,"Count",attack(true,1),0,1_000));
        assertTrue(state.heroicConditionMet(core,"Count",attack(true,2),0,2_000));
        assertFalse(state.heroicConditionMet(core,"Count",attack(true,3),0,3_000));
        assertFalse(state.heroicConditionMet(core,"Count",attack(true,4),0,34_000));
    }
    @Test public void receivedHitsDoNotCountOutgoingAttacksAndSameMobCountsOncePerSkill(){
        var state=new SpecialNode();var core=condition("hitCount",2);
        assertFalse(state.heroicConditionMet(core,"Count",attack(false,1),0,1_000));
        assertFalse(state.heroicConditionMet(core,"hitCount",null,0,2_000));
        assertTrue(state.heroicConditionMet(core,"hitCount",null,0,3_000));
        state=new SpecialNode();core=condition("attackCountMob",2);
        assertFalse(state.heroicConditionMet(core,"Count",attack(false,1),0,1_000));
        assertTrue(state.heroicConditionMet(core,"Count",attack(false,1),0,2_000));
    }
    @Test public void cooltimeCoreFiresOnAnyAttackOnlyAndNotOnSkillUse(){
        var state=new SpecialNode();var core=condition("cooltime",0);
        assertFalse(state.heroicConditionMet(core,"cooltime",null,0,1_000));
        assertFalse(state.heroicConditionMet(core,"hitCount",null,0,1_000));
        assertTrue(state.heroicConditionMet(core,"Count",new AttackInfo(),0,1_000));
        assertTrue(state.heroicConditionMet(core,"Count",attack(false,1),0,2_000));
    }
    @Test public void comboRequiresTheActualMultiple(){
        var state=new SpecialNode();var core=condition("combokill",50);
        assertFalse(state.heroicConditionMet(core,"combokill",null,49,1_000));
        assertTrue(state.heroicConditionMet(core,"combokill",null,50,2_000));
        assertFalse(state.heroicConditionMet(core,"combokill",null,51,3_000));
    }
}

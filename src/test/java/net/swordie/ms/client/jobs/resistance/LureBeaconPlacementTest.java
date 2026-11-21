package net.swordie.ms.client.jobs.resistance;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.Summon;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class LureBeaconPlacementTest {
    private void placement(Position caster, Position target, boolean left, Position expected) {
        Char chr = mock(Char.class);
        Field field = mock(Field.class);
        when(chr.getPosition()).thenReturn(caster);
        when(chr.getField()).thenReturn(field);
        when(chr.isLeft()).thenReturn(!left); // the cast's facing can differ from the last movement report
        when(chr.getFoothold()).thenReturn((short) 73);
        var info = new SkillUseInfo();
        info.targetPosition = target;
        info.isLeft = left;
        var si = new SkillInfo();
        si.addRect(new Rect(-100, -60, 100, 60));
        var summon = new Summon(-1);
        summon.setPosition(caster.deepCopy());
        summon.setCurFoothold((short) 12); // no foothold may reach the client, or it drops the beacon onto it
        summon.setSummonTermMs(60000);
        try (var data = mockStatic(SkillData.class); var summons = mockStatic(Summon.class)) {
            data.when(() -> SkillData.getSkillInfoById(WildHunter.LURE_BEACON)).thenReturn(si);
            summons.when(() -> Summon.getSummonBy(chr, WildHunter.LURE_BEACON, 1)).thenReturn(summon);
            new WildHunter(chr).placeLureBeacon(WildHunter.LURE_BEACON, 1, info);
        }
        var area = ArgumentCaptor.forClass(AffectedArea.class);
        verify(field).spawnAffectedAreaAndRemoveOld(area.capture());
        verify(field).spawnSummonAndRemoveOld(summon);
        assertEquals(expected, summon.getPosition());
        assertEquals(expected, area.getValue().getPosition());
        assertEquals(left ? 5 : 4, summon.getMoveAction());
        assertEquals(0, summon.getCurFoothold());
        assertEquals(73, area.getValue().getFh()); // the area keeps the caster's, as Trap Seed's does
        verify(field, never()).findFootHoldBelow(any());
        assertEquals(expected.getX() - 100, area.getValue().getRect().getLeft());
        assertEquals(expected.getY() - 60, area.getValue().getRect().getTop());
        assertEquals(59000, area.getValue().getDuration());
        if (target != null) assertNotSame(target, summon.getPosition());
        assertNotSame(summon.getPosition(), area.getValue().getPosition());
    }

    @Test public void standingAndMovingCastsUseTheClientTargetInBothDirections() {
        placement(new Position(0, 60), new Position(200, 60), false, new Position(200, 60));
        placement(new Position(0, 60), new Position(-200, 60), true, new Position(-200, 60));
        placement(new Position(46, 60), new Position(200, 60), false, new Position(200, 60));
        placement(new Position(-46, 60), new Position(-200, 60), true, new Position(-200, 60));
    }

    @Test public void preservesClientAdjustedTargetsAtEitherWall() {
        placement(new Position(2763, 60), new Position(2901, 60), false, new Position(2901, 60));
        placement(new Position(-534, 60), new Position(-625, 60), true, new Position(-625, 60));
    }

    @Test public void missingOrImplausibleTargetsUseAnIndependentCasterPosition() {
        placement(new Position(50, 60), null, false, new Position(50, 60));
        placement(new Position(50, 60), new Position(Integer.MAX_VALUE, 60), true, new Position(50, 60));
    }
}

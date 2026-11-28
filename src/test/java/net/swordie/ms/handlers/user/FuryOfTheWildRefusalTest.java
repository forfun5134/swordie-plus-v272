package net.swordie.ms.handlers.user;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.jobs.adventurer.archer.Archer;
import net.swordie.ms.client.jobs.adventurer.archer.BowMaster;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.Set;
import net.swordie.ms.enums.Stat;

import static org.junit.Assert.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Fury of the Wild with no Phoenix out (#bug-reports, Bowmaster thread): refused before its MP and cooldown. */
public class FuryOfTheWildRefusalTest {
    @Test
    public void aFuryWithNoBirdCostsNothing() {
        Field field = mock(Field.class);
        when(field.getSummons()).thenReturn(Set.of());
        Char chr = mock(Char.class);
        when(chr.getField()).thenReturn(field);
        BowMaster bowmaster = new BowMaster(chr);
        when(chr.getJobHandler()).thenReturn(bowmaster);
        assertFalse(SkillHandler.useSkill(mock(Client.class), chr, null, Archer.HEXA_FURY_OF_THE_WILD_BOW, 30, new SkillUseInfo()));
        verify(chr, never()).payForSkill(anyInt(), anyInt(), any(), any(), any());
        verify(chr).setStatAndSendPacket(eq(Stat.mp), anyInt()); // the client's MP bar is put back
        verify(chr).chatMessage(contains("summon Phoenix")); // and the player is told why
    }
}

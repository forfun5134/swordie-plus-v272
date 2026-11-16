package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.enums.TSIndex;
import net.swordie.ms.client.character.skills.temp.V271LocalStatsReader;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import org.mockito.ArgumentCaptor;
import java.util.Arrays;
import org.junit.Test;
import org.junit.Before;
import org.junit.After;
import org.mockito.MockedStatic;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.client.character.skills.info.SkillInfo;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.RideVehicle;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class MountTest {
    private MockedStatic<SkillData> skillData;

    @Before public void skillMetadata() {
        skillData = mockStatic(SkillData.class);
        skillData.when(() -> SkillData.getSkillInfoById(anyInt())).thenReturn(new SkillInfo());
    }

    @After public void releaseMetadata() {
        skillData.close();
    }

    private TemporaryStatManager manager() {
        var chr = mock(Char.class);
        when(chr.isUnloaded()).thenReturn(true);
        return new TemporaryStatManager(chr);
    }

    @Test
    public void mountsAndTogglesOffWithTheSameSkill() {
        var tsm = manager();
        Job.doRideVehicle(tsm, 80001001, 1932001);
        assertTrue(tsm.hasStat(RideVehicle));
        assertEquals(1932001, tsm.getOption(RideVehicle).nOption);
        assertEquals(80001001, tsm.getOption(RideVehicle).rOption);
        Job.doRideVehicle(tsm, 80001001, 1932001);
        assertFalse(tsm.hasStat(RideVehicle));
        assertEquals(0, tsm.getTSBByTSIndex(TSIndex.RideVehicle).getNOption());
        var packets = ArgumentCaptor.forClass(OutPacket.class);
        verify(tsm.getChr(), atLeastOnce()).write(packets.capture());
        boolean set = false, reset = false;
        for (var packet : packets.getAllValues()) {
            var bytes = packet.getData();
            var body = Arrays.copyOfRange(bytes, 2, bytes.length);
            if (packet.getHeader() == OutHeader.TEMPORARY_STAT_SET.getValue()) {
                V271LocalStatsReader.checkSetPacket(body);
                assertTrue(V271LocalStatsReader.mask(body).get(202));
                set = true;
            } else if (packet.getHeader() == OutHeader.TEMPORARY_STAT_RESET.getValue()) {
                V271LocalStatsReader.checkResetPacket(body);
                reset = true;
            }
        }
        assertTrue("Mount set must reach the character", set);
        assertTrue("Dismount reset must reach the character", reset);
    }

    @Test
    public void anotherMountReplacesTheCurrentModelAndReason() {
        var tsm = manager();
        Job.doRideVehicle(tsm, 80001001, 1932001);
        Job.doRideVehicle(tsm, 80001002, 1932002);
        assertTrue(tsm.hasStat(RideVehicle));
        assertEquals(1932002, tsm.getOption(RideVehicle).nOption);
        assertEquals(80001002, tsm.getOption(RideVehicle).rOption);
    }
}

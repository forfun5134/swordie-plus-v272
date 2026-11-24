package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.world.field.Field;
import org.junit.Assume;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class HecateHitVariantTest {

    private static final int BURSTS = 90;
    private static final int TAIL_BYTES = 4;

    @Test
    public void eachBurstUsesOneOfTheThreeHitVariants() {
        Assume.assumeNotNull(SkillData.getSkillInfoById(HexaSkillHandler.SOL_HECATE),
                SkillData.getSkillInfoById(HexaSkillHandler.SOL_ERDA_PARTICLE));
        Char chr = mock(Char.class);
        Field field = mock(Field.class);
        Summon spirit = mock(Summon.class);
        Mob mob = mock(Mob.class);
        AtomicInteger keys = new AtomicInteger(10000000);
        when(chr.getField()).thenReturn(field);
        when(chr.getId()).thenReturn(1);
        when(chr.getSkillLevel(HexaSkillHandler.SOL_HECATE)).thenReturn(1);
        when(chr.getNewSecondAtomKey()).thenAnswer(call -> keys.getAndIncrement());
        when(spirit.getPosition()).thenReturn(new Position(0, 0));
        when(spirit.getRectAround(any(Rect.class))).thenReturn(new Rect(-500, -500, 500, 500));
        when(mob.getObjectId()).thenReturn(5000);
        when(mob.getMaxHp()).thenReturn(1000L);
        when(field.getMobsInRect(any(Rect.class))).thenReturn(List.of(mob));

        for (int i = 0; i < BURSTS; i++) {
            HexaSkillHandler.hecateParticles(chr, spirit);
        }
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<SecondAtom>> bursts = ArgumentCaptor.forClass(List.class);
        verify(chr, times(BURSTS)).spawnSecondAtoms(bursts.capture());
        Set<Integer> seen = new HashSet<>();
        for (List<SecondAtom> burst : bursts.getAllValues()) {
            Set<Integer> inBurst = new HashSet<>();
            for (SecondAtom atom : burst) {
                inBurst.add(hitVariant(atom));
            }
            assertEquals(1, inBurst.size());
            seen.addAll(inBurst);
        }
        assertEquals(Set.of(0, 1, 2), seen);
    }

    private static int hitVariant(SecondAtom atom) {
        OutPacket out = new OutPacket();
        atom.encode(out);
        byte[] data = out.getData();
        return ByteBuffer.wrap(data, data.length - TAIL_BYTES, TAIL_BYTES).order(ByteOrder.LITTLE_ENDIAN).getInt();
    }
}

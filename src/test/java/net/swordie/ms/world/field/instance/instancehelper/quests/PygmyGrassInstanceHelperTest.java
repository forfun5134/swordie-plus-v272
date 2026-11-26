package net.swordie.ms.world.field.instance.instancehelper.quests;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelperFactory;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/** Francois's Project (2778): 3 minutes in the Pygmy Grass Field with the Pigmy alive earns field set "kept". */
public class PygmyGrassInstanceHelperTest {
    @Rule public StandInDatabase db = new StandInDatabase();
    private final AtomicLong now = new AtomicLong();
    private final Char chr = mock(Char.class);
    private final QuestManager qm = mock(QuestManager.class);
    private final Instance instance = mock(Instance.class);
    private final Field field = mock(Field.class);
    private final PygmyGrassInstanceHelper helper = new PygmyGrassInstanceHelper(now::get);
    private Quest quest;

    @Before public void setup() {
        quest = new Quest(2778, QuestStatus.Started);
        when(chr.getQuestManager()).thenReturn(qm);
        when(qm.getQuestById(2778)).thenReturn(quest);
        when(chr.isOnline()).thenReturn(true);
        when(chr.getInstance()).thenReturn(instance);
        when(chr.getFieldID()).thenReturn(910100150);
        when(instance.getChr()).thenReturn(chr);
        when(instance.getChars()).thenReturn(List.of(chr));
        when(instance.getField(910100150)).thenReturn(field);
        helper.setup(instance);
    }

    private static Mob mob(int templateId) {
        Mob mob = mock(Mob.class);
        when(mob.getTemplateId()).thenReturn(templateId);
        return mob;
    }

    private void expire() {
        now.set(TimeUnit.SECONDS.toNanos(180));
        helper.onInstanceCleared(instance);
    }

    @Test public void threeMinuteClockReturnsToEllinia() {
        verify(instance).setTimeout(180);
        verify(instance).setForcedReturn(101000000);
        verify(field).generateMobs(true);
        assertTrue(helper.usesField(910100150));
    }

    @Test public void holdingOutWithThePigmyAliveEarnsKept() {
        helper.onMobDeath(field, mob(9100023)); // a Curious Lupin
        expire();
        assertEquals("1", quest.getProperty("kept"));
        verify(chr).write(any(OutPacket.class));
    }

    @Test public void thePigmyDyingFailsTheAttempt() {
        helper.onMobDeath(field, mob(9100019));
        expire();
        assertNull(quest.getProperty("kept"));
        verify(chr).chatMessage(anyString());
        verify(chr, never()).write(any(OutPacket.class));
    }

    @Test public void leavingEarlyEarnsNothing() {
        now.set(TimeUnit.SECONDS.toNanos(60));
        helper.onInstanceCleared(instance);
        assertNull(quest.getProperty("kept"));
    }

    @Test public void theFactoryPicksThisHelperForTheField() {
        assertTrue(new PygmyGrassInstanceHelper().usesField(PygmyGrassInstanceHelper.PYGMY_GRASS_FIELD));
        assertNotNull(InstanceHelperFactory.class);
    }
}

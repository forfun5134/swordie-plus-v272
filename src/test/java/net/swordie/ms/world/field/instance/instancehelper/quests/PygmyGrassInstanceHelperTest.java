package net.swordie.ms.world.field.instance.instancehelper.quests;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelperFactory;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/** Francois's Project (2778): 3 minutes in the Pygmy Grass Field with the Pigmy alive earns field set "kept". */
public class PygmyGrassInstanceHelperTest {
    private static final int CURIOUS_LUPIN = 9100023;

    @Rule public StandInDatabase db = new StandInDatabase();
    private final AtomicLong now = new AtomicLong();
    private final Char chr = mock(Char.class);
    private final QuestManager qm = mock(QuestManager.class);
    private final Instance instance = mock(Instance.class);
    private final Field field = mock(Field.class);
    private final PygmyGrassInstanceHelper helper = new PygmyGrassInstanceHelper(now::get);
    private Quest quest;
    private QuestInfo previous;

    @Before public void setup() {
        QuestInfo info = new QuestInfo();
        info.setQuestID(PygmyGrassInstanceHelper.QUEST);
        info.setFieldSet("elinia_2778_");
        info.setFieldSetKeepTime(3);
        previous = QuestData.getBaseQuests().put(PygmyGrassInstanceHelper.QUEST, info);
        quest = new Quest(PygmyGrassInstanceHelper.QUEST, QuestStatus.Started);
        when(chr.getQuestManager()).thenReturn(qm);
        when(qm.getQuestById(PygmyGrassInstanceHelper.QUEST)).thenReturn(quest);
        when(chr.isOnline()).thenReturn(true);
        when(chr.getInstance()).thenReturn(instance);
        when(chr.getFieldID()).thenReturn(PygmyGrassInstanceHelper.PYGMY_GRASS_FIELD);
        when(instance.getChr()).thenReturn(chr);
        when(instance.getChars()).thenReturn(List.of(chr));
        when(instance.getField(PygmyGrassInstanceHelper.PYGMY_GRASS_FIELD)).thenReturn(field);
        helper.setup(instance);
    }

    @After public void restore() {
        if (previous == null) QuestData.getBaseQuests().remove(PygmyGrassInstanceHelper.QUEST);
        else QuestData.getBaseQuests().put(PygmyGrassInstanceHelper.QUEST, previous);
    }

    private static Mob mob(int templateId) {
        Mob mob = mock(Mob.class);
        when(mob.getTemplateId()).thenReturn(templateId);
        return mob;
    }

    private void expire() {
        now.set(TimeUnit.SECONDS.toNanos(PygmyGrassInstanceHelper.HOLD_SECONDS));
        helper.onInstanceCleared(instance);
    }

    @Test public void threeMinuteClockReturnsToEllinia() {
        verify(instance).setTimeout(180);
        verify(instance).setForcedReturn(101000000);
        verify(field).generateMobs(true);
        assertTrue(helper.usesField(910100150));
    }

    @Test public void holdingOutWithThePigmyAliveUnlocksTheHandIn() {
        helper.onMobDeath(field, mob(CURIOUS_LUPIN));
        assertFalse(quest.isComplete(chr));
        expire();
        assertEquals("1", quest.getProperty("kept"));
        assertTrue(quest.isComplete(chr));
        assertEquals(QuestStatus.Started, quest.getStatus());
        verify(chr).write(any(OutPacket.class));
    }

    @Test public void thePigmyDyingFailsTheAttempt() {
        helper.onMobDeath(field, mob(PygmyGrassInstanceHelper.SUMMONED_PIGMY));
        expire();
        assertNull(quest.getProperty("kept"));
        verify(chr, never()).write(any(OutPacket.class));
    }

    @Test public void leavingEarlyEarnsNothing() {
        now.set(TimeUnit.SECONDS.toNanos(60));
        helper.onInstanceCleared(instance);
        assertNull(quest.getProperty("kept"));
    }

    @Test public void theFactoryPicksThisHelperForTheField() {
        Instance fresh = mock(Instance.class);
        when(fresh.getEnterFieldId()).thenReturn(PygmyGrassInstanceHelper.PYGMY_GRASS_FIELD);
        doAnswer(call -> {
            when(fresh.getInstanceHelper()).thenReturn(call.getArgument(0));
            return null;
        }).when(fresh).setInstanceHelper(any());
        try (var mirror = mockStatic(MirrorDungeonInstanceHelper.class)) {
            assertTrue(InstanceHelperFactory.getHelperByInstance(fresh) instanceof PygmyGrassInstanceHelper);
        }
    }

    @Test public void theClockIsTheQuestsFieldSetKeepTime() {
        Assume.assumeTrue(Files.isRegularFile(Path.of(ServerConstants.DAT_DIR, "quests.dat")));
        QuestData.getBaseQuests().remove(PygmyGrassInstanceHelper.QUEST);
        QuestInfo info = QuestData.getQuestInfoById(PygmyGrassInstanceHelper.QUEST);
        assertNotNull(info);
        assertEquals("elinia_2778_", info.getFieldSet());
        assertEquals(TimeUnit.MINUTES.toSeconds(info.getFieldSetKeepTime()), PygmyGrassInstanceHelper.HOLD_SECONDS);
    }
}

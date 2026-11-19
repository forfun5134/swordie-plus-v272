package net.swordie.ms.client.jobs.sengoku;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.ActorClientModel;
import net.swordie.ms.connection.packet.ActorNote;
import net.swordie.ms.connection.packet.ActorPacket;
import net.swordie.ms.connection.packet.ActorTestWorld;
import net.swordie.ms.connection.packet.ActorTestWorld.Player;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class KannaActorRegistryTest {

    private static final short KANNA = (short) JobConstants.JobEnum.KANNA_4.getJobId();
    private static final int OWNER = 7001;
    private static final int WATCHER = 7002;
    private static final int LATE = 7003;
    private static final int OWN_OBJECTS = 7;
    private static final int REMOTE_OBJECTS = 6;
    private static final int HOPS = 10;
    private static final int RPC_MOVE = 60;
    private static final int RPC_SET_VISIBLE = 89;
    private static final int RPC_TELEPORT_TO_SUMMONER = 92;
    private static final int RPC_START_MOVE_ACTION = 97;
    private static final int RPC_SET_FINAL_ATTACK = ActorPacket.BASE_RPC_COUNT + 5;
    private static final int HAKU_RECORD = 68295;
    private static final Set<Integer> OWN_CLASSES = Set.of(ActorClientModel.USER_CONTROLLER,
            ActorClientModel.KANNA_CONTROLLER, ActorClientModel.HAKU, ActorClientModel.ONI, ActorClientModel.TENGU,
            ActorClientModel.OROCHI);

    private ActorTestWorld world;
    private Player owner;
    private Player watcher;
    private Field first;
    private Field second;

    @After
    public void stopTheJobs() {
        world.close();
    }

    @Before
    public void twoMaps() {
        world = new ActorTestWorld();
        owner = world.player("owner", OWNER, KANNA, Kanna::new);
        watcher = world.player("watcher", WATCHER, (short) 0, null);
        first = world.map();
        second = world.map();
    }

    private Kanna kanna() {
        return owner.job();
    }

    private void arrive(Field field, boolean characterData) {
        world.enter(owner, field, characterData);
        kanna().runFieldReady();
    }

    private void useEverything() {
        Kanna kanna = kanna();
        kanna.summonActor(Kanna.ONI, 60);
        kanna.summonActor(Kanna.TENGU, 60);
        kanna.handleRpc(kanna.actorId(Kanna.ONI), RPC_SET_VISIBLE, new byte[]{1});
        kanna.handleRpc(kanna.actorId(Kanna.HAKU_FOX), RPC_SET_VISIBLE, new byte[]{1});
        kanna.handleRpc(kanna.actorId(Kanna.HAKU_FOX), RPC_START_MOVE_ACTION, new byte[0]);
        kanna.handleRpc(kanna.actorId(Kanna.HAKU_FOX), RPC_MOVE, new byte[]{1, 1, 0, 17, 0, 0, 0});
        kanna.handleRpc(kanna.actorId(Kanna.HAKU_FOX), RPC_TELEPORT_TO_SUMMONER, new byte[0]);
        kanna.handleRpc(kanna.actorId(Kanna.ONI), RPC_TELEPORT_TO_SUMMONER, new byte[0]);
        kanna.handleRpc(kanna.getControllerId(), RPC_SET_FINAL_ATTACK, new byte[]{1});
        kanna.handleRpc(kanna.actorId(Kanna.ONI), RPC_SET_VISIBLE, new byte[]{0});
    }

    private static long createStreams(Player player) {
        return player.sent.stream().filter(p -> p.getHeader() == OutHeader.USER_ACTOR_REPLICATION.getValue()
                && p.getActorNote() != null && p.getActorNote().kind() == ActorNote.Kind.CREATE).count();
    }

    private void assertNoFaults() {
        Assert.assertEquals(List.of(), world.faults());
    }

    private String[] hakuRecord() {
        String[] record = {null};
        QuestManager qm = mock(QuestManager.class);
        Quest quest = mock(Quest.class);
        doReturn(qm).when(owner.chr).getQuestManager();
        when(qm.getQuestById(HAKU_RECORD)).thenReturn(quest);
        when(quest.getQRKey()).thenReturn(HAKU_RECORD);
        when(quest.getCustomQrValue()).thenAnswer(i -> record[0]);
        when(quest.getQRValue()).thenAnswer(i -> record[0]);
        doAnswer(i -> record[0] = i.getArgument(0)).when(quest).setQrValue(any());
        return record;
    }

    @Test
    public void loginCreatesTheActorsOnceAndEveryMapChangeCarriesThem() {
        arrive(first, true);
        Assert.assertEquals(OWN_OBJECTS, owner.client.idsOf(OWNER).size());
        Assert.assertEquals(OWN_CLASSES, owner.client.classesOf(OWNER));
        Assert.assertEquals(1, createStreams(owner));
        useEverything();
        Set<Integer> seen = new HashSet<>(owner.client.idsOf(OWNER));
        for (int hop = 0; hop < HOPS; hop++) {
            arrive(hop % 2 == 0 ? second : first, false);
            Set<Integer> now = owner.client.idsOf(OWNER);
            Assert.assertEquals(OWN_OBJECTS, now.size());
            for (int id : now) {
                Assert.assertTrue("every map gives new ids", seen.add(id));
            }
            Assert.assertEquals(now, owner.chr.getActorView().idsOf(OWNER));
            useEverything();
        }
        Assert.assertEquals("no create follows a carried map change", 1, createStreams(owner));
        Assert.assertEquals(0, owner.chr.getActorView().createdFirst());
        Assert.assertTrue(owner.client.changes() > HOPS);
        Assert.assertTrue(owner.client.calls() > HOPS);
        assertNoFaults();
    }

    @Test
    public void nothingReachesAClientThatIsStillLoadingItsMap() {
        arrive(first, true);
        for (int hop = 0; hop < HOPS; hop++) {
            world.enter(owner, hop % 2 == 0 ? second : first, false);
            useEverything();
        }
        kanna().runFieldReady();
        useEverything();
        assertNoFaults();
        Assert.assertEquals(OWN_OBJECTS, owner.client.idsOf(OWNER).size());
    }

    @Test
    public void channelChangeStartsOverWithOneCreate() {
        arrive(first, true);
        useEverything();
        world.enter(owner, first, true);
        Assert.assertEquals(Set.of(), owner.client.idsOf(OWNER));
        int callsBefore = owner.client.calls();
        int changesBefore = owner.client.changes();
        useEverything();
        Assert.assertEquals("no call before the create", callsBefore, owner.client.calls());
        Assert.assertEquals("no change before the create", changesBefore, owner.client.changes());
        Assert.assertEquals(Set.of(), owner.client.idsOf(OWNER));
        kanna().runFieldReady();
        Assert.assertEquals(2, createStreams(owner));
        Assert.assertEquals(OWN_OBJECTS, owner.client.idsOf(OWNER).size());
        useEverything();
        arrive(second, false);
        useEverything();
        Assert.assertEquals(2, createStreams(owner));
        assertNoFaults();
    }

    @Test
    public void aPlayerAlreadyInTheMapSeesTheActorsArrive() {
        world.enter(watcher, second, true);
        arrive(first, true);
        Assert.assertEquals(Set.of(), watcher.client.idsOf(OWNER));
        arrive(second, false);
        Assert.assertEquals(REMOTE_OBJECTS, watcher.client.idsOf(OWNER).size());
        Assert.assertFalse(watcher.client.classesOf(OWNER).contains(ActorClientModel.USER_CONTROLLER));
        useEverything();
        arrive(first, false);
        Assert.assertEquals("gone with the Kanna", Set.of(), watcher.client.idsOf(OWNER));
        Assert.assertEquals(Set.of(), watcher.chr.getActorView().idsOf(OWNER));
        int calls = watcher.client.calls();
        useEverything();
        Assert.assertEquals(calls, watcher.client.calls());
        arrive(second, false);
        useEverything();
        Assert.assertEquals(REMOTE_OBJECTS, watcher.client.idsOf(OWNER).size());
        Assert.assertEquals(0, watcher.chr.getActorView().createdFirst());
        assertNoFaults();
    }

    @Test
    public void aPlayerWhoEntersLaterOrComesBackSeesTheActors() {
        arrive(first, true);
        useEverything();
        world.enter(watcher, first, true);
        Assert.assertEquals(REMOTE_OBJECTS, watcher.client.idsOf(OWNER).size());
        useEverything();
        for (int trip = 0; trip < HOPS; trip++) {
            world.enter(watcher, second, false);
            Assert.assertEquals(Set.of(), watcher.client.idsOf(OWNER));
            useEverything();
            world.enter(watcher, first, false);
            useEverything();
            Assert.assertEquals(REMOTE_OBJECTS, watcher.client.idsOf(OWNER).size());
        }
        Player late = world.player("late", LATE, (short) 0, null);
        world.enter(late, first, true);
        useEverything();
        Assert.assertEquals(watcher.client.idsOf(OWNER), late.client.idsOf(OWNER));
        assertNoFaults();
    }

    @Test
    public void aPlayerWhoWasNeverSentTheActorsGetsThemBeforeTheFirstChange() {
        arrive(first, true);
        world.enterUnseen(watcher, first);
        Assert.assertEquals(Set.of(), watcher.client.idsOf(OWNER));
        useEverything();
        Assert.assertEquals(1, watcher.chr.getActorView().createdFirst());
        Assert.assertEquals(1, createStreams(watcher));
        Assert.assertEquals(REMOTE_OBJECTS, watcher.client.idsOf(OWNER).size());
        assertNoFaults();
    }

    @Test
    public void aSecondSetOfIdsInTheSameMapTakesTheOldOnesOffTheWatcher() {
        arrive(first, true);
        world.enter(watcher, first, true);
        Set<Integer> old = watcher.client.idsOf(OWNER);
        Kanna.encodeFieldActorsFor(owner.chr, new OutPacket(), true);
        kanna().createActors();
        useEverything();
        Set<Integer> now = watcher.client.idsOf(OWNER);
        Assert.assertEquals(REMOTE_OBJECTS, now.size());
        for (int id : old) {
            Assert.assertFalse(now.contains(id));
        }
        Assert.assertEquals(REMOTE_OBJECTS, watcher.client.destroys());
        Assert.assertEquals(now, watcher.chr.getActorView().idsOf(OWNER));
        assertNoFaults();
    }

    @Test
    public void hakuChangesFormWhileTheMapChanges() {
        String[] record = hakuRecord();
        world.enter(watcher, second, true);
        arrive(first, true);
        kanna().cycleHaku();
        Assert.assertEquals("mode=Human", record[0]);
        for (int hop = 0; hop < HOPS; hop++) {
            world.enter(owner, hop % 2 == 0 ? second : first, false);
            kanna().cycleHaku();
            useEverything();
            kanna().runFieldReady();
            kanna().cycleHaku();
            useEverything();
        }
        Assert.assertEquals(1, createStreams(owner));
        assertNoFaults();
    }

    @Test
    public void theClientModelCatchesAChangeOrCallOnAnObjectItWasNeverGiven() {
        arrive(first, true);
        Kanna kanna = kanna();
        OutPacket body = new OutPacket();
        ActorPacket.beginObject(body, kanna.actorId(Kanna.ONI), Kanna.SHIKIGAMI_HASH[Kanna.ONI]);
        ActorPacket.encodeProperty(body, 19, new byte[]{0});
        ActorPacket.endObject(body);
        OutPacket change = kanna.actorUpdate(body.getData(), kanna.actorId(Kanna.ONI));
        OutPacket call = ActorPacket.userActorRpc(OWNER, kanna.actorId(Kanna.ONI), 68, new byte[8]);
        Player raw = world.player("raw", LATE, (short) 0, null);
        raw.client.receive(change);
        raw.client.receive(call);
        Assert.assertEquals(1, raw.client.faults().size());
        Assert.assertTrue(raw.client.faults().get(0).contains("default actor"));
        Player bare = world.player("bare", LATE + 1, (short) 0, null);
        bare.client.receive(call);
        Assert.assertTrue(bare.client.faults().get(0).contains("never given"));
        Player gated = world.player("gated", LATE + 2, (short) 0, null);
        gated.chr.write(call);
        Assert.assertEquals(0, gated.client.calls());
        gated.chr.write(change);
        Assert.assertEquals(REMOTE_OBJECTS, gated.client.idsOf(OWNER).size());
        gated.chr.write(call);
        Assert.assertEquals(1, gated.client.calls());
        Assert.assertEquals(List.of(), gated.client.faults());
    }
}

package net.swordie.ms.eventlist;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.RewardDisplayPacket;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.eventlist.RewardDisplay.DisplayList;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.world.settings.WorldFeatureService;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.function.Function;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** When the client is sent its reward display list. */
public class RewardDisplaySenderTest {
    private static final int WORLD = 1, OTHER_WORLD = 45;
    private static final long HEAD_START_MILLIS = 300;
    private static final int FIRST_REVISION = 11, SECOND_REVISION = 12, EMPTY_REVISION = 1;

    private static final DisplayList FIRST = new DisplayList(FIRST_REVISION, List.of(
            RewardDisplay.Entry.number("path", 1)));
    private static final DisplayList SECOND = new DisplayList(SECOND_REVISION, List.of(
            RewardDisplay.Entry.number("path", 2)));
    private static final DisplayList EMPTY = new DisplayList(EMPTY_REVISION, List.of());

    /** A character whose client's writes are recorded. */
    private static final class Player {
        final Char chr = mock(Char.class);
        final List<OutPacket> sent = new ArrayList<>();

        Player(int world, int format) {
            Account account = mock(Account.class);
            when(account.getWorldId()).thenReturn(world);
            when(chr.getAccount()).thenReturn(account);
            EmbeddedChannel channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
                @Override
                public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                    promise.setSuccess();
                }
            });
            Client client = new Client(channel, new byte[4], new byte[4]);
            client.setDisplayFormat(format);
            when(chr.getClient()).thenReturn(client);
            doAnswer(call -> sent.add(call.getArgument(0))).when(chr).write(any(OutPacket.class));
        }

        int shown() {
            return sent.size();
        }
    }

    private static Function<Char, DisplayList> lists(Map<Integer, DisplayList> byWorld) {
        return chr -> byWorld.get(chr.getAccount().getWorldId());
    }

    @Test
    public void sentAtChannelEntryOnlyToFormat1() {
        Player hooked = new Player(WORLD, RewardDisplayPacket.FORMAT);
        RewardDisplaySender.onEnter(hooked.chr, lists(Map.of(WORLD, FIRST)));
        assertEquals(1, hooked.shown());
        assertEquals(OutHeader.REWARD_DISPLAY.getValue(), hooked.sent.get(0).getHeader());
    }

    @Test
    public void oldClientNeverGetsIt() {
        Player old = new Player(WORLD, RewardDisplayPacket.NO_FORMAT);
        RewardDisplaySender.onEnter(old.chr, lists(Map.of(WORLD, FIRST)));
        RewardDisplaySender.worldsChanged(Set.of(WORLD), List.of(old.chr), lists(Map.of(WORLD, SECOND)));
        assertEquals(0, old.shown());
    }

    @Test
    public void emptyListIsSentOnWorldChange() {
        Player p = new Player(WORLD, RewardDisplayPacket.FORMAT);
        Map<Integer, DisplayList> state = new HashMap<>(Map.of(WORLD, FIRST));
        RewardDisplaySender.onEnter(p.chr, lists(state));
        state.put(WORLD, EMPTY);
        RewardDisplaySender.worldsChanged(Set.of(WORLD), List.of(p.chr), lists(state));
        assertEquals(2, p.shown());
        RewardDisplaySender.worldsChanged(Set.of(WORLD), List.of(p.chr), lists(state));
        assertEquals("an empty list after an empty list adds nothing", 2, p.shown());
    }

    @Test
    public void listFollowsTheCharactersWorld() {
        Player here = new Player(WORLD, RewardDisplayPacket.FORMAT);
        Player there = new Player(OTHER_WORLD, RewardDisplayPacket.FORMAT);
        Function<Char, DisplayList> lists = lists(Map.of(WORLD, FIRST, OTHER_WORLD, SECOND));
        RewardDisplaySender.onEnter(here.chr, lists);
        RewardDisplaySender.onEnter(there.chr, lists);
        assertEquals(FIRST_REVISION, here.chr.getClient().getDisplayRevisionSent().intValue());
        assertEquals(SECOND_REVISION, there.chr.getClient().getDisplayRevisionSent().intValue());
    }

    @Test
    public void runSaveReachesOnlineCharactersOfItsWorlds() {
        Player here = new Player(WORLD, RewardDisplayPacket.FORMAT);
        Player there = new Player(OTHER_WORLD, RewardDisplayPacket.FORMAT);
        Map<Integer, DisplayList> state = new HashMap<>(Map.of(WORLD, FIRST, OTHER_WORLD, FIRST));
        RewardDisplaySender.onEnter(here.chr, lists(state));
        RewardDisplaySender.onEnter(there.chr, lists(state));
        state.put(WORLD, SECOND);
        state.put(OTHER_WORLD, SECOND);
        Collection<Char> online = List.of(here.chr, there.chr);
        RewardDisplaySender.worldsChanged(Set.of(WORLD), online, lists(state));
        assertEquals(2, here.shown());
        assertEquals(1, there.shown());
    }

    @Test
    public void phaseChangeResends() {
        Player p = new Player(WORLD, RewardDisplayPacket.FORMAT);
        Map<Integer, DisplayList> state = new HashMap<>(Map.of(WORLD, FIRST));
        RewardDisplaySender.onEnter(p.chr, lists(state));
        state.put(WORLD, EMPTY);
        RewardDisplaySender.worldsChanged(Set.of(WORLD), List.of(p.chr), lists(state));
        state.put(WORLD, FIRST);
        RewardDisplaySender.worldsChanged(Set.of(WORLD), List.of(p.chr), lists(state));
        assertEquals(3, p.shown());
    }

    @Test
    public void winterSaveResendsThatWorldOnly() {
        WorldFeatureService service = mock(WorldFeatureService.class);
        ArgumentCaptor<WorldFeatureService.Listener> listener = ArgumentCaptor.forClass(WorldFeatureService.Listener.class);
        Player here = new Player(WORLD, RewardDisplayPacket.FORMAT);
        Player there = new Player(OTHER_WORLD, RewardDisplayPacket.FORMAT);
        Map<Integer, DisplayList> state = new HashMap<>(Map.of(WORLD, FIRST, OTHER_WORLD, FIRST));
        RewardDisplaySender.onEnter(here.chr, lists(state));
        RewardDisplaySender.onEnter(there.chr, lists(state));
        state.put(WORLD, SECOND);
        state.put(OTHER_WORLD, SECOND);
        RewardDisplaySender.watchWinter(service, () -> List.of(here.chr, there.chr), lists(state));
        verify(service).addListener(listener.capture());
        listener.getValue().changed(WORLD, Set.of(Feature.BURNING));
        assertEquals("a setting that is not Winter's sends nothing", 1, here.shown());
        listener.getValue().changed(WORLD, Set.of(Feature.WINTER_START));
        assertEquals(2, here.shown());
        assertEquals(1, there.shown());
    }

    @Test
    public void unchangedSaveSendsNothing() {
        Player p = new Player(WORLD, RewardDisplayPacket.FORMAT);
        Function<Char, DisplayList> lists = lists(Map.of(WORLD, FIRST));
        RewardDisplaySender.onEnter(p.chr, lists);
        RewardDisplaySender.worldsChanged(Set.of(WORLD), List.of(p.chr), lists);
        assertEquals(1, p.shown());
    }

    @Test
    public void aFreshConnectionAlwaysGetsTheListAtEntry() {
        Function<Char, DisplayList> lists = lists(Map.of(WORLD, FIRST));
        Player first = new Player(WORLD, RewardDisplayPacket.FORMAT);
        RewardDisplaySender.onEnter(first.chr, lists);
        Player changedChannel = new Player(WORLD, RewardDisplayPacket.FORMAT);
        RewardDisplaySender.onEnter(changedChannel.chr, lists);
        assertEquals(1, changedChannel.shown());
    }

    @Test
    public void anEmptyListIsSentAtFirstEntry() {
        Player p = new Player(WORLD, RewardDisplayPacket.FORMAT);
        RewardDisplaySender.onEnter(p.chr, lists(Map.of(WORLD, EMPTY)));
        assertEquals(1, p.shown());
        assertEquals(EMPTY_REVISION, p.chr.getClient().getDisplayRevisionSent().intValue());
    }

    @Test
    public void entryOnTheSameConnectionSendsTheSameRevisionAgain() {
        Player p = new Player(WORLD, RewardDisplayPacket.FORMAT);
        Function<Char, DisplayList> lists = lists(Map.of(WORLD, FIRST));
        RewardDisplaySender.onEnter(p.chr, lists);
        RewardDisplaySender.onEnter(p.chr, lists);
        assertEquals(2, p.shown());
    }

    @Test
    public void aSlowerOlderSenderCannotOverwriteANewerList() throws Exception {
        Player p = new Player(WORLD, RewardDisplayPacket.FORMAT);
        CountDownLatch olderComputed = new CountDownLatch(1);
        CountDownLatch releaseOlder = new CountDownLatch(1);
        Function<Char, DisplayList> older = chr -> {
            olderComputed.countDown();
            try {
                releaseOlder.await();
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
            return FIRST;
        };
        Thread slow = new Thread(() -> RewardDisplaySender.worldsChanged(Set.of(WORLD), List.of(p.chr), older));
        slow.start();
        olderComputed.await();
        Thread fast = new Thread(() -> RewardDisplaySender.worldsChanged(Set.of(WORLD), List.of(p.chr),
                lists(Map.of(WORLD, SECOND))));
        fast.start();
        fast.join(HEAD_START_MILLIS);
        releaseOlder.countDown();
        slow.join();
        fast.join();
        assertEquals(2, p.shown());
        assertEquals(SECOND_REVISION, p.chr.getClient().getDisplayRevisionSent().intValue());
        assertArrayEquals(RewardDisplayPacket.of(SECOND).getData(), p.sent.get(1).getData());
    }

    @Test
    public void oneCharactersFailureDoesNotStopTheOthers() {
        Player broken = new Player(WORLD, RewardDisplayPacket.FORMAT);
        Player fine = new Player(WORLD, RewardDisplayPacket.FORMAT);
        Function<Char, DisplayList> lists = chr -> {
            if (chr == broken.chr) {
                throw new IllegalStateException("no list");
            }
            return FIRST;
        };
        RewardDisplaySender.worldsChanged(Set.of(WORLD), List.of(broken.chr, fine.chr), lists);
        assertEquals(0, broken.shown());
        assertEquals(1, fine.shown());
    }
}

package net.swordie.ms.connection.packet;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;

public final class ActorTestWorld {

    public static final class Player {
        public final Char chr;
        public final ActorClientModel client;
        public final List<OutPacket> sent = new ArrayList<>();
        private Field field;
        private Job job;

        private Player(Char chr, ActorClientModel client) {
            this.chr = chr;
            this.client = client;
        }

        public Field field() {
            return field;
        }

        @SuppressWarnings("unchecked")
        public <T extends Job> T job() {
            return (T) job;
        }
    }

    private final Map<Field, List<Player>> maps = new HashMap<>();
    private final List<Player> players = new ArrayList<>();

    public Player player(String name, int id, short jobId, Function<Char, Job> jobFactory) {
        Char chr = spy(new Char());
        Player player = new Player(chr, new ActorClientModel(name, id));
        Client client = mock(Client.class);
        doAnswer(i -> {
            OutPacket packet = i.getArgument(0);
            player.sent.add(packet);
            player.client.receive(packet);
            return null;
        }).when(client).write(any(OutPacket.class));
        doReturn(client).when(chr).getClient();
        doReturn(id).when(chr).getId();
        doReturn(id + 1).when(chr).getUserId();
        doReturn(name).when(chr).getName();
        doReturn(false).when(chr).isInCashShop();
        doReturn(false).when(chr).isHidden();
        doReturn(false).when(chr).isLeft();
        doReturn((short) 0).when(chr).getLevel();
        doReturn((short) 0).when(chr).getJob();
        doReturn((short) 0).when(chr).getFoothold();
        doReturn(null).when(chr).getQuestManager();
        doReturn(null).when(chr).getParty();
        doReturn(mock(TemporaryStatManager.class)).when(chr).getTemporaryStatManager();
        doReturn(new Position(100, 50)).when(chr).getPosition();
        doAnswer(i -> player.field).when(chr).getField();
        doAnswer(i -> player.job).when(chr).getJobHandler();
        if (jobFactory != null) {
            player.job = jobFactory.apply(chr);
            doReturn(jobId).when(chr).getJob();
        }
        players.add(player);
        return player;
    }

    /**
     * Takes every player off its map and stops its job's timers. A job left running keeps its repeating tasks (the
     * Shikigami follow, the clock sync) going on these mocks for the rest of the test run, and each call they make is
     * kept by Mockito.
     */
    public void close() {
        for (Player player : players) {
            player.field = null;
            if (player.job != null) {
                player.job.stopTimers();
            }
        }
    }

    public Field map() {
        Field field = mock(Field.class);
        List<Player> here = new ArrayList<>();
        maps.put(field, here);
        doAnswer(i -> {
            for (Player p : new ArrayList<>(here)) {
                p.chr.write(i.getArgument(0));
            }
            return null;
        }).when(field).broadcastPacket(any(OutPacket.class));
        doAnswer(i -> {
            for (Player p : new ArrayList<>(here)) {
                if (p.chr != i.getArgument(1)) {
                    p.chr.write(i.getArgument(0));
                }
            }
            return null;
        }).when(field).broadcastPacket(any(OutPacket.class), any(Char.class));
        doAnswer(i -> {
            for (Player p : here) {
                if (p.chr.getId() == (int) i.getArgument(0)) {
                    return p.chr;
                }
            }
            return null;
        }).when(field).getCharByID(anyInt());
        return field;
    }

    public void enter(Player player, Field to, boolean characterData) {
        Field from = player.field;
        if (from != null) {
            maps.get(from).remove(player);
            from.broadcastPacket(UserPool.userLeaveField(player.chr), player.chr);
        }
        player.field = to;
        OutPacket setField = new OutPacket(OutHeader.SET_FIELD);
        Stage.encodeActorBuffer(player.chr, setField, characterData);
        player.chr.write(setField);
        for (Player other : maps.get(to)) {
            other.chr.write(enterField(player.chr));
            player.chr.write(enterField(other.chr));
        }
        maps.get(to).add(player);
        if (player.job != null) {
            player.job.onWarp(from, to);
        }
    }

    public void enterUnseen(Player player, Field to) {
        leave(player);
        player.field = to;
        OutPacket setField = new OutPacket(OutHeader.SET_FIELD);
        Stage.encodeActorBuffer(player.chr, setField, true);
        player.chr.write(setField);
        maps.get(to).add(player);
    }

    public void leave(Player player) {
        Field from = player.field;
        if (from != null) {
            maps.get(from).remove(player);
            from.broadcastPacket(UserPool.userLeaveField(player.chr), player.chr);
        }
        player.field = null;
    }

    public static OutPacket enterField(Char chr) {
        OutPacket packet = new OutPacket(OutHeader.USER_ENTER_FIELD);
        packet.encodeInt(chr.getId());
        UserPool.encodeActorStream(chr, packet);
        return packet;
    }

    public List<String> faults() {
        List<String> all = new ArrayList<>();
        for (Player p : players) {
            all.addAll(p.client.faults());
        }
        return all;
    }
}

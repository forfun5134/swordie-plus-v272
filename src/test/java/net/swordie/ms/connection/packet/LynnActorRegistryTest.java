package net.swordie.ms.connection.packet;

import net.swordie.ms.client.jobs.jianghu.Lynn;
import net.swordie.ms.connection.OutPacket;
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

public class LynnActorRegistryTest {

    private static final short LYNN = (short) JobConstants.JobEnum.LYNN_4.getJobId();
    private static final int OWNER = 0x0096D9B6;
    private static final int WATCHER = 7102;
    private static final int HOPS = 10;
    private static final int RPC_ON_PECKING_DIVE = ActorPacket.BASE_RPC_COUNT + 1;
    private static final int RPC_REFRESH_SKILL_ENABLE = ActorPacket.BASE_RPC_COUNT + 4;
    private static final int RPC_CANCEL_PECKING = ActorPacket.BASE_RPC_COUNT + 6;
    private static final String GMS_CREATE = "3E04"
            + "@CHR0B@UC_12D55A8203000100000000000000000008000000000000000000090000000000000000000A00000000000B"
            + "00000000000C00000000000D00000000000E00000F00001000@USR@CHR1100011200001300001400FFFFFFFF00000000"
            + "00@LC_51F33F2403000100000000000000000008000000000000000000090000000000000000000A00000000000B0000"
            + "0000000C00000000000D00000000000E00000F00001000@USR@CHR1100011200001300001400@CHR1500011600@FLG0017"
            + "00000000001800000000001900000000001A0000000000000000001B00000000001C00000000001D0000000000000000"
            + "001E0000000000000000001F000000000000000000200000000000210000000000220000000000230000000000000000"
            + "00";
    private static final String OUR_IDLE_FLAGS = "71";
    private static final String GMS_REMOTE_ENTER = "@LC_51F33F24030001000000000000000000"
            + "1000@USR@CHR1100011200001300001400@CHR1500011600710017000000000018000000000019000000"
            + "00001A0000000000000000001B00000000000000000000" + "00000000";
    private static final String GMS_FIELD_BUFFER =
            "CC000000@UC_12D55A820300010000000000000000001000@USR@CHR1100011200001300001400FFFFFFFF0000000000"
            + "@LC_51F33F240300010000000000000000001000@USR@CHR1100011200001300001400@CHR1500011600@FLG0017000000"
            + "00001800000000001900000000001A0000000000000000001B00000000001C00000000001D0000000000000000001E00"
            + "00000000000000001F000000000000000000200000000000210000000000220000000000230000000000000000000000"
            + "0000";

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
        owner = world.player("lynn", OWNER, LYNN, Lynn::new);
        watcher = world.player("watcher", WATCHER, (short) 0, null);
        first = world.map();
        second = world.map();
    }

    private Lynn lynn() {
        return owner.job();
    }

    private void arrive(Field field, boolean characterData) {
        world.enter(owner, field, characterData);
        lynn().runFieldReady();
    }

    private void useEverything() {
        Lynn lynn = lynn();
        lynn.handleRpc(RPC_REFRESH_SKILL_ENABLE, new byte[0]);
        lynn.handleRpc(RPC_ON_PECKING_DIVE, new byte[]{1, 0, 0, 0});
        lynn.handleRpc(RPC_CANCEL_PECKING, new byte[0]);
        lynn.setFocusTarget(OWNER);
    }

    private static String le(int value) {
        return String.format("%02X%02X%02X%02X", value & 0xFF, value >> 8 & 0xFF, value >> 16 & 0xFF,
                value >>> 24);
    }

    private String gms(String tokens) {
        return tokens.replace("@FLG", OUR_IDLE_FLAGS).replace("@CHR", le(OWNER)).replace("@USR", le(owner.chr.getUserId()))
                .replace("@UC_", le(lynn().getControllerId() | 1)).replace("@LC_", le(lynn().getControllerId()));
    }

    private static long createStreams(Player player) {
        return player.sent.stream().filter(p -> p.getHeader() == OutHeader.USER_ACTOR_REPLICATION.getValue()
                && p.getActorNote() != null && p.getActorNote().kind() == ActorNote.Kind.CREATE).count();
    }

    @Test
    public void theFirstCreateIsTheUserControllerAndHerControllerAsGmsSendsThem() {
        arrive(first, true);
        OutPacket create = owner.sent.stream().filter(p -> p.getActorNote() != null
                && p.getActorNote().kind() == ActorNote.Kind.CREATE).findFirst().orElseThrow();
        PacketBytes.assertBytes(gms(GMS_CREATE), create);
        Assert.assertEquals(Set.of(ActorClientModel.USER_CONTROLLER, ActorClientModel.LYNN_CONTROLLER),
                owner.client.classesOf(OWNER));
        Assert.assertEquals(List.of(), world.faults());
    }

    @Test
    public void aMapChangeCarriesBothInSetFieldAsGmsDoes() {
        arrive(first, true);
        owner.sent.clear();
        world.enter(owner, second, false);
        OutPacket setField = owner.sent.get(0);
        Assert.assertEquals(OutHeader.SET_FIELD.getValue(), setField.getHeader());
        String payload = PacketBytes.hex(setField).replace(" ", "").substring(4);
        Assert.assertEquals(gms(GMS_FIELD_BUFFER), payload);
        lynn().runFieldReady();
        Assert.assertEquals("no create follows", 0, createStreams(owner));
        Assert.assertEquals(List.of(), world.faults());
    }

    @Test
    public void anotherPlayerIsSentHerControllerAsGmsSendsIt() {
        arrive(first, true);
        OutPacket enter = ActorTestWorld.enterField(owner.chr);
        String payload = PacketBytes.hex(enter).replace(" ", "").substring(4 + 8);
        Assert.assertEquals(gms(GMS_REMOTE_ENTER), payload);
        world.enter(watcher, first, true);
        lynn().setFocusTarget(OWNER);
        Assert.assertEquals(Set.of(ActorClientModel.LYNN_CONTROLLER), watcher.client.classesOf(OWNER));
        Assert.assertEquals(List.of(), world.faults());
    }

    @Test
    public void aCharacterDataSetFieldCarriesNoneAndOneCreateFollows() {
        world.enter(owner, first, true);
        String payload = PacketBytes.hex(owner.sent.get(0)).replace(" ", "").substring(4);
        Assert.assertEquals("0400000000000000", payload);
        Assert.assertEquals(Set.of(), owner.client.idsOf(OWNER));
        lynn().runFieldReady();
        Assert.assertEquals(1, createStreams(owner));
        arrive(second, false);
        world.enter(owner, second, true);
        Assert.assertEquals(Set.of(), owner.client.idsOf(OWNER));
        lynn().runFieldReady();
        Assert.assertEquals(2, createStreams(owner));
        Assert.assertEquals(List.of(), world.faults());
    }

    @Test
    public void mapHopsGiveNewIdsEveryTimeAndNeverABareController() {
        world.enter(watcher, second, true);
        arrive(first, true);
        useEverything();
        Set<Integer> seen = new HashSet<>(owner.client.idsOf(OWNER));
        for (int hop = 0; hop < HOPS; hop++) {
            world.enter(owner, hop % 2 == 0 ? second : first, false);
            useEverything();
            lynn().runFieldReady();
            useEverything();
            Set<Integer> now = owner.client.idsOf(OWNER);
            Assert.assertEquals(2, now.size());
            for (int id : now) {
                Assert.assertTrue("every map gives new ids", seen.add(id));
            }
            Assert.assertEquals(now, owner.chr.getActorView().idsOf(OWNER));
            Assert.assertEquals(hop % 2 == 0 ? 1 : 0, watcher.client.idsOf(OWNER).size());
        }
        Assert.assertEquals(1, createStreams(owner));
        Assert.assertTrue(owner.client.changes() > HOPS);
        Assert.assertEquals(List.of(), world.faults());
    }

    @Test
    public void aWatcherNeverSentTheControllerGetsItBeforeTheFirstChange() {
        arrive(first, true);
        world.enterUnseen(watcher, first);
        Assert.assertEquals(Set.of(), watcher.client.idsOf(OWNER));
        useEverything();
        Assert.assertEquals(1, watcher.chr.getActorView().createdFirst());
        Assert.assertEquals(Set.of(ActorClientModel.LYNN_CONTROLLER), watcher.client.classesOf(OWNER));
        Assert.assertEquals(List.of(), world.faults());
    }
}

package net.swordie.ms.connection.netty;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Assert;
import org.junit.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class LoginOrderTest {

    private static List<String> names(List<Packet> packets) {
        return packets.stream().map(p -> OutHeader.getOutHeaderByOp(p.getHeader()).name()).collect(Collectors.toList());
    }

    @Test
    public void listedPacketsFollowGmsAndUnlistedStayBehindTheirPredecessor() {
        Map<String, List<Integer>> order = Map.of(
                "EVENT_NAME_TAG", List.of(0), "SET_FIELD", List.of(1), "HOUR_CHANGED", List.of(2),
                "MESSAGE", List.of(3, 5), "FORCED_STAT_RESET", List.of(4));
        List<Packet> sent = List.of(
                new OutPacket(OutHeader.SET_FIELD), new OutPacket(OutHeader.MESSAGE),
                new OutPacket(OutHeader.USER_PAIR_LIST), new OutPacket(OutHeader.MESSAGE),
                new OutPacket(OutHeader.EVENT_NAME_TAG), new OutPacket(OutHeader.HOUR_CHANGED),
                new OutPacket(OutHeader.FORCED_STAT_RESET));
        Assert.assertEquals(List.of("EVENT_NAME_TAG", "SET_FIELD", "HOUR_CHANGED", "MESSAGE", "USER_PAIR_LIST",
                        "FORCED_STAT_RESET", "MESSAGE"), names(LoginOrder.INSTANCE.sort(sent, order)));
    }

    @Test
    public void theOrderFileLoads() {
        Map<String, List<Integer>> order = LoginOrder.INSTANCE.load(Path.of("resources", "data", "login-order.tsv"));
        Assert.assertTrue(order.get("SET_FIELD").get(0) > order.get("EVENT_NAME_TAG").get(0));
        Assert.assertTrue(order.get("MESSAGE").size() > 50);
    }
}

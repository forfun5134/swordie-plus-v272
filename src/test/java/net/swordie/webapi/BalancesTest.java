package net.swordie.webapi;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ClientErrorException;
import net.swordie.webapi.Balances.Kind;
import net.swordie.webapi.Balances.Mode;
import net.swordie.webapi.Balances.Overflow;
import net.swordie.webapi.Balances.Result;
import org.junit.Assert;
import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BalancesTest {

    private static Result add(int current, long amount, Overflow overflow) {
        return Balances.next(Kind.NX_CREDIT, 0, current, Mode.ADD, amount, overflow);
    }

    @Test
    public void setAndAddGiveTheNewBalance() {
        Result set = Balances.next(Kind.MAPLE_POINTS, null, 500, Mode.SET, 1200, Overflow.CAP);
        Assert.assertEquals(500, set.before());
        Assert.assertEquals(1200, set.after());
        Assert.assertFalse(set.capped());
        Assert.assertEquals(300, add(500, -200, Overflow.CAP).after());
        Assert.assertEquals(0, add(500, -500, Overflow.CAP).after());
        Assert.assertEquals(0, Balances.next(Kind.NX_PREPAID, 0, 500, Mode.SET, 0, Overflow.CAP).after());
    }

    @Test
    public void addingPastTheIntMaxIsCappedWithoutWrapping() {
        Result r = add(Integer.MAX_VALUE - 10, 1000, Overflow.CAP);
        Assert.assertEquals(Integer.MAX_VALUE, r.after());
        Assert.assertTrue(r.capped());
        Result max = add(Integer.MAX_VALUE, Integer.MAX_VALUE, Overflow.CAP);
        Assert.assertEquals(Integer.MAX_VALUE, max.after());
        Assert.assertEquals(Integer.MAX_VALUE, add(Integer.MAX_VALUE - 10, 10, Overflow.CAP).after());
        Assert.assertFalse(add(Integer.MAX_VALUE - 10, 10, Overflow.CAP).capped());
    }

    @Test
    public void overflowIsAConflictWhenRefused() {
        ClientErrorException e = Assert.assertThrows(ClientErrorException.class,
                () -> add(Integer.MAX_VALUE - 10, 11, Overflow.REFUSE));
        Assert.assertEquals(409, e.getResponse().getStatus());
        Assert.assertEquals(Balances.TOO_MUCH, e.getMessage());
    }

    @Test
    public void aNegativeResultIsRefusedNotClamped() {
        for (Overflow overflow : Overflow.values()) {
            ClientErrorException e = Assert.assertThrows(ClientErrorException.class, () -> add(100, -101, overflow));
            Assert.assertEquals(409, e.getResponse().getStatus());
            Assert.assertEquals(Balances.BELOW_ZERO, e.getMessage());
        }
        Assert.assertThrows(ClientErrorException.class,
                () -> Balances.next(Kind.MAPLE_POINTS, null, 0, Mode.SET, -1, Overflow.CAP));
    }

    private static Map<String, Object> body(Object type, Object mode, Object amount, Object reason) {
        Map<String, Object> body = new HashMap<>();
        body.put("type", type);
        body.put("mode", mode);
        body.put("amount", amount);
        body.put("reason", reason);
        return body;
    }

    @Test
    public void parseReadsOneChange() {
        Map<String, Object> body = body("nxPrepaid", "add", -500, " refund ");
        body.put("worldId", 1);
        Balances.Edit edit = Balances.parse(body, 255);
        Assert.assertEquals(Kind.NX_PREPAID, edit.kind());
        Assert.assertEquals(Mode.ADD, edit.mode());
        Assert.assertEquals(-500, edit.amount());
        Assert.assertEquals(Integer.valueOf(1), edit.worldId());
        Assert.assertEquals("refund", edit.reason());
        Map<String, Object> points = body("maplePoints", "set", 10, "fix");
        points.put("worldId", 1);
        Assert.assertNull(Balances.parse(points, 255).worldId());
    }

    @Test
    public void parseRefusesBadFields() {
        List<Map<String, Object>> bad = List.of(body("mesos", "set", 1, "r"), body("nxCredit", "multiply", 1, "r"),
                body("nxCredit", "set", -1, "r"), body("nxCredit", "add", 1.5, "r"),
                body("nxCredit", "add", 3_000_000_000L, "r"), body("nxCredit", "add", -3_000_000_000L, "r"),
                body("nxCredit", "add", "10", "r"), body("nxCredit", "add", 10, " "),
                body("nxCredit", "add", 10, null));
        for (Map<String, Object> body : bad) {
            Assert.assertThrows(body.toString(), BadRequestException.class, () -> Balances.parse(body, 255));
        }
        Assert.assertThrows(BadRequestException.class, () -> Balances.parse(null, 255));
        Assert.assertThrows(BadRequestException.class,
                () -> Balances.parse(body("nxCredit", "add", 10, "r".repeat(256)), 255));
    }
}

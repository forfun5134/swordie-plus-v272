package net.swordie.webapi;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ClientErrorException;
import org.junit.Assert;
import org.junit.Test;

import java.util.Locale;
import java.util.Map;

public class AccountEmailTest {

    private static final Map<String, Integer> OWNERS = Map.of("taken@example.com", 2, "mine@example.com", 1);
    private static final AccountEmail.Owners LOOKUP = email -> OWNERS.get(email.toLowerCase(Locale.ROOT));

    @Test
    public void aFreeValidEmailIsTrimmedAndAccepted() {
        Assert.assertEquals("new@example.com", AccountEmail.check("  new@example.com ", 1, LOOKUP));
        Assert.assertEquals("mine@example.com", AccountEmail.check("mine@example.com", 1, LOOKUP));
    }

    @Test
    public void anEmailOfAnotherLoginIsAConflict() {
        for (String email : new String[]{"taken@example.com", "TAKEN@example.com"}) {
            ClientErrorException e = Assert.assertThrows(ClientErrorException.class,
                    () -> AccountEmail.check(email, 1, LOOKUP));
            Assert.assertEquals(409, e.getResponse().getStatus());
        }
    }

    @Test
    public void invalidEmailsAreRefused() {
        for (Object email : new Object[]{null, "", "   ", "no-at-sign", "a@", 42,
                "x".repeat(250) + "@example.com"}) {
            Assert.assertThrows(String.valueOf(email), BadRequestException.class,
                    () -> AccountEmail.check(email, 1, LOOKUP));
        }
    }
}

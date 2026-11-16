package net.swordie.webapi.routes;

import jakarta.ws.rs.core.MediaType;
import net.swordie.ms.Server;
import net.swordie.ms.client.User;
import net.swordie.ms.enums.AccountType;
import net.swordie.webapi.ApiConstants;
import net.swordie.webapi.ServiceRewards;
import net.swordie.webapi.ServiceRewardsTest;
import net.swordie.webapi.WebApiProvidersTest;
import org.jboss.resteasy.core.SynchronousDispatcher;
import org.jboss.resteasy.mock.MockHttpRequest;
import org.jboss.resteasy.mock.MockHttpResponse;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * X-Service-Key opens /api/service and nothing else; login tokens, even an Admin's, don't open /api/service. The
 * routes run through this server's dispatcher and providers in this JVM (no port, no database).
 */
public class ServiceRouteTest {

    private static final String KEY = "test-service-key-0123456789abcdef";
    private static final int PLAYER_ID = 2_000_000_501;
    private static final int ADMIN_ID = 2_000_000_502;

    private final ServiceRewardsTest.MemoryLedger ledger = new ServiceRewardsTest.MemoryLedger();
    private final ServiceRewardsTest.CountingPayouts payouts = new ServiceRewardsTest.CountingPayouts();
    private String configuredKey = KEY;
    private SynchronousDispatcher dispatcher;
    private User player;
    private User admin;
    private String playerToken;
    private String adminToken;

    @Before
    public void setUp() {
        dispatcher = new SynchronousDispatcher(WebApiProvidersTest.providers());
        dispatcher.getRegistry().addSingletonResource(new ServiceRoute() {
            @Override
            protected String serviceKey() {
                return configuredKey;
            }

            @Override
            protected ServiceRewards rewards() {
                return new ServiceRewards(ledger, payouts, 100_000, () -> 1L);
            }
        });
        dispatcher.getRegistry().addSingletonResource(new UserRoute() {
            @Override
            protected List<Map<String, Object>> characters(int userId) {
                return List.of(Map.of("id", 1, "name", "Tester"));
            }
        });
        player = login(PLAYER_ID, AccountType.Player);
        admin = login(ADMIN_ID, AccountType.Admin);
        playerToken = token(player);
        adminToken = token(admin);
    }

    @After
    public void tearDown() {
        for (String token : List.of(playerToken, adminToken)) {
            Server.getInstance().removeUserFromAuthToken(token);
        }
        Server.getInstance().removeUser(player);
        Server.getInstance().removeUser(admin);
    }

    private static User login(int id, AccountType type) {
        User user = new User();
        user.setId(id);
        user.setName("service-test-" + id);
        user.setAccountType(type);
        Server.getInstance().addUser(user);
        return user;
    }

    private static String token(User user) {
        String token = UUID.randomUUID().toString();
        Server.getInstance().addAuthToken(token.getBytes(StandardCharsets.UTF_8), user.getId(), false);
        return token;
    }

    private MockHttpResponse reward(String header, String value) throws Exception {
        MockHttpRequest request = MockHttpRequest.post("/service/rewards").contentType(MediaType.APPLICATION_JSON_TYPE)
                .content(ServiceRewardsTest.body("vote-9", PLAYER_ID, "maplePoints", 300, "vote")
                        .getBytes(StandardCharsets.UTF_8));
        if (header != null) {
            request.header(header, value);
        }
        MockHttpResponse response = new MockHttpResponse();
        dispatcher.invoke(request, response);
        return response;
    }

    private MockHttpResponse characters(String header, String value) throws Exception {
        MockHttpRequest request = MockHttpRequest.get("/users/" + PLAYER_ID + "/characters");
        if (header != null) {
            request.header(header, value);
        }
        MockHttpResponse response = new MockHttpResponse();
        dispatcher.invoke(request, response);
        return response;
    }

    private static String error(MockHttpResponse response) throws Exception {
        return new JSONObject(response.getContentAsString()).getString("err_msg");
    }

    @Test
    public void theRightKeyPays() throws Exception {
        MockHttpResponse response = reward(ApiConstants.SERVICE_KEY_HEADER, KEY);
        Assert.assertEquals(200, response.getStatus());
        JSONObject body = new JSONObject(response.getContentAsString());
        Assert.assertFalse(body.getBoolean("duplicate"));
        Assert.assertEquals(300, body.getInt("amount"));
        Assert.assertEquals(1, payouts.paid.size());

        MockHttpResponse again = reward(ApiConstants.SERVICE_KEY_HEADER, KEY);
        Assert.assertEquals(200, again.getStatus());
        Assert.assertTrue(new JSONObject(again.getContentAsString()).getBoolean("duplicate"));
        Assert.assertEquals(1, payouts.paid.size());
    }

    @Test
    public void aMissingKeyIsRefused() throws Exception {
        MockHttpResponse response = reward(null, null);
        Assert.assertEquals(403, response.getStatus());
        Assert.assertEquals("Invalid service key.", error(response));
        Assert.assertTrue(payouts.paid.isEmpty());
    }

    @Test
    public void aWrongKeyIsRefused() throws Exception {
        for (String wrong : List.of(KEY + "x", KEY.substring(1), KEY.toUpperCase(), " ")) {
            MockHttpResponse response = reward(ApiConstants.SERVICE_KEY_HEADER, wrong);
            Assert.assertEquals(403, response.getStatus());
            Assert.assertFalse(response.getContentAsString().contains(KEY));
        }
        Assert.assertTrue(payouts.paid.isEmpty());
    }

    @Test
    public void noKeySetTurnsTheRoutesOff() throws Exception {
        for (String unset : new String[]{"", "  ", null}) {
            configuredKey = unset;
            Assert.assertEquals(404, reward(ApiConstants.SERVICE_KEY_HEADER, KEY).getStatus());
            Assert.assertEquals(404, reward(ApiConstants.SERVICE_KEY_HEADER, "").getStatus());
        }
        Assert.assertTrue(payouts.paid.isEmpty());
    }

    @Test
    public void loginTokensDontOpenServiceRoutes() throws Exception {
        for (String token : List.of(playerToken, adminToken)) {
            Assert.assertEquals(403, reward(ApiConstants.TOKEN_HEADER, token).getStatus());
            Assert.assertEquals(403, reward(ApiConstants.SERVICE_KEY_HEADER, token).getStatus());
        }
        Assert.assertTrue(payouts.paid.isEmpty());
    }

    @Test
    public void theKeyOpensNoOtherRoute() throws Exception {
        MockHttpResponse asToken = characters(ApiConstants.TOKEN_HEADER, KEY);
        Assert.assertEquals(403, asToken.getStatus());
        Assert.assertEquals("Invalid token", error(asToken));
        Assert.assertEquals(400, characters(ApiConstants.SERVICE_KEY_HEADER, KEY).getStatus());
        Assert.assertEquals(200, characters(ApiConstants.TOKEN_HEADER, playerToken).getStatus());
    }
}

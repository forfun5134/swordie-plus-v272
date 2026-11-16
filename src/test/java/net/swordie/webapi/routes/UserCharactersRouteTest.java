package net.swordie.webapi.routes;

import net.swordie.ms.Server;
import net.swordie.ms.client.User;
import net.swordie.ms.enums.AccountType;
import net.swordie.webapi.ApiConstants;
import net.swordie.webapi.WebApiProvidersTest;
import org.jboss.resteasy.core.SynchronousDispatcher;
import org.jboss.resteasy.mock.MockHttpRequest;
import org.jboss.resteasy.mock.MockHttpResponse;
import org.json.JSONArray;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** GET /api/users/{id}/characters answers the login's own token or an Admin's, and lists only that login. */
public class UserCharactersRouteTest {

    private static final int OWNER_ID = 2_000_000_601;
    private static final int OTHER_ID = 2_000_000_602;
    private static final int ADMIN_ID = 2_000_000_603;
    private static final int GM_ID = 2_000_000_604;

    private final List<Integer> listed = new ArrayList<>();
    private final List<User> users = new ArrayList<>();
    private final List<String> tokens = new ArrayList<>();
    private SynchronousDispatcher dispatcher;

    @Before
    public void setUp() {
        dispatcher = new SynchronousDispatcher(WebApiProvidersTest.providers());
        dispatcher.getRegistry().addSingletonResource(new UserRoute() {
            @Override
            protected List<Map<String, Object>> characters(int userId) {
                listed.add(userId);
                return List.of(Map.of("id", userId * 10L, "name", "Char" + userId));
            }
        });
    }

    @After
    public void tearDown() {
        tokens.forEach(Server.getInstance()::removeUserFromAuthToken);
        users.forEach(Server.getInstance()::removeUser);
    }

    private String login(int id, AccountType type) {
        User user = new User();
        user.setId(id);
        user.setName("chars-test-" + id);
        user.setAccountType(type);
        Server.getInstance().addUser(user);
        users.add(user);
        String token = UUID.randomUUID().toString();
        Server.getInstance().addAuthToken(token.getBytes(StandardCharsets.UTF_8), id, false);
        tokens.add(token);
        return token;
    }

    private MockHttpResponse get(int userId, String token) throws Exception {
        MockHttpRequest request = MockHttpRequest.get("/users/" + userId + "/characters");
        if (token != null) {
            request.header(ApiConstants.TOKEN_HEADER, token);
        }
        MockHttpResponse response = new MockHttpResponse();
        dispatcher.invoke(request, response);
        return response;
    }

    @Test
    public void ownTokenListsOwnCharacters() throws Exception {
        MockHttpResponse response = get(OWNER_ID, login(OWNER_ID, AccountType.Player));
        Assert.assertEquals(200, response.getStatus());
        JSONArray chars = new JSONArray(response.getContentAsString());
        Assert.assertEquals(1, chars.length());
        Assert.assertEquals("Char" + OWNER_ID, chars.getJSONObject(0).getString("name"));
        Assert.assertEquals(List.of(OWNER_ID), listed);
    }

    @Test
    public void anotherLoginsTokenIsForbidden() throws Exception {
        login(OWNER_ID, AccountType.Player);
        Assert.assertEquals(403, get(OWNER_ID, login(OTHER_ID, AccountType.Player)).getStatus());
        Assert.assertEquals(403, get(OWNER_ID, login(GM_ID, AccountType.GameMaster)).getStatus());
        Assert.assertTrue(listed.isEmpty());
    }

    @Test
    public void anAdminMayListAnyLogin() throws Exception {
        Assert.assertEquals(200, get(OWNER_ID, login(ADMIN_ID, AccountType.Admin)).getStatus());
        Assert.assertEquals(List.of(OWNER_ID), listed);
    }

    @Test
    public void noOrBadTokenIsRefused() throws Exception {
        Assert.assertEquals(400, get(OWNER_ID, null).getStatus());
        Assert.assertEquals(403, get(OWNER_ID, "not-a-token").getStatus());
        Assert.assertTrue(listed.isEmpty());
    }
}

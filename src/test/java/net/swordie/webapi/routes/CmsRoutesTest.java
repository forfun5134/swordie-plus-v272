package net.swordie.webapi.routes;

import jakarta.ws.rs.core.MediaType;
import net.swordie.ms.Server;
import net.swordie.ms.client.User;
import net.swordie.ms.enums.AccountType;
import net.swordie.webapi.AccountEmail;
import net.swordie.webapi.ApiConstants;
import net.swordie.webapi.Balances;
import net.swordie.webapi.CharacterRename;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

public class CmsRoutesTest {

    private static final int OWNER_ID = 2_000_000_701;
    private static final int OTHER_ID = 2_000_000_702;
    private static final int ADMIN_ID = 2_000_000_703;
    private static final int GM_ID = 2_000_000_704;
    private static final int CHAR_ID = 41;
    private static final int OTHER_CHAR_ID = 42;
    private static final String SERVICE_KEY = "cms-test-service-key-0123456789abcdef";
    private static final String PASSWORD = "secret-password";

    private final List<String> calls = new ArrayList<>();
    private final Map<Integer, Boolean> hidden = new HashMap<>();
    private final List<User> users = new ArrayList<>();
    private final List<String> tokens = new ArrayList<>();
    private final Map<Integer, CharacterRename.Target> chars = new HashMap<>();
    private boolean ownerOnline;
    private SynchronousDispatcher dispatcher;
    private String owner;
    private String other;
    private String admin;
    private String gm;

    private final AccountEmail.Owners emailOwners = email -> "taken@example.com".equals(email) ? OTHER_ID : null;

    @Before
    public void setUp() {
        chars.put(CHAR_ID, new CharacterRename.Target(CHAR_ID, OWNER_ID, "OldName", null));
        chars.put(OTHER_CHAR_ID, new CharacterRename.Target(OTHER_CHAR_ID, OTHER_ID, "Taken", null));
        dispatcher = new SynchronousDispatcher(WebApiProvidersTest.providers());
        dispatcher.getRegistry().addSingletonResource(new UserRoute() {
            @Override
            protected Map<String, Object> balance(int userId) {
                calls.add("balance " + userId);
                return Map.of("maplePoints", 5, "worlds", List.of());
            }

            @Override
            protected Integer characterOwner(int charId) {
                CharacterRename.Target chr = chars.get(charId);
                return chr == null ? null : chr.userId();
            }

            @Override
            protected void storeRankingHidden(int charId, boolean value) {
                hidden.put(charId, value);
            }

            @Override
            protected AccountEmail.Owners emailOwners() {
                return emailOwners;
            }

            @Override
            protected void saveEmail(int userId, String email) {
                calls.add("email " + userId + " " + email);
            }

            @Override
            protected CharacterRename renamer() {
                return new CharacterRename(new CharacterRename.Store() {
                    @Override
                    public CharacterRename.Target find(int charId) {
                        return chars.get(charId);
                    }

                    @Override
                    public boolean nameTaken(String name, int exceptCharId) {
                        return chars.values().stream().anyMatch(c -> c.id() != exceptCharId
                                && c.name().equalsIgnoreCase(name));
                    }

                    @Override
                    public void rename(CharacterRename.Target chr, String name, long now, int cost,
                                       long renamedBefore, BooleanSupplier online) {
                        chars.put(chr.id(), new CharacterRename.Target(chr.id(), chr.userId(), name, now));
                        calls.add("rename " + chr.id() + " " + name);
                    }
                }, new CharacterRename.Rules(30, 0, n -> false), () -> 1_700_000_000_000L, userId -> ownerOnline);
            }

            @Override
            protected boolean online(int userId) {
                return ownerOnline;
            }
        });
        dispatcher.getRegistry().addSingletonResource(new AdminRoute() {
            @Override
            protected boolean kick(int userId) {
                calls.add("kick " + userId);
                return true;
            }

            @Override
            protected boolean online(int userId) {
                return false;
            }

            @Override
            protected String loginName(int id) {
                return "login" + id;
            }

            @Override
            protected Balances.Result changeBalance(int userId, Balances.Edit edit) {
                calls.add("change " + userId + " " + edit.kind().json() + " " + edit.mode() + " " + edit.amount());
                return Balances.next(edit.kind(), edit.worldId(), 100, edit.mode(), edit.amount(),
                        Balances.Overflow.CAP);
            }

            @Override
            protected Map<String, Object> balance(int userId) {
                return Map.of("maplePoints", 7, "worlds", List.of());
            }

            @Override
            protected AccountEmail.Owners emailOwners() {
                return emailOwners;
            }

            @Override
            protected void saveEmail(int userId, String email) {
                calls.add("email " + userId + " " + email);
            }
        });
        dispatcher.getRegistry().addSingletonResource(new AdminCharacterRoute());
        owner = login(OWNER_ID, AccountType.Player);
        other = login(OTHER_ID, AccountType.Player);
        admin = login(ADMIN_ID, AccountType.Admin);
        gm = login(GM_ID, AccountType.GameMaster);
    }

    @After
    public void tearDown() {
        tokens.forEach(Server.getInstance()::removeUserFromAuthToken);
        users.forEach(Server.getInstance()::removeUser);
    }

    private String login(int id, AccountType type) {
        User user = new User();
        user.setId(id);
        user.setName("cms-test-" + id);
        user.setAccountType(type);
        user.setPasswordAndHash(PASSWORD);
        Server.getInstance().addUser(user);
        users.add(user);
        String token = UUID.randomUUID().toString();
        Server.getInstance().addAuthToken(token.getBytes(StandardCharsets.UTF_8), id, false);
        tokens.add(token);
        return token;
    }

    private MockHttpResponse call(String method, String path, String json, String token, String serviceKey)
            throws Exception {
        MockHttpRequest request = MockHttpRequest.create(method, path);
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON_TYPE).content(json.getBytes(StandardCharsets.UTF_8));
        }
        if (token != null) {
            request.header(ApiConstants.TOKEN_HEADER, token);
        }
        if (serviceKey != null) {
            request.header(ApiConstants.SERVICE_KEY_HEADER, serviceKey);
        }
        MockHttpResponse response = new MockHttpResponse();
        dispatcher.invoke(request, response);
        return response;
    }

    private int status(String method, String path, String json, String token) throws Exception {
        return call(method, path, json, token, null).getStatus();
    }

    private void serviceKeyNeverOpens(String method, String path, String json) throws Exception {
        Assert.assertEquals(path, 400, call(method, path, json, null, SERVICE_KEY).getStatus());
        Assert.assertEquals(path, 403, call(method, path, json, SERVICE_KEY, SERVICE_KEY).getStatus());
    }

    @Test
    public void balanceIsForTheOwnTokenOrAnAdmin() throws Exception {
        String path = "/users/" + OWNER_ID + "/balance";
        MockHttpResponse own = call("GET", path, null, owner, null);
        Assert.assertEquals(200, own.getStatus());
        Assert.assertEquals(5, new JSONObject(own.getContentAsString()).getInt("maplePoints"));
        Assert.assertEquals(200, status("GET", path, null, admin));
        Assert.assertEquals(403, status("GET", path, null, other));
        Assert.assertEquals(403, status("GET", path, null, gm));
        serviceKeyNeverOpens("GET", path, null);
        Assert.assertEquals(List.of("balance " + OWNER_ID, "balance " + OWNER_ID), calls);
    }

    @Test
    public void rankingHiddenIsForTheOwnerOrAnAdmin() throws Exception {
        String path = "/users/" + OWNER_ID + "/characters/" + CHAR_ID + "/ranking-hidden";
        Assert.assertEquals(200, status("PUT", path, "{\"hidden\": true}", owner));
        Assert.assertEquals(Boolean.TRUE, hidden.get(CHAR_ID));
        Assert.assertEquals(200, status("PUT", path, "{\"hidden\": false}", admin));
        Assert.assertEquals(Boolean.FALSE, hidden.get(CHAR_ID));
        Assert.assertEquals(403, status("PUT", path, "{\"hidden\": true}", other));
        Assert.assertEquals(403, status("PUT", path, "{\"hidden\": true}", gm));
        serviceKeyNeverOpens("PUT", path, "{\"hidden\": true}");
        Assert.assertEquals(400, status("PUT", path, "{\"hidden\": \"yes\"}", owner));
        Assert.assertEquals(404, status("PUT", "/users/" + OWNER_ID + "/characters/" + OTHER_CHAR_ID
                + "/ranking-hidden", "{\"hidden\": true}", owner));
        Assert.assertEquals(Boolean.FALSE, hidden.get(CHAR_ID));
        Assert.assertNull(hidden.get(OTHER_CHAR_ID));
    }

    @Test
    public void ownEmailNeedsTheCurrentPasswordAndAFreeAddress() throws Exception {
        String path = "/users/" + OWNER_ID + "/email";
        Assert.assertEquals(200, status("PUT", path, "{\"email\": \"new@example.com\", \"currentPassword\": \""
                + PASSWORD + "\"}", owner));
        Assert.assertEquals(403, status("PUT", path, "{\"email\": \"b@example.com\", \"currentPassword\": \"wrong\"}",
                owner));
        Assert.assertEquals(403, status("PUT", path, "{\"email\": \"b@example.com\"}", owner));
        Assert.assertEquals(409, status("PUT", path, "{\"email\": \"taken@example.com\", \"currentPassword\": \""
                + PASSWORD + "\"}", owner));
        Assert.assertEquals(400, status("PUT", path, "{\"email\": \"not-an-email\", \"currentPassword\": \""
                + PASSWORD + "\"}", owner));
        Assert.assertEquals(403, status("PUT", path, "{\"email\": \"c@example.com\", \"currentPassword\": \""
                + PASSWORD + "\"}", other));
        Assert.assertEquals(403, status("PUT", path, "{\"email\": \"c@example.com\", \"currentPassword\": \""
                + PASSWORD + "\"}", admin));
        serviceKeyNeverOpens("PUT", path, "{\"email\": \"d@example.com\", \"currentPassword\": \"" + PASSWORD + "\"}");
        Assert.assertEquals(List.of("email " + OWNER_ID + " new@example.com"), calls);
    }

    @Test
    public void renameIsForTheOwnerWhileOffline() throws Exception {
        String path = "/users/" + OWNER_ID + "/characters/" + CHAR_ID + "/name";
        Assert.assertEquals(403, status("PUT", path, "{\"name\": \"NewName\"}", other));
        serviceKeyNeverOpens("PUT", path, "{\"name\": \"NewName\"}");
        ownerOnline = true;
        Assert.assertEquals(409, status("PUT", path, "{\"name\": \"NewName\"}", owner));
        ownerOnline = false;
        Assert.assertEquals(409, status("PUT", path, "{\"name\": \"taken\"}", owner));
        Assert.assertEquals(404, status("PUT", "/users/" + OWNER_ID + "/characters/" + OTHER_CHAR_ID + "/name",
                "{\"name\": \"NewName\"}", owner));
        Assert.assertTrue(calls.isEmpty());
        MockHttpResponse ok = call("PUT", path, "{\"name\": \"NewName\"}", owner, null);
        Assert.assertEquals(200, ok.getStatus());
        Assert.assertEquals("NewName", new JSONObject(ok.getContentAsString()).getString("name"));
        Assert.assertEquals(409, status("PUT", path, "{\"name\": \"Another\"}", admin));
        Assert.assertEquals(List.of("rename " + CHAR_ID + " NewName"), calls);
    }

    @Test
    public void adminRoutesNeedAnAdmin() throws Exception {
        String balance = "/admin/users/" + OWNER_ID + "/balance";
        String body = "{\"type\": \"maplePoints\", \"mode\": \"add\", \"amount\": 50, \"reason\": \"refund\"}";
        String disconnect = "/admin/users/" + OWNER_ID + "/disconnect";
        String email = "/admin/users/" + OWNER_ID + "/email";
        for (String token : new String[]{owner, other, gm}) {
            Assert.assertEquals(403, status("PUT", balance, body, token));
            Assert.assertEquals(403, status("POST", disconnect, null, token));
            Assert.assertEquals(403, status("PUT", email, "{\"email\": \"x@example.com\"}", token));
            Assert.assertEquals(403, status("GET", "/admin/characters/" + CHAR_ID, null, token));
            Assert.assertEquals(403, status("GET", "/admin/characters/" + CHAR_ID + "/inventory", null, token));
            Assert.assertEquals(403, status("DELETE", "/admin/characters/" + CHAR_ID, null, token));
        }
        serviceKeyNeverOpens("PUT", balance, body);
        serviceKeyNeverOpens("POST", disconnect, null);
        serviceKeyNeverOpens("PUT", email, "{\"email\": \"x@example.com\"}");
        serviceKeyNeverOpens("GET", "/admin/characters/" + CHAR_ID, null);
        serviceKeyNeverOpens("POST", "/admin/characters/" + CHAR_ID + "/inventory", "{\"itemId\": 2000000}");
        Assert.assertTrue(calls.isEmpty());
    }

    @Test
    public void anAdminEditsBalanceKicksAndChangesEmail() throws Exception {
        MockHttpResponse edit = call("PUT", "/admin/users/" + OWNER_ID + "/balance",
                "{\"type\": \"maplePoints\", \"mode\": \"add\", \"amount\": 50, \"reason\": \"refund\"}", admin, null);
        Assert.assertEquals(200, edit.getStatus());
        JSONObject change = new JSONObject(edit.getContentAsString()).getJSONObject("change");
        Assert.assertEquals(100, change.getInt("before"));
        Assert.assertEquals(150, change.getInt("after"));
        Assert.assertEquals(409, status("PUT", "/admin/users/" + OWNER_ID + "/balance",
                "{\"type\": \"maplePoints\", \"mode\": \"add\", \"amount\": -101, \"reason\": \"refund\"}", admin));
        Assert.assertEquals(400, status("PUT", "/admin/users/" + OWNER_ID + "/balance",
                "{\"type\": \"maplePoints\", \"mode\": \"add\", \"amount\": 5}", admin));
        MockHttpResponse kick = call("POST", "/admin/users/" + OWNER_ID + "/disconnect", null, admin, null);
        Assert.assertEquals(200, kick.getStatus());
        Assert.assertTrue(new JSONObject(kick.getContentAsString()).getBoolean("wasOnline"));
        Assert.assertEquals(200, status("PUT", "/admin/users/" + OWNER_ID + "/email", "{\"email\": \"x@example.com\"}",
                admin));
        Assert.assertEquals(409, status("PUT", "/admin/users/" + OWNER_ID + "/email",
                "{\"email\": \"taken@example.com\"}", admin));
        Assert.assertEquals(List.of("change " + OWNER_ID + " maplePoints ADD 50",
                "change " + OWNER_ID + " maplePoints ADD -101", "kick " + OWNER_ID,
                "email " + OWNER_ID + " x@example.com"), calls);
    }

    @Test
    public void searchPagingNeverOverflows() {
        Assert.assertEquals(0, AdminCharacterRoute.offset(1, 50));
        Assert.assertEquals(0, AdminCharacterRoute.offset(-5, 50));
        Assert.assertEquals(100, AdminCharacterRoute.offset(2, 500));
        Assert.assertEquals(1, AdminCharacterRoute.pageSize(0));
        Assert.assertEquals((Integer.MAX_VALUE - 1L) * 100, AdminCharacterRoute.offset(Integer.MAX_VALUE, 100));
        Assert.assertTrue(AdminCharacterRoute.offset(Integer.MAX_VALUE, Integer.MAX_VALUE) > 0);
    }
}

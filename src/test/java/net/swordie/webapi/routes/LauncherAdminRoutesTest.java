package net.swordie.webapi.routes;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.ServerPropertyTable;
import net.swordie.ms.client.User;
import net.swordie.webapi.WebApiProvidersTest;
import org.jboss.resteasy.core.SynchronousDispatcher;
import org.jboss.resteasy.mock.MockHttpRequest;
import org.jboss.resteasy.mock.MockHttpResponse;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;

/**
 * The launcher's admin routes sit beside the admin route's own /admin/control/{action} and /admin/logs: each path goes
 * to the class that names it most exactly, and the admin route keeps the rest.
 */
public class LauncherAdminRoutesTest {

    private SynchronousDispatcher dispatcher;

    /** Stands in for the admin route's catch-all paths. */
    @Path("/admin")
    public static class AdminPaths {
        @POST
        @Path("/control/{action}")
        @Produces({MediaType.APPLICATION_JSON})
        public Map<String, Object> control(@PathParam("action") String action) {
            return Map.of("route", "control " + action);
        }

        @GET
        @Path("/logs")
        @Produces({MediaType.APPLICATION_JSON})
        public Map<String, Object> logs() {
            return Map.of("route", "logs");
        }
    }

    @Before
    public void setUp() {
        dispatcher = new SynchronousDispatcher(WebApiProvidersTest.providers());
        dispatcher.getRegistry().addSingletonResource(new AdminPaths());
        dispatcher.getRegistry().addSingletonResource(new ControlPullRoute() {
            @Override
            public Map<String, Object> pull(String token) {
                return Map.of("route", "pull");
            }
        });
        dispatcher.getRegistry().addSingletonResource(new LogBundleRoute() {
            @Override
            public Response bundle(String token) {
                return Response.ok(new byte[]{'P', 'K'}, "application/zip").build();
            }
        });
        dispatcher.getRegistry().addSingletonResource(new UpdateCheckRoute() {
            @Override
            public Map<String, Object> check(String token, String refresh) {
                return refresh == null ? Map.of("route", "check") : Map.of("route", "check " + refresh);
            }
        });
        dispatcher.getRegistry().addSingletonResource(new ServerPropertiesRoute() {
            @Override
            protected User requireAdmin(String token) {
                return new User();
            }
        });
    }

    private MockHttpResponse send(MockHttpRequest request) {
        MockHttpResponse response = new MockHttpResponse();
        dispatcher.invoke(request, response);
        return response;
    }

    @Test
    public void eachPathGoesToItsRoute() throws Exception {
        assertEquals("{\"route\":\"pull\"}", send(MockHttpRequest.post("/admin/control/pull")).getContentAsString());
        assertEquals("{\"route\":\"control update\"}",
                send(MockHttpRequest.post("/admin/control/update")).getContentAsString());
        assertEquals("{\"route\":\"logs\"}", send(MockHttpRequest.get("/admin/logs")).getContentAsString());
        MockHttpResponse zip = send(MockHttpRequest.get("/admin/logs/bundle"));
        assertEquals(200, zip.getStatus());
        assertEquals("PK", zip.getContentAsString());
        assertEquals("{\"route\":\"check\"}", send(MockHttpRequest.get("/admin/update/check")).getContentAsString());
        assertEquals("{\"route\":\"check 1\"}",
                send(MockHttpRequest.get("/admin/update/check?refresh=1")).getContentAsString());
    }

    @Test
    public void theSettingsListShowsTheTableOnly() throws Exception {
        MockHttpResponse response = send(MockHttpRequest.get("/admin/server-properties"));
        assertEquals(200, response.getStatus());
        JSONObject body = new JSONObject(response.getContentAsString());
        JSONArray settings = body.getJSONArray("settings");
        assertEquals(ServerPropertyTable.settings().size(), settings.length());
        boolean testLogins = false;
        for (int i = 0; i < settings.length(); i++) {
            JSONObject s = settings.getJSONObject(i);
            testLogins |= s.getString("key").equals("test.allClassesAccounts");
            assertEquals(Set.of("key", "type", "choices", "section", "simple", "restart", "label", "description",
                    "default", "value", "effective", "fromEnv"), s.keySet());
        }
        assertEquals(true, testLogins);
        assertEquals(true, body.has("restartPending"));
    }

    @Test
    public void anUnlistedKeyIsRefusedByName() throws Exception {
        MockHttpRequest put = MockHttpRequest.put("/admin/server-properties").contentType(MediaType.APPLICATION_JSON)
                .content("{\"changes\":{\"web.serviceKey\":\"abc\"}}".getBytes());
        MockHttpResponse response = send(put);
        assertEquals(400, response.getStatus());
        assertEquals(true, response.getContentAsString().contains("web.serviceKey can't be changed here."));
    }
}

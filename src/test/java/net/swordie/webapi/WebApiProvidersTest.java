package net.swordie.webapi;

import jakarta.ws.rs.core.MediaType;
import net.swordie.ms.Server;
import net.swordie.ms.client.User;
import net.swordie.ms.enums.AccountType;
import net.swordie.ms.mockutil.SettingsRouteFixture.Logs;
import net.swordie.webapi.exceptions.ExceptionHandler;
import net.swordie.webapi.routes.EventRunsRoute;
import net.swordie.webapi.routes.EventRunSettingsRoute;
import net.swordie.webapi.routes.WinterCountdownRoute;
import net.swordie.webapi.routes.FeaturesRoute;
import net.swordie.webapi.routes.SettingsRoute;
import org.apache.logging.log4j.Level;
import org.jboss.resteasy.core.SynchronousDispatcher;
import org.jboss.resteasy.core.providerfactory.ResteasyProviderFactoryImpl;
import org.jboss.resteasy.mock.MockHttpRequest;
import org.jboss.resteasy.mock.MockHttpResponse;
import org.jboss.resteasy.spi.ResteasyProviderFactory;
import org.json.JSONObject;
import org.junit.Assert;
import org.junit.Test;

import java.lang.annotation.Annotation;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What the web API can read a request body into, and what it answers. It builds its own provider factory, so a body
 * type no registered reader takes fails every request with RESTEASY003200 before the route runs: the launcher's Game
 * page couldn't save.
 */
public class WebApiProvidersTest {

    /** @return the providers the web API registers, as its dispatcher uses them */
    public static ResteasyProviderFactory providers() {
        ResteasyProviderFactory factory = new ResteasyProviderFactoryImpl();
        WebApi.registerProviders(factory);
        return factory;
    }

    /** FeaturesRoute.save (PUT /admin/features) takes the JSON body as text and parses it itself. */
    @Test
    public void aJsonBodyCanBeReadAsText() {
        Assert.assertNotNull(providers().getMessageBodyReader(String.class, String.class, new Annotation[0],
                MediaType.APPLICATION_JSON_TYPE));
    }

    @Test
    public void aJsonBodyIsStillReadIntoAMap() {
        Assert.assertNotNull(providers().getMessageBodyReader(Map.class, Map.class, new Annotation[0],
                MediaType.APPLICATION_JSON_TYPE));
    }

    /**
     * The settings routes' answers as the launcher gets them, through this server's dispatcher and providers in this
     * JVM (no port): a refusal keeps its code and fields, a bad request its message, and a route's answer is JSON.
     */
    @Test
    public void theSettingsRoutesAnswerInJson() throws Exception {
        SynchronousDispatcher dispatcher = new SynchronousDispatcher(providers());
        dispatcher.getRegistry().addSingletonResource(new SettingsRoute() {
            @Override
            protected boolean sharesLiveDatabase() {
                return true;
            }
        });
        dispatcher.getRegistry().addSingletonResource(new FeaturesRoute());
        User admin = new User();
        admin.setId(Integer.MAX_VALUE);
        admin.setName("dispatcher-admin");
        admin.setAccountType(AccountType.Admin);
        String token = UUID.randomUUID().toString();
        Server.getInstance().addUser(admin);
        Server.getInstance().addAuthToken(token.getBytes(StandardCharsets.UTF_8), admin.getId(), false);
        try (Logs logs = Logs.of(ExceptionHandler.class.getName())) {
            MockHttpResponse refused = send(dispatcher, MockHttpRequest.put("/admin/settings/shared")
                    .contentType(MediaType.APPLICATION_JSON_TYPE).header(ApiConstants.TOKEN_HEADER, token)
                    .content("{\"rates\":{\"exp\":2}}".getBytes(StandardCharsets.UTF_8)));
            Assert.assertEquals(403, refused.getStatus());
            JSONObject body = new JSONObject(refused.getContentAsString());
            Assert.assertEquals("READ_ONLY_TEST_SERVER", body.getString("code"));
            Assert.assertTrue(body.getString("err_msg"), body.getString("err_msg").contains("live server"));

            MockHttpResponse capabilities = send(dispatcher, MockHttpRequest.get("/admin/settings/capabilities")
                    .header(ApiConstants.TOKEN_HEADER, token));
            Assert.assertEquals(200, capabilities.getStatus());
            Assert.assertEquals(Map.ofEntries(Map.entry("worldSettings", false), Map.entry("sharedSettingsSave", false),
                    Map.entry("settingsVersion", 2), Map.entry("worldManagement", false),
                    Map.entry("eventRuns", EventRunsRoute.VERSION), Map.entry("eventSettings", EventRunSettingsRoute.VERSION),
                    Map.entry("winterCountdown", WinterCountdownRoute.VERSION), Map.entry("eventRunPresets", 1),
                    Map.entry("eventRunRewards", 1), Map.entry("eventRunPasses", 1), Map.entry("winterCountdownRewards", 1)),
                    new JSONObject(capabilities.getContentAsString()).toMap());

            MockHttpResponse badId = send(dispatcher, MockHttpRequest.get("/admin/features?scope=world&worldId=Bera")
                    .header(ApiConstants.TOKEN_HEADER, token));
            Assert.assertEquals(400, badId.getStatus());
            Assert.assertEquals("worldId must be a world's number, not \"Bera\".",
                    new JSONObject(badId.getContentAsString()).getString("err_msg"));

            MockHttpResponse noToken = send(dispatcher, MockHttpRequest.post("/admin/features/reload?scope=world"
                    + "&worldId=1").header(ApiConstants.TOKEN_HEADER, "not-a-token"));
            Assert.assertEquals(403, noToken.getStatus());
            Assert.assertEquals("Invalid token", new JSONObject(noToken.getContentAsString()).getString("err_msg"));
            Assert.assertEquals(List.of("[ExceptionHandler]: Non-500 error: worldId must be a world's number, not "
                    + "\"Bera\".", "[ExceptionHandler]: Non-500 error: Invalid token"), logs.messages(Level.WARN));
        } finally {
            Server.getInstance().removeUser(admin);
            Server.getInstance().removeUserFromAuthToken(token);
        }
    }

    private static MockHttpResponse send(SynchronousDispatcher dispatcher, MockHttpRequest request) {
        MockHttpResponse response = new MockHttpResponse();
        dispatcher.invoke(request, response);
        return response;
    }
}

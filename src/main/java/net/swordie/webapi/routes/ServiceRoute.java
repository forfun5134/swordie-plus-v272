package net.swordie.webapi.routes;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import net.swordie.ms.ServerConstants;
import net.swordie.webapi.ApiConstants;
import net.swordie.webapi.ServiceKey;
import net.swordie.webapi.ServiceRewards;

import java.util.Map;

@Path("/service")
public class ServiceRoute extends BaseResource {

    @POST
    @Path("/rewards")
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> reward(String body, @HeaderParam(ApiConstants.SERVICE_KEY_HEADER) String key) {
        ServiceKey.check(serviceKey(), key);
        ServiceRewards rewards = rewards();
        return rewards.give(rewards.parse(body));
    }

    protected String serviceKey() {
        return ServerConstants.WEB_SERVICE_KEY;
    }

    protected ServiceRewards rewards() {
        return ServiceRewards.live();
    }
}

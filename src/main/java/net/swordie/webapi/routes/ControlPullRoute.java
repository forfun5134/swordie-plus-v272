package net.swordie.webapi.routes;

import jakarta.ws.rs.ClientErrorException;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.client.User;
import net.swordie.ms.world.RestartManager;
import net.swordie.ms.world.SourceUpdate;
import net.swordie.webapi.ApiConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * POST /api/admin/control/pull: git pull --ff-only ({@link SourceUpdate#pull}), no build and no restart; the launcher
 * calls it before POST /control/update, which never runs git itself. Answers {ok, message, pull: {pulled, from, to,
 * commits, message}}; 409 with the reason when it can't pull (update.pullSource off, local changes, no upstream, not a
 * fast-forward, no git, not a clone).
 */
@Path("/admin/control/pull")
public class ControlPullRoute extends BaseResource {

    private static final Logger log = LogManager.getLogger(ControlPullRoute.class);

    @POST
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> pull(@HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User admin = requireAdmin(token);
        Map<String, Object> pull;
        try {
            pull = SourceUpdate.forServer().pull();
        } catch (RestartManager.Refused e) {
            throw new ClientErrorException(e.getMessage(), Response.Status.CONFLICT);
        }
        log.info("[Admin] " + admin.getName() + ": pull");
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("ok", true);
        res.put("message", pull.get("message") + " Nothing was built; build or update to use it.");
        res.put("pull", pull);
        return res;
    }
}

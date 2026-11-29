package net.swordie.webapi.routes;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import net.swordie.ms.world.SourceUpdate;
import net.swordie.webapi.ApiConstants;

import java.util.Map;

/**
 * GET /api/admin/update/check[?refresh=1]: git fetch, then what an update would download ({@link SourceUpdate#check}):
 * {pullSource, git, branch, upstream, behind, ahead, dirty, head, latest, commits (up to 30, newest first), diff,
 * compareUrl, error}; head, latest and each commit are {id, title, date}. One check at a time and never during a pull;
 * the last answer is reused for 60 seconds unless refresh=1. Needs the login token of an Admin account.
 */
@Path("/admin/update")
public class UpdateCheckRoute extends BaseResource {

    @GET
    @Path("/check")
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> check(@HeaderParam(ApiConstants.TOKEN_HEADER) String token,
                                     @QueryParam("refresh") String refresh) {
        requireAdmin(token);
        return SourceUpdate.forServer().sharedCheck("1".equals(refresh) || "true".equalsIgnoreCase(refresh));
    }
}

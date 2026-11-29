package net.swordie.webapi.routes;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.InternalServerErrorException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.User;
import net.swordie.webapi.ApiConstants;
import net.swordie.webapi.LogBundle;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.file.Paths;
import java.time.LocalDateTime;

/** GET /api/admin/logs/bundle: the bug-report zip ({@link LogBundle}), swordie-logs-yyyyMMdd-HHmm.zip. Admin only. */
@Path("/admin/logs/bundle")
public class LogBundleRoute extends BaseResource {

    private static final Logger log = LogManager.getLogger(LogBundleRoute.class);
    private static final String ZIP = "application/zip";

    @GET
    @Produces(ZIP)
    public Response bundle(@HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User admin = requireAdmin(token);
        try {
            byte[] zip = LogBundle.build(Paths.get(ServerConstants.DIR), LogBundle.info());
            log.info("[Admin] " + admin.getName() + ": log bundle, " + zip.length + " bytes");
            return Response.ok(zip, ZIP).header("Content-Disposition",
                    "attachment; filename=\"" + LogBundle.fileName(LocalDateTime.now()) + "\"").build();
        } catch (IOException e) {
            log.error("[Admin] the log bundle for " + admin.getName() + " failed: " + e.getMessage());
            throw new InternalServerErrorException("The log bundle couldn't be made: " + e.getMessage());
        }
    }
}

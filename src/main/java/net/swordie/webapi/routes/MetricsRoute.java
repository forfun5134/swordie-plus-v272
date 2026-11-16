package net.swordie.webapi.routes;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import net.swordie.ms.connection.netty.PacketMetrics;
import net.swordie.webapi.ApiConstants;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Per-header packet numbers since the server started, for admin accounts (token in the Authorization header).
 * <p>
 * GET /api/admin/metrics?top=N          received headers by total handling time, sent headers by count
 * GET /api/admin/metrics/prometheus     the same counters as Prometheus text
 */
@Path("/admin/metrics")
public class MetricsRoute extends BaseResource {

    @GET
    @Path("")
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> metrics(@HeaderParam(ApiConstants.TOKEN_HEADER) String token,
                                       @QueryParam("top") int top) {
        requireAdmin(token);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("received", PacketMetrics.INSTANCE.receivedRows(top));
        res.put("sent", PacketMetrics.INSTANCE.sentRows(top));
        return res;
    }

    @GET
    @Path("/prometheus")
    @Produces({MediaType.TEXT_PLAIN})
    public String prometheus(@HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        requireAdmin(token);
        return PacketMetrics.INSTANCE.prometheus();
    }
}

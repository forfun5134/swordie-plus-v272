package net.swordie.webapi.routes

import jakarta.ws.rs.GET
import jakarta.ws.rs.HeaderParam
import jakarta.ws.rs.Path
import jakarta.ws.rs.Produces
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.MediaType
import net.swordie.ms.connection.netty.PacketMetrics
import net.swordie.webapi.ApiConstants

/**
 * Per-header packet numbers since the server started, for admin accounts (token in the Authorization header).
 *
 * GET /api/admin/metrics?top=N          received headers by total handling time, sent headers by count
 * GET /api/admin/metrics/prometheus     the same counters as Prometheus text
 */
@Path("/admin/metrics")
class MetricsRoute : BaseResource() {

    @GET
    @Path("")
    @Produces(MediaType.APPLICATION_JSON)
    fun metrics(@HeaderParam(ApiConstants.TOKEN_HEADER) token: String?, @QueryParam("top") top: Int): Map<String, Any> {
        requireAdmin(token)
        val res = LinkedHashMap<String, Any>()
        res["received"] = PacketMetrics.INSTANCE.receivedRows(top)
        res["sent"] = PacketMetrics.INSTANCE.sentRows(top)
        return res
    }

    @GET
    @Path("/prometheus")
    @Produces(MediaType.TEXT_PLAIN)
    fun prometheus(@HeaderParam(ApiConstants.TOKEN_HEADER) token: String?): String {
        requireAdmin(token)
        return PacketMetrics.INSTANCE.prometheus()
    }
}

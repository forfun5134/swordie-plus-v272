package net.swordie.webapi.routes

import jakarta.ws.rs.GET
import jakarta.ws.rs.Path
import jakarta.ws.rs.Produces
import jakarta.ws.rs.core.MediaType
import net.swordie.ms.constants.SSBConstants
import net.swordie.webapi.protocol.result.SsbResult

/** The current SSB revision, as the launcher asks for it. */
@Path("/ssbinfo")
class SSBRoute {

    @GET
    @Path("")
    @Produces(MediaType.APPLICATION_JSON)
    fun getStatus(): SsbResult = SsbResult(SSBConstants.CURRENT_SSB)
}

package net.swordie.webapi.routes

import jakarta.ws.rs.GET
import jakarta.ws.rs.Path
import jakarta.ws.rs.Produces
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.MediaType
import net.swordie.ms.constants.SkillChangeConstants
import net.swordie.webapi.protocol.result.SkillChangeResult

/** The skill-change notes for a job, as the site's skill change page asks for them. */
@Path("/skillchange")
class SkillChangeRoute {

    @GET
    @Path("")
    @Produces(MediaType.APPLICATION_JSON)
    fun getStatus(@QueryParam("jobid") jobId: Int): SkillChangeResult =
        SkillChangeResult(SkillChangeConstants.getSkillChangeStringByJob(jobId))
}

package net.swordie.webapi.routes

import jakarta.ws.rs.ClientErrorException
import jakarta.ws.rs.DELETE
import jakarta.ws.rs.ForbiddenException
import jakarta.ws.rs.HeaderParam
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.Produces
import jakarta.ws.rs.core.MediaType
import net.swordie.ms.Server
import net.swordie.ms.enums.AccountType
import net.swordie.webapi.ApiConstants
import net.swordie.webapi.protocol.request.ShutdownRequest
import net.swordie.webapi.protocol.result.ShutdownResult

@Path("/shutdown")
class ShutdownRoute : BaseResource() {

    @POST
    @Path("")
    @Produces(MediaType.APPLICATION_JSON)
    fun getStatus(
        @HeaderParam(ApiConstants.TOKEN_HEADER) token: String?,
        content: ShutdownRequest,
    ): ShutdownResult {
        val reqUser = authorize(token)
        if (reqUser == null || reqUser.getAccountType() != AccountType.Admin) {
            throw ForbiddenException()
        }

        val server = Server.getInstance()
        val isInShutdown = server.isInShutdown
        if (isInShutdown) {
            return ShutdownResult(false)
        }

        val humans = net.swordie.ms.world.RestartManager.humansOnline()
        if (content.minutes <= 0 && humans > 0) {
            throw ClientErrorException(humans.toString() + " player(s) online: give them a warning (minutes > 0).", 409)
        }
        server.shutdown(content.minutes)

        return ShutdownResult(true)
    }

    @DELETE
    @Path("")
    @Produces(MediaType.APPLICATION_JSON)
    fun getStatus(@HeaderParam(ApiConstants.TOKEN_HEADER) token: String?): ShutdownResult {
        val reqUser = authorize(token)
        if (reqUser == null || reqUser.getAccountType() != AccountType.Admin) {
            throw ForbiddenException()
        }

        val server = Server.getInstance()
        val isInShutdown = server.isInShutdown
        if (!isInShutdown) {
            return ShutdownResult(false)
        }

        server.cancelShutdown()

        return ShutdownResult(true)
    }
}
